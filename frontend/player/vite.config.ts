import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { VantResolver } from '@vant/auto-import-resolver'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    // Vant 按需自动引入（组件 + 样式），同时自动注册 src/components 下的业务组件
    Components({
      resolvers: [VantResolver()],
      dirs: ['src/components'],
      dts: 'types/components.d.ts',
      deep: true,
    }),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    host: true,
    // 玩家端固定使用 5173（原先误写成 5174，会与管理端端口冲突）
    port: 5173,
    // Windows 下 chokidar 会尝试监听编辑器/工具写入的临时目录并抛 EBUSY 把 dev server 拖崩，显式忽略
    watch: {
      ignored: ['**/.*.tmpdir/**', '**/*.tmp', '**/*.tmpdir/**'],
    },
    // 后端统一前缀 /api/v1 -> Spring Boot
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 1600,
  },
})
