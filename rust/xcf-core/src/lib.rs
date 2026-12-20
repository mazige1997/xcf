//! 下厨房 v8.8.93 推荐流核心逻辑（Rust 版）
//!
//! 由 E:/xcf/xcf_recommend.py 逐条还原：
//!   - api_sign = MD5(排序后 key+value 拼接 + 盐 + 证书 DER 小写 hex)
//!   - 推荐流(Volley)参数集【带 cursor】，详情(Retrofit)参数集【不带 cursor】
//!   - 响应解析：multiplex_cells / recipe.detail
//!
//! 通过 JNI 暴露给 UTS 插件 io.xcf.rust.XcfCore。

use jni::objects::{JObject, JString};
use jni::sys::{jint, jstring};
use jni::JNIEnv;
use md5::{Digest, Md5};
use serde_json::{json, Map, Value};
use std::collections::BTreeMap;
use std::sync::OnceLock;
use std::time::{SystemTime, UNIX_EPOCH};

const API_KEY: &str = "09844205d1de8adc26110817477a2b70";
const SIGN_SALT: &str = "1111794526631159597";
const BASE_URL: &str = "https://api.xiachufang.com/v2/";
const RECOMMEND_EP: &str = "homepage/paged_waterfall_recommendations.json";
const DETAIL_EP: &str = "recipe/detail.json";
const SEARCH_EP: &str = "get_recipes_by_ings.json";
const RANKING_EP: &str = "recipe/paged_by_ranking_list.json";
const ALL_RANKING_EP: &str = "recipe/all_ranking_list.json";
const CATEGORY_EP: &str = "recipe/paged_by_category.json";
const THEMES_EP: &str = "theme/list_themes_v2.json";
const VERSION_CODE: &str = "933";
const OS_VERSION: &str = "13";
const TIMEZONE: &str = "Asia/Shanghai";

/// Signature.toCharsString() = 证书 DER 字节的小写 hex（不是 latin-1）
static CERT_CHARS: OnceLock<String> = OnceLock::new();

fn cert_chars() -> &'static str {
    CERT_CHARS.get_or_init(|| {
        let der = include_bytes!("../cert/cert0.der");
        let mut s = String::with_capacity(der.len() * 2);
        for b in der.iter() {
            s.push_str(&format!("{:02x}", b));
        }
        s
    })
}

fn now_secs() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0)
}

/// 与 Python urllib.parse.urlencode(quote_plus, safe='') 等价
fn urlencode(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    for &b in input.as_bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(b as char)
            }
            b' ' => out.push('+'),
            _ => out.push_str(&format!("%{:02X}", b)),
        }
    }
    out
}

fn api_sign(params: &BTreeMap<String, String>) -> String {
    let mut raw = String::new();
    for (k, v) in params {
        raw.push_str(k);
        raw.push_str(v);
    }
    raw.push_str(SIGN_SALT);
    raw.push_str(cert_chars());

    let mut hasher = Md5::new();
    hasher.update(raw.as_bytes());
    format!("{:x}", hasher.finalize())
}

fn common_params() -> BTreeMap<String, String> {
    let mut p = BTreeMap::new();
    p.insert("api_key".to_string(), API_KEY.to_string());
    p.insert("version".to_string(), VERSION_CODE.to_string());
    p.insert("origin".to_string(), "android".to_string());
    p.insert("os_version".to_string(), OS_VERSION.to_string());
    p.insert("_ts".to_string(), now_secs().to_string());
    p.insert(
        "nonce".to_string(),
        uuid::Uuid::new_v4().to_string().to_uppercase(),
    );
    p.insert("webp".to_string(), "1".to_string());
    p.insert("timezone".to_string(), TIMEZONE.to_string());
    p
}

fn build_url(endpoint: &str, mut params: BTreeMap<String, String>) -> String {
    // 先签名，再追加 api_sign（api_sign 本身不参与签名）
    let sign = api_sign(&params);
    params.insert("api_sign".to_string(), sign);
    let query = params
        .iter()
        .map(|(k, v)| format!("{}={}", urlencode(k), urlencode(v)))
        .collect::<Vec<_>>()
        .join("&");
    format!("{}{}?{}", BASE_URL, endpoint, query)
}

/// 推荐流（Volley 路径）：cursor 必须存在并参与签名，首屏传 ""
pub fn recommend_url(cursor: &str, size: i32) -> String {
    let mut p = common_params();
    p.insert("cursor".to_string(), cursor.to_string());
    p.insert("size".to_string(), size.to_string());
    build_url(RECOMMEND_EP, p)
}

/// 食谱详情（Retrofit 路径）：绝对不能带 cursor，否则 1011
pub fn detail_url(recipe_id: &str) -> String {
    let mut p = common_params();
    p.insert("recipe_id".to_string(), recipe_id.to_string());
    p.insert("size".to_string(), "1".to_string());
    build_url(DETAIL_EP, p)
}

/// 食谱搜索：走 get_recipes_by_ings（ingredients 关键词检索），实测 2026-12 仍返回大量结果。
/// 旧的 search/universal_search_v2 已失效（status 非 ok），故改用此端点。
/// 参数：ingredients + is_fast_food + size，签名复用 api_sign。
pub fn search_url(keyword: &str, _cursor: &str, size: i32) -> String {
    let mut p = common_params();
    p.insert("ingredients".to_string(), keyword.to_string());
    p.insert("is_fast_food".to_string(), "0".to_string());
    p.insert("size".to_string(), size.max(1).to_string());
    build_url(SEARCH_EP, p)
}

