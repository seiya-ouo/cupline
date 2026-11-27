# 杯线 Cupline

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/logo/cupline-logo-c-wordmark.svg">
  <img src="assets/logo/cupline-logo-c-wordmark-dark.svg" alt="杯线 Cupline" width="420">
</picture>

> 把家里现有的酒和材料，变成一杯"量到线"的鸡尾酒。

Android 调酒配比 App：**酒柜驱动** + **自带 API Key 的 AI 配方推荐** + **离线可用的配比计算**。

> **状态：需求阶段（PRD v0.4），代码尚未开始。** 仓库本地已 git 初始化，等 GitHub 远端建好后 push。

## 是什么

- **酒柜**：维护你实际拥有的基酒 / 利口酒 / 辅料，按类别分组、有货/缺货
- **配方库**：30 款经典 + 自建 + AI 生成，搜索、筛选、收藏
- **配比计算器**：按份数或目标容量缩放，ml / oz / part / dash 换算，含稀释与 ABV
- **AI 调酒师**：勾选手头材料 + 口味偏好，返回 2–3 杯结构化配方（材料、比例、步骤、风味、推荐理由），一键存为配方
- **全本地**：无账号、无云同步、无广告；AI 直连你自己配置的服务商（默认 DeepSeek），Key 只存本机

## 截图

> M1 完成后补 3 张：酒柜 / 配方详情 / AI 结果。

## 下载

> 首个版本发布后：`https://github.com/seiya-ouo/cupline/releases`（APK + SHA256SUMS）。

## 技术栈

Kotlin 2.x · Jetpack Compose (Material 3) · Room · DataStore + Android Keystore · OkHttp · kotlinx.serialization · Hilt
minSdk 26（Android 8.0），targetSdk 36。

## 构建

> Android 工程落地后补完整步骤。预期：JDK 17 + Android SDK 36，`./gradlew assembleDebug`。
> `local.properties`、签名 keystore 不入库；release APK 见 Releases。

## AI 配置（BYOK）

设置 → AI：选预设（DeepSeek / OpenAI / Kimi / 智谱 / 硅基流动 / 通义 / 本地 Ollama / 自定义 OpenAI 兼容），填 API Key 与模型名。
Key 用 Android Keystore 加密后只存本机，不上传、不写日志、不随数据导出。默认供应商为 **DeepSeek**。

## 文档

| 文档 | 说明 |
|---|---|
| [需求文档（PRD v0.4）](docs/需求文档.md) | 功能、AI 方案、数据模型、技术选型、验收标准 |
| [评审记录](docs/评审记录-2026-11-28.md) | v0.1 独立评审的 12 条问题与处理 |
| [Logo 预览](assets/logo/preview.html) | 量杯主标 + 山形冰 + 字标 + 白底图标，浏览器直接打开 |

## 路线图

- **M1** 工程骨架、酒柜、配方库、计算器（离线可用）
- **M2** AI 配置、生成、校验、本地推荐兜底
- **M3** 30 款种子配方、首启/空态、文本分享
- **M4** 真机测试、签名、GitHub Release
- **v1.1** AI 历史、卡片图分享、JSON 备份、流式预览

## License

[MIT](LICENSE) © 2026 seiya-ouo

## 免责声明

本项目仅供个人学习与家庭调酒使用，**请理性饮酒（18+）**。AI 生成的配方仅供参考，不构成专业建议；饮酒后请勿驾驶。

本项目不上架应用商店，只通过 GitHub Releases 分发 APK。
