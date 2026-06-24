<template>
    <div class="file-preview-page">
        <div class="preview-header">
            <!-- <div class="file-info">
                <el-icon class="file-icon">
                    <Files />
                </el-icon>
                <span class="file-name">{{ fileName }}</span>
            </div> -->
            <div class="actions">
                <el-button type="primary" link @click="handleDownload">
                    <el-icon>
                        <Download />
                    </el-icon> 下载
                </el-button>
                <!-- <el-button link @click="handleClose">
                    <el-icon>
                        <Close />
                    </el-icon> 关闭
                </el-button> -->
            </div>
        </div>
        <div class="preview-content">
            <!-- 图片 -->
            <div v-if="fileType === 'image'" class="preview-image-wrap">
                <el-image :src="fileUrl" fit="contain" style="max-width:100%;max-height:100%;" />
            </div>
            <!-- 视频 -->
            <div v-else-if="fileType === 'video'" class="preview-video-wrap">
                <video :src="fileUrl" controls style="max-width:100%;max-height:100%;" />
            </div>
            <!-- PDF -->
            <div v-else-if="fileType === 'pdf'" class="preview-office-wrap">
                <VueOfficePdf v-if="isPreviewReady && fileUrl" :src="fileUrl" />
            </div>
            <!-- Word -->
            <div v-else-if="fileType === 'docx'" class="preview-office-wrap">
                <VueOfficeDocx v-if="isPreviewReady && fileUrl" :src="fileUrl" />
            </div>
            <!-- Excel -->
            <div v-else-if="fileType === 'excel'" class="preview-office-wrap">
                <VueOfficeExcel v-if="isPreviewReady && fileUrl" :src="fileUrl" />
            </div>
            <!-- 不支持类型 -->
            <div v-else class="preview-unsupported">
                <el-empty :description="unsupportedMsg">
                    <template #extra>
                        <el-button type="primary" @click="handleDownload">下载文件</el-button>
                    </template>
                </el-empty>
            </div>
        </div>
    </div>
</template>

<script setup name="LowCodeFilePreview">
import { ref, onMounted, computed } from 'vue';
import { useRoute } from 'vue-router';
import { getToken } from "@/utils/auth";
import VueOfficePdf from '@vue-office/pdf';
import VueOfficeDocx from '@vue-office/docx';
import VueOfficeExcel from '@vue-office/excel';
import '@vue-office/docx/lib/index.css';
import '@vue-office/excel/lib/index.css';
import { Files, Download, Close } from '@element-plus/icons-vue';

const route = useRoute();
const fileId = ref(route.query.id);
const ticket = ref(route.query.ticket);
const fileName = ref(route.query.name || '');
const fileType = ref(route.query.type || 'other');
const appId = ref(route.query.appId);
const baseUrl = import.meta.env.VITE_APP_BASE_API;

const fileUrl = computed(() => {
    let url = '';
    // 优先使用票据预览，避免 el-image 等标签请求时因缺少令牌导致 403
    if (ticket.value) {
        url = `${baseUrl}/lowCode/file/preview?ticket=${ticket.value}&type=${fileType.value}`;
    } 
    // 注意：不再提供基于 ID 的默认预览 URL 备选项，因为它会导致在 ticket 异步获取期间发起一次无效的请求
    // 且大多数情况下直接请求 ID 会因为未携带 Authorization Header 而失败

    // 注入 appId 和文件名优化预览体验
    if (url && appId.value && !url.includes('appId=')) {
        url += `&appId=${appId.value}`;
    }
    return url;
});

const unsupportedMsg = computed(() => {
    if (!fileId.value && !ticket.value) return "未指定预览文件";
    return "暂不支持在线预览此文件类型";
});

const handleDownload = () => {
    if (!fileId.value) {
        ElMessage.warning('文件ID丢失，无法下载');
        return;
    }

    getLcFileTicket(fileId.value).then(res => {
        // 兼容不同的拦截器返回结构
        const newTicket = typeof res === 'object' ? (res.data !== undefined ? res.data : res) : res;

        if (!newTicket) {
            ElMessage.error('获取下载票据失败');
            return;
        }

        const name = fileName.value || 'download';
        let url = `${baseUrl}/lowCode/file/download?ticket=${newTicket}&fileName=${encodeURIComponent(name)}`;
        
        if (appId.value && !url.includes('appId=')) {
            url += `&appId=${appId.value}`;
        }

        const link = document.createElement('a');
        link.href = url;
        link.download = name;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
    }).catch(err => {
        console.error('Download ticket error:', err);
        ElMessage.error('申请下载权限失败');
    });
};

const handleClose = () => {
    window.close();
};

import { getLcFileTicket } from "@/api/lowCode/file";
import { ElMessage } from 'element-plus';

const isPreviewReady = ref(false);

onMounted(async () => {
    if (fileName.value) {
        document.title = fileName.value + ' - 低代码文件预览';
    }

    // 如果只有 ID 没有票据，则尝试获取票据
    if (!ticket.value && fileId.value) {
        try {
            const res = await getLcFileTicket(fileId.value, appId.value);
            if (res.code === 200) {
                ticket.value = res.data;
                setTimeout(() => {
                    isPreviewReady.value = true;
                }, 100);
            } else {
                ElMessage.error(res.msg || '获取访问票据失败');
            }
        } catch (error) {
            console.error('Fetch ticket error:', error);
            ElMessage.error('系统异常，无法获取访问权限');
        }
    } else {
        setTimeout(() => {
            isPreviewReady.value = true;
        }, 100);
    }
});
</script>

<style scoped lang="scss">
.file-preview-page {
    height: 100vh;
    display: flex;
    flex-direction: column;
    background: #f5f7fa;

    .preview-header {
        height: 50px;
        padding: 0 20px;
        background: #fff;
        border-bottom: 1px solid #dcdfe6;
        display: flex;
        justify-content: space-between;
        align-items: center;
        box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
        z-index: 10;

        .file-info {
            display: flex;
            align-items: center;
            gap: 8px;

            .file-icon {
                font-size: 20px;
                color: #409eff;
            }

            .file-name {
                font-size: 16px;
                font-weight: 500;
                color: #303133;
            }
        }
    }

    .preview-content {
        flex: 1;
        overflow: auto;
        display: flex;
        justify-content: center;
        align-items: center;
        padding: 20px;

        .preview-image-wrap,
        .preview-video-wrap {
            width: 100%;
            height: 100%;
            display: flex;
            justify-content: center;
            align-items: center;
        }

        .preview-office-wrap {
            width: 100%;
            height: 100%;
            background: #fff;
            border-radius: 4px;
            box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);

            :deep(.vue-office-pdf),
            :deep(.vue-office-docx),
            :deep(.vue-office-excel) {
                height: 100% !important;
            }
        }
    }
}
</style>
