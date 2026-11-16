import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
    rollupOptions: {
      input: {
        landing: 'src/entries/landing.entry.js',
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
