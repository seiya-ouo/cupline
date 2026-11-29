# 杯线 Cupline

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/logo/cupline-wordmark.svg">
  <img src="assets/logo/cupline-wordmark-ink.svg" alt="cupline" width="380">
</picture>

> 把家里现有的酒和材料，变成一杯"量到线"的鸡尾酒。

Android 调酒配比 App：**酒柜驱动** + **自带 API Key 的 AI 配方推荐** + **离线可用的配比计算**。

> **v1.0.0 已发布**：[下载 APK](https://github.com/seiya-ouo/cupline/releases/tag/v1.0.0)（Android 8.0+）。AI 为 BYOK + JSON 严格校验 + 本地兜底，材料风味画像由本地规则生成、可在酒柜手动修改或 AI 校准。PRD 见 [docs/需求文档.md](docs/需求文档.md)。

## 是什么

- **酒柜**：231 种内置材料（基酒 / 利口酒 / 果汁 / 糖浆 / 气泡水 / 装饰…），按类别多列卡片（1/2/3 列可调），点卡片管理材料；非酒品类不显示酒精度
- **配方库**：60 款经典 + 自建，按口感 / 酒精度 / 复杂度 / 做法 / 来源筛选，搜索、收藏
- **配比计算器**：按份数缩放，ml / oz / 份换算，含稀释与 ABV，一键复制配比
- **AI 调酒师**（M2）：勾选手头材料 + 口味偏好，返回 2–3 杯结构化配方，一键存为配方
- **全本地**：无账号、无云同步、无广告；AI 直连你自己配置的服务商（默认 DeepSeek），Key 只存本机

## 截图

<p>
  <img src="docs/screenshots/bar.png" width="180" alt="酒柜">
  <img src="docs/screenshots/recipes.png" width="180" alt="配方库">
  <img src="docs/screenshots/detail.png" width="180" alt="配方详情">
  <img src="docs/screenshots/calculator.png" width="180" alt="配比计算">
</p>

<p>
  <img src="docs/screenshots/materials.png" width="280" alt="材料搜索">
  <img src="docs/screenshots/filters.png" width="280" alt="配方筛选">
</p>

<p>
  <img src="docs/screenshots/ai.png" width="280" alt="AI 调酒师">
  <img src="docs/screenshots/ai-soft.png" width="280" alt="AI 风味偏好">
  <img src="docs/screenshots/ai-settings.png" width="280" alt="AI 设置">
  <img src="docs/screenshots/ai-fallback.png" width="280" alt="无 Key 本地推荐兜底">
</p>

## 下载

> M1 阶段先用本地构建的 `app/build/outputs/apk/debug/app-debug.apk`。
> 首个 Release 发布后换到 `https://github.com/seiya-ouo/cupline/releases`（APK + SHA256SUMS）。

## 技术栈

Kotlin 2.3 · Jetpack Compose (Material 3) · Navigation Compose · Room · DataStore + Android Keystore · OkHttp · kotlinx.serialization · 手动依赖注入
minSdk 26（Android 8.0），targetSdk 36，compileSdk 37.2。

## 构建

需要 JDK 21 与 Android SDK Platform 37.2 / Build-Tools 37.0.0：

```bash
# local.properties 里写 sdk.dir=/path/to/Android/Sdk
./gradlew assembleDebug        # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # 配比/种子数据单测
```

`local.properties`、签名 keystore 不入库；release APK 走 GitHub Releases。

## AI（BYOK）

AI 页右上角齿轮 → 选预设（DeepSeek / OpenAI / Kimi / 智谱 / 硅基流动 / 通义 / 本地 Ollama / 自定义 OpenAI 兼容），填 Key 与模型名，可"测试连接"。

- **Key 安全**：Android Keystore AES-GCM 加密后只存本机，不上传、不写日志；可一键清除
- **材料自选/推荐**：材料只从酒柜里来；「AI 推荐」由 AI 从有货材料中搭配（勾选的材料作为必须用到），「自选材料」则严格只用勾选的材料
- **分层约束**：硬约束（材料/排除/补货上限、酒精上限含无酒精、冷热、量杯容量、设备）由客户端 JSON 校验，违反即作废；软偏好（甜/酸/苦滑杆、香气/口感、复杂度、场景）只影响推荐
- **派生展示**：长短饮、气泡、复杂度、成品体积由配方计算展示；AI 与本地推荐都会给出「推荐比例」
- **兜底**：未配置 Key 或请求失败时，按酒柜材料匹配度给本地推荐（可点进详情）
- **默认供应商**：DeepSeek；局域网 Ollama 的 `http://` 地址可用（设置页有风险提示）

## 文档

| 文档 | 说明 |
|---|---|
| [需求文档（PRD v0.4）](docs/需求文档.md) | 功能、AI 方案、数据模型、技术选型、验收标准 |
| [评审记录](docs/评审记录-2026-11-28.md) | v0.1 独立评审的 12 条问题与处理 |
| [Logo 预览](assets/logo/preview.html) | 文字字标 `cupline`（深/浅/单色）+ 字母 c 图标，浏览器直接打开 |

## 路线图

- ✅ **M1** 工程骨架、酒柜、配方库（60 款种子 + 新建/编辑 + 筛选）、计算器、设置（单位/主题）
- ✅ **M2** AI 配置、生成、JSON 校验、本地推荐兜底（待真实 Key 验收）
- **M3** 分享、备份、空态与首启打磨
- **M4** 真机测试、签名、GitHub Release
- **v1.1** AI 历史、卡片图分享、JSON 备份、流式预览

## License

[MIT](LICENSE) © 2026 seiya-ouo

## 免责声明

本项目仅供个人学习与家庭调酒使用，**请理性饮酒（18+）**。AI 生成的配方仅供参考，不构成专业建议；饮酒后请勿驾驶。

本项目不上架应用商店，只通过 GitHub Releases 分发 APK。
