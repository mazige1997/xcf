<script setup lang="ts">
// uView Pro 的 UniRoot 插件要求的应用根包装：
// 在这里挂载全局配置提供者与全局弹层，页面内可直接用 $u.toast()
</script>

<template>
    <u-config-provider>
        <slot />
        <u-toast global></u-toast>
        <u-modal global></u-modal>
    </u-config-provider>
</template>

<style lang="scss"></style>
