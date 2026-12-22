import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const API_URL = process.env.API_URL ?? 'http://localhost:8080'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // Giống nginx.conf: frontend luôn gọi /api và /ws trên cùng origin
    proxy: {
      '/api': API_URL,
      '/ws': { target: API_URL, ws: true },
    },
  },
})
