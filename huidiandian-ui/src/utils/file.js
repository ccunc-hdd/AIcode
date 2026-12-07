/**
 * 文件相关工具方法
 */

/**
 * 根据扩展名获取预览类型
 * 
 * @param {string} ext 扩展名
 * @returns {string} 预览类型 (image, video, pdf, docx, excel, other)
 */
export function getPreviewType(ext) {
    if (!ext) {
        return 'other';
    }
    ext = ext.toLowerCase();
    if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)) {
        return 'image';
    } else if (['mp4', 'avi', 'mov', 'wmv', 'webm'].includes(ext)) {
        return 'video';
    } else if (ext === 'pdf') {
        return 'pdf';
    } else if (['doc', 'docx'].includes(ext)) {
        return 'docx';
    } else if (['xls', 'xlsx'].includes(ext)) {
        return 'excel';
    }
    return 'other';
}

export default {
    getPreviewType
}
