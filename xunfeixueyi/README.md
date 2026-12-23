# 讯飞学弈微信小程序学生端

本目录是 `add-wechat-student-miniprogram` 变更的独立 UniApp 微信小程序工程，覆盖首期入口：登录、绑定、首页、课程、学习路径、题库、AI 助教、数字人、我的。

## 技术栈

- UniApp + Vue 3 + Pinia
- 微信小程序目标端：`mp-weixin`
- 请求会话沿用现有后端约定：请求头 `token`，不是 `Authorization: Bearer`
- AI 助教：流式优先，失败后切换最终答案模式
- 数字人：课程上下文优先，媒体不可用时文本/静态头像兜底

## 目录

- `src/pages/`：小程序页面
- `src/components/`：移动端卡片、标签、进度条、快捷入口等共享组件
- `src/api/`：按模块封装 API，优先使用 `/miniapp/*` BFF
- `src/services/`：请求封装、AI transport
- `src/stores/`：会话和生命周期状态
- `src/mock/`：后端 BFF 未接通时的预览数据
- `tests/`：纯 JS 单元测试
- `docs/`：接口边界、视觉 QA、实现记录

## 命令

```bash
npm run test:unit
npm run dev:mp-weixin
npm run build:mp-weixin
```

运行 `dev:mp-weixin` 或 `build:mp-weixin` 前需要在本目录安装依赖，并在 `src/manifest.json` 中填入正式微信小程序 appid。正式发布还需要在微信公众平台配置 request、upload、download、media、web-view 域名。

## 微信开发者工具

本工程是 UniApp 源码工程，源码根目录不会直接生成 `app.json`。

本地预览流程：

1. 在 `xunfeixueyi/` 下执行 `npm ci`。
2. 执行 `npm run build:mp-weixin`。
3. 在微信开发者工具中导入 `dist/build/mp-weixin`，或使用根目录 `project.config.json` 中的 `miniprogramRoot` 指向该输出目录。

如果直接用微信开发者工具打开源码根目录，会出现“在项目根目录未找到 app.json”的错误。

## 当前边界

本轮只在 `xunfeixueyi/` 内生成小程序端代码。后端 `/miniapp/*` BFF、微信 appsecret、数据库绑定表、服务端限流和真机 QA 仍需后续实现。
