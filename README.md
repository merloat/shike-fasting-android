# 食刻 · Shike Fasting

> **找到适合自己的饮食节奏 · Find your natural eating rhythm**

一款完全本地优先、无广告、无需登录、严格遵循 **Material 3 Expressive** 设计语言的原生 Android 轻断食与个人健康习惯管理应用。

---

## 核心理念

- **科学严谨**：明确区分「客观断食计时」与「一般性生理科普」，不编造医学断言或人体检测结论。
- **轻松无压力**：不制造身材焦虑、不鼓励过度断食、不使用羞辱或内疚式提醒，随时支持提前结束或切换「仅记录健康数据」模式。
- **隐私与离线优先**：所有健康数据默认仅保存在本地 Room 数据库，默认排除系统自动云备份，无需注册、无广告 SDK、无外部 API 依赖。

## 主要功能

- **首页「今天」**
  - 深松绿 Material 3 Expressive 主计时卡片，基于绝对时间戳计算（支持杀进程、锁屏、跨午夜、修改开始时间与开机恢复）。
  - 快捷切换方案（12:12 / 14:10 / 16:8 / 自定义）、动态身体变化科普卡、饮水与体重双快捷卡、今日打卡与每日轮换科普。
- **方案选择与自定义节奏**
  - 12:12、14:10、16:8 对比卡片（含 24 小时刻度条与可折叠的科学依据/便利性对比）。
  - 12–16 小时 30 分钟步进自定义模式，提供可拖动 24 小时圆形时间选择器、晚餐/早餐双向推算、工作日/周末分设与自定义休息日。
- **「身体正在发生什么」可视化科普**
  - 6 个一般生理变化主题、原创矢量插画、权威资料来源，常驻科学免责说明与「出现不适怎么办」安全指南及一键停止断食入口。
- **打卡日历、体重与饮水管理**
  - 月/周视图自定义日历（颜色+形状+矢量图标多重标识，跨午夜按实际结束日归档不重复统计）、历史补打卡与撤销、身体感受（心情/饥饿/精力/睡眠）与温和里程碑。
  - 体重管理：内部统一按 `kg` 存储，支持 `kg / 斤 / lb` 无损换算、同日多记录保留、7 日移动平均趋势图（缺测日不补 0、防纵轴夸大）与隐藏体重数字模式。
  - 饮水管理：Compose Canvas 动态波纹液面球、两行一键补水网格、饮品分类（含热量饮品联动询问结束断食）与 7 日统计。
- **健康趋势与本地规则周报**
  - 多周期图表（断食柱状图、方案分布环形图、28 天打卡热力图、体重/饮水趋势）与纯本地规则生成的每周健康总结（每条附可展开的「计算依据」）。
- **离线健康知识中心**
  - 内置 20 篇简体中文科普文章，支持搜索、10 分类筛选、收藏、阅读历史、字号调节与深色阅读模式。
- **Android 原生体验**
  - 8 类独立本地提醒（免打扰、达标停水提醒、常驻 Chronometer 计时通知、通知快捷操作与重启/改时恢复）。
  - Jetpack Glance 2×2 / 4×2 / 4×4 桌面小组件、长按应用快捷方式、自适应单色主题图标、生物识别应用锁、SAF JSON/CSV 导出与冲突预览恢复、Health Connect 授权隔离预留接口。

## 技术栈

- **语言与界面**：Kotlin 2.1 · Jetpack Compose · Material 3 Expressive · Material You (Android 12+) · Edge-to-Edge
- **架构与异步**：MVVM · UDF · Coroutines · StateFlow · `HorizontalPager` 零销毁保活一级导航
- **持久化与后台**：Room Database（13 张表，显式迁移）· DataStore · WorkManager · AlarmManager · Jetpack Glance · BiometricPrompt · Kotlinx Serialization
- **最低支持**：Android 8.0 (API 26)，Compile / Target SDK 35

## 本地构建

环境要求：JDK 17 或 JDK 21、Android SDK Platform 35（Android Studio Ladybug+ 或命令行均可）。

```bash
# 运行 JVM 单元测试
./gradlew :app:testDebugUnitTest

# 构建 Debug APK
./gradlew :app:assembleDebug

# 构建开启 R8 压缩优化的 Release APK（约 3.1 MB）
./gradlew :app:assembleRelease
```

> 注：在发布到 Google Play 前，请在 `app/build.gradle.kts` 的 `release` 配置中替换为你自己的正式签名 keystore。

## 科普参考资料

内置科普内容与方案说明参考自以下公开权威健康机构与同行评审文献：
- Johns Hopkins Medicine
- Mayo Clinic
- NHS (National Health Service)
- National Institutes of Health (NIH)
- Anton et al., *Flipping the Metabolic Switch*, Obesity (2018) — PMC5783752
- Time-Restricted Eating Systematic Review — PMC12829361
- TIMET Randomized Controlled Trial, *Annals of Internal Medicine* (2024) — PMID: 39348690

## 健康免责声明

本项目为个人健康习惯记录工具，所提供的科普内容与本地数据分析仅作一般健康参考，不能替代执业医师的诊断、治疗或个体化医疗建议。未成年人、孕期或哺乳期人群、有进食障碍史的人群不建议自行尝试轻断食；糖尿病患者或需随餐服药人群请先咨询医疗专业人员。

## License

Copyright © 2026 **Merloat**. Licensed under the [Apache License 2.0](LICENSE).