/// 榜单食谱：recipe/paged_by_ranking_list.json（cursor + ranking_list_id + size）
pub fn ranking_recipes_url(ranking_list_id: &str, cursor: &str, size: i32) -> String {
    let mut p = common_params();
    p.insert("cursor".to_string(), cursor.to_string());
    p.insert("ranking_list_id".to_string(), ranking_list_id.to_string());
    p.insert("size".to_string(), size.max(1).to_string());
    build_url(RANKING_EP, p)
}

/// 全部榜单：recipe/all_ranking_list.json（无需额外业务参数）
pub fn all_rankings_url() -> String {
    build_url(ALL_RANKING_EP, common_params())
}

/// 分类食谱：recipe/paged_by_category.json（cursor + name + size）
pub fn category_url(name: &str, cursor: &str, size: i32) -> String {
    let mut p = common_params();
    p.insert("cursor".to_string(), cursor.to_string());
    p.insert("name".to_string(), name.to_string());
    p.insert("size".to_string(), size.max(1).to_string());
    build_url(CATEGORY_EP, p)
}

/// 主题/三餐：theme/list_themes_v2.json（cursor + timezone + size）
pub fn themes_url(cursor: &str, size: i32) -> String {
    let mut p = common_params();
    p.insert("cursor".to_string(), cursor.to_string());
    p.insert("size".to_string(), size.max(1).to_string());
    build_url(THEMES_EP, p)
}

fn json_or_null(v: Option<&Value>) -> Value {
    v.cloned().unwrap_or(Value::Null)
}

/// 把 Option<&str> 转成 JSON 字符串或 null，供 as_str() 结果直接写入 json!。
fn str_or_null(v: Option<&str>) -> Value {
    v.map(|s| Value::String(s.to_string()))
        .unwrap_or(Value::Null)
}

fn resolve_image(pattern: Option<&str>, w: u32, h: u32, fmt: &str) -> Value {
    match pattern {
        Some(p) if !p.is_empty() => Value::String(
            p.replace("{width}", &w.to_string())
                .replace("{height}", &h.to_string())
                .replace("{format}", fmt),
        ),
        _ => Value::Null,
    }
}

fn recipe_id_from_url(url: Option<&str>) -> Value {
    match url {
        Some(u) => match u.split("/recipe/").nth(1) {
            Some(rest) => {
                let id = rest.split('/').next().unwrap_or("");
                if id.is_empty() {
                    Value::Null
                } else {
                    Value::String(id.to_string())
                }
            }
            None => Value::Null,
        },
        None => Value::Null,
    }
}

fn map_of(v: Option<&Value>) -> Map<String, Value> {
    match v.and_then(Value::as_object) {
        Some(m) => m.clone(),
        None => Map::new(),
    }
}

/// 解析推荐流响应，输出与 Python parse_recommend 相同的结构
pub fn parse_recommend(raw: &str) -> Result<Value, String> {
    let resp: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if resp.get("status").and_then(Value::as_str) != Some("ok") {
        return Ok(json!({
            "status": json_or_null(resp.get("status")),
            "raw": resp
        }));
    }

    let content = map_of(resp.get("content"));
    let cells = content
        .get("multiplex_cells")
        .and_then(Value::as_array)
        .cloned()
        .unwrap_or_default();

    let mut items: Vec<Value> = Vec::new();
    let mut video_count = 0usize;

    for c in &cells {
        let cell = match c.get("recommendation_cell") {
            Some(v) if !v.is_null() => v,
            _ => continue,
        };
        let author = map_of(cell.get("author"));
        let image = map_of(cell.get("image"));
        let extra = map_of(cell.get("extra"));
        let is_video = extra
            .get("is_video_recipe")
            .and_then(Value::as_bool)
            .unwrap_or(false);
        if is_video {
            video_count += 1;
        }

        let img_pattern = image.get("url_pattern").and_then(Value::as_str);
        let author_img_pattern = author
            .get("image")
            .and_then(|v| v.get("url_pattern"))
            .and_then(Value::as_str);
        let url = cell.get("url").and_then(Value::as_str);

        items.push(json!({
            "identification": json_or_null(cell.get("identification")),
            "title_1st": json_or_null(cell.get("title_1st")),
            "title_2nd": json_or_null(cell.get("title_2nd")),
            "title_3rd": json_or_null(cell.get("title_3rd")),
            "label": json_or_null(cell.get("label")),
            "url": json_or_null(cell.get("url")),
            "is_video_recipe": is_video,
            "n_collects": json_or_null(extra.get("n_collects")),
            "image": {
                "url_pattern": json_or_null(image.get("url_pattern")),
                "url": resolve_image(img_pattern, 720, 720, "jpeg"),
                "ident": json_or_null(image.get("ident"))
            },
            "author": {
                "name": json_or_null(author.get("name")),
                "user_id": json_or_null(author.get("user_id")),
                "url": json_or_null(author.get("url")),
                "image_url": resolve_image(author_img_pattern, 132, 132, "jpeg")
            },
            "recipe_id": recipe_id_from_url(url)
        }));
    }

    let cursor = map_of(content.get("cursor"));
    Ok(json!({
        "status": "ok",
        "count": items.len(),
        "video_count": video_count,
        "items": items,
        "cursor_next": json_or_null(cursor.get("next")),
        "has_more": cursor.get("has_next").and_then(Value::as_bool).unwrap_or(false)
    }))
}

