import { useCallback, useEffect, useMemo, useState } from '@lynx-js/react';

import './HomePage.css';
import { fetchRecommend, getEngineVersion } from '../api/xcf.js';
import type { RecommendItem } from '../types/xcf';

interface HomePageProps {
  dark: boolean;
  onOpenDetail: (item: RecommendItem) => void;
  onOpenSettings: () => void;
}

type TabKey = 'all' | 'video';

export function HomePage({ dark, onOpenDetail, onOpenSettings }: HomePageProps) {
  const [allItems, setAllItems] = useState<RecommendItem[]>([]);
  const [tab, setTab] = useState<TabKey>('all');
  const [keyword, setKeyword] = useState('');
  const [cursor, setCursor] = useState('');
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [engine] = useState(() => getEngineVersion());

  const load = useCallback(
    async (reset: boolean) => {
      if (loading) return;
      if (!reset && !hasMore) return;
      setLoading(true);
      setError('');
      try {
        const res = await fetchRecommend(reset ? '' : cursor, 20);
        if (res.status !== 'ok') {
          throw new Error(res.message || res.status);
        }
        const items = res.items || [];
        setAllItems((prev) => (reset ? items : prev.concat(items)));
        setCursor(res.cursor_next || '');
        setHasMore(!!res.has_more);
      } catch (e: any) {
        setError(`加载失败：${e?.message || e}`);
      } finally {
        setLoading(false);
      }
    },
    [loading, hasMore, cursor],
  );

  useEffect(() => {
    void load(true);
  }, []);

  const onTabAll = useCallback(() => setTab('all'), []);
  const onTabVideo = useCallback(() => setTab('video'), []);
  const onKeyword = useCallback((e: any) => setKeyword(e.detail.value || ''), []);
  const onLoadMore = useCallback(() => void load(false), [load]);
  const onRefresh = useCallback(() => void load(true), [load]);

  const filtered = useMemo(() => {
    let list = allItems;
    if (tab === 'video') list = list.filter((i) => i.is_video_recipe);
    const kw = keyword.trim().toLowerCase();
    if (kw) {
      list = list.filter((i) => {
        const t = (i.title_1st || '').toLowerCase();
        const a = (i.author?.name || '').toLowerCase();
        return t.includes(kw) || a.includes(kw);
      });
    }
    return list;
  }, [allItems, tab, keyword]);

  return (
    <view className={dark ? 'page page--dark' : 'page page--light'}>
      <view className="navbar">
        <text className="navbar-title">下厨房 · 推荐</text>
        <view className="navbar-right" bindtap={onOpenSettings}>
          <text className="engine-tag">{engine}</text>
          <text className="gear">⚙</text>
        </view>
      </view>

      <scroll-view
        className="feed"
        scroll-y="true"
        bindscrolltolower={onLoadMore}
        lower-threshold={120}
      >
        <view className="filters">
          <input
            className="search"
            placeholder="筛选标题 / 作者"
            default-value={keyword}
            bindinput={onKeyword}
          />
          <view className="tabs">
            <view
              className={tab === 'all' ? 'tab tab--active' : 'tab'}
              bindtap={onTabAll}
            >
              <text className={tab === 'all' ? 'tab-text tab-text--active' : 'tab-text'}>全部</text>
            </view>
            <view
              className={tab === 'video' ? 'tab tab--active' : 'tab'}
              bindtap={onTabVideo}
            >
              <text className={tab === 'video' ? 'tab-text tab-text--active' : 'tab-text'}>视频</text>
            </view>
          </view>
        </view>

        {error ? (
          <view className="notice" bindtap={onRefresh}>
            <text className="notice-text">{error}（点击重试）</text>
          </view>
        ) : null}

        {loading && filtered.length === 0 ? (
          <view className="notice">
            <text className="notice-text">正在加载推荐流…</text>
          </view>
        ) : null}

        {!loading && filtered.length === 0 && !error ? (
          <view className="notice">
            <text className="notice-text">暂无推荐内容</text>
          </view>
        ) : null}

        <view className="waterfall">
          <view className="column">
            {filtered.map((item, idx) =>
              idx % 2 === 0 ? (
                <RecipeCard key={item.identification || item.recipe_id || idx} item={item} dark={dark} onOpen={onOpenDetail} />
              ) : null,
            )}
          </view>
          <view className="column">
            {filtered.map((item, idx) =>
              idx % 2 === 1 ? (
                <RecipeCard key={item.identification || item.recipe_id || idx} item={item} dark={dark} onOpen={onOpenDetail} />
              ) : null,
            )}
          </view>
        </view>

        {filtered.length > 0 ? (
          <view className="loadmore" bindtap={onLoadMore}>
            <text className="loadmore-text">
              {loading ? '加载中…' : hasMore ? '加载更多' : '没有更多了'}
            </text>
          </view>
        ) : null}
      </scroll-view>
    </view>
  );
}

function RecipeCard({
  item,
  dark,
  onOpen,
}: {
  item: RecommendItem;
  dark: boolean;
  onOpen: (item: RecommendItem) => void;
}) {
  const handleTap = useCallback(() => onOpen(item), [item, onOpen]);
  const title = item.title_1st || '未命名食谱';
  const author = item.author?.name || '下厨房用户';

  return (
    <view className={dark ? 'card card--dark' : 'card'} bindtap={handleTap}>
      {item.image?.url ? (
        <image className="card-image" src={item.image.url} mode="aspectFill" />
      ) : null}
      <view className="card-body">
        <text className={dark ? 'card-title card-title--dark' : 'card-title'}>{title}</text>
        <view className="card-meta">
          <text className="card-author">{author}</text>
          {item.is_video_recipe ? <text className="video-badge">视频</text> : null}
        </view>
      </view>
    </view>
  );
}
