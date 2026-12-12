import { createSSRApp } from 'vue';
import App from './App.vue';
import themes from './uview-pro.theme';
import uViewPro from './uni_modules/uview-pro';

export function createApp() {
    const app = createSSRApp(App);
    app.use(uViewPro, {
        theme: {
            themes,
            defaultTheme: 'green',
            defaultDarkMode: 'auto',
            isForce: false
        },
        locale: {
            locales: [{ name: 'zh-CN' }, { name: 'en-US' }],
            defaultLocale: 'zh-CN'
        },
        debugMode: false
    });
    return { app };
}
