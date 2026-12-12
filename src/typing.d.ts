/**
 * Lynx NativeModules 类型声明。
 * 原生侧为 XcfModule extends LynxModule，通过 LynxEnv.registerModule 注册。
 * 所有方法只能在后台线程调用（useEffect / 事件回调 / 'background only' 函数）。
 */
declare let NativeModules: {
  XcfModule: {
    recommendUrl(cursor: string, size: number): string;
    detailUrl(recipeId: string): string;
    parseRecommend(rawJson: string): string;
    parseDetail(rawJson: string): string;
    engineVersion(): string;
    /** 原生 HTTP GET；成功返回响应体字符串，失败返回 {"__error__": "..."} */
    httpGet(url: string): string;
    /** 复制文本到剪贴板 */
    copyText(text: string): void;
  };
};
