<script setup lang="ts">
import { onLaunch, onThemeChange } from '@dcloudio/uni-app';

onLaunch(() => {
    console.log('[xcf] app launch');
});

onThemeChange((res) => {
    console.log('[xcf] system theme changed', res);
});
</script>

<style lang="scss">
@import '@/uni_modules/uview-pro/index.scss';
</style>
