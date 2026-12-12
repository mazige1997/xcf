export interface Author {
  name?: string;
  user_id?: string | number;
  url?: string;
  image_url?: string | null;
}

export interface RecommendImage {
  url?: string | null;
  url_pattern?: string | null;
  ident?: string | null;
}

export interface RecommendItem {
  identification?: string;
  title_1st?: string;
  title_2nd?: string;
  title_3rd?: string;
  label?: string;
  url?: string;
  is_video_recipe?: boolean;
  n_collects?: number | string | null;
  image?: RecommendImage;
  author?: Author;
  recipe_id?: string | null;
}

export interface RecommendResult {
  status: string;
  count?: number;
  video_count?: number;
  items: RecommendItem[];
  cursor_next?: string;
  has_more?: boolean;
  message?: string;
  raw?: unknown;
}

export interface DetailResult {
  status?: string;
  recipe_id?: string | number | null;
  title?: string | null;
  desc?: string | null;
  author?: Author & { id?: string | number | null };
  cover_image?: string | null;
  video_url?: string | null;
  video_ident?: string | null;
  video_width?: number | null;
  video_height?: number | null;
  video_duration?: number | null;
  video_url_alt?: string | null;
  message?: string;
}

/** 从 src/static 打包进 bundle 的逆向样例（预览/无网络时使用） */
export interface SampleBundle {
  recommend: RecommendResult;
}
