import { defineConfig } from "vite"
import vue from "@vitejs/plugin-vue"
import federation from "@originjs/vite-plugin-federation"
import path from "path"

export default defineConfig({
    resolve: {
        alias: {
            "vue": path.resolve(__dirname, "node_modules/vue"),
            "vue-router": path.resolve(__dirname, "node_modules/vue-router"),
            "pinia": path.resolve(__dirname, "node_modules/pinia"),
            "element-plus": path.resolve(__dirname, "node_modules/element-plus")
        }
    },
    plugins: [
        vue(),
        federation({
            name: "remote_app",
            filename: "remoteEntry.js",
            exposes: {
                "./Page": "./Page.vue"
            },
            shared: {
                vue: { singleton: true },
                "vue-router": { singleton: true },
                pinia: { singleton: true },
                "element-plus": { singleton: true }
            }
        })
    ],
    build: {
        target: "esnext",
        cssCodeSplit: true,
        rollupOptions: {
            output: {
                format: "esm"
            }
        }
    }
})
