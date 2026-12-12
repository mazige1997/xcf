import { defineConfig } from 'vite';
import Uni from '@dcloudio/vite-plugin-uni';
import path from 'path';
import { UniRoot } from './src/uni_modules/uview-pro/plugins';

export default defineConfig({
    // WebView 壳把 H5 放在 assets/h5/ 下，资源必须用相对路径解析
    base: './',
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
