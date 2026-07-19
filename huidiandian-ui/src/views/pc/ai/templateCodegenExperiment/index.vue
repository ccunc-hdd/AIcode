<template>
  <div class="app-container">
    <el-alert
      class="mb8"
      :title="statusText"
      :type="status.enabled ? 'success' : 'warning'"
      :closable="false"
      show-icon
    />

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never" class="mb8">
          <template #header>
            <span>1. 资格校验 / 骨架预览</span>
          </template>
          <el-form label-width="100px">
            <el-form-item label="mappingJson">
              <el-input
                v-model="mappingText"
                type="textarea"
                :rows="10"
                placeholder="粘贴 W1 mapping_json（对象 JSON）"
              />
            </el-form-item>
            <el-form-item label="overlay">
              <el-input
                v-model="overlayText"
                type="textarea"
                :rows="4"
                placeholder="可选 overlay JSON（queryFields / valueLabels）"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="busy" @click="checkEligibility">校验资格</el-button>
              <el-button type="success" plain :loading="busy" @click="previewSkeleton">生成骨架</el-button>
            </el-form-item>
          </el-form>
          <el-descriptions v-if="eligibility" :column="1" border class="mb8">
            <el-descriptions-item label="资格">
              <el-tag :type="eligibility.eligible ? 'success' : 'danger'">
                {{ eligibility.eligible ? '合格' : '不合格' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item v-if="eligibility.pageKind" label="页面类型">{{ eligibility.pageKind }}</el-descriptions-item>
            <el-descriptions-item v-if="eligibility.rejectionReason" label="原因">{{ eligibility.rejectionReason }}</el-descriptions-item>
          </el-descriptions>
          <el-input
            v-if="skeleton.vueSource"
            :model-value="skeleton.vueSource"
            type="textarea"
            :rows="12"
            readonly
          />
          <div v-if="skeleton.vueSource" class="mt8 tip">
            锚点数 {{ skeleton.modelFillAnchorCount }}，耗时 {{ skeleton.generationDurationMs }}ms，
            字符数 {{ skeleton.outputLengthChars }}
            <span v-if="skeleton.lineMultisetDistance >= 0">，行多重集距离 {{ skeleton.lineMultisetDistance }}</span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never" class="mb8">
          <template #header>
            <span>2. 五项阈值门禁评估</span>
          </template>
          <el-alert
            class="mb8"
            :title="status.lineMultisetLimitation || 'lineMultisetDistance 不是 Git 无关改动行数'"
            type="info"
            :closable="false"
          />
          <el-tabs v-model="gateTab">
            <el-tab-pane label="纯模型组" name="pure">
              <el-form label-width="140px" size="small">
                <el-form-item label="样本数"><el-input-number v-model="pureArm.sampleCount" :min="0" /></el-form-item>
                <el-form-item label="首轮编译通过数"><el-input-number v-model="pureArm.firstRoundCompilePassCount" :min="0" /></el-form-item>
                <el-form-item label="输入Token合计"><el-input-number v-model="pureArm.totalInputTokens" :min="0" /></el-form-item>
                <el-form-item label="行距离合计"><el-input-number v-model="pureArm.totalLineMultisetDistance" :min="0" /></el-form-item>
                <el-form-item label="行距离样本数"><el-input-number v-model="pureArm.lineMultisetSampleCount" :min="0" /></el-form-item>
                <el-form-item label="耗时样本ms">
                  <el-input v-model="pureArm.elapsedText" type="textarea" :rows="3" placeholder="逗号或换行分隔，如 1200,1500,1800" />
                </el-form-item>
              </el-form>
            </el-tab-pane>
            <el-tab-pane label="模板组" name="template">
              <el-form label-width="140px" size="small">
                <el-form-item label="样本数"><el-input-number v-model="templateArm.sampleCount" :min="0" /></el-form-item>
                <el-form-item label="首轮编译通过数"><el-input-number v-model="templateArm.firstRoundCompilePassCount" :min="0" /></el-form-item>
                <el-form-item label="输入Token合计"><el-input-number v-model="templateArm.totalInputTokens" :min="0" /></el-form-item>
                <el-form-item label="行距离合计"><el-input-number v-model="templateArm.totalLineMultisetDistance" :min="0" /></el-form-item>
                <el-form-item label="行距离样本数"><el-input-number v-model="templateArm.lineMultisetSampleCount" :min="0" /></el-form-item>
                <el-form-item label="耗时样本ms">
                  <el-input v-model="templateArm.elapsedText" type="textarea" :rows="3" placeholder="逗号或换行分隔" />
                </el-form-item>
                <el-form-item label="人工验收通过数"><el-input-number v-model="templateArm.manualAcceptPassCount" :min="0" /></el-form-item>
                <el-form-item label="人工验收样本数"><el-input-number v-model="templateArm.manualAcceptSampleCount" :min="0" /></el-form-item>
              </el-form>
            </el-tab-pane>
          </el-tabs>
          <el-button type="warning" class="mt8" :loading="busy" @click="evaluateGate">评估门禁</el-button>
          <el-table v-if="gateResult" class="mt8" :data="gateResult.checks || []">
            <el-table-column label="检查项" prop="name" min-width="160" show-overflow-tooltip />
            <el-table-column label="结果" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="row.passed ? 'success' : 'danger'">{{ row.passed ? '通过' : '未通过' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="实际" prop="actualDescription" min-width="160" show-overflow-tooltip />
            <el-table-column label="阈值" prop="thresholdDescription" min-width="160" show-overflow-tooltip />
            <el-table-column label="备注" prop="limitationNote" min-width="140" show-overflow-tooltip />
          </el-table>
          <el-alert
            v-if="gateResult"
            class="mt8"
            :title="gateResult.passed ? '五项全部通过，可评审是否扩大模板化范围' : '存在未通过项，不得接入生产 W3'"
            :type="gateResult.passed ? 'success' : 'error'"
            :closable="false"
            show-icon
          />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup name="TemplateCodegenExperiment">
import {
  getTemplateCodegenExperimentStatus,
  checkTemplateCodegenEligibility,
  previewTemplateCodegenSkeleton,
  evaluateTemplateCodegenGate
} from "@/api/ai/templateCodegenExperiment";

const { proxy } = getCurrentInstance();
const busy = ref(false);
const status = reactive({
  enabled: false,
  lineMultisetLimitation: ""
});
const statusText = computed(() =>
  status.enabled
    ? "实验开关已开启（仍不会自动接入生产 W3 / finalCommit）"
    : "实验开关默认关闭；资格校验与骨架预览仍可用，完整对照需 enabled=true 并由外部编排 LLM"
);
const mappingText = ref("");
const overlayText = ref("");
const eligibility = ref(null);
const skeleton = reactive({});
const gateTab = ref("pure");
const pureArm = reactive(emptyArm());
const templateArm = reactive(emptyArm());
const gateResult = ref(null);

function emptyArm() {
  return {
    sampleCount: 0,
    firstRoundCompilePassCount: 0,
    totalInputTokens: 0,
    totalLineMultisetDistance: 0,
    lineMultisetSampleCount: 0,
    elapsedText: "",
    manualAcceptPassCount: undefined,
    manualAcceptSampleCount: undefined
  };
}

function parseJsonField(text, label) {
  if (!text || !text.trim()) {
    return null;
  }
  try {
    return JSON.parse(text);
  } catch (e) {
    proxy.$modal.msgError(label + " 不是合法 JSON");
    throw e;
  }
}

function parseElapsed(text) {
  if (!text || !String(text).trim()) {
    return [];
  }
  return String(text)
    .split(/[\s,;]+/)
    .map((x) => x.trim())
    .filter(Boolean)
    .map((x) => Number(x))
    .filter((n) => !Number.isNaN(n));
}

function toArmPayload(arm) {
  return {
    sampleCount: arm.sampleCount,
    firstRoundCompilePassCount: arm.firstRoundCompilePassCount,
    totalInputTokens: arm.totalInputTokens,
    totalLineMultisetDistance: arm.totalLineMultisetDistance,
    lineMultisetSampleCount: arm.lineMultisetSampleCount,
    elapsedMsSamples: parseElapsed(arm.elapsedText),
    manualAcceptPassCount: arm.manualAcceptPassCount,
    manualAcceptSampleCount: arm.manualAcceptSampleCount
  };
}

function loadStatus() {
  getTemplateCodegenExperimentStatus().then((res) => {
    Object.assign(status, res.data || {});
  });
}

function checkEligibility() {
  busy.value = true;
  try {
    const mappingJson = parseJsonField(mappingText.value, "mappingJson");
    if (!mappingJson) {
      proxy.$modal.msgWarning("请填写 mappingJson");
      busy.value = false;
      return;
    }
    const overlay = parseJsonField(overlayText.value, "overlay");
    checkTemplateCodegenEligibility({ mappingJson, overlay }).then((res) => {
      eligibility.value = res.data;
    }).finally(() => {
      busy.value = false;
    });
  } catch (e) {
    busy.value = false;
  }
}

function previewSkeleton() {
  busy.value = true;
  try {
    const mappingJson = parseJsonField(mappingText.value, "mappingJson");
    if (!mappingJson) {
      proxy.$modal.msgWarning("请填写 mappingJson");
      busy.value = false;
      return;
    }
    const overlay = parseJsonField(overlayText.value, "overlay");
    previewTemplateCodegenSkeleton({ mappingJson, overlay }).then((res) => {
      Object.assign(skeleton, res.data || {});
      proxy.$modal.msgSuccess("骨架已生成（未调用 LLM，未提交）");
    }).finally(() => {
      busy.value = false;
    });
  } catch (e) {
    busy.value = false;
  }
}

function evaluateGate() {
  busy.value = true;
  evaluateTemplateCodegenGate({
    pure: toArmPayload(pureArm),
    template: toArmPayload(templateArm)
  }).then((res) => {
    gateResult.value = res.data;
  }).finally(() => {
    busy.value = false;
  });
}

loadStatus();
</script>

<style scoped>
.mb8 {
  margin-bottom: 12px;
}
.mt8 {
  margin-top: 12px;
}
.tip {
  color: #909399;
  font-size: 13px;
}
</style>
