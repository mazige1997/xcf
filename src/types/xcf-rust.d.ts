declare module '@/uni_modules/xcf-rust' {
    export function recommendUrl(cursor: string, size: number): string;
    export function detailUrl(recipeId: string): string;
    export function parseRecommend(rawJson: string): string;
    export function parseDetail(rawJson: string): string;
    export function engineVersion(): string;
}
