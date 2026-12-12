import { useCallback, useState } from '@lynx-js/react';

import './SettingsPage.css';

interface SettingsPageProps {
  dark: boolean;
  engine: string;
  onToggleDark: () => void;
  onBack: () => void;
}

interface ActionItem {
  label: string;
  value: string;
  onTap?: () => void;
}

export function SettingsPage({
  dark,
  engine,
  onToggleDark,
  onBack,
}: SettingsPageProps) {
  const [sheet, setSheet] = useState<string | null>(null);

  const rows: ActionItem[] = [
    {
      label: '深色模式',
      value: dark ? '已开启' : '已关闭',
      onTap: onToggleDark,
    },
    {
      label: '数据来源',
      value: 'xcf_recommend.py 逆向还原',
    },
    {
      label: '渲染引擎',
      value: 'Lynx (原生渲染)',
    },
    {
      label: 'Rust 引擎版本',
      value: engine,
    },
  ];

  const closeSheet = useCallback(() => setSheet(null), []);

  return (
    <view className={dark ? 'page page--dark' : 'page page--light'}>
      <view className="navbar">
        <view className="navbar-left" bindtap={onBack}>
          <text className="back">‹</text>
          <text className="navbar-title navbar-title--sub">返回</text>
        </view>
        <text className="navbar-title">设置</text>
        <view className="navbar-spacer" />
      </view>

      <scroll-view className="settings" scroll-y="true">
        <view className={dark ? 'group group--dark' : 'group'}>
          {rows.map((row) => (
            <view
              key={row.label}
              className="row"
              bindtap={row.onTap ? row.onTap : undefined}
            >
              <text className={dark ? 'row-label row-label--dark' : 'row-label'}>
                {row.label}
              </text>
              <text className={dark ? 'row-value row-value--dark' : 'row-value'}>
                {row.value}
              </text>
            </view>
          ))}
        </view>

        <view className="about">
          <text className="about-text">
            UI 由 Lynx 原生渲染（ReactLynx），核心签名与解析由 Rust 实现。
          </text>
        </view>
      </scroll-view>

      {sheet ? (
        <view className="sheet-mask" bindtap={closeSheet}>
          <view className="sheet" catchtap={() => {}}>
            <text className="sheet-title">设置</text>
            <text className="sheet-done" bindtap={closeSheet}>关闭</text>
          </view>
        </view>
      ) : null}
    </view>
  );
}
