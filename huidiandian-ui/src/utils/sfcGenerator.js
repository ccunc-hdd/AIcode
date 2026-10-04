export { buildSfcTemplate, buildFormItemsHtml, buildFormItemHtml } from './sfc-generator/builder/pc-form';
export { buildListSfcTemplate, buildSubListSfcTemplate, isSubTableModel, buildListSfcFromParts } from './sfc-generator/builder/pc-list';
export { buildWorkbenchDetailSfcTemplate } from './sfc-generator/builder/pc-workbench-detail';
export { buildWorkbenchSfcTemplate } from './sfc-generator/builder/pc-workbench';
export { buildMobileWorkbenchSfcTemplate } from './sfc-generator/builder/mobile-workbench';
export { buildWorkPortalSfcTemplate } from './sfc-generator/builder/pc-work-portal' // 无「基础数据」页签，仅按 bizStages 生成;
export { buildMobileWorkPortalSfcTemplate } from './sfc-generator/builder/mobile-work-portal'
export { buildRoleWorkPortalSfcTemplate } from './sfc-generator/builder/pc-role-work-portal'
export { buildMobileRoleWorkPortalSfcTemplate } from './sfc-generator/builder/mobile-role-work-portal'
export { buildVisitorRegisterSfcTemplate } from './sfc-generator/builder/pc-visitor-register'
export { buildAgentListSfcTemplate, buildAgentListSfcFromModelColumns } from './sfc-generator/builder/pc-list-agent';
export { buildListDisplaySfc } from './sfc-generator/builder/pc-list-display';
export { buildMobileSfcTemplate } from './sfc-generator/builder/mobile-form';
export { buildMobileListSfcTemplate } from './sfc-generator/builder/mobile-list';
export { buildVisitorListSfc } from './sfc-generator/builder/visitor-list';
export { buildVisitorFormSfc } from './sfc-generator/builder/visitor-form';
export { buildVisitorMobileListSfc } from './sfc-generator/builder/visitor-mobile-list';
export { buildVisitorMobileFormSfc } from './sfc-generator/builder/visitor-mobile-form';
export { buildVisitorServices } from './sfc-generator/builder/visitor-data-service';
export { classifyVisitorFields } from './sfc-generator/builder/visitor-common';
export * from './sfc-generator/config';