/// 从 cell 中取出真正的载荷：接口常见 `{"ingredient": {...}}` / `{"instruction": {...}}`
/// 包装，也兼容直接平铺的字段。
fn unwrap_cell<'a>(cell: &'a Value, key: &str) -> &'a Value {
    cell.get(key).filter(|v| v.is_object()).unwrap_or(cell)
}

/// 解析食材列表：content.recipe.ingredients[] -> [{ name, amount, cat }]。
/// 接口用 "-" 作为占位项，过滤掉空名称/占位项。
fn parse_ingredients(recipe: &Map<String, Value>) -> Value {
    let mut items = Vec::new();
    if let Some(arr) = recipe.get("ingredients").and_then(Value::as_array) {
        for cell in arr {
            let obj = unwrap_cell(cell, "ingredient");
            let name = obj.get("name").and_then(Value::as_str).unwrap_or("").trim();
            if name.is_empty() || name == "-" {
                continue;
            }
            items.push(json!({
                "name": name,
                "amount": str_or_null(obj.get("amount").and_then(Value::as_str)),
                "cat": str_or_null(obj.get("cat").and_then(Value::as_str)),
            }));
        }
    }
    Value::Array(items)
}

/// 解析图文步骤：content.recipe.instructions[] -> [{ step, text, image_url }]。
/// 步骤图优先用 image.url_pattern 解析到 800 宽，其次 photo800 / url 直链。
fn parse_instructions(recipe: &Map<String, Value>) -> Value {
    let mut items = Vec::new();
    if let Some(arr) = recipe.get("instructions").and_then(Value::as_array) {
        for cell in arr {
            let obj = unwrap_cell(cell, "instruction");
            let text = obj.get("text").and_then(Value::as_str).unwrap_or("");
            let step = obj
                .get("step")
                .and_then(Value::as_str)
                .map(str::to_string)
                .unwrap_or_else(|| (items.len() + 1).to_string());
            let image = map_of(obj.get("image"));
            let pattern = image.get("url_pattern").and_then(Value::as_str);
            let image_url = resolve_image(pattern, 800, 800, "jpeg");
            let image_url = if image_url.is_null() {
                str_or_null(
                    obj.get("photo800")
                        .and_then(Value::as_str)
                        .or_else(|| obj.get("url").and_then(Value::as_str)),
                )
            } else {
                image_url
            };
            items.push(json!({
                "step": step,
                "text": text,
                "image_url": image_url,
            }));
        }
    }
    Value::Array(items)
}

/// 解析食谱详情，重点取 cover_micro_video.url（video.video_url 常为空）
pub fn parse_detail(raw: &str) -> Result<Value, String> {
    let resp: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if resp.get("status").and_then(Value::as_str) != Some("ok") {
        return Ok(json!({
            "status": json_or_null(resp.get("status")),
            "raw": resp
        }));
    }

    let content = map_of(resp.get("content"));
    let recipe = map_of(content.get("recipe"));
    let author = map_of(recipe.get("author"));
    let cover = recipe
        .get("cover_micro_video")
        .filter(|v| !v.is_null())
        .or_else(|| recipe.get("vod_video"))
        .cloned()
        .unwrap_or(json!({}));
    let video = map_of(recipe.get("video"));
    // 视频教程本身没有文字做法步骤；即使源数据里残留 instructions，也不要解析出来展示。
    let is_video = recipe
        .get("is_video_recipe")
        .and_then(Value::as_bool)
        .unwrap_or(false)
        || cover
            .get("url")
            .and_then(Value::as_str)
            .map(|s| !s.trim().is_empty())
            .unwrap_or(false);
    let img_pattern = recipe
        .get("image")
        .and_then(|v| v.get("url_pattern"))
        .and_then(Value::as_str);
    let stats = map_of(recipe.get("stats"));
    let tips = recipe
        .get("tips")
        .and_then(Value::as_str)
        .filter(|s| !s.trim().is_empty() && s.trim() != "-")
        .map(str::to_string)
        .unwrap_or_default();
    let score = recipe
        .get("score")
        .and_then(Value::as_str)
        .filter(|s| !s.is_empty())
        .map(str::to_string)
        .unwrap_or_default();
    let instructions = if is_video {
        json!([])
    } else {
        parse_instructions(&recipe)
    };
    let labels: Vec<Value> = recipe
        .get("labels")
        .and_then(Value::as_array)
        .map(|arr| {
            arr.iter()
                .filter_map(|c| {
                    unwrap_cell(c, "label")
                        .get("text")
                        .and_then(Value::as_str)
                        .filter(|s| !s.is_empty())
                        .map(|s| Value::String(s.to_string()))
                })
                .collect()
        })
        .unwrap_or_default();

    Ok(json!({
        "status": "ok",
        "recipe_id": json_or_null(recipe.get("id")),
        "title": json_or_null(recipe.get("name")),
        "desc": json_or_null(recipe.get("desc")),
        "author": {
            "name": json_or_null(author.get("name")),
            "id": json_or_null(author.get("id")),
            "url": json_or_null(author.get("url"))
        },
        "cover_image": resolve_image(img_pattern, 720, 720, "jpeg"),
        "video_url": json_or_null(cover.get("url")),
        "video_ident": json_or_null(cover.get("ident")),
        "video_width": json_or_null(cover.get("width")),
        "video_height": json_or_null(cover.get("height")),
        "video_duration": json_or_null(cover.get("duration")),
        "video_url_alt": json_or_null(video.get("video_url")),
        "is_video": is_video,
        "ingredients": parse_ingredients(&recipe),
        "instructions": instructions,
        "tips": tips,
        "score": score,
        "labels": labels,
        "n_cooked": json_or_null(stats.get("n_cooked")),
        "n_collects": json_or_null(stats.get("n_collects")),
        "n_comments": json_or_null(stats.get("n_comments")),
    }))
}

