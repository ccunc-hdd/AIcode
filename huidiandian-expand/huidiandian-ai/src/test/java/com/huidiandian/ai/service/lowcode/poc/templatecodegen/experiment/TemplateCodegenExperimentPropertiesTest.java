package com.huidiandian.ai.service.lowcode.poc.templatecodegen.experiment;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.huidiandian.ai.config.LowcodeAgentProperties;

class TemplateCodegenExperimentPropertiesTest {

    @Test
    void defaultExperimentDisabled() {
        LowcodeAgentProperties properties = new LowcodeAgentProperties();
        assertFalse(properties.getTemplateCodegenExperiment().isEnabled());
    }
}
