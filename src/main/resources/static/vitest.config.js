// src/main/resources/static/vitest.config.js
import { defineConfig } from 'vitest/config';

export default defineConfig({
    test: {
        // 최상단으로 거슬러 올라가 환경을 오염시키는 것을 방지
        root: __dirname,
        include: ['**/test/**/*.test.js'],
    },
});
