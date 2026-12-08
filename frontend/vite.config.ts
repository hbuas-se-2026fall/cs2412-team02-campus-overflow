import { fileURLToPath, URL } from 'node:url';
import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

<<<<<<< HEAD
// Lab5 成员A：工程骨架配置
// - @/ 指向 src/，与 tsconfig.json 的 paths 保持一致
// - 开发期把 /api 代理到后端 8080，保证 Cookie 会话与 CSRF 双提交同源
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
=======
// - @/ 指向 src/
// - 开发期把 /api 代理到后端；地址统一由 BACKEND_URL 控制（与部署环境同名），
//   默认 http://localhost:8080，保证 Cookie 会话与 CSRF 双提交同源
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const backendUrl = env.BACKEND_URL || process.env.BACKEND_URL || 'http://localhost:8080';

  return {
    plugins: [react()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
>>>>>>> develop
      },
    },
    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        '/api': {
          target: backendUrl,
          changeOrigin: true,
        },
      },
    },
    build: {
      outDir: 'dist',
      sourcemap: false,
    },
  };
});