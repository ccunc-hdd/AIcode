package com.huidiandian.ai.service.lowcode.pipeline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * W1 规划的单个数据服务规格（供 W2 契约校验）。
 */
public class PlannedServiceSpec {

    private String serviceCode;
    private String type;
    private String description;
    private final Set<String> expectedKeys = new LinkedHashSet<>();

    public PlannedServiceSpec() {
    }

    public PlannedServiceSpec(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getExpectedKeys() {
        return Collections.unmodifiableSet(expectedKeys);
    }

    public void addExpectedKey(String key) {
        if (key != null && !key.trim().isEmpty()) {
            expectedKeys.add(key.trim());
        }
    }

    public void addExpectedKeys(List<String> keys) {
        if (keys == null) {
            return;
        }
        for (String key : keys) {
            addExpectedKey(key);
        }
    }

    public List<String> getExpectedKeyList() {
        return new ArrayList<>(expectedKeys);
    }
}
