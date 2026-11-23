# MomeWord · 现代英语词境与记忆管理软件

> 一款面向 **Android 9 – Android 17（API 28 – 37）** 的离线优先原生英语单词学习软件。基于 **Kotlin + Jetpack Compose + Room + WorkManager / AlarmManager** 构建，融合「不背单词」式语境主动回忆体验、BYOK（自带密钥）AI 词根辨析与趣味巧记引擎、改良艾宾浩斯 / FSRS 连续记忆留存曲线与完全自主的复习调度体系，并遵循 `impeccable` 设计规范，将平面杂志构成美学、遮罩驱动过场动效与 Apple 级留白丝滑阻尼融为一体。

---

## 核心特性总览

### 1. 「不背单词」式语境学习、查词生词本、随机报听写与联网词书广场
- **随时查词 + 在线实时联想补全 + 一键加入生词本**：学习页顶部常驻液态玻璃查词栏，输入时同步融合本地词库与在线词典实时候选（如 `ambiguous` 边输边出），支持在线英汉双语词典即时查义与 AI 深度解析，一键加入专属「我的生词本」并自动持久化词组与俗语。
- **零 API Key 自动双语词典直显 + 队列静默预取（仿「不背单词」开箱即用体验）**：即使完全不配置任何 API Key，进入单词卡片时系统也会自动接入免费双语词典（有道词典 JSON + Free Dictionary 回退）并**永久写入本地 Room 数据库**，同时静默预取队列中接下来的 2 个词条，开箱即直接展示**英文释义、标注「常考/生义」的一词多义、词性变形家族、双语例句、常用词组搭配、常见谚语/俗语与简明词根提示**；对仍缺失的地道俗语或深度熟词僻义，有 API Key 的用户可按需点击液态玻璃渐进式 AI 按钮继续深度补全。
- **已学单词选词随机报听写**：支持从已学词、生词本或当前词书自由勾词、每次随机打乱顺序，提供「纸笔语音报听写（可设每词读 1–3 遍与自动间隔，播完揭晓乱序答案核对）」和「手机盲打拼写核对」双模式，听写错词可一键同步至记忆曲线优先复习或设自由定时。
- **联网词书广场（集成在「学习」板块，50,000+ 真词永久本地离线）**：移除少量内置测试词书，默认保留「我的生词本」，并在「学习 -> 词书与联网选书」内置 14 套已验证可高速下载的开源全量词书（大学四级、大学六级、2025 考研红宝书、考研核心、雅思核心/高频、托福、GRE 3000/全量、高考 3500 乱序、专八 TEM-8、牛津 3000、商务英语 BEC、SAT），多 CDN 自动回退，同时支持自定义 URL 与本地 `JSON / CSV / TXT / Anki (.apkg)` 导入。
- **三层自然双语发音（单词 + 完整例句全可用）**：单词/短词组优先请求英/美真人语音并本地缓存；完整例句与习语接入免费在线英/美自然语音（按 SHA-256 哈希永久磁盘缓存供离线秒播），离线环境下无缝回退至 Android 原生 `TextToSpeech`（已按 Android 11–17 规范声明 `TTS_SERVICE` 查询与英/美口音级联回退）。

### 2. AI 助手独立对话页、「联想记忆」持久展示与俗语「问起源」
- **独立「AI 助手」主板块（底部导航第二栏）**：配置 API Key 后可与专属英语私教多轮交流；顶部提供**「学习状态感知」**开关并明确提示该能力——开启后 AI 可实时读取你的当前词书、每日计划进度、已学单词、低留存薄弱词、生词本与自由定时安排，内置一键串联写故事、薄弱词诊断、随机抽查等快捷指令；回复内置**原生 Compose Markdown 排版引擎**（完整渲染标题、加粗/斜体、列表、引用、代码块、对比表格与长按复制，零 `**`/`#` 等原始符号残留）。
- **安全可信的 BYOK 架构（设置 -> 配置学习助手）**：
  - 兼容任意 **OpenAI Chat Completions 协议**，内置一键预设：**DeepSeek、OpenAI、Gemini (OpenAI 兼容)、硅基流动 SiliconFlow、通义千问 DashScope、自定义中转站**。
  - API Key 通过系统 **`AndroidKeyStore`（AES-256-GCM）** 硬件级加密存储于本机，不经过任何第三方中转服务器；支持一键「测试连通性」并显示响应延迟。
  - **未配置保护流**：当用户尚未配置 API Key 时点击「联想」、「问起源」或「AI 补全」，会弹出确认弹窗供用户选择「前往配置助手」或「暂不跳转」。
