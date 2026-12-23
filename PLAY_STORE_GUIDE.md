# PitchBoard — Google Play 首次上架实操清单

本工程 (`pitchboard-android`) 已按 **Google Play 2025/2026 最新审核规范** 配齐：
- `compileSdk 35` / `targetSdk 35`（满足 Android 15 强制要求）
- `minSdk 24`（覆盖 98%+ 安卓设备）
- **0 个敏感权限**（甚至不含 `INTERNET`，数据安全表最简）
- 纯原生 Java + Material Design 3 + Android 15 Edge-to-Edge 安全边距适配
- 自动适配中英文系统语言（默认英文全球上架，中文系统自动显示中文）

---

## 第一步：在 Android Studio 里打正式签名包（`.aab`）
1. 用 **Android Studio** 打开本目录 `C:\Users\46107\.gemini\antigravity\scratch\pitchboard-android`。
2. 顶部菜单点击 **Build → Generate Signed App Bundle / APK...** → 选 **Android App Bundle**（Google Play 强制要求 `.aab` 格式）。
3. 第一次点击 **Create new...** 生成你的正式签名密钥文件（`.jks`）：
   - ⚠️ **务必把 `.jks` 文件、密码、Alias 备份到网盘/安全位置！** 以后每次更新都必须用同一个密钥签名（或者启用 Google Play App Signing）。
4. 选择 **`release`** 构建变体，生成 `app/release/app-release.aab`。
5. *(重要)* 上架前请到 `app/build.gradle` 把 `applicationId "com.pitchboard.football"` 改成你专属的全球唯一包名（例如 `com.你的拼音或品牌.pitchboard`），因为 Google Play 要求全网包名不能重复。

---

## 第二步：准备好 3 样商店必备素材
1. **高分辨率应用图标（512×512 PNG）**：已自动生成并保存在 `store_assets/play_store_icon_512.png`，直接上传 Play Console。
2. **手机截图（至少 2 张，建议 4 张）**：在 Android Studio 模拟器或真机上运行 App，分别截「计分计时」「互动战术板（拖拽+画线）」「历史战绩统计」界面。
3. **隐私政策网页链接（必填）**：
   - 项目里已经写好中英双语隐私政策 `docs/privacy_policy.html`。
   - 推到你的 GitHub 仓库 → 仓库 **Settings → Pages** 开启 GitHub Pages，即可免费获得一个永久 HTTPS 隐私政策网址填进 Google Play Console。

---

## 第三步：Google Play Console 关键表单怎么填（避免被打回）
- **数据安全（Data safety）**：全部选 **“否，我的应用不收集或共享任何必需的用户数据类型”**（因为本应用 0 权限纯离线）。
- **广告**：选 **“否，我的应用不包含广告”**。
- **应用访问权限**：选 **“所有功能均不受限制地开放使用”**（无需测试账号）。
- **内容分级**：填问卷全部选否，通常会拿到全年龄 **Everyone / PEGI 3**。
- **封闭式测试（个人新号必过关卡）**：
  - 2023 年底后注册的**个人** Google Play 开发者账号，正式发布前必须先走 **封闭式测试（Closed Testing）**：邀请至少 **12 名测试者（Gmail）连续 14 天** 选择加入测试，满 14 天后点击申请正式版（Production）审核！
