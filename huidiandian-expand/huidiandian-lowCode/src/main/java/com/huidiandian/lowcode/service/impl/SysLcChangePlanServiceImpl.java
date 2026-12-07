package com.huidiandian.lowcode.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcChangePlan;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.mapper.SysLcChangePlanMapper;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.service.ISysLcChangePlanService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.ISysLcImpactService;

/**
 * 低代码变更计划业务实现：预检不落业务变更，执行前做引用阻断校验，执行后支持回退。
 */
@Service
public class SysLcChangePlanServiceImpl implements ISysLcChangePlanService {
    private static final Logger log = LoggerFactory.getLogger(SysLcChangePlanServiceImpl.class);

    private static final String TYPE_DATA_SERVICE = "data_service";
    private static final String OP_DELETE = "delete";
    private static final String OP_UPDATE = "update";

    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_EXECUTING = "executing";
    private static final String STATUS_EXECUTED = "executed";
    private static final String STATUS_FAILED = "failed";
    private static final String STATUS_ROLLED_BACK = "rolled_back";

    private static final String DIRECTION_REFERENCED_BY = "referenced_by";

    @Autowired
    private SysLcChangePlanMapper changePlanMapper;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private ISysLcDataServiceService dataServiceService;

    @Autowired
    private ISysLcImpactService impactService;

    @Override
    public Map<String, Object> precheck(SysLcChangePlan request) {
        if (request == null) {
            throw new ServiceException("PLAN_INVALID: 预检请求不能为空");
        }
        String operation = trimLower(request.getOperation());
        String objectType = trimLower(request.getObjectType());
        String objectKey = trim(request.getObjectKey());
        if (!TYPE_DATA_SERVICE.equals(objectType)) {
            throw new ServiceException("PLAN_INVALID: 首期仅支持 data_service 类型");
        }
        if (!OP_DELETE.equals(operation) && !OP_UPDATE.equals(operation)) {
            throw new ServiceException("PLAN_INVALID: 操作仅支持 delete/update");
        }
        if (StringUtils.isEmpty(objectKey)) {
            throw new ServiceException("PLAN_INVALID: 数据服务编码不能为空");
        }
        if (OP_UPDATE.equals(operation) && StringUtils.isEmpty(request.getPayloadJson())) {
            throw new ServiceException("PLAN_INVALID: 修改计划必须提供 payload");
        }
        if (StringUtils.isNotEmpty(request.getIdempotencyKey())) {
            SysLcChangePlan existing = changePlanMapper.selectByIdempotencyKey(request.getIdempotencyKey());
            if (existing != null) {
                return toView(existing);
            }
        }
        SysLcDataService service = dataServiceMapper.selectSysLcDataServiceByCode(objectKey);
        if (service == null) {
            throw new ServiceException("SERVICE_NOT_FOUND: 数据服务[" + objectKey + "]不存在或已删除");
        }

        Map<String, Object> impact = impactService.query(TYPE_DATA_SERVICE, objectKey, 2);
        List<Map<String, Object>> blockers = new ArrayList<>();
        List<Map<String, Object>> warnings = new ArrayList<>();
        collectRisks(impact, blockers, warnings);

        SysLcChangePlan plan = new SysLcChangePlan();
        plan.setId(IdUtils.getSnowflakeId());
        plan.setIdempotencyKey(StringUtils.isEmpty(request.getIdempotencyKey())
                ? null : request.getIdempotencyKey().trim());
        plan.setOperation(operation);
        plan.setObjectType(objectType);
        plan.setObjectKey(objectKey);
        plan.setObjectName(service.getName());
        plan.setPayloadJson(request.getPayloadJson());
        plan.setImpactJson(JSON.toJSONString(impact));
        plan.setBlockersJson(JSON.toJSONString(blockers));
        plan.setWarningsJson(JSON.toJSONString(warnings));
        plan.setSnapshotJson(JSON.toJSONString(service));
        plan.setStatus(STATUS_PENDING);
        plan.setConfirmRisk(normalizeFlag(request.getConfirmRisk()));
        plan.setCreateBy(SecurityUtils.getUsername());
        plan.setCreateTime(DateUtils.getNowDate());
        plan.setRemark(request.getRemark());
        changePlanMapper.insertSysLcChangePlan(plan);
        return toView(plan);
    }

