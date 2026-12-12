<template>
    <view class="page">
        <u-navbar title="设置"></u-navbar>

        <u-cell-group>
            <u-cell-item
                title="主题"
                :value="themeLabel"
                :arrow="true"
                @click="showThemeSheet = true"
            ></u-cell-item>
            <u-cell-item
                title="深色模式"
                :value="darkLabel"
                :arrow="true"
                @click="showDarkSheet = true"
            ></u-cell-item>
            <u-cell-item
                title="组件语言"
                :value="localeLabel"
                :arrow="true"
                @click="showLocaleSheet = true"
            ></u-cell-item>
            <u-cell-item title="Rust 引擎版本" :value="engineVersion" :arrow="false"></u-cell-item>
            <u-cell-item title="数据来源" value="xcf_recommend.py 逆向还原" :arrow="false"></u-cell-item>
        </u-cell-group>

        <u-action-sheet
            v-model="showThemeSheet"
            :list="themeActions"
            cancel-text="取消"
            @click="onThemeSelect"
        ></u-action-sheet>
        <u-action-sheet
            v-model="showDarkSheet"
            :list="darkActions"
            cancel-text="取消"
            @click="onDarkSelect"
        ></u-action-sheet>
        <u-action-sheet
            v-model="showLocaleSheet"
            :list="localeActions"
            cancel-text="取消"
            @click="onLocaleSelect"
        ></u-action-sheet>

        <u-safe-bottom></u-safe-bottom>
    </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { useTheme, useLocale } from 'uview-pro';
import { getEngineVersion } from '@/api/xcf';

const { currentTheme, getAvailableThemes, setTheme, getDarkMode, setDarkMode } = useTheme();
const { currentLocale, getLocales, setLocale } = useLocale();

const showThemeSheet = ref(false);
const showDarkSheet = ref(false);
const showLocaleSheet = ref(false);
const engineVersion = ref(getEngineVersion());

const darkModes = [
    { name: 'auto', label: '跟随系统' },
    { name: 'light', label: '浅色' },
    { name: 'dark', label: '深色' }
];

const themes = computed<any[]>(() => {
    const list = getAvailableThemes() as any[];
    return Array.isArray(list) && list.length ? list : [{ name: 'green', label: '清翠绿' }];
});
const locales = computed<any[]>(() => {
    const list = getLocales() as any[];
    return Array.isArray(list) && list.length ? list : [{ name: 'zh-CN' }];
});

const themeLabel = computed(() => {
    const found = themes.value.find((t) => t.name === currentTheme.value?.name);
    return found?.label || currentTheme.value?.name || '默认';
});
const darkLabel = computed(() => {
    const mode = getDarkMode();
    return darkModes.find((d) => d.name === mode)?.label || '跟随系统';
});
const localeLabel = computed(() => currentLocale.value?.name || 'zh-CN');

const themeActions = computed(() => themes.value.map((t) => ({ text: t.label || t.name })));
const darkActions = darkModes.map((d) => ({ text: d.label }));
const localeActions = computed(() => locales.value.map((l) => ({ text: l.label || l.name })));

function onThemeSelect(index: number) {
    const target = themes.value[index];
    if (target) setTheme(target.name);
}

function onDarkSelect(index: number) {
    const target = darkModes[index];
    if (target) setDarkMode(target.name as 'auto' | 'light' | 'dark');
}

function onLocaleSelect(index: number) {
    const target = locales.value[index];
    if (!target) return;
    setLocale(target.name);
    // #ifdef APP-PLUS
    // @ts-ignore
    if (typeof uni.setLocale === 'function') uni.setLocale(target.name.replace('-', '_'));
    // #endif
}
</script>

<style lang="scss" scoped>
.page {
    min-height: 100vh;
    background: var(--u-bg-color);
    padding-top: 88rpx;
}
</style>