/// 从搜索响应的单个条目中尽力提取食谱字段。
/// 搜索接口不同版本布局差异较大（content.object / recipe / 直接平铺），全部兼容。
fn normalize_search_item(node: &Value) -> Value {
    let mut obj = map_of(node.get("object"));
    if obj.is_empty() {
        obj = map_of(node.get("recipe"));
    }
    if obj.is_empty() {
        obj = map_of(node.get("content"));
    }
    if obj.is_empty() {
        obj = map_of(Some(node));
    }
    if obj.is_empty() {
        return Value::Null;
    }

    let title = obj
        .get("title_1st")
        .or_else(|| obj.get("title"))
        .or_else(|| obj.get("name"))
        .cloned()
        .unwrap_or(Value::Null);
    let url = obj.get("url").and_then(Value::as_str);
    let recipe_id = obj
        .get("recipe_id")
        .filter(|v| !v.is_null())
        .or_else(|| obj.get("id").filter(|v| !v.is_null()))
        .cloned()
        .map(|v| match v {
            Value::String(s) => Value::String(s),
            other => Value::String(other.to_string()),
        })
        .filter(|v| v.as_str().map(|s| !s.is_empty()).unwrap_or(false))
        .unwrap_or_else(|| recipe_id_from_url(url));

    let image_node = obj.get("image");
    let image = match image_node.and_then(Value::as_str) {
        Some(s) => json!({ "url": s, "url_pattern": Value::Null, "ident": Value::Null }),
        None => {
            let img = map_of(image_node);
            let pattern = img.get("url_pattern").and_then(Value::as_str);
            let resolved = resolve_image(pattern, 720, 720, "jpeg");
            let fallback = obj.get("photo").and_then(Value::as_str);
            json!({
                "url": if resolved.is_null() {
                    fallback.map(|s| Value::String(s.to_string())).unwrap_or(Value::Null)
                } else { resolved },
                "url_pattern": json_or_null(img.get("url_pattern")),
                "ident": json_or_null(img.get("ident"))
            })
        }
    };

    let author_node = obj.get("author");
    let author = match author_node.and_then(Value::as_str) {
        Some(s) => {
            json!({ "name": s, "user_id": Value::Null, "url": Value::Null, "image_url": Value::Null })
        }
        None => {
            let a = map_of(author_node);
            let img_pattern = a
                .get("image")
                .and_then(|v| v.get("url_pattern"))
                .and_then(Value::as_str);
            json!({
                "name": json_or_null(a.get("name")),
                "user_id": json_or_null(a.get("user_id")),
                "url": json_or_null(a.get("url")),
                "image_url": resolve_image(img_pattern, 132, 132, "jpeg")
            })
        }
    };

    let extra = map_of(obj.get("extra"));
    let is_video = obj
        .get("is_video_recipe")
        .and_then(Value::as_bool)
        .or_else(|| extra.get("is_video_recipe").and_then(Value::as_bool))
        .unwrap_or(false);
    let collects = obj
        .get("n_collects")
        .filter(|v| !v.is_null())
        .cloned()
        .unwrap_or_else(|| json_or_null(extra.get("n_collects")));

    json!({
        "identification": json_or_null(obj.get("identification")),
        "title_1st": title,
        "title_2nd": json_or_null(obj.get("title_2nd")),
        "title_3rd": json_or_null(obj.get("title_3rd")),
        "label": json_or_null(obj.get("label")),
        "url": json_or_null(obj.get("url")),
        "is_video_recipe": is_video,
        "n_collects": collects,
        "image": image,
        "author": author,
        "recipe_id": recipe_id
    })
}