    @Override
    public Map<String, Object> execute(Long planId, boolean confirmRisk) {
        SysLcChangePlan plan = requirePlan(planId);
        if (STATUS_EXECUTED.equals(plan.getStatus())) {
            return toView(plan);
        }
        if (STATUS_EXECUTING.equals(plan.getStatus())) {
            throw new ServiceException("PLAN_EXECUTING: 计划正在执行中，请稍后刷新");
        }
        if (STATUS_ROLLED_BACK.equals(plan.getStatus())) {
            throw new ServiceException("PLAN_ROLLED_BACK: 计划已回退，不能重复执行");
        }
        checkOperationPermission(plan.getOperation());

        String effectiveConfirm = confirmRisk ? "1" : normalizeFlag(plan.getConfirmRisk());
        List<Map<String, Object>> blockers = parseList(plan.getBlockersJson());
        if (!"1".equals(effectiveConfirm) && !blockers.isEmpty()) {
            throw new ServiceException("RISK_BLOCKED: 存在 " + blockers.size()
                    + " 个强引用，请确认后传 confirmRisk=true 再执行");
        }

        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();
        int marked = changePlanMapper.markExecuting(planId, username, now);
        if (marked == 0) {
            throw new ServiceException("PLAN_STATUS_CHANGED: 计划状态已变化，请刷新后重试");
        }

        try {
            Map<String, Object> result = doExecute(plan);
            changePlanMapper.markFinished(planId, STATUS_EXECUTED, JSON.toJSONString(result),
                    username, DateUtils.getNowDate(), effectiveConfirm);
        } catch (RuntimeException e) {
            Map<String, Object> failure = new LinkedHashMap<>();
            failure.put("error", e.getMessage());
            failure.put("failedAt", DateUtils.getNowDate());
            changePlanMapper.markFinished(planId, STATUS_FAILED, JSON.toJSONString(failure),
                    username, DateUtils.getNowDate(), effectiveConfirm);
            log.warn("执行变更计划[{}]失败：{}", planId, e.getMessage());
            throw e;
        }
        return toView(requirePlan(planId));
    }

    @Override
    public Map<String, Object> rollback(Long planId) {
        SysLcChangePlan plan = requirePlan(planId);
        if (STATUS_ROLLED_BACK.equals(plan.getStatus())) {
            return toView(plan);
        }
        if (!STATUS_EXECUTED.equals(plan.getStatus())) {
            throw new ServiceException("PLAN_NOT_EXECUTED: 仅已执行的计划可回退");
        }
        SysLcDataService snapshot = parseSnapshot(plan);
        Map<String, Object> result = new LinkedHashMap<>();
        if (OP_DELETE.equals(plan.getOperation())) {
            result.put("restoredRows", dataServiceService.restoreDeletedById(snapshot.getId()));
        } else if (OP_UPDATE.equals(plan.getOperation())) {
            if (StringUtils.isEmpty(snapshot.getVersion())) {
                throw new ServiceException("VERSION_NOT_FOUND: 快照缺少版本号，无法回退");
            }
            result.put("rollbackVersion", dataServiceService.rollbackToVersion(plan.getObjectKey(),
                    snapshot.getVersion()));
            result.put("sourceVersion", snapshot.getVersion());
        } else {
            throw new ServiceException("PLAN_INVALID: 不支持的操作类型：" + plan.getOperation());
        }
        result.put("rolledBackAt", DateUtils.getNowDate());
        int rows = changePlanMapper.markRolledBack(planId, JSON.toJSONString(result),
                SecurityUtils.getUsername(), DateUtils.getNowDate());
        if (rows == 0) {
            throw new ServiceException("PLAN_STATUS_CHANGED: 计划状态已变化，请刷新后重试");
        }
        return toView(requirePlan(planId));
    }

    @Override
    public Map<String, Object> selectPlanDetail(Long planId) {
        return toView(requirePlan(planId));
    }

    @Override
    public List<SysLcChangePlan> selectPlanList(SysLcChangePlan query) {
        return changePlanMapper.selectSysLcChangePlanList(query);
    }

