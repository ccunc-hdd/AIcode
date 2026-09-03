package com.huidiandian.ai.service.agent.helper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 变更前快照与失败补偿。
 * <p>
 * Agent 按 skill 流程自行落库，Java 无法用事务包住它，因此改为「先快照、失败回写」的逻辑补偿。
 *
 * @author huidiandian
 */
@Component
public class AgentSnapshotHelper {

    private static final Logger log = LoggerFactory.getLogger(AgentSnapshotHelper.class);

    private static final String CACHE_NAME_DATA_SERVICE = "lcDataServiceCode";

    private static final String SNAPSHOT_FILE_NAME = "snapshot.json";

    /** MultiAppRedisCacheManager 只把 master 视为主库；其余非空 appKey 都会加 "appKey:" 前缀 */
    private static final String MAIN_DATASOURCE_KEY = "master";

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired
    private SysLcComponentMapper componentMapper;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private ISysLcDataServiceService dataServiceService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Value("${agent.claude.host-source-path:/data/projects/base-ry}")
    private String hostSourcePath;

    @Value("${agent.snapshot.dir:.agent-snapshot}")
    private String snapshotDir;

    @Value("${agent.snapshot.retain-days:3}")
    private int retainDays;

    /**
     * 任务执行前快照页面源码、关联数据服务与预声明组件
     *
     * @param appKey         应用 Key（数据源）
     * @param pageId         页面主键（同一 pageCode 可对应多终端，必须按主键定位）
     * @param pageCode       页面编码（与 pageId 交叉校验）
     * @param componentCodes 预声明组件编码
     * @param taskId         任务 ID
     */
    public void capture(String appKey, Long pageId, String pageCode, List<String> componentCodes, String taskId) {
        try {
            DynamicDataSourceContextHolder.push(resolveDataSourceKey(appKey));
            SysLcPageSource page = loadPage(pageId, pageCode);
            if (page == null) {
                // 新建页面场景：记录空快照，补偿时按「删除新增」处理
                log.info("页面尚不存在，记录空快照: pageId={}, pageCode={}", pageId, pageCode);
            }
            List<SysLcDataService> services = queryPageDataServices(page);
            List<SysLcComponent> components = queryComponents(componentCodes);

            JSONObject snapshot = new JSONObject();
            snapshot.put("taskId", taskId);
            snapshot.put("appKey", appKey);
            snapshot.put("pageId", pageId);
            snapshot.put("pageCode", pageCode);
            snapshot.put("pageSource", page);
            snapshot.put("dataServices", services);
            snapshot.put("components", components);
            writeSnapshotFile(taskId, snapshot);
            log.info("变更前快照完成: taskId={}, pageId={}, pageCode={}, dataServiceCount={}, componentCount={}",
                    taskId, pageId, pageCode, services.size(), components.size());
        } catch (Exception e) {
            // 快照失败必须中断任务：没有快照就没有回退能力，不允许「盲跑」
            throw new ServiceException("变更前快照失败，任务终止: " + e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 失败/超时/取消时按快照补偿回写
     *
     * @param appKey         应用 Key（数据源）
     * @param pageId         页面主键
     * @param pageCode       页面编码
     * @param componentCodes 预声明组件编码
     * @param taskId         任务 ID
     */
    public void restore(String appKey, Long pageId, String pageCode, List<String> componentCodes, String taskId) {
        try {
            DynamicDataSourceContextHolder.push(resolveDataSourceKey(appKey));
            JSONObject snapshot = readSnapshotFile(taskId);
            if (snapshot == null) {
                log.warn("找不到快照，跳过补偿: taskId={}", taskId);
                return;
            }

            // 先取当前状态，再与快照对比，才能区分「被改过的」和「新增的」
            List<SysLcDataService> currentServices = queryPageDataServices(loadPage(pageId, pageCode));
            SysLcPageSource oldPage = snapshot.getObject("pageSource", SysLcPageSource.class);
            List<SysLcDataService> oldServices = snapshot.getList("dataServices", SysLcDataService.class);
            Set<String> oldCodes = new HashSet<>();
            if (oldServices != null) {
                for (SysLcDataService old : oldServices) {
                    oldCodes.add(old.getCode());
                }
            }

            // 本次新增（快照里没有）的数据服务需物理删除，否则残留脏配置
            List<String> addedCodes = currentServices.stream()
                    .map(SysLcDataService::getCode)
                    .filter(code -> code != null && !oldCodes.contains(code))
                    .collect(Collectors.toList());
            TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
            transactionTemplate.executeWithoutResult(status ->
                    restoreDatabase(snapshot, pageId, pageCode, componentCodes, oldPage, oldServices, addedCodes));

            evictCodes(new ArrayList<>(oldCodes));
            evictCodes(addedCodes);
            log.warn("已按快照补偿回写: taskId={}, pageId={}, pageCode={}, restored={}, removed={}",
                    taskId, pageId, pageCode, oldCodes.size(), addedCodes.size());
        } catch (Exception e) {
            // 补偿失败不再抛出，避免掩盖原始失败原因；但必须留下高等级日志供人工介入
            log.error("补偿回写失败，需人工处理: taskId={}, pageId={}, pageCode={}", taskId, pageId, pageCode, e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 所有补偿写操作在同一事务内执行；任一影响行数异常都会触发整体回滚。
     */
    private void restoreDatabase(JSONObject snapshot, Long pageId, String pageCode, List<String> componentCodes,
                                 SysLcPageSource oldPage, List<SysLcDataService> oldServices,
                                 List<String> addedCodes) {
        if (oldPage != null) {
            restorePage(pageId, pageCode, oldPage);
        } else {
            SysLcPageSource currentPage = loadPage(pageId, pageCode);
            if (currentPage != null) {
                requireOneRow(pageSourceMapper.deleteById(currentPage.getId()), "删除本次新增页面");
            }
        }
        if (oldServices != null) {
            for (SysLcDataService oldService : oldServices) {
                restoreDataService(oldService);
            }
        }
        if (!addedCodes.isEmpty()) {
            int deleted = dataServiceMapper.physicalDeleteByCodes(addedCodes);
            if (deleted < addedCodes.size()) {
                throw new ServiceException("删除本次新增数据服务影响行数不足，至少 "
                        + addedCodes.size() + "，实际 " + deleted);
            }
        }
        restoreComponents(snapshot, componentCodes);
    }

    /**
     * 页面被删后按同 pageCode 重建时主键会变，必须删除重建行再按快照原主键插回，
     * 否则 sys_lc_data_service.page_id 会指向已消失的页面。
     */
    private void restorePage(Long pageId, String pageCode, SysLcPageSource oldPage) {
        if (oldPage.getId() == null) {
            throw new ServiceException("页面快照缺少主键，无法确定性还原");
        }
        SysLcPageSource currentPage = loadPage(pageId, pageCode);
        if (currentPage == null) {
            requireOneRow(pageSourceMapper.insert(oldPage), "还原页面源码");
            return;
        }
        if (oldPage.getId().equals(currentPage.getId())) {
            requireOneRow(pageSourceMapper.update(oldPage), "还原页面源码");
            return;
        }
        log.error("页面在任务期间被删除重建，按快照主键强制还原: pageCode={}, currentId={}, snapshotId={}",
                pageCode, currentPage.getId(), oldPage.getId());
        requireOneRow(pageSourceMapper.deleteById(currentPage.getId()), "删除重建页面 " + pageCode);
        requireOneRow(pageSourceMapper.insert(oldPage), "按快照主键还原页面 " + pageCode);
    }

    /**
     * 数据服务同理：update 按主键匹配，主键已变时先按 code 物理清干净（含软删记录）再按原主键插回。
     */
    private void restoreDataService(SysLcDataService oldService) {
        if (oldService.getId() == null || StringUtils.isEmpty(oldService.getCode())) {
            throw new ServiceException("数据服务快照缺少主键或编码，无法确定性还原");
        }
        if (dataServiceMapper.updateSysLcDataService(oldService) == 1) {
            return;
        }
        SysLcDataService current = dataServiceMapper.selectSysLcDataServiceByCode(oldService.getCode());
        if (current != null) {
            log.error("数据服务在任务期间被删除重建，按快照主键强制还原: code={}, currentId={}, snapshotId={}",
                    oldService.getCode(), current.getId(), oldService.getId());
            dataServiceMapper.physicalDeleteByCodes(List.of(oldService.getCode()));
        }
        requireOneRow(dataServiceMapper.insertSysLcDataService(oldService),
                "还原数据服务 " + oldService.getCode());
    }

    /**
     * 兜底清理数据服务缓存。
     * <p>
     * 容器内既没有 redis-cli 也没有业务 Redis 地址，skill 里写的清缓存命令执行不了；
     * 不清缓存时引擎会继续执行 {@code @Cacheable} 缓存的旧 custom_sql，
     * 表现为「任务成功但页面数据没变」。
     *
     * @param appKey 应用 Key（数据源）
     * @param pageId 页面主键
     */
    public void evictPageDataServiceCache(String appKey, Long pageId) {
        try {
            DynamicDataSourceContextHolder.push(resolveDataSourceKey(appKey));
            SysLcPageSource page = pageSourceMapper.selectById(pageId);
            List<String> codes = queryPageDataServices(page).stream()
                    .map(SysLcDataService::getCode)
                    .filter(code -> code != null)
                    .collect(Collectors.toList());
            evictCodes(codes);
            log.info("已兜底清理数据服务缓存: pageId={}, count={}", pageId, codes.size());
        } catch (Exception e) {
            log.warn("兜底清理数据服务缓存失败: pageId={}", pageId, e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * 按快照回写预声明组件：快照里有的还原，快照里没有的（本次新增）物理删除
     */
    private void restoreComponents(JSONObject snapshot, List<String> componentCodes) {
        if (componentCodes == null || componentCodes.isEmpty()) {
            return;
        }
        List<SysLcComponent> oldComponents = snapshot.getList("components", SysLcComponent.class);
        Map<String, SysLcComponent> oldComponentMap = new HashMap<>();
        if (oldComponents != null) {
            for (SysLcComponent oldComponent : oldComponents) {
                oldComponentMap.put(oldComponent.getComponentCode(), oldComponent);
            }
        }
        for (String componentCode : componentCodes) {
            SysLcComponent oldComponent = oldComponentMap.get(componentCode);
            SysLcComponent currentComponent = componentMapper.checkComponentCodeUnique(componentCode);
            if (oldComponent != null) {
                requireOneRow(restoreComponent(componentCode, oldComponent, currentComponent),
                        "还原组件 " + componentCode);
            } else if (currentComponent != null) {
                requireOneRow(componentMapper.deleteSysLcComponentById(currentComponent.getId()),
                        "删除本次新增组件 " + componentCode);
            }
        }
    }

    /**
     * 组件被删后按同 componentCode 重建时主键会变；
     * insertSysLcComponent 不支持指定主键，无法还原原主键，只能把快照内容回写到重建行并高等级告警。
     */
    private int restoreComponent(String componentCode, SysLcComponent oldComponent,
                                 SysLcComponent currentComponent) {
        if (currentComponent == null) {
            return componentMapper.insertSysLcComponent(oldComponent);
        }
        if (currentComponent.getId() != null && !currentComponent.getId().equals(oldComponent.getId())) {
            log.error("组件在任务期间被删除重建，主键无法还原，仅回写快照内容: componentCode={}, "
                    + "currentId={}, snapshotId={}",
                    componentCode, currentComponent.getId(), oldComponent.getId());
            oldComponent.setId(currentComponent.getId());
        }
        return componentMapper.updateSysLcComponent(oldComponent);
    }

    private void requireOneRow(int rows, String operation) {
        if (rows != 1) {
            throw new ServiceException(operation + "影响行数异常，期望 1，实际 " + rows);
        }
    }

    /**
     * 按主键加载页面，并用 pageCode 交叉校验，避免前端传错 id 误伤其他页面。
     */
    private SysLcPageSource loadPage(Long pageId, String pageCode) {
        if (pageId == null || pageId <= 0L) {
            throw new ServiceException("pageId 不能为空");
        }
        SysLcPageSource page = pageSourceMapper.selectById(pageId);
        if (page == null) {
            return null;
        }
        if (StringUtils.isNotEmpty(pageCode) && !pageCode.equals(page.getPageCode())) {
            throw new ServiceException("pageId 与 pageCode 不匹配: pageId=" + pageId
                    + ", expected=" + pageCode + ", actual=" + page.getPageCode());
        }
        return page;
    }

    private List<SysLcDataService> queryPageDataServices(SysLcPageSource page) {
        if (page == null || page.getId() == null) {
            return new ArrayList<>();
        }
        SysLcDataService probe = new SysLcDataService();
        probe.setPageId(page.getId());
        List<SysLcDataService> list = dataServiceService.selectSysLcDataServiceList(probe);
        return list == null ? new ArrayList<>() : list;
    }

    private List<SysLcComponent> queryComponents(List<String> componentCodes) {
        List<SysLcComponent> components = new ArrayList<>();
        if (componentCodes == null) {
            return components;
        }
        for (String componentCode : componentCodes) {
            SysLcComponent component = componentMapper.checkComponentCodeUnique(componentCode);
            if (component != null) {
                components.add(component);
            }
        }
        return components;
    }

    /**
     * 把调度侧的锁维度 appKey 归一为数据源/缓存上下文可识别的真实值。
     * <p>
     * 调度侧为了页面锁可读把主库写成 main，而 MultiAppRedisCacheManager 只认 master：
     * 直接 push("main") 会让缓存名变成 "main:lcDataServiceCode"，主库的 lcDataServiceCode 永远驱逐不掉。
     *
     * @param appKey 调度侧 appKey（null、空、main、master、_MAIN_ 均代表主库）
     * @return 数据源与缓存上下文使用的 appKey
     */
    public static String resolveDataSourceKey(String appKey) {
        if (StringUtils.isEmpty(appKey)
                || "main".equalsIgnoreCase(appKey)
                || "master".equalsIgnoreCase(appKey)
                || "_MAIN_".equalsIgnoreCase(appKey)) {
            return MAIN_DATASOURCE_KEY;
        }
        return appKey;
    }

    /**
     * MultiAppRedisCacheManager 按当前数据源 appKey 自动隔离命名空间，此处无需手工拼 appKey
     */
    private void evictCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return;
        }
        Cache cache = cacheManager.getCache(CACHE_NAME_DATA_SERVICE);
        if (cache == null) {
            return;
        }
        for (String code : codes) {
            cache.evict(code);
        }
    }

    private void writeSnapshotFile(String taskId, JSONObject snapshot) throws IOException {
        Path dir = snapshotPath(taskId);
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(SNAPSHOT_FILE_NAME), JSON.toJSONString(snapshot), StandardCharsets.UTF_8);
    }

    private JSONObject readSnapshotFile(String taskId) throws IOException {
        Path file = snapshotPath(taskId).resolve(SNAPSHOT_FILE_NAME);
        if (!Files.exists(file)) {
            return null;
        }
        return JSON.parseObject(Files.readString(file, StandardCharsets.UTF_8));
    }

    /**
     * 解析任务快照目录，并校验其未越出快照根目录（防 taskId 携带 ../ 逃逸）
     */
    private Path snapshotPath(String taskId) {
        validateTaskId(taskId);
        Path root = snapshotRoot();
        Path dir = root.resolve(taskId).normalize();
        if (!dir.startsWith(root)) {
            throw new ServiceException("快照目录路径越界");
        }
        return dir;
    }

    private void validateTaskId(String taskId) {
        if (taskId == null || !taskId.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")) {
            throw new ServiceException("taskId 参数非法");
        }
    }

    private Path snapshotRoot() {
        return Paths.get(hostSourcePath, snapshotDir).toAbsolutePath().normalize();
    }

    /**
     * 每天凌晨 3 点自动清理超过 retainDays 天的历史快照文件，防磁盘无声占满
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanExpiredSnapshots() {
        Path snapshotRoot = snapshotRoot();
        if (!Files.exists(snapshotRoot)) {
            return;
        }
        Instant threshold = Instant.now().minus(Duration.ofDays(retainDays));
        try (Stream<Path> stream = Files.list(snapshotRoot)) {
            stream.filter(Files::isDirectory).forEach(dir -> {
                try {
                    BasicFileAttributes attrs = Files.readAttributes(dir, BasicFileAttributes.class);
                    if (attrs.creationTime().toInstant().isBefore(threshold)) {
                        deleteRecursively(dir);
                        log.info("已清理过期快照目录: {}", dir.getFileName());
                    }
                } catch (Exception e) {
                    log.warn("清理历史快照目录异常: {}", dir, e);
                }
            });
        } catch (Exception e) {
            log.warn("扫描历史快照目录失败", e);
        }
    }

    private void deleteRecursively(Path path) throws IOException {
        Files.walkFileTree(path, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.deleteIfExists(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