/// 解析搜索响应，复用推荐流的结构（RecommendResult），让上层无需区分来源。
/// 通过 node["content"] 递归收集候选食谱节点，兼容 universal_search 的多种布局。
fn collect_search_nodes(value: &Value, out: &mut Vec<Value>) {
    match value {
        Value::Array(arr) => {
            for item in arr {
                collect_search_nodes(item, out);
            }
        }
        Value::Object(map) => {
            let kind = map.get("kind").and_then(Value::as_i64).unwrap_or(0);
            let is_ad = map.get("is_ad").and_then(Value::as_bool).unwrap_or(false);
            // 广告标记通常落在父节点上，其 object 子节点本身既没有 is_ad 也可能带
            // title_1st，继续下钻会把广告误判成食谱。命中广告直接剪掉整棵子树。
            if is_ad || kind == 1123 {
                return;
            }
            let has_recipe_hint = map.contains_key("title_1st")
                || map.contains_key("recipe_id")
                || (map.contains_key("id") && map.contains_key("name"))
                || map
                    .get("url")
                    .and_then(Value::as_str)
                    .map(|u| u.contains("/recipe/"))
                    .unwrap_or(false)
                || (kind >= 1000 && kind != 1123 && map.contains_key("object"));

            if has_recipe_hint && !is_ad {
                let normalized = normalize_search_item(value);
                if !normalized.is_null() {
                    out.push(normalized);
                    return;
                }
            }
            for key in [
                "content",
                "object",
                "recipe",
                "recipes",
                "items",
                "multiplex_cells",
                "recommendation_cell",
            ] {
                if let Some(child) = map.get(key) {
                    collect_search_nodes(child, out);
                }
            }
        }
        _ => {}
    }
}

pub fn parse_search(raw: &str) -> Result<Value, String> {
    let resp: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if resp.get("status").and_then(Value::as_str) != Some("ok") {
        return Ok(json!({
            "status": json_or_null(resp.get("status")),
            "raw": resp
        }));
    }

    let content = map_of(resp.get("content"));
    let mut items: Vec<Value> = Vec::new();
    collect_search_nodes(&Value::Object(content.clone()), &mut items);

    let mut seen = std::collections::HashSet::new();
    items.retain(|item| {
        let key = item
            .get("recipe_id")
            .and_then(Value::as_str)
            .map(str::to_string)
            .or_else(|| item.get("url").and_then(Value::as_str).map(str::to_string))
            .unwrap_or_else(|| item.to_string());
        seen.insert(key)
    });

    let video_count = items
        .iter()
        .filter(|i| {
            i.get("is_video_recipe")
                .and_then(Value::as_bool)
                .unwrap_or(false)
        })
        .count();
    let cursor = map_of(content.get("cursor"));

    Ok(json!({
        "status": "ok",
        "count": items.len(),
        "video_count": video_count,
        "items": items,
        "cursor_next": json_or_null(cursor.get("next")),
        "has_more": cursor.get("has_next").and_then(Value::as_bool)
            .or_else(|| content.get("has_more").and_then(Value::as_bool))
            .unwrap_or(false)
    }))
}

/// 解析榜单食谱 / 分类食谱响应：content.recipe_cells[] 与推荐流 cell 结构相同。
/// 输出复用 RecommendResult，让上层列表 UI 直接复用。
pub fn parse_recipe_cells(raw: &str) -> Result<Value, String> {
    let resp: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if resp.get("status").and_then(Value::as_str) != Some("ok") {
        return Ok(json!({ "status": json_or_null(resp.get("status")), "raw": resp }));
    }
    let content = map_of(resp.get("content"));
    let cells = content
        .get("recipe_cells")
        .and_then(Value::as_array)
        .cloned()
        .unwrap_or_default();

    let mut items: Vec<Value> = Vec::new();
    for c in &cells {
        let cell = match c.get("recommendation_cell") {
            Some(v) if !v.is_null() => v,
            _ => c,
        };
        let author = map_of(cell.get("author"));
        let image = map_of(cell.get("image"));
        let pattern = image.get("url_pattern").and_then(Value::as_str);
        let url = cell.get("url").and_then(Value::as_str);
        let title = cell.get("title_1st").or_else(|| cell.get("name")).cloned();
        let rid = cell
            .get("recipe_id")
            .filter(|v| !v.is_null())
            .cloned()
            .unwrap_or_else(|| recipe_id_from_url(url));
        let is_video = cell
            .get("is_video_recipe")
            .and_then(Value::as_bool)
            .or_else(|| cell.get("show_video_icon").and_then(Value::as_bool))
            .unwrap_or(false);
        items.push(json!({
            "identification": json_or_null(cell.get("identification")),
            "title_1st": title.unwrap_or(Value::Null),
            "title_2nd": json_or_null(cell.get("title_2nd")),
            "title_3rd": json_or_null(cell.get("title_3rd")),
            "label": json_or_null(cell.get("label")),
            "url": str_or_null(url),
            "is_video_recipe": is_video,
            "n_collects": json_or_null(cell.get("n_collects")),
            "image": {
                "url": resolve_image(pattern, 720, 720, "jpeg"),
                "url_pattern": str_or_null(pattern),
                "ident": json_or_null(image.get("ident"))
            },
            "author": {
                "name": json_or_null(author.get("name")),
                "user_id": json_or_null(author.get("user_id")),
                "url": json_or_null(author.get("url")),
                "image_url": Value::Null
            },
            "recipe_id": rid
        }));
    }
    let cursor = map_of(content.get("cursor"));
    Ok(json!({
        "status": "ok",
        "count": items.len(),
        "items": items,
        "cursor_next": json_or_null(cursor.get("next")),
        "has_more": cursor.get("has_next").and_then(Value::as_bool).unwrap_or(false)
    }))
}