- **底部「联想」按钮与持久内嵌展示（告别二次联想）**：
  - 点击卡片底部「联想」按钮，思考期间呈现高帧率**炫彩青紫珠光流体往复动画**；生成完成后自动持久化到 Room 数据库，并**直接内嵌展示在单词详情卡片中**——后续随时查看均立即可见，无需二次联想（仅在需要时可点右上角刷新）。
  - 针对免费词典中未涵盖的地道俗语或冷门熟词僻义，详情页内提供**Apple 液态玻璃质感、思考期呈渐进式填充动效的「AI 深度补充缺失项」按钮**（内置宽容容错解析器，兼容高多义词与推理解析模型），一次请求即可永久补齐。
- **俗语「问起源」档案**：
  - 每条地道俗语的中文语义右侧均配有专属**「问起源」**按钮，点击后以对称双幕拉开进入明暗极性反转的深色档案视图，按历史起源、字面意象、语义演变、地道用法四段娓娓道来并永久本地缓存。

### 3. 连续记忆留存曲线与完全自主的复习调度
- **连续记忆留存量化模型（`RetentionEngine`）**：
  - 采用改良艾宾浩斯 / FSRS-5 幂律遗忘曲线实时计算每个词条（单词、词组、俗语）的记忆留存率 $R(\Delta t, S) \in [0\%, 100\%]$：
    $$R(\Delta t, S) = \left(1 + \frac{19}{81} \cdot \frac{\Delta t}{S}\right)^{-0.5}$$
  - 每次「认识 / 模糊 / 忘记」都会动态更新记忆稳定度 $S$ 与难度 $D$，并通过解析反函数精确推算跌破用户设定阈值（默认 `75%`，可在 `50%–95%` 间自由调节）的时间点。
- **学习计划归属与复习驱动完全解耦**：
  - 每个单词、词组、俗语都拥有两条正交控制轴：
    1. **是否参与日常学习计划**（开启 = 参与新学队列；关闭 = 标为已熟练/无关紧要，移出常规学习计划）；
    2. **复习触发方式**（`系统曲线` / `自由定时` / `暂不复习`）。
  - **被排除出学习计划的词条依然可以独立挂载自由定时提醒**（例如“移出常规计划，但 30 天后提醒我回看一次”）。
- **今日复盘与到期复议闭环**：
  - 学完今日目标（或随时点击首页/日程中的「今日复盘」）后，可逐条检视当日所学并单独设定系统曲线或自定义日期时间。
  - **自由定时到期闭环**：到达设定时间后发送精准定向推送；点击通知直达该词条卡片（首页也支持一键顺延），完成回忆判定后**立即弹出下一轮决策窗**（继续自由定时 / 切回系统曲线 / 移出学习计划并可选保留远期提醒 / 彻底移出）。
- **词组与俗语独立建档复习**：
  - 设置页提供词组与俗语全局复习开关，同时卡片内每条词组与俗语均可独立排期、展开多条例句，复习流中作为独立卡片出场（俗语卡片同样保留「问起源」）。
- **分级推送与防打扰**：
  - 系统曲线低阈值词条由 `WorkManager` 智能合并为一条摘要通知防止刷屏；自由定时词条由 `AlarmManager` 准时定向单推；支持开机自恢复闹钟（`BootRescheduleReceiver`）与自定义夜间免打扰时段（默认 `23:00 – 07:00`）。

