<template>
  <div>
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span>{{ modeText }}</span>
          <div class="header-ops" v-if="currentMode === 'view' && !['1', '2', 1, 2].includes(form?.audit_status)">
            <el-button type="primary" @click="handleEdit">编辑</el-button>
          </div>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" :disabled="isReadOnly">
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="备注说明" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入备注说明" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统软硬件采购总体预算金额(万元)" prop="qtrjcgzjy">
              <span v-if="isReadOnly">{{ form.qtrjcgzjy }}</span>
              <el-input-number v-else v-model="form.qtrjcgzjy" placeholder="请输入全体系统软硬件采购总体预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统预计双轨数量" prop="qtxjysgsl">
              <span v-if="isReadOnly">{{ form.qtxjysgsl }}</span>
              <el-input-number v-else v-model="form.qtxjysgsl" placeholder="请输入全体系统预计双轨数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统信创软硬件采购总体预算金额(万元)" prop="qtxcrjcgzjy">
              <span v-if="isReadOnly">{{ form.qtxcrjcgzjy }}</span>
              <el-input-number v-else v-model="form.qtxcrjcgzjy" placeholder="请输入全体系统信创软硬件采购总体预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统预计单轨数量" prop="qtxjydgsl">
              <span v-if="isReadOnly">{{ form.qtxjydgsl }}</span>
              <el-input-number v-else v-model="form.qtxjydgsl" placeholder="请输入全体系统预计单轨数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统计划信创改造系统总数" prop="qtxcjhgzxtzs">
              <span v-if="isReadOnly">{{ form.qtxcjhgzxtzs }}</span>
              <el-input-number v-else v-model="form.qtxcjhgzxtzs" placeholder="请输入全体系统计划信创改造系统总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统预计信创系统总占比" prop="qtxjyxczb">
              <span v-if="isReadOnly">{{ form.qtxjyxczb }}</span>
              <el-input-number v-else v-model="form.qtxjyxczb" placeholder="请输入全体系统预计信创系统总占比" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统软硬件采购预算金额(万元)" prop="zhbgrjcgzjy">
              <span v-if="isReadOnly">{{ form.zhbgrjcgzjy }}</span>
              <el-input-number v-else v-model="form.zhbgrjcgzjy" placeholder="请输入综合办公系统软硬件采购预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统信创软硬件采购预算金额(万元)" prop="zhbgxcrjcgzjy">
              <span v-if="isReadOnly">{{ form.zhbgxcrjcgzjy }}</span>
              <el-input-number v-else v-model="form.zhbgxcrjcgzjy" placeholder="请输入综合办公系统信创软硬件采购预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtjhgzsl">
              <span v-if="isReadOnly">{{ form.zhbgxtjhgzsl }}</span>
              <el-input-number v-else v-model="form.zhbgxtjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统预计系统单轨上线数量" prop="zhbgyjdgsxsl">
              <span v-if="isReadOnly">{{ form.zhbgyjdgsxsl }}</span>
              <el-input-number v-else v-model="form.zhbgyjdgsxsl" placeholder="请输入综合办公系统预计系统单轨上线数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统预计存量系统替代率" prop="zhbgxtyjcxtdl">
              <span v-if="isReadOnly">{{ form.zhbgxtyjcxtdl }}</span>
              <el-input-number v-else v-model="form.zhbgxtyjcxtdl" placeholder="请输入综合办公系统预计存量系统替代率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统软硬件采购预算金额(万元)" prop="ybywrjcgzjy">
              <span v-if="isReadOnly">{{ form.ybywrjcgzjy }}</span>
              <el-input-number v-else v-model="form.ybywrjcgzjy" placeholder="请输入一般业务系统软硬件采购预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统信创软硬件采购预算金额(万元)" prop="ybywxcrjcgzjy">
              <span v-if="isReadOnly">{{ form.ybywxcrjcgzjy }}</span>
              <el-input-number v-else v-model="form.ybywxcrjcgzjy" placeholder="请输入一般业务系统信创软硬件采购预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统年度计划改造数量" prop="ybxtjhgzsl">
              <span v-if="isReadOnly">{{ form.ybxtjhgzsl }}</span>
              <el-input-number v-else v-model="form.ybxtjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统预计系统单轨上线数量" prop="ybxtyjsgdssl">
              <span v-if="isReadOnly">{{ form.ybxtyjsgdssl }}</span>
              <el-input-number v-else v-model="form.ybxtyjsgdssl" placeholder="请输入一般业务系统预计系统单轨上线数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统预计存量系统替代率" prop="ybxtyjcxtdl">
              <span v-if="isReadOnly">{{ form.ybxtyjcxtdl }}</span>
              <el-input-number v-else v-model="form.ybxtyjcxtdl" placeholder="请输入一般业务系统预计存量系统替代率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统软硬件采购预算金额(万元)" prop="hxywrjcgzjy">
              <span v-if="isReadOnly">{{ form.hxywrjcgzjy }}</span>
              <el-input-number v-else v-model="form.hxywrjcgzjy" placeholder="请输入核心业务系统软硬件采购预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统信创软硬件采购预算金额(万元)" prop="hxywxcrjcgzjy">
              <span v-if="isReadOnly">{{ form.hxywxcrjcgzjy }}</span>
              <el-input-number v-else v-model="form.hxywxcrjcgzjy" placeholder="请输入核心业务系统信创软硬件采购预算金额(万元)" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统年度计划改造数量" prop="hxywndjhgzsl">
              <span v-if="isReadOnly">{{ form.hxywndjhgzsl }}</span>
              <el-input-number v-else v-model="form.hxywndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务单轨数量" prop="hxywgxtdgs">
              <span v-if="isReadOnly">{{ form.hxywgxtdgs }}</span>
              <el-input-number v-else v-model="form.hxywgxtdgs" placeholder="请输入核心业务单轨数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务替代率" prop="hxywxtdl">
              <span v-if="isReadOnly">{{ form.hxywxtdl }}</span>
              <el-input-number v-else v-model="form.hxywxtdl" placeholder="请输入核心业务替代率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="系统名称" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入系统名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="平台类型" prop="platform_type">
              <span v-if="isReadOnly">{{ getLabel(platform_typeOptions, form.platform_type) }}</span>
              <el-radio-group v-else v-model="form.platform_type">
                <el-radio v-for="item in platform_typeOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="基础通用平台计划系统改造状态" prop="jhxtgzzt">
              <span v-if="isReadOnly">{{ getLabel(jhxtgzztOptions, form.jhxtgzzt) }}</span>
              <el-radio-group v-else v-model="form.jhxtgzzt">
                <el-radio v-for="item in jhxtgzztOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="基础通用平台计划上线时间" prop="yjsxsj">
              <span v-if="isReadOnly">{{ form.yjsxsj }}</span>
              <el-date-picker v-else v-model="form.yjsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="基础通用平台预计单轨时间" prop="yjdgsj">
              <span v-if="isReadOnly">{{ form.yjdgsj }}</span>
              <el-date-picker v-else v-model="form.yjdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="基础通用平台计划建设方式" prop="jhjsfs">
              <span v-if="isReadOnly">{{ getLabel(jhjsfsOptions, form.jhjsfs) }}</span>
              <el-radio-group v-else v-model="form.jhjsfs">
                <el-radio v-for="item in jhjsfsOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="基础通用平台计划技术路线" prop="jctyptjslxid">
              <RelatedField v-model="form.jctyptjslxid" table-name="lc_xtgzjh" column-name="jctyptjslxid" dialog-type="insert" show-type="table" placeholder="请选择基础通用平台计划技术路线" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="基础通用平台功能模块" prop="ptgnmk">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.ptgnmk }}</div>
              <el-input v-else type="textarea" v-model="form.ptgnmk" :rows="3" placeholder="请输入基础通用平台功能模块" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="基础通用平台功能点" prop="ptgnd">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.ptgnd }}</div>
              <el-input v-else type="textarea" v-model="form.ptgnd" :rows="3" placeholder="请输入基础通用平台功能点" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="基础通用平台计划性能" prop="ptjhnx">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.ptjhnx }}</div>
              <el-input v-else type="textarea" v-model="form.ptjhnx" :rows="3" placeholder="请输入基础通用平台计划性能" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="基础通用平台计划承载业务量占比" prop="jcywllzb">
              <span v-if="isReadOnly">{{ form.jcywllzb }}</span>
              <el-input-number v-else v-model="form.jcywllzb" placeholder="请输入基础通用平台计划承载业务量占比" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="基础通用平台桌面适配方案" prop="ptzmsfa">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.ptzmsfa }}</div>
              <el-input v-else type="textarea" v-model="form.ptzmsfa" :rows="3" placeholder="请输入基础通用平台桌面适配方案" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="基础通用平台浏览器适配方案" prop="ptllsfa">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.ptllsfa }}</div>
              <el-input v-else type="textarea" v-model="form.ptllsfa" :rows="3" placeholder="请输入基础通用平台浏览器适配方案" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统计划系统状态" prop="dqxtzt">
              <span v-if="isReadOnly">{{ getLabel(dqxtztOptions, form.dqxtzt) }}</span>
              <el-radio-group v-else v-model="form.dqxtzt">
                <el-radio v-for="item in dqxtztOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统计划上线时间" prop="zhybhxjhsxsj">
              <span v-if="isReadOnly">{{ form.zhybhxjhsxsj }}</span>
              <el-date-picker v-else v-model="form.zhybhxjhsxsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统预计单轨时间" prop="zhybhxdgsj">
              <span v-if="isReadOnly">{{ form.zhybhxdgsj }}</span>
              <el-date-picker v-else v-model="form.zhybhxdgsj" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统计划建设方式" prop="zhybhxjsfs">
              <span v-if="isReadOnly">{{ getLabel(zhybhxjsfsOptions, form.zhybhxjsfs) }}</span>
              <el-radio-group v-else v-model="form.zhybhxjsfs">
                <el-radio v-for="item in zhybhxjsfsOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统计划部署方式" prop="zhybhxbsfs">
              <span v-if="isReadOnly">{{ getLabel(zhybhxbsfsOptions, form.zhybhxbsfs) }}</span>
              <el-radio-group v-else v-model="form.zhybhxbsfs">
                <el-radio v-for="item in zhybhxbsfsOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="本地化部署" prop="local_deploy">
              <span v-if="isReadOnly">{{ getLabel(local_deployOptions, form.local_deploy) }}</span>
              <el-select v-else v-model="form.local_deploy" placeholder="请选择本地化部署" style="width: 100%">
                <el-option v-for="item in local_deployOptions" :key="item.id" :label="item.label" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统云部署平台" prop="zhybhxybspt">
              <span v-if="isReadOnly">{{ getLabel(zhybhxybsptOptions, form.zhybhxybspt) }}</span>
              <el-radio-group v-else v-model="form.zhybhxybspt">
                <el-radio v-for="item in zhybhxybsptOptions" :key="item.id" :label="item.id">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="云部署版本号" prop="cloud_deploy_version">
              <span v-if="isReadOnly">{{ form.cloud_deploy_version }}</span>
              <el-input v-else v-model="form.cloud_deploy_version" placeholder="请输入云部署版本号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="混合部署" prop="hybrid_deploy_app">
              <span v-if="isReadOnly">{{ form.hybrid_deploy_app }}</span>
              <el-input v-else v-model="form.hybrid_deploy_app" placeholder="请输入混合部署" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="技术路线确认（本地化部署）" prop="jslxbsidbdh">
              <RelatedField v-model="form.jslxbsidbdh" table-name="lc_xtgzjh" column-name="jslxbsidbdh" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（本地化部署）" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="技术路线确认（云化部署）" prop="jslxbsidyhbs">
              <RelatedField v-model="form.jslxbsidyhbs" table-name="lc_xtgzjh" column-name="jslxbsidyhbs" dialog-type="insert" show-type="table" placeholder="请选择技术路线确认（云化部署）" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="综合/一般/核心系统功能模块" prop="zhybhxgnmk">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.zhybhxgnmk }}</div>
              <el-input v-else type="textarea" v-model="form.zhybhxgnmk" :rows="3" placeholder="请输入综合/一般/核心系统功能模块" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="综合/一般/核心系统功能点" prop="zhybhxgnd">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.zhybhxgnd }}</div>
              <el-input v-else type="textarea" v-model="form.zhybhxgnd" :rows="3" placeholder="请输入综合/一般/核心系统功能点" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="综合/一般/核心系统性能指标" prop="zhybhxxnzb">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.zhybhxxnzb }}</div>
              <el-input v-else type="textarea" v-model="form.zhybhxxnzb" :rows="3" placeholder="请输入综合/一般/核心系统性能指标" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合/一般/核心系统承载业务量占比" prop="zhybhxczswlzb">
              <span v-if="isReadOnly">{{ form.zhybhxczswlzb }}</span>
              <el-input-number v-else v-model="form.zhybhxczswlzb" placeholder="请输入综合/一般/核心系统承载业务量占比" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="综合/一般/核心系统桌面终端适配方案" prop="zhybhxzmsfa">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.zhybhxzmsfa }}</div>
              <el-input v-else type="textarea" v-model="form.zhybhxzmsfa" :rows="3" placeholder="请输入综合/一般/核心系统桌面终端适配方案" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="综合/一般/核心系统浏览器适配方案" prop="zhybhxllsfa">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.zhybhxllsfa }}</div>
              <el-input v-else type="textarea" v-model="form.zhybhxllsfa" :rows="3" placeholder="请输入综合/一般/核心系统浏览器适配方案" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="云平台品牌" prop="yptppmc">
              <span v-if="isReadOnly">{{ form.yptppmc }}</span>
              <el-input v-else v-model="form.yptppmc" placeholder="请输入云平台品牌" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="!isHideButtons">
          <el-button type="primary" @click="onSubmit" :loading="submitLoading">提交</el-button>
          <el-button @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';
