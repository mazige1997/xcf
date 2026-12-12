import type { DetailResult, RecommendItem, RecommendResult } from '@/types/xcf';

// #ifdef APP-ANDROID
import {
    recommendUrl,
    detailUrl,
    parseRecommend as rustParseRecommend,
    parseDetail as rustParseDetail,
    engineVersion
} from '@/uni_modules/xcf-rust';
// #endif

const PREVIEW_URL = '/static/recommend_sample.json';

// #ifdef H5
/** WebView 原生壳注入的桥接对象；普通浏览器里不存在 */
function getBridge(): any {
    const w = window as any;
    if (!w.XcfNative) return null;
    if (!w.__xcfResolve) {
        w.__xcfPending = {};
        w.__xcfResolve = (id: string, raw: string) => {
            const cb = w.__xcfPending?.[id];
            if (cb) {
                delete w.__xcfPending[id];
                cb(raw);
            }
        };
    }
    return w.XcfNative;
}

/** 异步调用原生 GET，避免在主线程阻塞 */
function nativeHttpGet(bridge: any, url: string): Promise<string> {
    return new Promise((resolve) => {
        const w = window as any;
        const id = `cb_${Date.now()}_${Math.random().toString(36).slice(2)}`;
        w.__xcfPending[id] = resolve;
        bridge.httpGetAsync(url, id);
    });
}
// #endif

function normalizeResult(parsed: any): any {
    if (!parsed || parsed.status !== 'ok') {
        const message = parsed?.message || parsed?.raw?.__error__ || parsed?.status || 'unknown error';
        throw new Error(String(message));
    }
    return parsed;
}

function uuidUpper(): string {
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'
        .replace(/[xy]/g, (c) => {
            const r = Math.floor(Math.random() * 16);
            const v = c === 'x' ? r : (r & 0x3) | 0x8;
            return v.toString(16);
        })
        .toUpperCase();
}

function headers(): Record<string, string> {
    return {
        'X-XCF-PDID': uuidUpper(),
        'X-XCF-NETWORK': '2',
        carrier: 'UNKNOWN',
        'User-Agent': 'okhttp/4.9.3'
    };
}

function requestJson(url: string): Promise<any> {
    return new Promise((resolve, reject) => {
        uni.request({
            url,
            method: 'GET',
            dataType: 'json',
            header: headers(),
            success: (res: any) => {
                if (res.statusCode !== 200) {
                    reject(new Error(`HTTP ${res.statusCode}`));
                    return;
                }
                resolve(res.data);
            },
            fail: (err: any) => reject(new Error(err.errMsg || 'network error'))
        });
    });
}

function loadPreview(): Promise<any> {
    return new Promise((resolve, reject) => {
        uni.request({
            url: PREVIEW_URL,
            dataType: 'json',
            success: (res: any) => resolve(res.data),
            fail: (err: any) => reject(new Error(err.errMsg || 'preview load failed'))
        });
    });
}

/** 非 App-Android 端的预览数据：直接读取逆向落盘的样例，不触发网络签名 */
async function previewRecommend(cursor: string): Promise<RecommendResult> {
    if (cursor) return { status: 'ok', count: 0, items: [], cursor_next: '', has_more: false };
    const sample = (await loadPreview()) as RecommendResult;
    return sample && sample.status === 'ok'
        ? sample
        : { status: 'error', message: '样例数据不可用' };
}

async function previewDetail(recipeId: string): Promise<DetailResult> {
    const sample = (await loadPreview()) as RecommendResult;
    const item: RecommendItem | undefined = (sample.items || []).find(
        (i) => i.recipe_id === recipeId
    );
    if (!item) return { status: 'error', message: '样例数据中未找到该食谱' };
    return {
        status: 'ok',
        recipe_id: item.recipe_id,
        title: item.title_1st,
        desc: '预览模式不请求真实视频地址；在 App-Android 端由 Rust 引擎拉取详情。',
        author: item.author,
        cover_image: item.image?.url
    };
}

/** 推荐流：App-Android 走 Rust 签名 + 解析，其他端走样例预览 */
export async function fetchRecommend(cursor: string = '', size: number = 20): Promise<RecommendResult> {
    // #ifdef APP-ANDROID
    const url = recommendUrl(cursor, size);
    const raw = await requestJson(url);
    return normalizeResult(JSON.parse(rustParseRecommend(JSON.stringify(raw)))) as RecommendResult;
    // #endif
    // #ifdef H5
    const bridge = getBridge();
    if (bridge) {
        const url = bridge.recommendUrl(cursor, size);
        const raw = await nativeHttpGet(bridge, url);
        return normalizeResult(JSON.parse(bridge.parseRecommend(raw))) as RecommendResult;
    }
    // #endif
    // #ifndef APP-ANDROID
    return previewRecommend(cursor);
    // #endif
}

/** 食谱详情：视频食谱二次请求取真实 MP4 地址 */
export async function fetchDetail(recipeId: string): Promise<DetailResult> {
    // #ifdef APP-ANDROID
    const url = detailUrl(recipeId);
    const raw = await requestJson(url);
    return normalizeResult(JSON.parse(rustParseDetail(JSON.stringify(raw)))) as DetailResult;
    // #endif
    // #ifdef H5
    const bridge = getBridge();
    if (bridge) {
        const url = bridge.detailUrl(recipeId);
        const raw = await nativeHttpGet(bridge, url);
        return normalizeResult(JSON.parse(bridge.parseDetail(raw))) as DetailResult;
    }
    // #endif
    // #ifndef APP-ANDROID
    return previewDetail(recipeId);
    // #endif
}

/** Rust 引擎自检；非 Android 端返回预览标记 */
export function getEngineVersion(): string {
    // #ifdef APP-ANDROID
    return engineVersion();
    // #endif
    // #ifdef H5
    const bridge = getBridge();
    if (bridge) return `native · ${bridge.engineVersion()}`;
    // #endif
    // #ifndef APP-ANDROID
    return 'preview-mode';
    // #endif
}
