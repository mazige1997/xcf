import sampleJson from '../static/recommend_sample.json';
import type {
  DetailResult,
  RecommendItem,
  RecommendResult,
} from '../types/xcf';

const sample = sampleJson as unknown as RecommendResult;

/** 原生模块是否可用（在 LynxView 壳里恒为 true，DevTool/浏览器预览为 false） */
function hasNative(): boolean {
  return typeof NativeModules !== 'undefined' && !!NativeModules.XcfModule;
}

function normalizeResult(parsed: any): any {
  if (!parsed || (parsed.status !== 'ok' && parsed.status !== undefined)) {
    const message =
      parsed?.message || parsed?.raw?.__error__ || parsed?.status || 'unknown error';
    throw new Error(String(message));
  }
  return parsed;
}

function uuidUpper(): string {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = Math.floor(Math.random() * 16);
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  }).toUpperCase();
}

/** 构造逆向所需的请求头（原生 httpGet 会合并这些头） */
export function requestHeaders(): Record<string, string> {
  return {
    'X-XCF-PDID': uuidUpper(),
    'X-XCF-NETWORK': '2',
    carrier: 'UNKNOWN',
    'User-Agent': 'okhttp/4.9.3',
  };
}

/** 预览模式：直接返回逆向落盘的样例数据，不触发网络签名 */
function previewRecommend(cursor: string): RecommendResult {
  if (cursor) {
    return { status: 'ok', count: 0, items: [], cursor_next: '', has_more: false };
  }
  return sample;
}

function previewDetail(recipeId: string): DetailResult {
  const item: RecommendItem | undefined = (sample.items || []).find(
    (i) => i.recipe_id === recipeId,
  );
  if (!item) {
    return { status: 'error', message: '样例数据中未找到该食谱' };
  }
  return {
    status: 'ok',
    recipe_id: item.recipe_id,
    title: item.title_1st,
    desc: '预览模式不请求真实视频地址；在 LynxView 壳中由 Rust 引擎拉取详情。',
    author: { name: item.author?.name },
    cover_image: item.image?.url,
  };
}

/**
 * 推荐流：原生壳走 Rust 签名 + 解析；无原生模块时走样例预览。
 * 原生访问必须在后台线程，调用方应位于 useEffect / 事件回调中。
 */
export async function fetchRecommend(
  cursor: string = '',
  size: number = 20,
): Promise<RecommendResult> {
  'background only';
  if (!hasNative()) return previewRecommend(cursor);
  const mod = NativeModules.XcfModule;
  const url = mod.recommendUrl(cursor, size);
  const raw = mod.httpGet(url);
  return normalizeResult(JSON.parse(mod.parseRecommend(raw))) as RecommendResult;
}

/** 食谱详情：视频食谱二次请求取真实 MP4 地址 */
export async function fetchDetail(recipeId: string): Promise<DetailResult> {
  'background only';
  if (!hasNative()) return previewDetail(recipeId);
  const mod = NativeModules.XcfModule;
  const url = mod.detailUrl(recipeId);
  const raw = mod.httpGet(url);
  return normalizeResult(JSON.parse(mod.parseDetail(raw))) as DetailResult;
}

/** Rust 引擎版本；非原生壳返回预览标记 */
export function getEngineVersion(): string {
  if (!hasNative()) return 'preview-mode';
  return NativeModules.XcfModule.engineVersion();
}