### 4. UI 设计、自定义图标与全屏预测性返回动效（Impeccable × Apple 液态玻璃 × 平面构成）
- **Apple 液态玻璃（Liquid Glass）与温润圆角 UI**：引入柔和环境光底衬、多层半透明磨砂面板、顶部折射光泽、方向性玻璃描边、悬浮液态玻璃胶囊导航栏与连续大圆角比例，兼顾高级杂志排版清晰度与柔和耐看的日常握持质感。
- **相册图片自定义桌面图标 + 6 款内置系统主图标**：在 `设置 -> 自定义应用图标` 中支持直接从手机相册导入任意 JPG/PNG/WebP/HEIC 图片作为桌面启动图标，支持实时预览、自定义桌面名称、「满铺填充 / 留白防裁切」双模式，并通过 Android 原生 `ShortcutManagerCompat.requestPinShortcut` 一键生成添加到手机桌面；同时保留 6 套内置原生自适应系统主图标一键切换。
- **全面屏跟手预测性侧滑返回（未松手可见下级界面、拉回可撤回）**：重构页面层级使下级页面实时存活在底层；Android 14–17 接入原生 `PredictiveBackHandler`（左右双边全面屏手势），Android 9–13 提供左侧边缘跟手拖拽兼容层——滑动过程中前景页面 1:1 缩成圆角液态玻璃卡并透出底层实时画面，往回拉即可丝滑撤回取消返回。
- **首次启动电影级开场介绍与 4 幕引导配置**：参考高对比平面构成与遮罩驱动过场动效（深渊墨黑开场 → 虹彩光环与双向发丝光轴展开 → 对称幕布极性揭开 → 38° 斜切擦除 / 圆形光圈展开 / 对称百叶拉幕切换步骤），引导新用户 30 秒完成每日目标、英/美口音与例句试听、第一本联网词书下载及可选 AI 密钥配置；支持随时跳过与在设置中重新观看。
- **遮罩驱动过场动效**：38° 斜切擦除进入学习舱、中心向两侧绘制的几何菱形发丝分割线、双幕拉开式俗语档案视图、底部「联想」炫彩往复流光按钮；全部采用零廉价回弹的 Expo-Out 曲线，并完整响应 Android 系统「移除动画」无障碍设置。

### 5. 纯本地隐私与一键 JSON 备份
- 零账号、零云端绑定；支持在设置页一键导出/恢复完整本地 JSON 备份（含词书、记忆曲线、自由定时与 AI 本地缓存，**出于安全默认不导出 API Key**）。

---

## Android 9 – 17（API 28 – 37）专项适配说明

| 版本范围 | 适配特性 | 实现方式 |
| :--- | :--- | :--- |
| **Android 9 – 17 (API 28–37)** | 全面屏沉浸式避让 | `enableEdgeToEdge()` + Compose `statusBarsPadding` / `navigationBarsPadding` / `imePadding` |
| **Android 9 – 17** | 硬件加密密钥库 | 原生 `AndroidKeyStore` AES-256-GCM（无废弃 `security-crypto` 依赖） |
| **Android 9 – 17** | 安全文件导入与备份 | Storage Access Framework (`OpenDocument` / `CreateDocument`) |
| **Android 12 – 17 (API 31+)** | 精准定时复习闹钟 | 运行时检测 `AlarmManager.canScheduleExactAlarms()`，已授权走 `setExactAndAllowWhileIdle`，未授权优雅回退 `setAndAllowWhileIdle` 并提供设置页一键引导 |
| **Android 13 – 17 (API 33+)** | 通知运行时权限 | 声明并动态申请 `POST_NOTIFICATIONS`；分设 `自定义定向` 与 `曲线摘要` 两个通知渠道 |
| **Android 14 – 17 (API 34+)** | 预测性返回手势 | `android:enableOnBackInvokedCallback="true"` + Compose `BackHandler` 完整接管 |
| **Android 16 – 17 (API 36–37)** | 大屏与折叠屏自适应 | 宽度 `< 600dp` 展示底部导航栏，`>= 600dp` 自动切换为侧边 `NavigationRail` |

---

## 词书导入格式参考

### 1. JSON 格式（支持完整词组、俗语与多例句）
```json
{
  "name": "我的专精词库",
  "englishTitle": "Personal Lexicon",
  "category": "自定义",
  "words": [
    {
      "word": "lucid",
      "phoneticUk": "/ˈluːsɪd/",
      "phoneticUs": "/ˈluːsɪd/",
      "partOfSpeech": "adj.",
      "meaningZh": "清晰易懂的；透亮的",
      "exampleEn": "Her lucid explanation clarified everything.",
      "exampleZh": "她清晰透彻的讲解让一切豁然开朗。",
      "phrases": [
        {
          "phrase": "lucid prose",
          "meaningZh": "明晰流畅的文字",
          "examples": [{"en": "Good writers favor lucid prose.", "zh": "好作家青睐明晰流畅的文字。"}]
        }
      ],
      "idioms": [
        {
          "idiom": "crystal clear",
          "meaningZh": "一清二楚",
          "examples": [{"en": "The plan is crystal clear.", "zh": "计划一清二楚。"}]
        }
      ]
    }
  ]
}
```

