export const UPLOAD_COMPONENTS = ["upload", "image-upload"];
export const REMOTE_DATA_COMPONENTS = [
  "select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group", "dept"
];
export const DATE_FORMAT_COMPONENTS = ["date-picker", "time-picker", "time-select"];
export const FULL_ROW_COMPONENTS = [
  "textarea", "upload", "upload-file", "file", "image-upload", "image", "upload-image", "audio", "video",
  "editor", "code-editor", "transfer", "map", "remark",
  "input-relate", "relate-dept", "relate-user"
];

export const isSelectType = (componentType) => REMOTE_DATA_COMPONENTS.includes(componentType);
export const isFullRow = (componentType) => FULL_ROW_COMPONENTS.includes(componentType);
