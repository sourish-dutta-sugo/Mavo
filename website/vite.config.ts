import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { fileURLToPath } from 'node:url';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    host: '0.0.0.0',
    fs: {
      allow: [
        fileURLToPath(
          new URL('../app/src/main/assets/changelog.json', import.meta.url)
        ),
      ],
    },
  },
});