/// 解析全部榜单：content.cells[] -> [{ name, ranking_list_id }]
pub fn parse_rankings(raw: &str) -> Result<Value, String> {
    let resp: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if resp.get("status").and_then(Value::as_str) != Some("ok") {
        return Ok(json!({ "status": json_or_null(resp.get("status")), "raw": resp }));
    }
    let content = map_of(resp.get("content"));
    let cells = content
        .get("cells")
        .and_then(Value::as_array)
        .cloned()
        .unwrap_or_default();
    let mut items: Vec<Value> = Vec::new();
    for c in &cells {
        let mut ranking = map_of(c.get("ranking_list"));
        if ranking.is_empty() {
            if let Some(name) = c.get("name") {
                ranking.insert("name".to_string(), name.clone());
            }
            if let Some(id) = c.get("ranking_list_id") {
                ranking.insert("ranking_list_id".to_string(), id.clone());
            }
        }
        if ranking.is_empty() {
            continue;
        }
        let image = map_of(ranking.get("image"));
        let pattern = image.get("url_pattern").and_then(Value::as_str);
        items.push(json!({
            "name": json_or_null(ranking.get("name")),
            "ranking_list_id": json_or_null(ranking.get("ranking_list_id")),
            "desc": json_or_null(ranking.get("desc")),
            "image_url": resolve_image(pattern, 720, 720, "jpeg")
        }));
    }
    Ok(json!({ "status": "ok", "count": items.len(), "items": items }))
}

/// 解析主题/三餐：content.themes[] -> [{ theme_id, name, url, image_url }]
pub fn parse_themes(raw: &str) -> Result<Value, String> {
    let resp: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if resp.get("status").and_then(Value::as_str) != Some("ok") {
        return Ok(json!({ "status": json_or_null(resp.get("status")), "raw": resp }));
    }
    let content = map_of(resp.get("content"));
    let themes = content
        .get("themes")
        .and_then(Value::as_array)
        .cloned()
        .unwrap_or_default();
    let mut items: Vec<Value> = Vec::new();
    for t in &themes {
        let image = map_of(t.get("image"));
        let pattern = image.get("url_pattern").and_then(Value::as_str);
        let name = t
            .get("name")
            .filter(|v| !v.is_null())
            .cloned()
            .unwrap_or_else(|| json_or_null(t.get("display_name")));
        items.push(json!({
            "theme_id": json_or_null(t.get("theme_id")),
            "name": name,
            "display_name": json_or_null(t.get("display_name")),
            "desc": json_or_null(t.get("desc")),
            "url": json_or_null(t.get("url")),
            "image_url": resolve_image(pattern, 720, 720, "jpeg")
        }));
    }
    let cursor = map_of(content.get("cursor"));
    Ok(json!({
        "status": "ok",
        "count": items.len(),
        "items": items,
        "cursor_next": json_or_null(cursor.get("next")),
        "has_more": cursor.get("has_next").and_then(Value::as_bool).unwrap_or(false)
    }))
}

// ------------------------------- JNI 桥接 -------------------------------

fn jstring_to_string(env: &mut JNIEnv, s: &JString) -> String {
    match env.get_string(s) {
        Ok(v) => v.into(),
        Err(_) => String::new(),
    }
}

