import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// "npm run build" puts the finished app into Spring Boot's static folder, so Spring serves it on port 8080.
// "npm run dev" starts a live-reloading dev server on http://localhost:5173 that forwards /api calls to Spring.
export default defineConfig({
  plugins: [vue()],
  build: {
    outDir: '../src/main/resources/static',
    emptyOutDir: true
  },
  server: {
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})
