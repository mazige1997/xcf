export interface XcfImage {
    url_pattern?: string;
    url?: string;
    ident?: string;
}

export interface XcfAuthor {
    name?: string;
    user_id?: string;
    url?: string;
    image_url?: string;
    id?: string | number;
}

export interface RecommendItem {
    identification?: string;
    title_1st?: string;
    title_2nd?: string;
    title_3rd?: string;
    label?: string;
    url?: string;
    is_video_recipe?: boolean;
    n_collects?: string | number;
    image?: XcfImage;
    author?: XcfAuthor;
    recipe_id?: string;
}

export interface RecommendResult {
    status: string;
    count?: number;
    video_count?: number;
    items?: RecommendItem[];
    cursor_next?: string;
    has_more?: boolean;
    message?: string;
}

export interface DetailResult {
    status: string;
    recipe_id?: string | number;
    title?: string;
    desc?: string;
    author?: XcfAuthor;
    cover_image?: string;
    video_url?: string;
    video_url_alt?: string;
    video_ident?: string;
    video_width?: number;
    video_height?: number;
    video_duration?: number;
    message?: string;
}
