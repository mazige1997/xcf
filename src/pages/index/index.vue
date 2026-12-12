<template>
    <view class="page">
        <u-navbar :is-back="false" title="下厨房 · 推荐">
            <template #right>
                <view class="nav-right">
                    <u-tag :text="engineLabel" size="mini" type="success" mode="plain"></u-tag>
                    <u-icon name="setting" size="21" @click="goSettings"></u-icon>
                </view>
            </template>
        </u-navbar>

        <view class="filter">
            <u-search
                v-model="keyword"
                placeholder="筛选当前列表（标题 / 作者）"
                :show-action="false"
                @change="applyFilter"
            ></u-search>
            <u-tabs
                :list="tabs"
                :current="tabIndex"
                :is-scroll="false"
                bar-width="48"
                @change="onTabChange"
            ></u-tabs>
        </view>

        <view v-if="loading && !flowList.length" class="loading-box">
            <u-loading mode="circle" :size="52"></u-loading>
            <u-text text="正在加载推荐流…" type="info" size="14"></u-text>
        </view>

        <u-empty
            v-else-if="!flowList.length && !loading"
            mode="data"
            text="暂无推荐内容"
        ></u-empty>

        <u-waterfall v-else v-model="flowList" ref="waterfallRef">
            <template v-slot:left="{ leftList }">
                <view
                    class="card"
                    v-for="item in leftList"
                    :key="item.identification || item.recipe_id"
                    @click="openDetail(item)"
                >
                    <u-image
                        :src="item.image && item.image.url"
                        width="100%"
                        height="330rpx"
                        mode="aspectFill"
                        border-radius="12"
                    ></u-image>
                    <view class="card-body">
                        <u-text
                            :text="item.title_1st || '未命名食谱'"
                            bold
                            size="15"
                            lines="2"
                        ></u-text>
                        <view class="meta">
                            <u-image
                                v-if="item.author && item.author.image_url"
                                :src="item.author.image_url"
                                width="34rpx"
                                height="34rpx"
                                shape="circle"
                            ></u-image>
                            <u-text
                                :text="(item.author && item.author.name) || '下厨房用户'"
                                type="info"
                                size="12"
                                custom-style="flex:1;margin-left:8rpx"
                            ></u-text>
                            <u-tag
                                v-if="item.is_video_recipe"
                                text="视频"
                                type="success"
                                size="mini"
                            ></u-tag>
                        </view>
                    </view>
                </view>
            </template>
            <template v-slot:right="{ rightList }">
                <view
                    class="card"
                    v-for="item in rightList"
                    :key="item.identification || item.recipe_id"
                    @click="openDetail(item)"
                >
                    <u-image
                        :src="item.image && item.image.url"
                        width="100%"
                        height="330rpx"
                        mode="aspectFill"
                        border-radius="12"
                    ></u-image>
                    <view class="card-body">
                        <u-text
                            :text="item.title_1st || '未命名食谱'"
                            bold
                            size="15"
                            lines="2"
                        ></u-text>
                        <view class="meta">
                            <u-image
                                v-if="item.author && item.author.image_url"
                                :src="item.author.image_url"
                                width="34rpx"
                                height="34rpx"
                                shape="circle"
                            ></u-image>
                            <u-text
                                :text="(item.author && item.author.name) || '下厨房用户'"
                                type="info"
                                size="12"
                                custom-style="flex:1;margin-left:8rpx"
                            ></u-text>
                            <u-tag
                                v-if="item.is_video_recipe"
                                text="视频"
                                type="success"
                                size="mini"
                            ></u-tag>
                        </view>
                    </view>
                </view>
            </template>
        </u-waterfall>

        <u-loadmore
            v-if="flowList.length"
            :status="loadStatus"
            @loadmore="loadMore"
        ></u-loadmore>
        <u-safe-bottom></u-safe-bottom>
    </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app';
import { fetchRecommend, getEngineVersion } from '@/api/xcf';
import type { RecommendItem } from '@/types/xcf';

const tabs = [{ name: '全部' }, { name: '视频' }];
const tabIndex = ref(0);
const keyword = ref('');
const allItems = ref<RecommendItem[]>([]);
const flowList = ref<RecommendItem[]>([]);
const cursor = ref('');
const hasMore = ref(false);
const loading = ref(false);
const loadStatus = ref<'loadmore' | 'loading' | 'nomore'>('loadmore');
const waterfallRef = ref<any>(null);
const engineLabel = ref(`Rust · ${getEngineVersion()}`);

const filtered = computed(() => {
    let list = allItems.value;
    if (tabIndex.value === 1) {
        list = list.filter((i) => i.is_video_recipe);
    }
    const kw = keyword.value.trim().toLowerCase();
    if (kw) {
        list = list.filter((i) => {
            const title = (i.title_1st || '').toLowerCase();
            const author = ((i.author && i.author.name) || '').toLowerCase();
            return title.includes(kw) || author.includes(kw);
        });
    }
    return list;
});

function syncFlow() {
    flowList.value = [];
    waterfallRef.value?.clear?.();
    setTimeout(() => {
        flowList.value = filtered.value.slice();
    }, 0);
}

function applyFilter() {
    syncFlow();
}

function onTabChange(index: number) {
    tabIndex.value = index;
    syncFlow();
}

function toast(message: string) {
    (uni as any).$u?.toast?.(message);
}

async function load(reset: boolean) {
    if (loading.value) return;
    if (!reset && !hasMore.value) return;
    loading.value = true;
    loadStatus.value = 'loading';
    try {
        const res = await fetchRecommend(reset ? '' : cursor.value, 20);
        if (res.status !== 'ok') {
            throw new Error(res.message || res.status);
        }
        const items = res.items || [];
        allItems.value = reset ? items : allItems.value.concat(items);
        cursor.value = res.cursor_next || '';
        hasMore.value = !!res.has_more;
        syncFlow();
        loadStatus.value = hasMore.value ? 'loadmore' : 'nomore';
    } catch (e: any) {
        loadStatus.value = 'loadmore';
        toast(`加载失败：${e.message || e}`);
    } finally {
        loading.value = false;
        uni.stopPullDownRefresh();
    }
}

function loadMore() {
    load(false);
}

function goSettings() {
    uni.navigateTo({ url: '/pages/settings/settings' });
}

function openDetail(item: RecommendItem) {
    if (!item.recipe_id) {
        toast('无法解析食谱 ID');
        return;
    }
    uni.navigateTo({
        url: `/pages/detail/detail?id=${item.recipe_id}&title=${encodeURIComponent(item.title_1st || '')}`
    });
}

onLoad(() => load(true));
onReachBottom(() => load(false));
onPullDownRefresh(() => load(true));
</script>

<style lang="scss" scoped>
.page {
    min-height: 100vh;
    background: var(--u-bg-color);
    padding-top: 88rpx;
}
.nav-right {
    display: flex;
    align-items: center;
    gap: 16rpx;
}
.filter {
    padding: 16rpx 24rpx 8rpx;
    background: var(--u-bg-white);
}
.loading-box {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 16rpx;
    padding: 120rpx 0;
}
.card {
    margin: 16rpx 24rpx;
    background: var(--u-bg-white);
    border-radius: 16rpx;
    overflow: hidden;
}
.card-body {
    padding: 16rpx;
}
.meta {
    display: flex;
    align-items: center;
    margin-top: 12rpx;
}
</style>
