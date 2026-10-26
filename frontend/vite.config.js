import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { fileURLToPath } from 'node:url'

const here = (path) => fileURLToPath(new URL(path, import.meta.url))

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // one .env at the repo root, shared with Playwright
  envDir: '..',
  resolve: {
    alias: {
      '@components': here('./src/components'),
      '@pages': here('./src/pages'),
      '@utils': here('./utils'),
    },
  },
  build: { outDir: '../dist', emptyOutDir: true },
  server: { port: 5173 },
  preview: { port: 4173, strictPort: true },
})
