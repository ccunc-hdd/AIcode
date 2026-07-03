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
          <el-col :span="12">
            <el-form-item label="标题" prop="title">
              <span v-if="isReadOnly">{{ form.title }}</span>
              <el-input v-else v-model="form.title" placeholder="请输入标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="摘要" prop="summary">
              <div v-if="isReadOnly" style="white-space: pre-wrap">{{ form.summary }}</div>
              <el-input v-else type="textarea" v-model="form.summary" :rows="3" placeholder="请输入摘要" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="类别" prop="category_id">
              <span v-if="isReadOnly">{{ getLabel(category_idOptions, form.category_id) }}</span>
              <el-cascader v-else v-model="form.category_id" :options="category_idOptions" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" placeholder="请选择类别" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="附件" prop="attachment">
              <file-upload v-model="form.attachment" :action="getUploadAction('lc_xcgzwcqk')" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="软硬件(金额)新增信创软硬件采购金额" prop="ryjjexcrjyjcgje">
              <span v-if="isReadOnly">{{ form.ryjjexcrjyjcgje }}</span>
              <el-input-number v-else v-model="form.ryjjexcrjyjcgje" placeholder="请输入软硬件(金额)新增信创软硬件采购金额" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="软硬件(金额)新增信息软硬件采购总金额" prop="ryjjexxxrjcgzje">
              <span v-if="isReadOnly">{{ form.ryjjexxxrjcgzje }}</span>
              <el-input-number v-else v-model="form.ryjjexxxrjcgzje" placeholder="请输入软硬件(金额)新增信息软硬件采购总金额" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="软硬件(金额)新增信创软硬件采购金额占比" prop="ryjjexcrjcgzeb">
              <span v-if="isReadOnly">{{ form.ryjjexcrjcgzeb }}</span>
              <el-input-number v-else v-model="form.ryjjexcrjcgzeb" placeholder="请输入软硬件(金额)新增信创软硬件采购金额占比" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="信息技术(金额)新增信创采购金额" prop="xxjsjexccgje">
              <span v-if="isReadOnly">{{ form.xxjsjexccgje }}</span>
              <el-input-number v-else v-model="form.xxjsjexccgje" placeholder="请输入信息技术(金额)新增信创采购金额" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="信息技术(金额)新增信息技术采购总金额" prop="xxjsjexxjscgze">
              <span v-if="isReadOnly">{{ form.xxjsjexxjscgze }}</span>
              <el-input-number v-else v-model="form.xxjsjexxjscgze" placeholder="请输入信息技术(金额)新增信息技术采购总金额" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="信息技术(金额)新增信创采购金额占比" prop="xxjsjexccgzb">
              <span v-if="isReadOnly">{{ form.xxjsjexccgzb }}</span>
              <el-input-number v-else v-model="form.xxjsjexccgzb" placeholder="请输入信息技术(金额)新增信创采购金额占比" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统(金额)新增一般业务系统信创软硬件采购金额" prop="ybywxtjeybcgje">
              <span v-if="isReadOnly">{{ form.ybywxtjeybcgje }}</span>
              <el-input-number v-else v-model="form.ybywxtjeybcgje" placeholder="请输入一般业务系统(金额)新增一般业务系统信创软硬件采购金额" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统(金额)新增一般业务系统软硬件采购总金额" prop="ybywxtjeyybrjcgze">
              <span v-if="isReadOnly">{{ form.ybywxtjeyybrjcgze }}</span>
              <el-input-number v-else v-model="form.ybywxtjeyybrjcgze" placeholder="请输入一般业务系统(金额)新增一般业务系统软硬件采购总金额" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统(金额)新增一般业务系统信创采购金额占比" prop="ybywxtjeyybcgzb">
              <span v-if="isReadOnly">{{ form.ybywxtjeyybcgzb }}</span>
              <el-input-number v-else v-model="form.ybywxtjeyybcgzb" placeholder="请输入一般业务系统(金额)新增一般业务系统信创采购金额占比" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统总系统数" prop="qtxtzxts">
              <span v-if="isReadOnly">{{ form.qtxtzxts }}</span>
              <el-input-number v-else v-model="form.qtxtzxts" placeholder="请输入全体系统总系统数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统信创改造系统数" prop="qtxtxcgzxts">
              <span v-if="isReadOnly">{{ form.qtxtxcgzxts }}</span>
              <el-input-number v-else v-model="form.qtxtxcgzxts" placeholder="请输入全体系统信创改造系统数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统信创综合办公系统数量" prop="qtxtzhbgxtxc">
              <span v-if="isReadOnly">{{ form.qtxtzhbgxtxc }}</span>
              <el-input-number v-else v-model="form.qtxtzhbgxtxc" placeholder="请输入全体系统信创综合办公系统数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统非信创综合办公系统数量" prop="qtxtzhbgxtfxc">
              <span v-if="isReadOnly">{{ form.qtxtzhbgxtfxc }}</span>
              <el-input-number v-else v-model="form.qtxtzhbgxtfxc" placeholder="请输入全体系统非信创综合办公系统数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统信创一般业务系统数量" prop="qtxtybywxtxc">
              <span v-if="isReadOnly">{{ form.qtxtybywxtxc }}</span>
              <el-input-number v-else v-model="form.qtxtybywxtxc" placeholder="请输入全体系统信创一般业务系统数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统非信创一般业务系统数量" prop="qtxtybywxtfxc">
              <span v-if="isReadOnly">{{ form.qtxtybywxtfxc }}</span>
              <el-input-number v-else v-model="form.qtxtybywxtfxc" placeholder="请输入全体系统非信创一般业务系统数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统信创核心业务系统数量" prop="qtxthxywxtxc">
              <span v-if="isReadOnly">{{ form.qtxthxywxtxc }}</span>
              <el-input-number v-else v-model="form.qtxthxywxtxc" placeholder="请输入全体系统信创核心业务系统数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统非信创核心业务系统数量" prop="qtxthxywxtfxc">
              <span v-if="isReadOnly">{{ form.qtxthxywxtfxc }}</span>
              <el-input-number v-else v-model="form.qtxthxywxtfxc" placeholder="请输入全体系统非信创核心业务系统数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统单轨数量" prop="qtxtdgs">
              <span v-if="isReadOnly">{{ form.qtxtdgs }}</span>
              <el-input-number v-else v-model="form.qtxtdgs" placeholder="请输入全体系统单轨数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统双轨数量" prop="qtxtsgs">
              <span v-if="isReadOnly">{{ form.qtxtsgs }}</span>
              <el-input-number v-else v-model="form.qtxtsgs" placeholder="请输入全体系统双轨数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="全体系统信创总占比" prop="qtxtxczzb">
              <span v-if="isReadOnly">{{ form.qtxtxczzb }}</span>
              <el-input-number v-else v-model="form.qtxtxczzb" placeholder="请输入全体系统信创总占比" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统年度计划改造数量" prop="zhbgxtndjhgzsl">
              <span v-if="isReadOnly">{{ form.zhbgxtndjhgzsl }}</span>
              <el-input-number v-else v-model="form.zhbgxtndjhgzsl" placeholder="请输入综合办公系统年度计划改造数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统年度实际上线数量" prop="zhbgxtndsjsxsl">
              <span v-if="isReadOnly">{{ form.zhbgxtndsjsxsl }}</span>
              <el-input-number v-else v-model="form.zhbgxtndsjsxsl" placeholder="请输入综合办公系统年度实际上线数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统单轨运行数量" prop="zhbgxtdgyxsl">
              <span v-if="isReadOnly">{{ form.zhbgxtdgyxsl }}</span>
              <el-input-number v-else v-model="form.zhbgxtdgyxsl" placeholder="请输入综合办公系统单轨运行数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统累计系统单轨上线总数" prop="zhbgxtljxtdgszs">
              <span v-if="isReadOnly">{{ form.zhbgxtljxtdgszs }}</span>
              <el-input-number v-else v-model="form.zhbgxtljxtdgszs" placeholder="请输入综合办公系统累计系统单轨上线总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统累计系统上线总数" prop="zhbgxtljxtsxzs">
              <span v-if="isReadOnly">{{ form.zhbgxtljxtsxzs }}</span>
              <el-input-number v-else v-model="form.zhbgxtljxtsxzs" placeholder="请输入综合办公系统累计系统上线总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统系统总数" prop="zhbgxtxtzs">
              <span v-if="isReadOnly">{{ form.zhbgxtxtzs }}</span>
              <el-input-number v-else v-model="form.zhbgxtxtzs" placeholder="请输入综合办公系统系统总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="综合办公系统存量系统替代率" prop="zhbgxtclxttdl">
              <span v-if="isReadOnly">{{ form.zhbgxtclxttdl }}</span>
              <el-input-number v-else v-model="form.zhbgxtclxttdl" placeholder="请输入综合办公系统存量系统替代率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统年度计划改造数量" prop="ybywxtndjhgzsl">
              <span v-if="isReadOnly">{{ form.ybywxtndjhgzsl }}</span>
              <el-input-number v-else v-model="form.ybywxtndjhgzsl" placeholder="请输入一般业务系统年度计划改造数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统年度实际上线数量" prop="ybywxtndsjsxsl">
              <span v-if="isReadOnly">{{ form.ybywxtndsjsxsl }}</span>
              <el-input-number v-else v-model="form.ybywxtndsjsxsl" placeholder="请输入一般业务系统年度实际上线数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统单轨运行数量" prop="ybywxtdgyxsl">
              <span v-if="isReadOnly">{{ form.ybywxtdgyxsl }}</span>
              <el-input-number v-else v-model="form.ybywxtdgyxsl" placeholder="请输入一般业务系统单轨运行数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统累计系统单轨上线总数" prop="ybywxtljxtdgszs">
              <span v-if="isReadOnly">{{ form.ybywxtljxtdgszs }}</span>
              <el-input-number v-else v-model="form.ybywxtljxtdgszs" placeholder="请输入一般业务系统累计系统单轨上线总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统累计系统上线总数" prop="ybywxtljxtsxzs">
              <span v-if="isReadOnly">{{ form.ybywxtljxtsxzs }}</span>
              <el-input-number v-else v-model="form.ybywxtljxtsxzs" placeholder="请输入一般业务系统累计系统上线总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统系统总数" prop="ybywxtxtzs">
              <span v-if="isReadOnly">{{ form.ybywxtxtzs }}</span>
              <el-input-number v-else v-model="form.ybywxtxtzs" placeholder="请输入一般业务系统系统总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="一般业务系统存量系统替代率" prop="ybywxtclxttdl">
              <span v-if="isReadOnly">{{ form.ybywxtclxttdl }}</span>
              <el-input-number v-else v-model="form.ybywxtclxttdl" placeholder="请输入一般业务系统存量系统替代率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统年度计划改造数量" prop="hxywxtndjhgzsl">
              <span v-if="isReadOnly">{{ form.hxywxtndjhgzsl }}</span>
              <el-input-number v-else v-model="form.hxywxtndjhgzsl" placeholder="请输入核心业务系统年度计划改造数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统年度实际上线数量" prop="hxywxtndsjsxsl">
              <span v-if="isReadOnly">{{ form.hxywxtndsjsxsl }}</span>
              <el-input-number v-else v-model="form.hxywxtndsjsxsl" placeholder="请输入核心业务系统年度实际上线数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统单轨运行数量" prop="hxywxtdgyxsl">
              <span v-if="isReadOnly">{{ form.hxywxtdgyxsl }}</span>
              <el-input-number v-else v-model="form.hxywxtdgyxsl" placeholder="请输入核心业务系统单轨运行数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统累计系统单轨上线总数" prop="hxywxtljxtdgszs">
              <span v-if="isReadOnly">{{ form.hxywxtljxtdgszs }}</span>
              <el-input-number v-else v-model="form.hxywxtljxtdgszs" placeholder="请输入核心业务系统累计系统单轨上线总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统累计系统上线总数" prop="hxywxtljxtsxzs">
              <span v-if="isReadOnly">{{ form.hxywxtljxtsxzs }}</span>
              <el-input-number v-else v-model="form.hxywxtljxtsxzs" placeholder="请输入核心业务系统累计系统上线总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统系统总数" prop="hxywxtxtzs">
              <span v-if="isReadOnly">{{ form.hxywxtxtzs }}</span>
              <el-input-number v-else v-model="form.hxywxtxtzs" placeholder="请输入核心业务系统系统总数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心业务系统存量系统替代率" prop="hxywxtclxttdl">
              <span v-if="isReadOnly">{{ form.hxywxtclxttdl }}</span>
              <el-input-number v-else v-model="form.hxywxtclxttdl" placeholder="请输入核心业务系统存量系统替代率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务器" prop="fws">
              <RelatedField v-model="form.fws" table-name="lc_xcgzwcqk" column-name="fws" dialog-type="select" show-type="title" placeholder="请选择服务器" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务器操作系统" prop="fwqczxt">
              <RelatedField v-model="form.fwqczxt" table-name="lc_xcgzwcqk" column-name="fwqczxt" dialog-type="select" show-type="title" placeholder="请选择服务器操作系统" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="桌面操作系统" prop="zmczxt">
              <RelatedField v-model="form.zmczxt" table-name="lc_xcgzwcqk" column-name="zmczxt" dialog-type="select" show-type="title" placeholder="请选择桌面操作系统" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="数据库" prop="sjk">
              <RelatedField v-model="form.sjk" table-name="lc_xcgzwcqk" column-name="sjk" dialog-type="select" show-type="title" placeholder="请选择数据库" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计算机终端" prop="jsjzd">
              <RelatedField v-model="form.jsjzd" table-name="lc_xcgzwcqk" column-name="jsjzd" dialog-type="select" show-type="title" placeholder="请选择计算机终端" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="打印机" prop="dyj">
              <RelatedField v-model="form.dyj" table-name="lc_xcgzwcqk" column-name="dyj" dialog-type="select" show-type="title" placeholder="请选择打印机" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="中间件" prop="zjj">
              <RelatedField v-model="form.zjj" table-name="lc_xcgzwcqk" column-name="zjj" dialog-type="select" show-type="title" placeholder="请选择中间件" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="网络设备" prop="wlsb">
              <RelatedField v-model="form.wlsb" table-name="lc_xcgzwcqk" column-name="wlsb" dialog-type="select" show-type="title" placeholder="请选择网络设备" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="路由器" prop="lyq">
              <RelatedField v-model="form.lyq" table-name="lc_xcgzwcqk" column-name="lyq" dialog-type="select" show-type="title" placeholder="请选择路由器" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="存储设备" prop="ccsb">
              <RelatedField v-model="form.ccsb" table-name="lc_xcgzwcqk" column-name="ccsb" dialog-type="select" show-type="title" placeholder="请选择存储设备" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="CPU" prop="cpu">
              <RelatedField v-model="form.cpu" table-name="lc_xcgzwcqk" column-name="cpu" dialog-type="select" show-type="title" placeholder="请选择CPU" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="GPU" prop="gpu">
              <RelatedField v-model="form.gpu" table-name="lc_xcgzwcqk" column-name="gpu" dialog-type="select" show-type="title" placeholder="请选择GPU" :disabled="isReadOnly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="除打印机外的计算机外接设备" prop="qtwjsb">
              <RelatedField v-model="form.qtwjsb" table-name="lc_xcgzwcqk" column-name="qtwjsb" dialog-type="select" show-type="title" placeholder="请选择除打印机外的计算机外接设备" :disabled="isReadOnly" />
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
const modelId = ref('323283921473245184');
const tableName = ref('lc_xcgzwcqk');
const appId = ref(sessionStorage.getItem('App-Id'));