    /**
     * 真正执行业务变更：delete 逻辑删除数据服务，update 按 payload 更新数据服务。
     */
    private Map<String, Object> doExecute(SysLcChangePlan plan) {
        SysLcDataService service = dataServiceMapper.selectSysLcDataServiceByCode(plan.getObjectKey());
        if (service == null) {
            throw new ServiceException("SERVICE_DELETED: 数据服务[" + plan.getObjectKey() + "]不存在或已删除");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("operation", plan.getOperation());
        result.put("serviceCode", plan.getObjectKey());
        if (OP_DELETE.equals(plan.getOperation())) {
            result.put("affectedRows",
                    dataServiceService.deleteSysLcDataServiceByIds(new Long[] { service.getId() }));
        } else {
            SysLcDataService payload = JSON.parseObject(plan.getPayloadJson(), SysLcDataService.class);
            if (payload == null) {
                throw new ServiceException("PLAN_INVALID: 修改内容解析失败");
            }
            payload.setId(service.getId());
            payload.setCode(service.getCode());
            if (StringUtils.isEmpty(payload.getType())) {
                payload.setType(service.getType());
            }
            result.put("affectedRows", dataServiceService.updateSysLcDataService(payload));
            SysLcDataService latest = dataServiceMapper.selectSysLcDataServiceByCode(plan.getObjectKey());
            result.put("version", latest == null ? null : latest.getVersion());
        }
        result.put("executedAt", DateUtils.getNowDate());
        return result;
    }

    /**
     * 汇总直接强引用为阻断项，弱引用与间接引用为风险提示。
     */
    private void collectRisks(Map<String, Object> impact, List<Map<String, Object>> blockers,
            List<Map<String, Object>> warnings) {
        if (impact == null) {
            return;
        }
        List<Map<String, Object>> direct = toNodeList(impact.get("direct"));
        for (Map<String, Object> node : direct) {
            if (!DIRECTION_REFERENCED_BY.equals(String.valueOf(node.get("direction")))) {
                continue;
            }
            if ("1".equals(String.valueOf(node.get("weak")))) {
                warnings.add(node);
            } else {
                blockers.add(node);
            }
        }
        warnings.addAll(toNodeList(impact.get("transitive")));
    }

    /**
     * 操作权限校验：删除需 remove 权限，修改需 edit 权限。
     */
    private void checkOperationPermission(String operation) {
        if (OP_DELETE.equals(operation)
                && !SecurityUtils.hasPermi("lowcode:dataService:remove")) {
            throw new ServiceException("FORBIDDEN: 缺少数据服务删除权限");
        }
        if (OP_UPDATE.equals(operation)
                && !SecurityUtils.hasPermi("lowcode:dataService:edit")) {
            throw new ServiceException("FORBIDDEN: 缺少数据服务修改权限");
        }
    }

    private SysLcChangePlan requirePlan(Long planId) {
        if (planId == null) {
            throw new ServiceException("PLAN_NOT_FOUND: 计划ID不能为空");
        }
        SysLcChangePlan plan = changePlanMapper.selectSysLcChangePlanById(planId);
        if (plan == null) {
            throw new ServiceException("PLAN_NOT_FOUND: 变更计划不存在");
        }
        return plan;
    }

    private SysLcDataService parseSnapshot(SysLcChangePlan plan) {
        SysLcDataService snapshot = StringUtils.isEmpty(plan.getSnapshotJson()) ? null
                : JSON.parseObject(plan.getSnapshotJson(), SysLcDataService.class);
        if (snapshot == null || snapshot.getId() == null) {
            throw new ServiceException("SNAPSHOT_INVALID: 计划快照缺失，无法回退");
        }
        return snapshot;
    }

    private Map<String, Object> toView(SysLcChangePlan plan) {
        List<Map<String, Object>> blockers = parseList(plan.getBlockersJson());
        List<Map<String, Object>> warnings = parseList(plan.getWarningsJson());
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("planId", plan.getId());
        view.put("idempotencyKey", plan.getIdempotencyKey());
        view.put("operation", plan.getOperation());
        view.put("objectType", plan.getObjectType());
        view.put("objectKey", plan.getObjectKey());
        view.put("objectName", plan.getObjectName());
        view.put("status", plan.getStatus());
        view.put("confirmRisk", plan.getConfirmRisk());
        view.put("blocked", !blockers.isEmpty());
        view.put("blockerCount", blockers.size());
        view.put("warningCount", warnings.size());
        view.put("blockers", blockers);
        view.put("warnings", warnings);
        view.put("impact", parseMap(plan.getImpactJson()));
        view.put("payload", parseMap(plan.getPayloadJson()));
        view.put("result", parseMap(plan.getResultJson()));
        view.put("createBy", plan.getCreateBy());
        view.put("createTime", plan.getCreateTime());
        view.put("executeBy", plan.getExecuteBy());
        view.put("executeTime", plan.getExecuteTime());
        view.put("rollbackBy", plan.getRollbackBy());
        view.put("rollbackTime", plan.getRollbackTime());
        return view;
    }

    private List<Map<String, Object>> toNodeList(Object value) {
        if (!(value instanceof List<?> list)) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                Map<String, Object> node = new LinkedHashMap<>();
                map.forEach((key, val) -> node.put(String.valueOf(key), val));
                nodes.add(node);
            }
        }
        return nodes;
    }

    private Map<String, Object> parseMap(String json) {
        if (StringUtils.isEmpty(json)) {
            return null;
        }
        return JSON.parseObject(json);
    }

    private List<Map<String, Object>> parseList(String json) {
        if (StringUtils.isEmpty(json)) {
            return Collections.emptyList();
        }
        JSONArray array = JSON.parseArray(json);
        if (array == null || array.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (Object item : array) {
            if (item instanceof Map<?, ?> map) {
                Map<String, Object> node = new LinkedHashMap<>();
                map.forEach((key, val) -> node.put(String.valueOf(key), val));
                nodes.add(node);
            }
        }
        return nodes;
    }

    private String normalizeFlag(String value) {
        return normalizeFlag((Object) value);
    }

    private String normalizeFlag(Object value) {
        if (value == null) {
            return "0";
        }
        String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        return ("1".equals(text) || "true".equals(text) || "yes".equals(text)) ? "1" : "0";
    }

    private String trimLower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