import useMetadataStore from '@/store/modules/metadata';

const metadataStore = useMetadataStore();

const props = defineProps({
  id: { type: [String, Number], default: undefined },
  mode: { type: String, default: undefined } // add, edit, view, audit, copy
});

const route = useRoute();
const router = useRouter();
const rawRoute = route; // Cache for closure if needed
const emit = defineEmits(['success', 'cancel', 'switch-mode']);

const currentMode = computed(() => props.mode || (route && route.path && route.path.includes('/dynamic/') ? route.query?.mode : undefined) || 'add');
const currentId = computed(() => {
  // 如果通过 Props 传入了模式，说明它是作为子表单操作，ID 必须来自 Props 或后续提交产生，绝不能读取全局路由
  if (props.mode) return props.id;
  return props.id || (route && route.path && route.path.includes('/dynamic/') ? route.query?.id : undefined);
});

const formRef = ref();
const submitLoading = ref(false);
const modelId = ref('323259573827932160');
const tableName = ref('lc_xtgzjh');
const appId = ref(sessionStorage.getItem('App-Id'));



const platform_typeOptions = ref([]);
const jhxtgzztOptions = ref([]);
const jhjsfsOptions = ref([]);
const dqxtztOptions = ref([]);
const zhybhxjsfsOptions = ref([]);
const zhybhxbsfsOptions = ref([]);
const local_deployOptions = ref([]);
const zhybhxybsptOptions = ref([]);

