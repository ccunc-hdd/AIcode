package com.huidiandian.ai.service.lowcode.helper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LowcodeVueCodeValidatorTagBalanceTest {

    private LowcodeVueCodeValidator validator;

    @BeforeEach
    public void setUp() {
        validator = new LowcodeVueCodeValidator();
    }

    @Test
    public void testValidBalancedVueTemplate() {
        String vueCode = """
                <template>
                  <div class="container">
                    <el-card>
                      <el-form :model="form">
                        <el-form-item label="名称">
                          <el-input v-model="form.name" />
                        </el-form-item>
                      </el-form>
                    </el-card>
                  </div>
                </template>
                <script setup>
                import { ref } from 'vue'
                const form = ref({})
                </script>
                """;

        String error = validator.validateTemplateTagBalance(vueCode);
        assertNull(error, "完全平衡的 Vue 代码不应产生标签错误");
    }

    @Test
    public void testMissingClosingTagDetection() {
        String vueCode = """
                <template>
                  <div class="page">
                    <el-card>
                      <el-dialog title="提示" v-model="visible">
                        <p>内容区域</p>
                      <!-- 缺失 el-dialog 闭合标签 -->
                    </el-card>
                  </div>
                </template>
                <script setup>
                </script>
                """;

        String error = validator.validateTemplateTagBalance(vueCode);
        assertNotNull(error, "应当能拦截未闭合标签");
        assertTrue(error.contains("Element <el-dialog> is missing end tag") || error.contains("开标签位于第 4 行"), 
                "应精准指示第 4 行的 el-dialog 标签未闭合。实际输出: " + error);
    }

    @Test
    public void testExtraClosingTagDetection() {
        String vueCode = """
                <template>
                  <div class="page">
                    <p>内容</p>
                    </div>
                  </div>
                </template>
                """;

        String error = validator.validateTemplateTagBalance(vueCode);
        assertNotNull(error, "应当能拦截多余的闭合标签");
        assertTrue(error.contains("错位闭合标签 </div") || error.contains("多余或位置不匹配"), "实际输出: " + error);
    }
}
