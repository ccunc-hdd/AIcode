package com.huidiandian.lowcode.service.impl.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 工作门户发布：版本号格式、数据服务绑定 pageId、页面挂主模块。
 */
class WorkPortalPageGeneratorVersionTest {

    private static final Long PAGE_ID = 9001L;
    private static final Long MAIN_MODEL_ID = 100L;

    private final WorkPortalPageGenerator generator = new WorkPortalPageGenerator();
    private final AtomicReference<String> publishedVersion = new AtomicReference<>();
    private final AtomicReference<Long> boundPageId = new AtomicReference<>();
    private final AtomicReference<String> boundServiceCode = new AtomicReference<>();
    private final AtomicReference<SysLcPageSource> savedPage = new AtomicReference<>();
    private final AtomicReference<PagePublishDTO> published = new AtomicReference<>();
    private final AtomicReference<Long> deletedConfigServiceId = new AtomicReference<>();
    private final List<String> createdServiceCodes = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        publishedVersion.set(null);
        boundPageId.set(null);
        boundServiceCode.set(null);
        savedPage.set(null);
        published.set(null);
        deletedConfigServiceId.set(null);
        createdServiceCodes.clear();
        inject(generator, "modelService", proxy(ISysLcModelService.class, (method, args) -> {
            if ("getModelTableById".equals(method.getName())) {
                Long id = (Long) args[0];
                SysLcModelTable model = new SysLcModelTable();
                model.setId(id);
                model.setCategoryId(50L);
                if (Long.valueOf(201L).equals(id)) {
                    model.setTableName("lc_sub");
                    model.setModuleName("子模块");
                } else if (Long.valueOf(301L).equals(id)) {
                    model.setTableName("lc_other");
                    model.setModuleName("其他模块");
                } else {
                    model.setTableName("biz_contract");
                    model.setModuleName("合同");
                }
                return model;
            }
            return null;
        }));
        inject(generator, "dataServiceMapper", proxy(SysLcDataServiceMapper.class, (method, args) -> {
            if ("selectSysLcDataServiceByCode".equals(method.getName())) {
                String code = (String) args[0];
                if (code != null && code.endsWith("_config")) {
                    SysLcDataService legacy = new SysLcDataService();
                    legacy.setId(88L);
                    legacy.setCode(code);
                    return legacy;
                }
                return null;
            }
            if ("deleteSysLcDataServiceById".equals(method.getName())) {
                deletedConfigServiceId.set((Long) args[0]);
                return 1;
            }
            if ("insertSysLcDataService".equals(method.getName()) || "updateSysLcDataService".equals(method.getName())) {
                SysLcDataService service = (SysLcDataService) args[0];
                boundPageId.set(service.getPageId());
                boundServiceCode.set(service.getCode());
                createdServiceCodes.add(service.getCode());
                return 1;
            }
            Class<?> returnType = method.getReturnType();
            if (returnType == int.class) {
                return 1;
            }
            if (returnType == long.class) {
                return 0L;
            }
            if (returnType == boolean.class) {
                return false;
            }
            return null;
        }));
        inject(generator, "relateHelper", new WorkPortalRelateHelper() {
            @Override
            public JSONArray buildListFields(SysLcModelTable mainModel) {
                return new JSONArray();
            }

            @Override
            public JSONArray buildQueryFields(SysLcModelTable mainModel) {
                return new JSONArray();
            }

            @Override
            public JSONObject resolveFirstSelectField(SysLcModelTable mainModel) {
                JSONObject field = new JSONObject();
                field.put("columnName", "status");
                field.put("columnComment", "状态");
                field.put("componentType", "select");
                field.put("optionType", "text");
                field.put("options", "1:进行中,2:已完成");
                return field;
            }

            @Override
            public Set<Long> collectBizSubModelIds(List<SysLcWorkPortalBizStage> bizStages) {
                return Set.of();
            }

            @Override
            public JSONArray buildBaseOtherModules(SysLcModelTable mainModel, Set<Long> excludeSubModelIds) {
                return new JSONArray();
            }

            @Override
            public String buildBizStageSql(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage,
                    JSONArray subModelIds) {
                return "SELECT 1";
            }

            @Override
            public JSONArray enrichSubModels(SysLcModelTable mainModel, JSONArray subModelIds) {
                JSONArray arr = new JSONArray();
                if (subModelIds == null) {
                    return arr;
                }
                for (int i = 0; i < subModelIds.size(); i++) {
                    JSONObject sm = new JSONObject();
                    sm.put("id", subModelIds.getLong(i));
                    sm.put("tableName", "lc_sub");
                    sm.put("moduleName", "子模块");
                    sm.put("linkMode", "fk");
                    sm.put("fkColumnName", "main_id");
                    arr.add(sm);
                }
                return arr;
            }

            @Override
            public boolean isRelateListLink(JSONObject subMeta) {
                return subMeta != null && "fk".equals(subMeta.getString("linkMode"));
            }

            @Override
            public String buildRelateListSql(SysLcModelTable mainModel, SysLcModelTable subModel,
                    JSONObject subMeta) {
                return "SELECT * FROM lc_sub";
            }

            @Override
            public String buildRelateListReqParams(SysLcModelTable subModel) {
                return "[]";
            }

            @Override
            public String buildStandaloneListSql(SysLcModelTable model) {
                return "SELECT * FROM lc_other";
            }

            @Override
            public String buildStandaloneListReqParams(SysLcModelTable model) {
                return "[]";
            }
        });
        inject(generator, "dynamicPageService", proxy(SysLcDynamicPageService.class, (method, args) -> {
            if ("saveSource".equals(method.getName())) {
                SysLcPageSource source = (SysLcPageSource) args[0];
                source.setId(PAGE_ID);
                savedPage.set(source);
                return 1;
            }
            if ("getNextVersion".equals(method.getName())) {
                return "v1.0.0";
            }
            if ("publishVersion".equals(method.getName())) {
                PagePublishDTO dto = (PagePublishDTO) args[0];
                published.set(dto);
                publishedVersion.set(dto.getVersionNum());
                return false;
            }
            return null;
        }));
    }

    @Test
    void buildConfigJson_stageOtherModels_fromStageConfig() {
        WorkPortalConfigDTO config = sampleConfig();
        SysLcWorkPortalBizStage stage1 = new SysLcWorkPortalBizStage();
        stage1.setId(11L);
        stage1.setStageName("进行中");
        stage1.setSubModelIds("[201]");
        stage1.setOtherModelIds("[301]");
        SysLcWorkPortalBizStage stage2 = new SysLcWorkPortalBizStage();
        stage2.setId(12L);
        stage2.setStageName("已完成");
        stage2.setSubModelIds("[201]");
        stage2.setOtherModelIds("[]");
        config.setBizStages(List.of(stage1, stage2));

        SysLcModelTable mainModel = new SysLcModelTable();
        mainModel.setId(MAIN_MODEL_ID);
        mainModel.setTableName("biz_contract");
        mainModel.setModuleName("合同");

        JSONObject root = generator.buildConfigJsonPublic(config, mainModel);
        assertTrue(root.getJSONArray("baseOtherModules") == null, "不应再汇总基础数据关联模块");
        JSONArray stages = root.getJSONArray("bizStages");
        assertEquals(2, stages.size());
        JSONArray stage1Others = stages.getJSONObject(0).getJSONArray("otherModels");
        assertEquals(1, stage1Others.size(), "阶段关联模块应按本阶段配置生成");
        assertEquals("lc_other", stage1Others.getJSONObject(0).getString("tableName"));
        assertEquals(0, stages.getJSONObject(1).getJSONArray("otherModels").size());
        assertEquals("status", root.getJSONObject("firstSelectField").getString("columnName"),
                "应解析主模块第一个选择类字段");
    }

    @Test
    void generate_rejectsWhenBizStagesEmpty() {
        WorkPortalConfigDTO config = sampleConfig();
        config.setBizStages(List.of());
        try {
            generator.generate(config, "<template><div/></template>");
            throw new AssertionError("未配置业务阶段时应拒绝生成");
        } catch (Exception e) {
            assertTrue(e.getMessage() != null && e.getMessage().contains("业务阶段"),
                    "异常信息应提示配置业务阶段，实际: " + e.getMessage());
        }
    }

    @Test
    void generate_publishesSemverWithVPrefix() throws Exception {
        WorkPortalConfigDTO config = sampleConfig();
        config.setBizStages(List.of(sampleStage()));

        generator.generate(config, "<template><div/></template>");

        assertTrue(publishedVersion.get() != null && publishedVersion.get().matches("v\\d+\\.\\d+\\.\\d+"),
                "发布版本号应为 v1.0.0 格式，实际: " + publishedVersion.get());
    }

    @Test
    void generate_bindsBizStageDataServiceToPageId_andSkipsConfigService() throws Exception {
        WorkPortalConfigDTO config = sampleConfig();
        SysLcWorkPortalBizStage stage = new SysLcWorkPortalBizStage();
        stage.setId(11L);
        stage.setStageName("进行中");
        config.setBizStages(List.of(stage));

        generator.generate(config, "<template><div/></template>");

        assertEquals(Long.valueOf(88L), deletedConfigServiceId.get(), "应清理无用的 _config 数据服务");
        assertEquals(PAGE_ID, boundPageId.get(), "业务阶段数据服务应绑定生成页 pageId");
        assertEquals("api_wp_7_biz_11", boundServiceCode.get(), "只应生成业务阶段数据服务");
        assertTrue(boundServiceCode.get() == null || !boundServiceCode.get().endsWith("_config"),
                "不应再生成工作门户配置型数据服务");
    }

    @Test
    void generate_createsSubAndOtherModuleListServices() throws Exception {
        WorkPortalConfigDTO config = sampleConfig();
        SysLcWorkPortalBizStage stage = new SysLcWorkPortalBizStage();
        stage.setId(11L);
        stage.setStageName("进行中");
        stage.setSubModelIds("[201]");
        stage.setOtherModelIds("[301]");
        config.setBizStages(List.of(stage));

        generator.generate(config, "<template><div/></template>");

        assertTrue(createdServiceCodes.contains("api_wp_7_biz_11"), "应生成业务阶段数据服务");
        assertTrue(createdServiceCodes.contains("api_wp_7_sub_lc_sub"), "应生成子模块列表数据服务");
        assertTrue(createdServiceCodes.contains("api_wp_7_other_lc_other"), "应生成关联模块列表数据服务");
    }

    @Test
    void generate_bindsPageToMainModel() throws Exception {
        WorkPortalConfigDTO config = sampleConfig();
        config.setBizStages(List.of(sampleStage()));
        generator.generate(config, "<template><div/></template>");

        assertEquals(MAIN_MODEL_ID, savedPage.get().getModelId(), "页面应归属主模块");
        assertEquals(50L, savedPage.get().getPageCategory(), "页面分类应为主模块所属子系统");
        assertEquals(MAIN_MODEL_ID, published.get().getModelId(), "发布应按主模块版本空间");
        assertEquals("/dynamic/biz_contract/wp_7", published.get().getRoutePath(),
                "路由应挂在主模块表名下");
    }

    private static WorkPortalConfigDTO sampleConfig() {
        WorkPortalConfigDTO config = new WorkPortalConfigDTO();
        config.setId(7L);
        config.setMainModelId(MAIN_MODEL_ID);
        config.setPortalName("合同门户");
        return config;
    }

    private static SysLcWorkPortalBizStage sampleStage() {
        SysLcWorkPortalBizStage stage = new SysLcWorkPortalBizStage();
        stage.setId(11L);
        stage.setStageName("进行中");
        return stage;
    }

    @FunctionalInterface
    private interface Handler {
        Object invoke(java.lang.reflect.Method method, Object[] args) throws Throwable;
    }

    private static Object proxy(Class<?> type, Handler handler) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class[] { type },
                (p, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return null;
                    }
                    return handler.invoke(method, args);
                });
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