const form = reactive({
  summary: undefined,
  qtrjcgzjy: undefined,
  qtxjysgsl: undefined,
  qtxcrjcgzjy: undefined,
  qtxjydgsl: undefined,
  qtxcjhgzxtzs: undefined,
  qtxjyxczb: undefined,
  zhbgrjcgzjy: undefined,
  zhbgxcrjcgzjy: undefined,
  zhbgxtjhgzsl: undefined,
  zhbgyjdgsxsl: undefined,
  zhbgxtyjcxtdl: undefined,
  ybywrjcgzjy: undefined,
  ybywxcrjcgzjy: undefined,
  ybxtjhgzsl: undefined,
  ybxtyjsgdssl: undefined,
  ybxtyjcxtdl: undefined,
  hxywrjcgzjy: undefined,
  hxywxcrjcgzjy: undefined,
  hxywndjhgzsl: undefined,
  hxywgxtdgs: undefined,
  hxywxtdl: undefined,
  title: undefined,
  platform_type: undefined,
  jhxtgzzt: undefined,
  yjsxsj: undefined,
  yjdgsj: undefined,
  jhjsfs: undefined,
  jctyptjslxid: undefined,
  ptgnmk: undefined,
  ptgnd: undefined,
  ptjhnx: undefined,
  jcywllzb: undefined,
  ptzmsfa: undefined,
  ptllsfa: undefined,
  dqxtzt: undefined,
  zhybhxjhsxsj: undefined,
  zhybhxdgsj: undefined,
  zhybhxjsfs: undefined,
  zhybhxbsfs: undefined,
  local_deploy: undefined,
  zhybhxybspt: undefined,
  cloud_deploy_version: undefined,
  hybrid_deploy_app: undefined,
  jslxbsidbdh: undefined,
  jslxbsidyhbs: undefined,
  zhybhxgnmk: undefined,
  zhybhxgnd: undefined,
  zhybhxxnzb: undefined,
  zhybhxczswlzb: undefined,
  zhybhxzmsfa: undefined,
  zhybhxllsfa: undefined,
  yptppmc: undefined,
});

