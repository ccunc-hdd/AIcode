package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageVersionMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.common.utils.http.HttpUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.domain.SysLcModelTable;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class SysLcDynamicPageServiceImpl implements SysLcDynamicPageService {

    @Autowired
    private SysLcPageSourceMapper sourceMapper;

    @Autowired
    private SysLcPageVersionMapper versionMapper;

    @Autowired
    private SysLcPageRegistryMapper registryMapper;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private ISysCategoryTreeService categoryTreeService;

    @Autowired
    private ISysLcModelService modelService;

    @Value("${huidiandian.buildServiceUrl}")
    private String buildServiceUrl;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveSource(SysLcPageSource source) {
        // 1. 业务唯一性校验 (编码 + 终端)
        if (!checkPageCodeUnique(source)) {
            String terminalLabel = LowCodeConstants.TERMINAL_MOBILE.equals(source.getTerminalType()) ? "移动端" : "电脑端";
            throw new ServiceException(
                    "保存页面'" + source.getPageName() + "'失败，" + terminalLabel + "编码'" + source.getPageCode() + "'已存在");
        }

        source.setUpdateTime(new Date());
        if (source.getId() == null) {
            // 2. 新增逻辑
            source.setCreateTime(new Date());
            // 如果前端未指定终端，默认为 PC 端
            if (StringUtils.isEmpty(source.getTerminalType())) {
                source.setTerminalType(LowCodeConstants.TERMINAL_PC);
            }
            return sourceMapper.insert(source);
        } else {
            // 3. 修改逻辑
            return sourceMapper.update(source);
        }
    }

    @Override
    public List<SysLcPageSource> selectSourceList(SysLcPageSource query) {
        return sourceMapper.selectList(query);
    }

    @Override
    public SysLcPageSource selectSourceById(Long id) {
        return sourceMapper.selectById(id);
    }

    @Override
    @Transactional
    public void publishVersion(String pageCode, String versionNum, String routePath, String terminalType)
            throws Exception {
        // 确保路由路径以 / 开头 (预览地址格式)
        if (StringUtils.isNotEmpty(routePath) && !routePath.startsWith("/")) {
            routePath = "/" + routePath;
        }

        // 校验路由路径唯一性
        SysLcPageRegistry existingRegistry = registryMapper.selectByRoutePath(routePath);
        if (existingRegistry != null && !existingRegistry.getPageCode().equals(pageCode)) {
            throw new ServiceException("路由路径 '" + routePath + "' 已被页面 '" + existingRegistry.getPageCode() + "' 占用");
        }

        SysLcPageSource source = sourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType);
        if (source == null) {
            throw new ServiceException("未找到页面源码信息");
        }

        // 从 routePath 中解析分类 (格式通常为 /dynamic/tableName/pageCode)
        String category = "default";
        if (StringUtils.isNotEmpty(routePath)) {
            String[] parts = routePath.startsWith("/") ? routePath.substring(1).split("/") : routePath.split("/");
            if (parts.length >= 2) {
                category = parts[1]; // dynamic是parts[0], tableName是parts[1]
            }
        }

        // Call Node.js build service
        String requestBody = "{\"pageCode\":\"" + pageCode + "\",\"version\":\"" + versionNum + "\",\"vueSource\":\"" +
                escapeJson(source.getVueSource()) + "\",\"category\":\"" + category + "\"}";

        String response = HttpUtils.sendPost(buildServiceUrl, requestBody, "application/json");
        // Assume response is success for now. Depending on real return, one might parse
        // it via JSON.
        if (response == null || response.isEmpty() || !response.contains("\"success\":true")) {
            throw new RuntimeException("Build failed. Build service response: " + response);
        }

        // 1. Record Version
        SysLcPageVersion existingVersion = versionMapper.selectByCodeAndVersion(pageCode, versionNum, terminalType);

        String modulePath = "/modules/" + category + "/" + pageCode + "/" + versionNum + "/remoteEntry.js";

        if (existingVersion == null) {
            SysLcPageVersion version = new SysLcPageVersion();
            version.setPageCode(pageCode);
            version.setVersionNum(versionNum);
            version.setModulePath(modulePath);
            version.setStatus("0");
            version.setTerminalType(terminalType);
            version.setCreateTime(new Date());
            versionMapper.insert(version);
        } else {
            existingVersion.setModulePath(modulePath);
            existingVersion.setUpdateTime(new Date());
            versionMapper.update(existingVersion);
        }

        // 2. Update Registry
        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode, terminalType);
        String oldRoutePath = null;
        if (registry == null) {
            registry = new SysLcPageRegistry();
            registry.setPageCode(pageCode);
            registry.setRoutePath(routePath);
            registry.setCurrentVersion(versionNum);
            registry.setTerminalType(terminalType);
            registry.setStatus("0");
            registry.setCreateTime(new Date());
            registryMapper.insert(registry);
        } else {
            oldRoutePath = registry.getRoutePath();
            registry.setRoutePath(routePath);
            registry.setCurrentVersion(versionNum);
            registry.setUpdateTime(new Date());
            registryMapper.update(registry);
        }

        // 3. 自动同步菜单逻辑
        try {
            autoCreateMenu(source, routePath, oldRoutePath);
        } catch (Exception e) {
            // 菜单创建失败不应阻塞页面发布，建议记录日志
            e.printStackTrace();
        }
    }

    @Override
    @Transactional
    public void rollbackVersion(String pageCode, String versionNum, String terminalType) {
        SysLcPageVersion version = versionMapper.selectByCodeAndVersion(pageCode, versionNum, terminalType);
        if (version == null) {
            throw new RuntimeException("Version not found");
        }

        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode, terminalType);
        if (registry != null) {
            registry.setCurrentVersion(versionNum);
            registry.setUpdateTime(new Date());
            registryMapper.update(registry);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeSourceById(Long id) {
        return sourceMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeSourceByPageCode(String pageCode) {
        return sourceMapper.deleteByPageCode(pageCode);
    }

    @Override
    public SysLcPageRegistry getPageRegistry(String routePath) {
        return registryMapper.selectByRoutePath(routePath);
    }

    @Override
    public SysLcPageSource selectByPageCodeAndTerminal(String pageCode, String terminalType) {
        return sourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType);
    }

    @Override
    public boolean checkPageCodeUnique(SysLcPageSource source) {
        Long id = (source.getId() == null) ? -1L : source.getId();
        // 校验逻辑：同一终端类型下页面编码必须唯一
        SysLcPageSource info = sourceMapper.selectByPageCodeAndTerminal(source.getPageCode(), source.getTerminalType());
        if (info != null && !info.getId().equals(id)) {
            return false;
        }
        return true;
    }

    @Override
    public List<SysLcPageVersion> selectVersionList(String pageCode, String terminalType) {
        SysLcPageVersion query = new SysLcPageVersion();
        query.setPageCode(pageCode);
        query.setTerminalType(terminalType);
        return versionMapper.selectList(query);
    }

    @Override
    public String getNextVersion(String pageCode, String terminalType) {
        SysLcPageVersion query = new SysLcPageVersion();
        query.setPageCode(pageCode);
        query.setTerminalType(terminalType);
        List<SysLcPageVersion> versions = versionMapper.selectList(query);
        if (versions == null || versions.isEmpty()) {
            return "v1.0.0";
        }

        // Find the latest version by semantic sorting
        String latest = versions.stream()
                .map(SysLcPageVersion::getVersionNum)
                .filter(v -> v != null && v.matches("v?\\d+\\.\\d+\\.\\d+"))
                .max((v1, v2) -> compareVersion(v1, v2))
                .orElse("v1.0.0");

        return incrementPatch(latest);
    }

    private int compareVersion(String v1, String v2) {
        String[] parts1 = v1.replace("v", "").split("\\.");
        String[] parts2 = v2.replace("v", "").split("\\.");
        for (int i = 0; i < Math.min(parts1.length, parts2.length); i++) {
            int n1 = Integer.parseInt(parts1[i]);
            int n2 = Integer.parseInt(parts2[i]);
            if (n1 != n2)
                return n1 - n2;
        }
        return parts1.length - parts2.length;
    }

    private String incrementPatch(String version) {
        String prefix = version.startsWith("v") ? "v" : "";
        String[] parts = version.replace("v", "").split("\\.");
        if (parts.length >= 3) {
            int patch = Integer.parseInt(parts[2]);
            return prefix + parts[0] + "." + parts[1] + "." + (patch + 1);
        }
        return version + ".1"; // Fallback
    }

    // Simple helper to escape JSON string
    private String escapeJson(String src) {
        if (src == null)
            return "";
        return src.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r");
    }

    /**
     * 自动创建/更新页面关联的菜单
     */
    @Transactional(rollbackFor = Exception.class)
    public void autoCreateMenu(SysLcPageSource source, String routePath, String oldRoutePath) {
        // 1. 仅 PC 端自动创建菜单
        if (source == null || !LowCodeConstants.TERMINAL_PC.equals(source.getTerminalType())) {
            return;
        }

        // 2. 检查页面类别，如果是 form 则不创建
        if (StringUtils.isNotEmpty(source.getPageCategory()) && StringUtils.isNumeric(source.getPageCategory())) {
            SysCategoryTree catNode = categoryTreeService
                    .selectSysCategoryTreeById(Long.valueOf(source.getPageCategory()));
            if (catNode != null && "form".equalsIgnoreCase(source.getPageType())) {
                return;
            }
        }

        Long parentMenuId = 0L;

        // 3. 递归同步/创建目录 (优先判断模型绑定)
        if (source.getModelId() != null) {
            // A. 模型模式：[分类节点] -> [模型标题] -> [页面]
            SysLcModelTable modelTable = modelService.getModelTableById(source.getModelId());
            if (modelTable != null) {
                // 递归创建模型所在的分类层级目录
                parentMenuId = getOrCreateMenuFromCategory(modelTable.getCategoryId());
                // 创建直属模型的二级目录
                String modelDirName = StringUtils.isNotEmpty(modelTable.getTableComment())
                        ? modelTable.getTableComment()
                        : modelTable.getTableName();
                parentMenuId = getOrCreateDirectoryMenu(modelDirName, parentMenuId,
                        "lowcode:model:" + modelTable.getId(),
                        modelTable.getOrderNum() != null ? modelTable.getOrderNum() : 1, "component");
            }
        } else if (source.getPageFunctionType() != null) {
            // B. 树节点模式 (未绑定模型时)：[分类节点] -> [子节点] -> [页面]
            parentMenuId = getOrCreateMenuFromCategory(source.getPageFunctionType());
        }

        // 4. 创建/更新最终页面菜单
        createOrUpdatePageMenu(source, routePath, parentMenuId, oldRoutePath);
    }

    /**
     * 递归从分类树同步菜单目录
     */
    private Long getOrCreateMenuFromCategory(Long categoryId) {
        if (categoryId == null || categoryId == 0L) {
            return 0L;
        }
        SysCategoryTree node = categoryTreeService.selectSysCategoryTreeById(categoryId);
        if (node == null) {
            return 0L;
        }

        // 递归处理父节点
        Long parentMenuId = getOrCreateMenuFromCategory(node.getParentId());

        // 判断是否为 module_type_root 或类似的系统级根节点，如果是，则不生成目录菜单，直接返回其父 ID
        if ("module_type_root".equalsIgnoreCase(node.getNodeValue())) {
            return parentMenuId;
        }

        // 处理当前节点，同步数据库排序字段 (分类节点默认使用 tree-table 等目录标识图标)
        return getOrCreateDirectoryMenu(node.getNodeName(), parentMenuId, "lowcode:cat:" + node.getId(),
                node.getOrderNum() != null ? node.getOrderNum() : 1, "tree-table");
    }

    /**
     * 获取或创建目录菜单
     */
    private Long getOrCreateDirectoryMenu(String menuName, Long parentId, String perms, int orderNum, String icon) {
        SysMenu query = new SysMenu();
        query.setPerms(perms);

        List<SysMenu> list = menuService.selectMenuList(query, SecurityUtils.getUserId());
        if (list != null && !list.isEmpty()) {
            for (SysMenu m : list) {
                if (perms.equals(m.getPerms())) {
                    // 已存在，检查并更新关键信息以维持层级和排序
                    boolean changed = false;
                    if (!m.getMenuName().equals(menuName)) {
                        m.setMenuName(menuName);
                        changed = true;
                    }
                    if (m.getParentId() == null || !m.getParentId().equals(parentId)) {
                        m.setParentId(parentId);
                        changed = true;
                    }
                    if (m.getOrderNum() == null || !m.getOrderNum().equals(orderNum)) {
                        m.setOrderNum(orderNum);
                        changed = true;
                    }
                    if (changed) {
                        menuService.updateMenu(m);
                    }
                    return m.getId();
                }
            }
        }

        SysMenu menu = new SysMenu();
        menu.setMenuName(menuName);
        menu.setParentId(parentId);
        menu.setOrderNum(orderNum);
        menu.setMenuType("M");
        menu.setPath(perms.replace(":", "_"));
        menu.setPerms(perms);
        menu.setStatus("0");
        menu.setVisible("0");
        menu.setIsCache("1");
        menu.setIsFrame("1");
        menu.setDisplayRange("0"); // 默认管理端
        menu.setIcon(icon); // 动态获取特定类型分配的初始图标

        menuService.insertMenu(menu);
        
        // Mybatis 的 insert 在某些版本中未配置 useGeneratedKeys，导致回写的 menuId 可能为空
        // 此处利用唯一授权标识 perms 将落库后的真实 menuId 查出来，保证层级能够正常挂载
        if (menu.getId() == null) {
            SysMenu insertedQuery = new SysMenu();
            insertedQuery.setPerms(perms);
            List<SysMenu> insertedList = menuService.selectMenuList(insertedQuery, SecurityUtils.getUserId());
            if (insertedList != null && !insertedList.isEmpty()) {
                menu.setId(insertedList.get(0).getId());
            }
        }
        
        return menu.getId() != null ? menu.getId() : 0L;
    }

    /**
     * 创建或更新页面级别的菜单
     */
    private void createOrUpdatePageMenu(SysLcPageSource source, String routePath, Long parentId, String oldRoutePath) {
        String perms = "lowcode:page:" + source.getPageCode();
        SysMenu query = new SysMenu();
        query.setPerms(perms);

        List<SysMenu> list = menuService.selectMenuList(query, SecurityUtils.getUserId());
        SysMenu menu = null;

        if (list != null && !list.isEmpty()) {
            for (SysMenu m : list) {
                if (perms.equals(m.getPerms())) {
                    menu = m;
                    break;
                }
            }
        }
        
        // 如果按标识未找到，可能存在未加 perms 标识的历史遗留菜单，尝试通过路由路径进行关联。
        if (menu == null) {
            SysMenu pathQuery = new SysMenu();
            List<SysMenu> allMenus = menuService.selectMenuList(pathQuery, SecurityUtils.getUserId());
            if (allMenus != null) {
                // 先根据旧路径匹配
                if (StringUtils.isNotEmpty(oldRoutePath)) {
                    for (SysMenu m : allMenus) {
                        if (oldRoutePath.equals(m.getPath())) {
                            menu = m;
                            break;
                        }
                    }
                }
                // 若仍未匹配上，再尝试根据新路径匹配
                if (menu == null && StringUtils.isNotEmpty(routePath)) {
                    for (SysMenu m : allMenus) {
                        if (routePath.equals(m.getPath())) {
                            menu = m;
                            break;
                        }
                    }
                }
            }
        }

        boolean isUpdate = (menu != null);
        if (menu == null) {
            menu = new SysMenu();
            menu.setMenuType("C");
            menu.setOrderNum(1);
            menu.setIcon("form"); // 为新建页面菜单配置默认图标
        }
        
        // 强制绑定权限标识，防止后续丢失关联
        menu.setPerms(perms);

        menu.setMenuName(source.getPageName());
        menu.setParentId(parentId);
        menu.setPath(routePath);
        menu.setComponent("lowCode/dynamicPage/renderer"); // 动态页面渲染引擎入口
        menu.setStatus("0");
        menu.setVisible("0");
        menu.setIsCache("0");
        menu.setIsFrame("1");
        menu.setDisplayRange("0");

        if (isUpdate) {
            menuService.updateMenu(menu);
        } else {
            menuService.insertMenu(menu);
        }
    }
}