### 2. CSV 格式
自动识别表头（`word, meaning, phonetic, pos, example, exampleZh`），亦支持无表头的 `单词, 释义` 两列格式。

### 3. TXT 格式
支持每行 `word<TAB>meaning`、`word - meaning`、`word: meaning`、`word, meaning` 或每行单个英文单词（释义/词组/俗语可在卡片内按需点击「AI 补全」）。

### 4. Anki `.apkg` 格式
支持直接导入标准 Anki 牌组压缩包（自动解析内置 `collection.anki2 / anki21` SQLite 数据库并清理 HTML/音频标签）。

---

## 项目目录结构

```text
MomeWord/
├── PRODUCT.md                         # Impeccable 产品规格真相文档
├── DESIGN.md                          # Impeccable 视觉与动效设计系统文档
├── README.md                          # 项目总结与使用说明
├── build.gradle.kts / settings.gradle.kts / gradle/libs.versions.toml
├── app/
    ├── build.gradle.kts               # minSdk=28, compileSdk=36, targetSdk=36（全面兼容 Android 9–17）
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/font/              # 自托管可变字体 (Source Serif 4 / Manrope / JetBrains Mono)
        │   └── java/com/momeword/app/
        │       ├── MomeWordApp.kt
        │       ├── MainActivity.kt
        │       ├── domain/model/      # ReviewModels.kt, RetentionEngine.kt
        │       ├── data/
        │       │   ├── local/         # Room Entities/DAOs/DB, SettingsRepository, SecureKeyStore, AppIconManager
        │       │   ├── online/        # OnlineWordbookCatalog, DictionaryLookupService (零密钥双语直显+联想候选)
        │       │   ├── ai/            # AiAssistantClient.kt (OpenAI 兼容全协议 + 宽容 JSON 解析 + 上下文私教)
        │       │   ├── audio/         # PronunciationManager.kt (真人音频缓存 + TTS)
        │       │   ├── importer/      # WordbookImporter.kt, BackupManager.kt
        │       │   └── repository/    # MomeWordRepository.kt, SeedDataLoader.kt
        │       ├── notification/      # 精准闹钟、开机恢复、曲线检查 Worker、通知渠道
        │       └── ui/
        │           ├── theme/         # Theme.kt (深浅双色 + 自托管可变字体阶梯)
        │           ├── motion/        # MotionSystem.kt, PredictiveBackOverlay.kt (预测性侧滑返回)
        │           ├── components/    # LiquidGlass.kt, EditorialComponents.kt, MarkdownText.kt
        │           ├── screens/       # Home, Study, Onboarding, Wordbooks, Dictation, DictionaryLookup, AiTutorChat, Schedule, Settings, AiConfig
        │           ├── MomeWordViewModel.kt
        │           └── MomeWordRoot.kt
        └── test/java/com/momeword/app/
            └── RetentionEngineTest.kt # 记忆留存曲线、AI 宽容解析、零密钥词典与 Markdown 解析单元测试
```

---

## 本地构建与安装方式

项目已配置标准 Gradle Wrapper，可直接使用 Android Studio（Meerkat / Narwhal 及以上）打开 `d:\MomeWord` 运行，或在命令行构建：

```bash
# 运行全部单元测试（含 Release 配置）
./gradlew testReleaseUnitTest

# 构建正式版（Release）签名 APK（已启用 R8 混淆与资源压缩）
./gradlew assembleRelease
# 输出路径: app/build/outputs/apk/release/app-release.apk
# 正式签名密钥位于本地 keystore/momeword-release.jks（凭据在 keystore.properties，均已加入 .gitignore，请妥善备份以便后续无缝覆盖升级）

# 构建调试版（Debug）APK
./gradlew assembleDebug
# 输出路径: app/build/outputs/apk/debug/app-debug.apk
```

---

## 许可与隐私承诺

MomeWord 为纯本地离线优先学习软件，不收集任何用户行为数据或 API 密钥；所有学习记录、AI 生成缓存与语音缓存均完整保留在你的设备本地，随时可导出迁移。