const rules = reactive({

});

const isReadOnly = computed(() => ['view', 'audit'].includes(currentMode.value));
const isHideButtons = computed(() => ['view', 'audit'].includes(currentMode.value));
const modeText = computed(() => {
  const map = { add: '新增', edit: '修改', view: '查看', audit: '审核', copy: '复制', relate: '快速新增' };
  return map[currentMode.value] || '未知';
});

const loadOptions = async () => {
  metadataStore.getCategoryTree('lc_xtgzjh_platform_type', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      platform_typeOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      platform_typeOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_jhxtgzzt', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      jhxtgzztOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      jhxtgzztOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_jhjsfs', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      jhjsfsOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      jhjsfsOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_dqxtzt', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      dqxtztOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      dqxtztOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_zhybhxjsfs', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      zhybhxjsfsOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      zhybhxjsfsOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_zhybhxbsfs', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      zhybhxbsfsOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      zhybhxbsfsOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_local_deploy', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('select')) {
      local_deployOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      local_deployOptions.value = data || [];
    }
  });
  metadataStore.getCategoryTree('lc_xtgzjh_zhybhxybspt', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('radio')) {
      zhybhxybsptOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      zhybhxybsptOptions.value = data || [];
    }
  });
};

const loadDetail = async () => {
  try {
    const res = await request({
      url: `/lowCode/data/${tableName.value}/${currentId.value}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;

      Object.assign(form, row);
    }
  } catch (error) {
    // console.error('加载详情失败', error);
  }
};

onMounted(() => {
  loadOptions();
  if (currentId.value && !['add', 'relate'].includes(currentMode.value)) {
    loadDetail();
  }
});

watch(() => [currentId.value, currentMode.value], ([newId, newMode]) => {
  if (newId && !['add', 'relate'].includes(newMode)) {
    loadDetail();
  }
}, { immediate: false });

const onSubmit = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        const postData = reactive({ ...form });

        const isEdit = currentMode.value === 'edit';
        if (currentMode.value === 'copy') {
          delete postData.id;
        }
        const url = isEdit ? `/lowCode/data/${tableName.value}/${currentId.value}` : `/lowCode/data/${tableName.value}`;
        const method = isEdit ? 'put' : 'post';
        const res = await request({
          url,
          method,
          data: postData
        });

        if (res.code === 200) {
          const successText = isEdit ? '修改' : (currentMode.value === 'copy' ? '复制' : '提交');
          ElMessage.success(`${successText}成功`);
          const entryId = isEdit ? currentId.value : (res.data?.id || res.data || res.id);
          emit('success', entryId);
          // 如果是作为组件子项（有 props.mode）或者是关联新增/复制，则在此终止，防止对主路由产生副作用
          if (props.mode || ['relate', 'copy'].includes(currentMode.value)) return;

          emit('switch-mode', 'view', entryId);

          if (router && route && route.path && route.path.includes('/dynamic/')) {
            router.push({ path: route.path, query: { ...route.query, mode: 'view', id: entryId } });
          }
        } else {
          ElMessage.error(res.msg || '提交失败');
        }
      } catch (error) {
        // console.error('提交失败', error);
      } finally {
        submitLoading.value = false;
      }
    }
  });
};

const onReset = () => {
  formRef.value.resetFields();
};

const handleEdit = () => {
  emit('switch-mode', 'edit');
  // 只有非组件形式（无 props.mode）且路由匹配时，才允许修改全局 url
  if (!props.mode && router && route && route.path && route.path.includes('/dynamic/')) {
    router.push({ path: route.path, query: { ...route.query, mode: 'edit', id: currentId.value } });
  }
};

const safeJsonParse = (str) => {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed
        .replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"')
        .replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
      return JSON.parse(processedStr);
    }
    return trimmed;
  } catch (e) {
    try {
      return JSON.parse(str);
    } catch (err) {
      return [];
    }
  }
};

const getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try { valArr = safeJsonParse(value); } catch (e) { valArr = value; }
  }
  const getValueLabel = (val) => {
    const stack = [...options];
    while (stack.length > 0) {
      const node = stack.pop();
      if (String(node.id || node.value) === String(val)) return node.name || node.label;
      if (node.children && node.children.length > 0) stack.push(...node.children);
    }
    return val;
  };
  if (Array.isArray(valArr)) {
    return valArr.map(v => getValueLabel(v)).join(', ');
  }
  return getValueLabel(valArr);
};

const getUploadAction = (tName) => {
  return `/lowCode/file/upload/${tName}`;
};
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.el-form-item.is-vertical {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.el-form-item.is-vertical .el-form-item__label {
  width: auto !important;
  text-align: left;
}
.el-form-item.is-vertical .el-form-item__content {
  width: 100%;
}
.editor-content-view {
  padding: 10px 15px;
  min-height: 100px;
}

/* 说明字段样式 */
.remark-field {
  border-left: 3px solid #409eff;
  padding: 6px 0 6px 12px;
  margin-bottom: 4px;
}
.remark-field p {
  margin: 0;
  color: #606266;
  font-size: 14px;
  line-height: 1.6;
}

/* 左右分组布局 */
.lc-form-layout {
  display: flex;
  min-height: 300px;
}
.lc-form-sidebar {
  width: 280px;
  min-width: 280px;
  background: #fff;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}
.stage-nav {
  padding: 16px;
}
.stage-card {
  background: #f0f2f5;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 8px;
  cursor: pointer;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: all 0.3s;
}
.stage-card:hover {
  background: #e6f0ff;
}
.stage-card.active {
  background: linear-gradient(135deg, #d9534f, #c9302c);
  color: #fff;
}
.stage-card .card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.stage-name {
  font-size: 14px;
  font-weight: 500;
}
.stage-card .badge {
  background: #e6a23c;
  color: #fff;
  border-radius: 10px;
  padding: 2px 8px;
  font-size: 12px;
}
.lc-form-content {
  flex: 1;
  padding: 16px 20px;
}

/* 左侧导航树面板 */
.left-nav-panel {
  padding: 16px;
}
.nav-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.nav-title i {
  font-size: 16px;
  color: #409eff;
}

/* 阶段节点 */
.phase-node {
  margin-bottom: 8px;
}
.phase-node.active .phase-header {
  background: linear-gradient(135deg, #d9534f, #c9302c);
  color: #fff;
}
.phase-node.active .phase-name {
  color: #fff;
}
.phase-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: #f0f2f5;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
}
.phase-header:hover {
  background: #e6f0ff;
}
.phase-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}
.phase-icon {
  font-size: 16px;
}
.phase-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}
.phase-tag {
  margin-left: 4px;
}
.expand-icon {
  font-size: 12px;
  color: #909399;
  transition: transform 0.3s;
}
.expand-icon.expanded {
  transform: rotate(90deg);
}

/* 步骤列表 */
.step-list {
  padding: 8px 0 8px 24px;
}
.step-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  margin-bottom: 4px;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}
.step-node:hover {
  background: #f5f7fa;
}
.step-node.active {
  background: #ecf5ff;
  border-left: 3px solid #409eff;
}
.step-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}
.step-icon {
  font-size: 14px;
  color: #606266;
}
.step-name {
  font-size: 13px;
  color: #606266;
}
</style>