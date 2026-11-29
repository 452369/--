import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 管理端构建配置：/api 反向代理到本地 Spring Boot（http://localhost:8080）
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: '127.0.0.1',
    port: 5174,
    // Windows 下 chokidar 会尝试监听编辑器/工具写入的临时目录，导致 EBUSY 把 dev server 拖崩，
    // 这里显式忽略这些临时文件
    watch: {
      ignored: ['**/.*.tmpdir/**', '**/*.tmp', '**/*.tmpdir/**']
    },
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1800,
    rollupOptions: {
      output: {
        manualChunks: {
          echarts: ['echarts'],
          antd: ['ant-design-vue', '@ant-design/icons-vue']
        }
      }
    }
  }
})