const category_idOptions = ref([]);

const form = reactive({
  title: undefined,
  summary: undefined,
  category_id: undefined,
  attachment: undefined,
  ryjjexcrjyjcgje: undefined,
  ryjjexxxrjcgzje: undefined,
  ryjjexcrjcgzeb: undefined,
  xxjsjexccgje: undefined,
  xxjsjexxjscgze: undefined,
  xxjsjexccgzb: undefined,
  ybywxtjeybcgje: undefined,
  ybywxtjeyybrjcgze: undefined,
  ybywxtjeyybcgzb: undefined,
  qtxtzxts: undefined,
  qtxtxcgzxts: undefined,
  qtxtzhbgxtxc: undefined,
  qtxtzhbgxtfxc: undefined,
  qtxtybywxtxc: undefined,
  qtxtybywxtfxc: undefined,
  qtxthxywxtxc: undefined,
  qtxthxywxtfxc: undefined,
  qtxtdgs: undefined,
  qtxtsgs: undefined,
  qtxtxczzb: undefined,
  zhbgxtndjhgzsl: undefined,
  zhbgxtndsjsxsl: undefined,
  zhbgxtdgyxsl: undefined,
  zhbgxtljxtdgszs: undefined,
  zhbgxtljxtsxzs: undefined,
  zhbgxtxtzs: undefined,
  zhbgxtclxttdl: undefined,
  ybywxtndjhgzsl: undefined,
  ybywxtndsjsxsl: undefined,
  ybywxtdgyxsl: undefined,
  ybywxtljxtdgszs: undefined,
  ybywxtljxtsxzs: undefined,
  ybywxtxtzs: undefined,
  ybywxtclxttdl: undefined,
  hxywxtndjhgzsl: undefined,
  hxywxtndsjsxsl: undefined,
  hxywxtdgyxsl: undefined,
  hxywxtljxtdgszs: undefined,
  hxywxtljxtsxzs: undefined,
  hxywxtxtzs: undefined,
  hxywxtclxttdl: undefined,
  fws: undefined,
  fwqczxt: undefined,
  zmczxt: undefined,
  sjk: undefined,
  jsjzd: undefined,
  dyj: undefined,
  zjj: undefined,
  wlsb: undefined,
  lyq: undefined,
  ccsb: undefined,
  cpu: undefined,
  gpu: undefined,
  qtwjsb: undefined,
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
  metadataStore.getCategoryTree('lc_xcgzwcqk_category_id', appId.value).then(data => {
    if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes('cascader')) {
      category_idOptions.value = (data && data.length > 0 && data[0].children) ? data[0].children : (data || []);
    } else {
      category_idOptions.value = data || [];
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
      if (row.attachment && typeof row.attachment === 'string') {
        try { row.attachment = safeJsonParse(row.attachment); } catch (e) { row.attachment = []; }
      } else if (!row.attachment) {
        row.attachment = [];
      }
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
        if (Array.isArray(postData.attachment)) {
          postData.attachment = JSON.stringify(postData.attachment);
        }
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