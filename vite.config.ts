import { resolve } from 'node:path';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  build: {
    outDir: resolve(__dirname, 'src/main/resources/static/react'),
    emptyOutDir: true,
    assetsDir: '',
    cssCodeSplit: true,
    rollupOptions: {
      input: {
        workspace: resolve(__dirname, 'src/main/frontend/workspace.tsx'),
        'workspace-select': resolve(__dirname, 'src/main/frontend/workspace-select.tsx'),
      },
      output: {
        entryFileNames: '[name].js',
        chunkFileNames: 'chunks/[name].js',
        assetFileNames: '[name][extname]',
      },
    },
  },
});
