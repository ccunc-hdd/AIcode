// element-plus-icons-proxy.js
const icons = window.ElementPlusIconsVue;
if (icons) {
    // Dynamically re-exporting in ESM is not possible without listing them.
    // But we can export the whole object as default.
}
export default icons;
export const {
    Plus, Edit, Delete, Search, View, Download, Share, Menu, Document, Fold, Expand,
    CircleCheck, CopyDocument, FolderOpened, Histogram, Folder, Rank, Operation
} = icons || {};
