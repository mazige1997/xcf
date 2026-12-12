<template>
    <view class="page">
        <u-navbar :title="navTitle" back-icon-color="var(--u-main-color)"></u-navbar>

        <view v-if="loading" class="loading-box">
            <u-loading mode="circle" :size="52"></u-loading>
            <u-text text="正在解析食谱详情…" type="info" size="14"></u-text>
        </view>

        <u-empty
            v-else-if="!detail || detail.status !== 'ok'"
            mode="data"
            text="详情加载失败"
        ></u-empty>

        <view v-else class="content">
            <u-image
                :src="detail.cover_image || cover"
                width="100%"
                height="420rpx"
                mode="aspectFill"
                border-radius="16"
            ></u-image>

            <view class="head">
                <u-text :text="detail.title || '未命名食谱'" bold size="20" lines="2"></u-text>
                <view class="head-meta">
                    <u-tag text="视频食谱" type="success" size="mini"></u-tag>
                    <u-text
                        v-if="detail.video_duration"
                        :text="`时长 ${detail.video_duration}s`"
                        type="info"
                        size="13"
                    ></u-text>
                </view>
            </view>

            <!-- uView Pro 没有独立的 video 组件，播放区域使用平台原生 video，
                 其余所有界面元素均由 uView Pro 组件构成。 -->
            <view v-if="videoUrl" class="player">
                <video
                    class="native-video"
                    :src="videoUrl"
                    :poster="detail.cover_image || cover"
                    controls
                    playsinline
                ></video>
            </view>

            <u-cell-group>
                <u-cell-item title="作者" :value="detail.author && detail.author.name || '未知'"></u-cell-item>
                <u-cell-item title="食谱 ID" :value="String(detail.recipe_id || recipeId)"></u-cell-item>
                <u-cell-item
                    v-if="detail.video_width && detail.video_height"
                    title="视频分辨率"
                    :value="`${detail.video_width} × ${detail.video_height}`"
                ></u-cell-item>
                <u-cell-item title="简介" :label="detail.desc || '暂无简介'"></u-cell-item>
            </u-cell-group>

            <u-button
                type="primary"
                plain
                :custom-style="{ margin: '24rpx 24rpx 0' }"
                @click="copyVideoUrl"
            >
                复制视频地址
            </u-button>
            <u-text
                v-if="videoUrl"
                :text="videoUrl"
                type="info"
                size="11"
                lines="2"
                custom-style="padding:16rpx 24rpx;word-break:break-all"
            ></u-text>

            <u-divider text="由 Rust 引擎解析"></u-divider>
            <u-safe-bottom></u-safe-bottom>
        </view>
    </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { fetchDetail } from '@/api/xcf';
import type { DetailResult } from '@/types/xcf';

const recipeId = ref('');
const navTitle = ref('食谱详情');
const cover = ref('');
const detail = ref<DetailResult | null>(null);
const loading = ref(true);

const videoUrl = computed(() => {
    if (!detail.value) return '';
    return detail.value.video_url || detail.value.video_url_alt || '';
});

function toast(message: string) {
    (uni as any).$u?.toast?.(message);
}

function copyVideoUrl() {
    if (!videoUrl.value) {
        toast('当前没有可播放的视频地址');
        return;
    }
    uni.setClipboardData({
        data: videoUrl.value,
        success: () => toast('视频地址已复制')
    });
}

onLoad((options: any) => {
    recipeId.value = options?.id || '';
    navTitle.value = options?.title ? decodeURIComponent(options.title) : '食谱详情';
    cover.value = options?.cover ? decodeURIComponent(options.cover) : '';
    if (!recipeId.value) {
        loading.value = false;
        return;
    }
    fetchDetail(recipeId.value)
        .then((res) => {
            detail.value = res;
        })
        .catch((e) => {
            detail.value = { status: 'error', message: e.message || String(e) };
            toast(`详情加载失败：${e.message || e}`);
        })
        .finally(() => {
            loading.value = false;
        });
});
</script>

<style lang="scss" scoped>
.page {
    min-height: 100vh;
    background: var(--u-bg-color);
    padding-top: 88rpx;
}
.loading-box {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 16rpx;
    padding: 160rpx 0;
}
.content {
    padding-bottom: 40rpx;
}
.head {
    padding: 24rpx;
    background: var(--u-bg-white);
}
.head-meta {
    display: flex;
    align-items: center;
    gap: 16rpx;
    margin-top: 16rpx;
}
.player {
    margin: 0;
    background: #000000;
}
.native-video {
    width: 100%;
    height: 420rpx;
    display: block;
}
</style>