fn string_to_jstring<'local>(env: &mut JNIEnv<'local>, s: String) -> jstring {
    match env.new_string(s) {
        Ok(v) => v.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_recommendUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    cursor: JString<'local>,
    size: jint,
) -> jstring {
    let c = jstring_to_string(&mut env, &cursor);
    string_to_jstring(&mut env, recommend_url(&c, size))
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_detailUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    recipe_id: JString<'local>,
) -> jstring {
    let id = jstring_to_string(&mut env, &recipe_id);
    string_to_jstring(&mut env, detail_url(&id))
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_searchUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    keyword: JString<'local>,
    cursor: JString<'local>,
    size: jint,
) -> jstring {
    let k = jstring_to_string(&mut env, &keyword);
    let c = jstring_to_string(&mut env, &cursor);
    string_to_jstring(&mut env, search_url(&k, &c, size))
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_parseRecommend<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    raw: JString<'local>,
) -> jstring {
    let input = jstring_to_string(&mut env, &raw);
    let out = match parse_recommend(&input) {
        Ok(v) => v.to_string(),
        Err(e) => json!({"status": "error", "message": e}).to_string(),
    };
    string_to_jstring(&mut env, out)
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_parseDetail<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    raw: JString<'local>,
) -> jstring {
    let input = jstring_to_string(&mut env, &raw);
    let out = match parse_detail(&input) {
        Ok(v) => v.to_string(),
        Err(e) => json!({"status": "error", "message": e}).to_string(),
    };
    string_to_jstring(&mut env, out)
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_parseSearch<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    raw: JString<'local>,
) -> jstring {
    let input = jstring_to_string(&mut env, &raw);
    let out = match parse_search(&input) {
        Ok(v) => v.to_string(),
        Err(e) => json!({"status": "error", "message": e}).to_string(),
    };
    string_to_jstring(&mut env, out)
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_rankingRecipesUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    ranking_list_id: JString<'local>,
    cursor: JString<'local>,
    size: jint,
) -> jstring {
    let id = jstring_to_string(&mut env, &ranking_list_id);
    let c = jstring_to_string(&mut env, &cursor);
    string_to_jstring(&mut env, ranking_recipes_url(&id, &c, size))
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_allRankingsUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
) -> jstring {
    string_to_jstring(&mut env, all_rankings_url())
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_categoryUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    name: JString<'local>,
    cursor: JString<'local>,
    size: jint,
) -> jstring {
    let n = jstring_to_string(&mut env, &name);
    let c = jstring_to_string(&mut env, &cursor);
    string_to_jstring(&mut env, category_url(&n, &c, size))
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_themesUrl<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    cursor: JString<'local>,
    size: jint,
) -> jstring {
    let c = jstring_to_string(&mut env, &cursor);
    string_to_jstring(&mut env, themes_url(&c, size))
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_parseRecipeCells<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    raw: JString<'local>,
) -> jstring {
    let input = jstring_to_string(&mut env, &raw);
    let out = match parse_recipe_cells(&input) {
        Ok(v) => v.to_string(),
        Err(e) => json!({"status": "error", "message": e}).to_string(),
    };
    string_to_jstring(&mut env, out)
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_parseRankings<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    raw: JString<'local>,
) -> jstring {
    let input = jstring_to_string(&mut env, &raw);
    let out = match parse_rankings(&input) {
        Ok(v) => v.to_string(),
        Err(e) => json!({"status": "error", "message": e}).to_string(),
    };
    string_to_jstring(&mut env, out)
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_parseThemes<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
    raw: JString<'local>,
) -> jstring {
    let input = jstring_to_string(&mut env, &raw);
    let out = match parse_themes(&input) {
        Ok(v) => v.to_string(),
        Err(e) => json!({"status": "error", "message": e}).to_string(),
    };
    string_to_jstring(&mut env, out)
}

#[no_mangle]
pub extern "system" fn Java_io_xcf_rust_XcfCore_engineVersion<'local>(
    mut env: JNIEnv<'local>,
    _thiz: JObject<'local>,
) -> jstring {
    string_to_jstring(&mut env, env!("CARGO_PKG_VERSION").to_string())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn sign_matches_python_reference() {
        let mut p = common_params();
        // 固定时间/nonce，与 Python 测试向量一致
        p.insert("_ts".to_string(), "1700000000".to_string());
        p.insert(
            "nonce".to_string(),
            "12345678-1234-1234-1234-1234567890AB".to_string(),
        );
        p.insert("cursor".to_string(), String::new());
        p.insert("size".to_string(), "20".to_string());
        assert_eq!(
            api_sign(&p),
            "f96dc845d7d7c714671f44d3f75c68d4",
            "签名必须与 xcf_recommend.py 一致"
        );
    }

    #[test]
    fn detail_url_never_contains_cursor() {
        let url = detail_url("107750614");
        assert!(!url.contains("cursor"), "详情路径带 cursor 会导致 1011");
        assert!(url.contains("recipe_id=107750614"));
        assert!(url.contains("api_sign="));
    }

    #[test]
    fn parse_detail_reads_ingredients_and_instructions() {
        let raw = r#"{
            "status":"ok",
            "content":{"recipe":{
                "id":"107013046","name":"糖醋排骨","desc":"美味","tips":"小火炒糖色",
                "score":"7.7",
                "author":{"name":"厨师","id":"1"},
                "image":{"url_pattern":"https://img/{width}w_{height}h.{format}"},
                "stats":{"n_cooked":"615","n_collects":"29.3万","n_comments":"0"},
                "labels":[{"label":{"text":"高分菜谱"}}],
                "ingredients":[
                    {"ingredient":{"name":"排骨","amount":"4根精排","cat":"M"}},
                    {"ingredient":{"name":"-","amount":"-","cat":"M"}}
                ],
                "instructions":[
                    {"instruction":{"step":"0","text":"焯水","image":{"url_pattern":"https://i2.chuimg.com/s{width}_{height}.{format}"},"photo800":"https://photo800.jpg"}},
                    {"instruction":{"step":"1","text":"收汁","url":"https://step2.jpg"}}
                ]
            }}
        }"#;
        let parsed = parse_detail(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["is_video"], false);
        assert_eq!(parsed["recipe_id"], "107013046");
        assert_eq!(parsed["tips"], "小火炒糖色");
        assert_eq!(parsed["score"], "7.7");
        assert_eq!(
            parsed["ingredients"].as_array().unwrap().len(),
            1,
            "占位食材应过滤"
        );
        assert_eq!(parsed["ingredients"][0]["name"], "排骨");
        assert_eq!(parsed["ingredients"][0]["amount"], "4根精排");
        let steps = parsed["instructions"].as_array().unwrap();
        assert_eq!(steps.len(), 2);
        assert_eq!(steps[0]["step"], "0");
        assert_eq!(steps[0]["text"], "焯水");
        assert_eq!(steps[0]["image_url"], "https://i2.chuimg.com/s800_800.jpeg");
        assert_eq!(steps[1]["image_url"], "https://step2.jpg");
        assert_eq!(parsed["labels"][0], "高分菜谱");
        assert_eq!(parsed["n_cooked"], "615");
    }

    #[test]
    fn parse_detail_does_not_add_steps_to_video_tutorial() {
        let raw = r#"{
            "status":"ok",
            "content":{"recipe":{
                "id":"109999999","name":"三分钟视频教程","desc":"跟着视频做",
                "is_video_recipe":true,
                "author":{"name":"厨师"},
                "image":{"url_pattern":"https://img/{width}w_{height}h.{format}"},
                "cover_micro_video":{"url":"https://video.mp4","width":1080,"height":1920,"duration":42.5},
                "instructions":[
                    {"instruction":{"step":"1","text":"残留的步骤文本"}}
                ]
            }}
        }"#;
        let parsed = parse_detail(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["is_video"], true);
        assert_eq!(parsed["video_url"], "https://video.mp4");
        assert_eq!(
            parsed["instructions"].as_array().map(Vec::len),
            Some(0),
            "视频教程不应展示做法步骤"
        );
    }

    #[test]
    fn urlencode_matches_python_quote_plus() {
        assert_eq!(urlencode("Asia/Shanghai"), "Asia%2FShanghai");
        assert_eq!(urlencode("a b+c"), "a+b%2Bc");
    }

    #[test]
    fn search_url_uses_ingredients_endpoint() {
        let url = search_url("排骨", "", 20);
        assert!(url.contains(SEARCH_EP), "应使用按食材搜索端点");
        assert!(url.contains("ingredients="), "应带关键词参数 ingredients");
        assert!(url.contains("api_sign="));
    }

    #[test]
    fn parse_search_reads_ingredients_recipes_layout() {
        let raw = r#"{
            "status":"ok",
            "content":{"recipes":[
                {"id":"104038857","name":"红烧排骨",
                 "image":{"url_pattern":"https://img/{width}w_{height}h.{format}"},
                 "photo":"https://photo.jpg","author":{"name":"厨师"}}
            ]}
        }"#;
        let parsed = parse_search(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["count"], 1);
        assert_eq!(parsed["items"][0]["title_1st"], "红烧排骨");
        assert_eq!(parsed["items"][0]["recipe_id"], "104038857");
    }

    #[test]
    fn parse_search_reads_universal_search_layout() {
        let raw = r#"{
            "status":"ok",
            "content":{
                "count":2,
                "content":[
                    {"content":{"kind":1001,"is_ad":false,"object":{
                        "title_1st":"糖醋排骨","url":"https://www.xiachufang.com/recipe/107529532/",
                        "image":{"url_pattern":"https://img/{width}w_{height}h.{format}"},
                        "author":{"name":"厨师"},"is_video_recipe":true
                    }}},
                    {"content":{"kind":1123,"is_ad":true,"object":{"title_1st":"广告","url":""}}}
                ],
                "cursor":{"has_next":true,"next":"cursor-2"}
            }
        }"#;
        let parsed = parse_search(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["count"], 1, "广告条目应被过滤");
        assert_eq!(parsed["items"][0]["title_1st"], "糖醋排骨");
        assert_eq!(parsed["items"][0]["recipe_id"], "107529532");
        assert_eq!(parsed["items"][0]["is_video_recipe"], true);
        assert_eq!(parsed["cursor_next"], "cursor-2");
        assert_eq!(parsed["has_more"], true);
    }

    #[test]
    fn parse_recipe_cells_reads_ranking_layout() {
        let raw = r#"{
            "status":"ok",
            "content":{"recipe_cells":[
                {"title_1st":"无敌香煎豆腐","title_2nd":"8人做过",
                 "image":{"url_pattern":"https://img/{width}w_{height}h.{format}"},
                 "author":{"name":"小厨"},
                 "url":"https://www.xiachufang.com/recipe/12345/"}
            ],"cursor":{"has_next":false}}
        }"#;
        let parsed = parse_recipe_cells(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["count"], 1);
        assert_eq!(parsed["items"][0]["title_1st"], "无敌香煎豆腐");
        assert_eq!(parsed["items"][0]["recipe_id"], "12345");
    }

    #[test]
    fn parse_rankings_reads_cells_layout() {
        let raw = r#"{
            "status":"ok",
            "content":{"cells":[
                {"name":"本周热门","ranking_list_id":"6023"},
                {"name":"跟做榜","ranking_list_id":"6024"}
            ]}
        }"#;
        let parsed = parse_rankings(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["count"], 2);
        assert_eq!(parsed["items"][0]["name"], "本周热门");
        assert_eq!(parsed["items"][0]["ranking_list_id"], "6023");
    }

    #[test]
    fn parse_themes_reads_theme_list_layout() {
        let raw = r#"{
            "status":"ok",
            "content":{"themes":[
                {"theme_id":"101114532","name":"晚餐","display_name":"晚餐",
                 "url":"https://www.xiachufang.com/event/101114532/","image":{}}
            ],"cursor":{"has_next":true,"next":"c2"}}
        }"#;
        let parsed = parse_themes(raw).unwrap();
        assert_eq!(parsed["status"], "ok");
        assert_eq!(parsed["count"], 1);
        assert_eq!(parsed["items"][0]["theme_id"], "101114532");
        assert_eq!(parsed["cursor_next"], "c2");
    }

    #[test]
    fn explore_urls_contain_sign() {
        assert!(ranking_recipes_url("6023", "", 20).contains("ranking_list_id=6023"));
        assert!(all_rankings_url().contains("api_sign="));
        assert!(category_url("家常菜", "", 20).contains("name="));
        assert!(themes_url("", 20).contains("api_sign="));
    }
}
