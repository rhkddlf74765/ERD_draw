import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // Spring이 정적 파일로 제공하는 위치. 템플릿이 /public/css/style.css를 직접 참조하므로 static/에 둔다.
  publicDir: '../src/main/resources/static/public',
  build: {
    // 템플릿이 /dist/assets/*.js를 불러오므로 빌드 결과는 Spring 정적 리소스 폴더로 출력한다.
    outDir: '../src/main/resources/static/dist',
    emptyOutDir: true,
    rollupOptions: {
      input: {
        landing: 'src/entries/landing.entry.js',
        docs: 'src/entries/docs.entry.js',
        feedback: 'src/entries/feedback.entry.js',
        signup: 'src/entries/signup.entry.js',
        workspaceSelect: 'src/entries/workspaceSelect.entry.js',
        workspace: 'src/entries/workspace.entry.jsx',
      },
      output: {
        entryFileNames: 'assets/[name].js',
        chunkFileNames: 'assets/[name].js',
        assetFileNames: 'assets/[name].[ext]',
      },
    },
  },
});
