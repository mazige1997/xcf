import { useCallback, useEffect, useState } from '@lynx-js/react';

import './App.css';
import { HomePage } from './components/HomePage.js';
import { DetailPage } from './components/DetailPage.js';
import { SettingsPage } from './components/SettingsPage.js';
import { getEngineVersion } from './api/xcf.js';
import type { RecommendItem } from './types/xcf';

type Route =
  | { name: 'home' }
  | { name: 'detail'; id: string; title: string; cover: string }
  | { name: 'settings' };

export function App() {
  const [route, setRoute] = useState<Route>({ name: 'home' });
  const [dark, setDark] = useState(false);
  const [engine] = useState(() => getEngineVersion());

  useEffect(() => {
    console.info(`XCF Lynx App ready · engine=${engine}`);
  }, []);

  const openDetail = useCallback((item: RecommendItem) => {
    if (!item.recipe_id) return;
    setRoute({
      name: 'detail',
      id: item.recipe_id as string,
      title: item.title_1st || '食谱详情',
      cover: item.image?.url || '',
    });
  }, []);

  const goSettings = useCallback(() => setRoute({ name: 'settings' }), []);
  const goHome = useCallback(() => setRoute({ name: 'home' }), []);

  if (route.name === 'detail') {
    return (
      <DetailPage
        id={route.id}
        title={route.title}
        cover={route.cover}
        dark={dark}
        onBack={goHome}
      />
    );
  }

  if (route.name === 'settings') {
    return (
      <SettingsPage
        dark={dark}
        engine={engine}
        onToggleDark={() => setDark((v) => !v)}
        onBack={goHome}
      />
    );
  }

  return (
    <HomePage dark={dark} onOpenDetail={openDetail} onOpenSettings={goSettings} />
  );
}
