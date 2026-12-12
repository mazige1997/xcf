import { useCallback, useEffect, useMemo, useState } from '@lynx-js/react';

import './DetailPage.css';
import { fetchDetail } from '../api/xcf.js';
import type { DetailResult } from '../types/xcf';

interface DetailPageProps {
  id: string;
  title: string;
  cover: string;
  dark: boolean;
  onBack: () => void;
}

export function DetailPage({ id, title, cover, dark, onBack }: DetailPageProps) {
  const [detail, setDetail] = useState<DetailResult | null>(null);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    let alive = true;
    void fetchDetail(id)
      .then((res) => {
        if (alive) setDetail(res);
      })
      .catch((e) => {
        if (alive) setDetail({ status: 'error', message: e?.message || String(e) });
      })
      .finally(() => {
        if (alive) setLoading(false);
      });
    return () => {
      alive = false;
    };
  }, [id]);

  const videoUrl = useMemo(() => {
    if (!detail) return '';
    return detail.video_url || detail.video_url_alt || '';
  }, [detail]);

  const onCopy = useCallback(() => {
    'background only';
    if (!videoUrl) return;
    // 通过 Lynx 原生模块写入剪贴板（若不可用则仅提示）
    try {
      const nm = (NativeModules as any).XcfModule;
      if (nm && typeof nm.copyText === 'function') nm.copyText(videoUrl);
    } catch (_) {
      // ignore
    }
    setCopied(true);
  }, [videoUrl]);

  const ok = detail?.status === 'ok' || detail?.status === undefined;

  return (
    <view className={dark ? 'page page--dark' : 'page page--light'}>
      <view className="navbar">
        <view className="navbar-left" bindtap={onBack}>
          <text className="back">‹</text>
          <text className="navbar-title navbar-title--sub">返回</text>
        </view>
        <text className="navbar-title">{title || '食谱详情'}</text>
        <view className="navbar-spacer" />
      </view>

      <scroll-view className="content" scroll-y="true">
        {loading ? (
          <view className="notice">
            <text className="notice-text">正在解析食谱详情…</text>
          </view>
        ) : null}

        {!loading && !ok ? (
          <view className="notice">
            <text className="notice-text">详情加载失败：{detail?.message || '未知错误'}</text>
          </view>
        ) : null}

        {!loading && ok ? (
          <view className="detail">
            {detail?.cover_image || cover ? (
              <image
                className="detail-cover"
                src={detail?.cover_image || cover}
                mode="aspectFill"
              />
            ) : null}

            <view className={dark ? 'detail-head detail-head--dark' : 'detail-head'}>
              <text className={dark ? 'detail-title detail-title--dark' : 'detail-title'}>
                {detail?.title || title || '未命名食谱'}
              </text>
              <view className="detail-badges">
                {detail?.video_duration ? (
                  <text className="detail-meta">时长 {String(detail.video_duration)}s</text>
                ) : null}
              </view>
            </view>

            {videoUrl ? (
              <view className="player-box">
                <text className="player-label">视频地址（Rust 引擎解析）</text>
                <text className="player-url">{videoUrl}</text>
                <view className="copy-btn" bindtap={onCopy}>
                  <text className="copy-btn-text">{copied ? '已复制' : '复制视频地址'}</text>
                </view>
              </view>
            ) : null}

            <view className={dark ? 'info-group info-group--dark' : 'info-group'}>
              <view className="info-row">
                <text className="info-label">作者</text>
                <text className="info-value">{detail?.author?.name || '未知'}</text>
              </view>
              <view className="info-row">
                <text className="info-label">食谱 ID</text>
                <text className="info-value">{String(detail?.recipe_id || id)}</text>
              </view>
              {detail?.video_width && detail?.video_height ? (
                <view className="info-row">
                  <text className="info-label">分辨率</text>
                  <text className="info-value">
                    {detail.video_width} × {detail.video_height}
                  </text>
                </view>
              ) : null}
              <view className="info-row info-row--desc">
                <text className="info-label">简介</text>
                <text className="info-value">{detail?.desc || '暂无简介'}</text>
              </view>
            </view>

            <view className="footer">
              <text className="footer-text">由 Rust 引擎签名并解析 · Lynx 原生渲染</text>
            </view>
          </view>
        ) : null}
      </scroll-view>
    </view>
  );
}
