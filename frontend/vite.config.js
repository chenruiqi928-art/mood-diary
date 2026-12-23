import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 本地开发时浏览器只访问 Vite，由它转发后端请求。
export default defineConfig({
  plugins: [vue()],
  server: {
    host: '127.0.0.1',
    strictPort: true,
    proxy: { '/api': 'http://127.0.0.1:8080' }
  }
})
