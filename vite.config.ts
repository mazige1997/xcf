import { defineConfig } from 'vite';
import Uni from '@dcloudio/vite-plugin-uni';
import path from 'path';
import { UniRoot } from './src/uni_modules/uview-pro/plugins';

export default defineConfig({
    plugins: [UniRoot(), Uni()],
    resolve: {
        alias: {
            '@': path.join(process.cwd(), './src'),
            'uview-pro': path.join(process.cwd(), './src/uni_modules/uview-pro'),
            'uview-pro/': path.join(process.cwd(), './src/uni_modules/uview-pro/')
        }
    },
    optimizeDeps: {
        exclude: ['vue-i18n']
    },
    server: {
        port: 5174,
        fs: {
            allow: ['..']
        }
    }
});
