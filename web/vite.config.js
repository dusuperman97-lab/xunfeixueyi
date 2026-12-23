import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import { createApiProxyConfig } from './viteProxyConfig.js'

const apiProxy = createApiProxyConfig()

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueJsx(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  css: {
    preprocessorOptions: {
      scss: {
        // 解决 legacy-js-api 弃用警告（推荐方案）
        api: 'modern',
      }
    }
  },
  server: {
    proxy: {
      '/api': apiProxy,
    },
  },
  preview: {
    proxy: {
      '/api': apiProxy,
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          // vue / vue-router / pinia 核心框架单独打包
          if (id.includes('node_modules/vue') || id.includes('node_modules/vue-router') || id.includes('node_modules/pinia')) {
            return 'vendor-vue'
          }
          // element-plus 单独打包
          if (id.includes('node_modules/element-plus')) {
            return 'vendor-element'
          }
          // mermaid 图表库单独打包（最大依赖）
          if (id.includes('node_modules/mermaid')) {
            return 'vendor-mermaid'
          }
          // echarts 单独打包
          if (id.includes('node_modules/echarts') || id.includes('node_modules/zrender')) {
            return 'vendor-echarts'
          }
          // 其他 node_modules 统一打包
          if (id.includes('node_modules')) {
            return 'vendor-common'
          }
        }
      }
    },
    // 单个 chunk 超过 500KB 告警
    chunkSizeWarningLimit: 500
  }
})
