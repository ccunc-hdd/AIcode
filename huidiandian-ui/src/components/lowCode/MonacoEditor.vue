<template>
    <div ref="editorContainer" class="monaco-editor-container" :style="{ height: height }"></div>
</template>

<script setup>
import * as monaco from 'monaco-editor';
import { onMounted, onBeforeUnmount, ref, watch } from 'vue';

const props = defineProps({
    modelValue: {
        type: String,
        default: ''
    },
    language: {
        type: String,
        default: 'html'
    },
    theme: {
        type: String,
        default: 'vs-dark'
    },
    height: {
        type: String,
        default: '400px'
    },
    options: {
        type: Object,
        default: () => ({})
    }
});

const emit = defineEmits(['update:modelValue', 'change']);

const editorContainer = ref(null);
let editor = null;

onMounted(() => {
    editor = monaco.editor.create(editorContainer.value, {
        value: props.modelValue,
        language: props.language,
        theme: props.theme,
        automaticLayout: true,
        fontSize: 14,
        minimap: { enabled: true },
        scrollBeyondLastLine: false,
        ...props.options
    });

    editor.onDidChangeModelContent(() => {
        const value = editor.getValue();
        emit('update:modelValue', value);
        emit('change', value);
    });
});

watch(() => props.modelValue, (newValue) => {
    if (editor && newValue !== editor.getValue()) {
        editor.setValue(newValue);
    }
});

watch(() => props.language, (newLang) => {
    if (editor) {
        monaco.editor.setModelLanguage(editor.getModel(), newLang);
    }
});

watch(() => props.theme, (newTheme) => {
    if (editor) {
        monaco.editor.setTheme(newTheme);
    }
});

onBeforeUnmount(() => {
    if (editor) {
        editor.dispose();
    }
});

defineExpose({
    getEditor: () => editor
});
</script>

<style scoped>
.monaco-editor-container {
    width: 100%;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    overflow: hidden;
}
</style>
