/** 允许以副作用方式导入 CSS（全局脚本文件，无 export） */
declare module '*.css';

/** Rspeedy/Rspack 注入的 HMR 标识 */
interface ImportMeta {
  readonly webpackHot?: {
    accept(): void;
  };
}
