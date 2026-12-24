# DIY Media（q.diy.media）

> **版本**：首次公开发布为 **1.0.0**（versionCode 1），产物 `DIY Media.apk`。下方变更日志里的 1.0.1–1.7.0 是开发期的内部编号，公开发布的 1.0.0 即内部 1.7.0 的代码状态；页面标题、LSPosed 模块名与应用名均为 **DIY Media**。

独立的 LSPosed 模块，只保留「超级岛与媒体组件」页面上的功能：**媒体通知布局预设** 与 **超级岛布局预设**（各 6 个自带预设：系统默认 / 紧凑 / 大封面 / 标准 / 自定义 / 完全自定义，另有自定义/完全自定义另存出来的用户预设），以及每个预设的**高度滑块（80–240 dp）**、**点击行进入 XML 编辑器**、**长按改名/删除**、**设置备份与恢复**。界面按需移植了 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) v0.9.5-rc06 的配色、字阶与组件度量（见 q.diy.media.miuix），纯 framework 实现，不打包 Compose / miuix 依赖。

- 包名 / applicationId：`q.diy.media`
- 模块入口：`q.diy.media.HookEntry`（libxposed API 102）
- 作用域：`com.android.systemui`、`miui.systemui.plugin`
- 版本：1.0.0（versionCode 1），minSdk 33，targetSdk 34，compileSdk 35
- 已构建产物：`DIY Media.apk`（与 MediaDIY 同一签名证书 `diy`）

## 开源许可

本模块以 **GPL-3.0-only**（GNU General Public License v3.0）发布，许可全文见 [LICENSE](LICENSE)，
第三方来源、修改点与保留的声明见 [THIRD-PARTY.md](THIRD-PARTY.md)。

- 本模块参考了 [AritxOnly/HyperModifier](https://github.com/AritxOnly/HyperModifier) 与
  [limczhh/HyperLyric](https://github.com/limczhh/HyperLyric) 的源码与功能设计，两者均为 GPL-3.0（其
  `LICENSE` 是 FSF 原文、未声明 “or any later version”，故按 GPL-3.0-only 处理），本模块作为衍生作品
  整体按 GPL-3.0-only 发布。
- 界面配色 / 字阶 / 组件度量按需移植自 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)
  v0.9.5-rc06（Apache-2.0，全文见 [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt)）；`app/libs`
  里的 libxposed API / service jar 同为 Apache-2.0。Apache-2.0 与 GPLv3 兼容，整份作品仍以
  GPL-3.0-only 发布并保留其署名与许可全文。
- 没有 GPLv3 之外的附加限制：可再分发、修改、商用；没有「禁止转载 / 禁止二改 / 需授权」一类条款。
- 对应源码：每个 Release 附带的 **Source code (zip / tar.gz)** 即该版本 APK 的完整源码（tag 与版本号
  一致，如 `v1.0.0`）；`*.apk`、`*.jks`、`local.properties`、`keystore.properties` 由
  [.gitignore](.gitignore) 排除，不入库。
- 每个 `.java` 文件头部均带 `SPDX-License-Identifier: GPL-3.0-only` 与版权行；移植自 miuix 的
  `q.diy.media.miuix` 类与 AOD 相关类额外注明上游来源。

## 页面

主页（SettingsActivity，启动图标 + LSPosed 模块设置入口），用 q.diy.media.miuix 里按需移植的 miuix 组件搭建（SmallTopAppBar / SmallTitle / Card / BasicComponent / CheckMark / MiuixSwitch / Slider / TextButton / Dialogs）：

1. 媒体通知布局预设：系统默认 / 紧凑 / 大封面 / 标准 / 自定义 / 完全自定义（单选），从「自定义」「完全自定义」另存的用户预设插在对应行上方；副标题显示 `{n} dp`，完全自定义（含由它保存的用户预设）显示 `{n} dp · 整份 XML 替换`
2. 超级岛布局预设：同上，两个表面完全独立
3. 每个表面下方一个「{预设名}高度」卡片 + 滑杆，80–240 dp
4. 整行点击 → 进入该表面该预设的 XML 编辑器（「恢复该预设」「保存 XML」，custom/full 另有「保存为预设」）；右侧 26 dp 的勾（44 dp 触摸区）是单选开关
5. 长按自带预设（系统默认/紧凑/大封面/标准）→ 改名（可「用默认名称」）；长按用户预设 → 更改名称 / 删除（二次确认）；自定义/完全自定义无长按
6. 下半部分（自上而下）：`息屏(AOD)禁止媒体卡片折叠` 开关 → 整行宽按钮 `重新同步到LSPosed` → `备份数据` / `恢复数据` → 诊断卡片（`记录诊断日志` 开关、当前设置、LSPosed 同步状态、`清空诊断记录`、日志文本）
7. 长按页面标题「DIY Media」→ 隐藏 / 显示桌面图标，提示「桌面图标已隐藏」/「桌面图标已显示」（页面里不再有桌面图标开关）

## 目录

```
QDiyMedia/
├─ LICENSE                      # GPL-3.0-only 全文（FSF 原文，未改动）
├─ THIRD-PARTY.md               # HyperModifier / HyperLyric / miuix / libxposed 的来源与许可
├─ licenses/Apache-2.0.txt      # Apache-2.0 全文（miuix 移植部分与 libxposed jar）
├─ .gitignore                   # 排除 build/、*.apk、*.jks、local.properties、keystore.properties
├─ gradlew / gradlew.bat / gradle/wrapper/   # Gradle 8.11.1 wrapper
├─ build.ps1                    # assembleRelease 包装脚本（优先本机 Gradle，其次 gradlew）
├─ settings.gradle.kts / build.gradle.kts / gradle.properties / local.properties
├─ DIY Media.apk                # 已签名的 release 产物（开发期内部版本 QDiyMedia_v*.apk 同目录）
└─ app/
   ├─ build.gradle.kts          # namespace q.diy.media，Java 17，compileOnly libxposed 102
   ├─ libs/libxposed-api-102.jar
   └─ src/main/
      ├─ AndroidManifest.xml
      ├─ resources/META-INF/xposed/{java_init.list,module.prop,scope.list}
      ├─ res/values/{strings.xml,themes.xml} + mipmap-*/ic_launcher.png
      └─ java/q/diy/media/
         ├─ HookEntry.java            # XposedModule 入口
         ├─ Settings.java             # remote prefs 镜像 + 默认值
         ├─ PrefsStore.java           # 设置页写 prefs（含「冻结」语义）
         ├─ SettingsActivity.java     # 主页面（纯 View + 移植的 miuix 组件）
         ├─ EditorActivity.java       # XML 编辑器
         ├─ BackupStore.java          # 备份/恢复 JSON（SAF Uri 读写）
         ├─ miuix/                    # 按需移植的 miuix 组件（纯 framework，无依赖）
         │  ├─ Theme.java             # 配色 / 字阶 / 间距 token、系统栏
         │  ├─ Card.java / SmallTitle.java / SmallTopAppBar.java / BasicComponent.java
         │  ├─ MiuixSwitch.java / CheckMark.java / Slider.java / TextButton.java
         │  └─ Dialogs.java           # 28 dp 圆角对话框：确认 / 菜单 / 改名 / 另存预设
         ├─ Templates.java            # 编辑器初始模板
         ├─ PresetDefaults.java       # 内置紧凑 / 大封面 / 息屏 XML
         ├─ MediaLayout.java          # ConstraintSet 打补丁、超级岛根高度同步
         ├─ ConstraintPlan.java       # XML → 约束计划（白名单属性、缓存、回退）
         ├─ PresetViewProperties.java # 视图级属性与隐藏视图
         ├─ LargeCoverStyle.java      # 大封面封面圆角 / 文本 / 按钮样式
         ├─ HyperProgressGeometry.java# 进度条几何
         ├─ SuperIslandContentMargin.java
         ├─ AodPreparation.java / AodLayoutTransition.java  # 息屏排版与过渡
         ├─ ResourceOverrides.java    # qs_media_session_height_expanded 等 dimen 覆盖
         ├─ RefreshRegistry.java      # 设置变化后按表面定向刷新
         ├─ IslandHostHooks.java      # 插件侧超级岛容器高度
         ├─ SystemUiHooks.java        # SystemUI / 插件全部 hook 安装
         └─ ReflectiveAccess.java     # 反射辅助
```

## 构建

需要 JDK 17+（本机用 JDK 21）、Android SDK platform `android-35`、build-tools；Gradle 由仓库自带的
wrapper 提供（8.11.1）。

```powershell
# Windows
.\gradlew.bat assembleRelease
# 或者本机的包装脚本（优先用本机已装的 Gradle，找不到再用 gradlew）
powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1
```

- SDK 位置：在 `local.properties` 写 `sdk.dir=...`，或设置 `ANDROID_HOME`。
- 签名：`app/build.gradle.kts` 从项目根目录的 `keystore.properties` 读签名信息（**不入库**，模板：
  `storeFile=...`、`storePassword=...`、`keyAlias=...`、`keyPassword=...`，也可用同名环境变量）。
  没有该文件时 release 退回 debug 签名，功能一致、但与已安装版本签名不同（需先卸载再装）。
- 产物：`app/build/outputs/apk/release/app-release.apk`，`build.ps1` 会把它复制成
  `DIY Media.apk`。
- 本机环境相关的环境变量（`JAVA_HOME`、`ANDROID_HOME`、`GRADLE_USER_HOME`）与自定义 Gradle 路径写在本地
  `build.env.ps1` 里，该文件不入库。

构建链与 1.6.0 相同：AGP **8.9.3**、纯 Java 17、`compileSdk = 35`、`minSdk 33 / targetSdk 34`、`isMinifyEnabled = false`；依赖只有 `libxposed-api-102`（compileOnly）与 `libxposed-service`（打包）。不引入 androidx / Compose / miuix。

## 安装

1. 安装 `DIY Media.apk`（此前装过内部版 1.7.0 / versionCode 20 的，先卸载再装）
2. LSPosed 管理器中启用模块，作用域勾选「系统界面」（`com.android.systemui`，插件 `miui.systemui.plugin` 会自动跟随）
3. 重启系统界面（或重启手机）
4. 打开「超级岛与媒体组件」设置预设与高度

## 与 HyperModifier 的差异（只留截图里有的功能）

保留：两个表面的 5 个预设、单选与「冻结」语义（改媒体通知预设/高度时同时冻结超级岛侧当前值）、高度滑块 80–240 dp、每个预设的 ConstraintSet XML 编辑/恢复/保存、大封面样式、息屏排版与过渡、资源 dimen 覆盖、设置变更定向刷新。

未包含：停用开关、媒体通知底部浮光 / 进度条光效、息屏收起/常显高度滑块（息屏高度固定 80 dp）、息屏隐藏按钮与设备切换、超级岛白名单、底部间距、下拉把手隐藏、自定义背景、XML 预览、其他 SystemUI 功能页。

## 运行时要点

- 模块 XML 是叠加在系统 ConstraintSet 之上的增量补丁：`-1` 表示清除锚点（UNSET），清空某个属性会保留系统原值；把「干净版」（去掉 `-1`）XML 粘进来会破坏布局。
- `Settings` 在模块进程与 SystemUI 进程各自通过 `getRemotePreferences("media_settings")` / `getSharedPreferences("media_settings")` 共享同一份偏好；UI 写完调用 `Settings.load(prefs)` 并 `commit()` 保证立即生效。
- 运行时只依赖 `android.jar` 公共 API + libxposed 102（compileOnly）；HyperOS 内部类全部走 `Class.forName(name, false, loader)` 与反射，单个 hook 失败只记日志。

## 1.0.1 诊断与兼容性修正

- 新增「注入诊断」区（主页面底部）：显示当前解析到的设置快照与系统界面进程回传的注入记录；记录为空即代表 SystemUI 进程从未回调本模块（LSPosed 未启用 / 作用域未勾选 / 需要重启系统界面，或 LSPosed 框架版本不支持 libxposed API 102）。
- 诊断回传路径：SystemUI 进程 `Diag` 批量日志 → 显式广播 `q.diy.media.DIAG` → `DiagReceiver` 存入模块 `diagnostics` 偏好；同时写 logcat（tag `QDiyMedia`）与 LSPosed 日志（tag `QDiyMedia`）。
- 注入时机：`onPackageLoaded` 仅提前挂 `PluginInstance$PluginFactory.createClassLoader`（否则插件类加载器早已创建，超级岛侧 hook 永远装不上）；完整安装在 `onPackageReady`，并在 5 秒后重试一次，覆盖启动后才可解析的类。
- 布局资源匹配不再只依赖 OS 4.0.2.0 的固定 id：`ConstraintSet.load(Context,int)` 按 `miui_media_session_normal` / `miui_media_session_island_normal` / `miui_media_session_album_normal` 在资源表里反查（旧 id 仍作兜底）；视图 id 与 dimen 也在 `context.packageName`、`com.android.systemui`、`miui.systemui.plugin` 间回退并缓存。
## 1.0.2 修复「设置改了不生效，永远停在标准预设」

根因：libxposed API 102 在目标进程里的 `getRemotePreferences()` 拿到的是 LSPosed 维护的远程偏好**只读快照**，模块 App 自己 `SharedPreferences` 的改动不会自动流进去；日志里 SystemUI 每次读到的都是 `preset=standard, heights=150/150, xmlChars=0`，所以始终画的是标准预设几何。

修复：按 HyperModifier 的做法接入 `io.github.libxposed:service`（打包为 `libs/libxposed-service-102.jar` + `libs/libxposed-service-interface-102.jar`，并在清单里声明 `q.diy.media.XposedService` provider）：

- `MediaApp`（Application）在 `onCreate` 注册 `XposedServiceHelper.registerListener(this)`；
- `RemoteSync` 绑定到 LSPosed 服务后用 `service.getRemotePreferences("media_settings")` 做差分写入（增/改/删），LSPosed 随即通知 SystemUI 进程里已注册的监听器 → `Settings` 重载 → `RefreshRegistry.onSettingsChanged()` 定向重画；
- 每次本地 `media_settings` 变化自动排队合并同步；绑定成功时先全量推一次，保证离线改过的值也能补上；
- 设置页「注入诊断」区新增「LSPosed 同步：…」状态行与「重新同步到 LSPosed」按钮。
- 同时收敛诊断日志：插件类加载器按实例去重，已安装的 hook 不再重复刷屏。
## 1.0.3 新增「息屏显示 - 禁止媒体卡片折叠」（默认开启）

参考 HyperLyric（`NotificationMediaFullAodHook` / `NotificationMediaFullAodAnimatedHeightHook` / `MediaCardRuntimeConfig.AlwaysOnDisplay`）实现，开关在设置页「息屏显示」分区，默认 `true`（键 `aod_disable_media_card_collapsing`）。

- `AodKeepExpanded`：开关判定 + 解析展开高度（`qs_media_session_height_expanded` dimen，会被本模块的资源 hook 换成当前预设高度）。
- `MiuiMediaViewControllerImpl.onFullAodStateChanged(boolean)`：进入 Full AOD 且开关开启时改为 `chain.proceed(false)`，原生控制器不会隐藏进度条/切换息屏高度，卡片保持展开；同时维护 `Settings.aodActive` 与 `Settings.inFullAod`（`inFullAod = aodActive && !开关`），因此展开态预设布局、大封面色调等不会被息屏分支替换。
- `MiuiMediaHeaderView.setAnimateHeight(int)`：新增 hook。`0` 是 NotifiFullAodController 的完成/复位哨兵，原样透传；其余非零高度在开关开启时替换为展开高度，避免息屏过渡把卡片头压扁。
- `AodPreparation.beforeWakeAnimation` 在开关开启时直接跳过（不再提前切到紧凑息屏布局）。
- 运行中切换开关会通过 `RefreshRegistry.onSettingsChanged()` 立刻重算 `inFullAod` 并重载通知面布局。
## 1.0.4 编辑框可滚动 + 布局修改保存即生效

- 编辑器：`EditText` 在 `ScrollView` 里无法上下滑动（父容器抢走手势）。设置 `setNestedScrollingEnabled(true)`、竖向滚动条常显，并在触摸时 `requestDisallowInterceptTouchEvent(true)`（抬起/取消时恢复），代码框内即可上下滑动查看完整代码。
- 实时生效改造（保存 XML 后无需重启作用域）：
  1. `Settings.generation` 每次应用设置快照自增；`PendingMediaConstraint` 记录 patch 时的 `generation`，`stale()` 判定缓存布局过期。
  2. `RefreshRegistry.reapply()` 改为主线程 `Handler` 调度并**取消 `isAttachedToWindow()` 门槛**：之前编辑 XML 时媒体卡片处于未挂载状态（在模块 App 里），reapply 被直接跳过，所以只能等 SystemUI 重启重新 load 才生效；现在未挂载的卡片也会 `load()+applyTo()`，挂载后立即是新布局。`reapplyImmediately()` 同步去掉该门槛。
  3. `ConstraintSet.applyTo(View)` hook 改为 `RefreshRegistry.onConstraintApplied(...)`：注册目标视图；若该 ConstraintSet 的 generation 过期（或此前未被 load hook 记录，如 hook 安装前就创建的），立刻 `reapply()`（`reload` = 重新 `load(stock)` + 按当前 XML patch + 再 `applyTo`）；`ConstraintSet.load` hook patch 后 `markPatched()` 防止重复。
  4. 新增直推通道：模块 App 每次写入设置（含 XML 保存）在 `RemoteSync` 里既做 LSPosed 远程偏好差分推送，又广播 `q.diy.media.SETTINGS_CHANGED`（带 `SettingsSnapshot` JSON），SystemUI/插件进程的 `HookEntry` 动态注册接收器（`RECEIVER_EXPORTED`）→ `Settings.applySnapshot()` → `RefreshRegistry.onSettingsChanged()`。不依赖 LSPosed 远程偏好监听是否回调。

## 1.0.5 编辑页可达 + 全部修改实时生效 + 诊断记录开关

- 编辑页入口：每个预设行右侧新增明确的「编辑」按钮（原先把入口只放在标题文本列上，点击区域不可靠）；`EditorActivity` 构建页面整体包 `try/catch`，即使某一步抛异常也会打开页面并把异常写入诊断记录（`[app] editor failure`），不再出现「点了没反应」；`MediaApp` 安装全局未捕获异常记录器（`[app] crash on ...`），模块 App 崩溃同样落到诊断记录里。设置页与编辑页 `onResume` 都会再触发一次快照同步。
- 实时生效（与 LSPosed 偏好推送解耦的独立通路）：新增 `LiveMedia`。`PresetViewProperties.apply()` 每次都会记住当前媒体根视图（弱引用）并检查 `Settings.generation`，过期就用**新建的 `ConstraintSet`**（`load(当前预设 xmlId)` → 模块 load hook 打补丁 → `applyTo(视图)`）重新应用到活的视图；`RefreshRegistry.onSettingsChanged()` 在原有 `PendingMediaConstraint.reapply()` 之外再调 `LiveMedia.refreshAll()`，所以预设切换、高度滑块、XML 保存、息屏开关都走同一条立即生效路径。视图/主线程约束：只在主线程应用，`ThreadLocal` 防重入。
- 接收端兜底：`HookEntry` 的广播接收器在 `currentApplication()` 为空或注册失败时每 1.5s 重试（最多 10 次）；模块 App 每次同步即时广播一次、600ms 后再补一次（覆盖 SystemUI 启动时接收器尚未注册的窗口）。
- 诊断记录开关：设置页「注入诊断」新增开关「记录诊断日志」（prefs key `diagnostics_enabled`，默认开启）。关闭后：
  - 目标进程 `Diag.log()` 直接返回（不组日志、不缓存、不广播、不写 LSPosed 日志）；`Diag` 的定时 flush 也直接清空缓冲。
  - 模块 App 侧 `AppLog`（同步状态、崩溃、编辑页异常）同样不再写入 `diagnostics` 偏好。
  - 已有记录保留，可用「清空诊断记录」清除。
- 模块 App 侧同步状态也写入诊断记录：`[app] sync remote=... bound=... broadcast=sent|failed ...`，与系统界面侧的 `settings snapshot received` / `settings changed` / `settings applied live` 一一对应，方便确认断在哪一环。

## 1.0.6 编辑区改为页内展开 + 超级岛高度实时生效

- 编辑布局不再启动第二个 Activity：新增 `EditorPanel`，点某行「编辑」或行文字后在**当前设置页内**展开该预设的 XML 编辑区（含「恢复预设 / 保存 / 收起」），彻底绕开 `EditorActivity` 启动即闪退的问题。编辑区构建失败时会在页内显示错误并写入 `[app] editor failure`，不再让 App 退出。
- 若上一次运行留下崩溃记录（`[app] crash`），设置页顶部会用红字显示该堆栈，便于定位。
- 超级岛高度实时生效：
  - 新增 `IslandHostHooks.refreshMediaIslandHeight()`：记录每个已展开过的 `DynamicIslandBaseContentView` 宿主与当时的 `updateExpandedSize(w,h,data)` 参数（弱引用，不持有 View），岛屿高度设置变化时在主线程重跑一次 `updateExpandedSize`，让宿主缓存的 `expandedViewHeight` 立即更新。
  - `RefreshRegistry.onSettingsChanged()` 在 `islandChanged` 时同时调用 `MediaLayout.refreshMediaIslandRoots()`（同步玩家根 `calHeight`/布局高度并重测）与 `IslandHostHooks.refreshMediaIslandHeight()`（同步宿主容器高度），再叠加 `LiveMedia.refreshAll()` 重刷岛屿 ConstraintSet 的 `media_bg_view` 高度，三处一起改，当前正在显示的超级岛会立刻变高/变矮。

## 1.7.0（内部编号，对应公开发布的 1.0.0）按需移植 miuix 组件重构界面（不打包 Compose）

直接以 1.6.0 的纯 Java 源码为基线改界面：把 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) v0.9.5-rc06 里本模块实际用到的组件「按需移植」成 framework 实现，放在 `q.diy.media.miuix` 包，**不引入 Compose 运行时，也不引入 miuix 依赖**。

| miuix 上游（v0.9.5-rc06） | 本地实现 | 取用的度量 / 配色 |
|---|---|---|
| `theme/Colors.kt` | `values/colors.xml` + `values-night/colors.xml` | 浅色：页面 `#FFFFFF`、卡片 `#F7F7F7`、主色 `#3482FF`、摘要 `#99000000`、提示 `#8C93B0`、按钮底 `#F0F0F0`、分隔 `#E0E0E0`；深色：页面 `#1B1B1B`、卡片 `#242424`、主色 `#277AF7`、摘要 `#80FFFFFF`、提示 `#787E96`、按钮底 `#434343`、分隔 `#393939` |
| `theme/TextStyles.kt` | `Theme.text` | title3 20 sp、headline1 17 sp、body2 14 sp、subtitle 14 sp 粗体、footnote 11–13 sp |
| `basic/Card.kt` | `miuix/Card` | 圆角 16 dp、insideMargin 0，页面边距 12 dp |
| `basic/SmallTitle.kt` | `miuix/SmallTitle` | subtitle 14 sp 粗体、左右 28 dp、上下 8 dp |
| `basic/Component.kt` | `miuix/BasicComponent` | 最小高 56 dp、内边距 16 dp、标题 17 sp + 摘要 14 sp |
| `basic/Switch.kt` | `miuix/MiuixSwitch` | 49×28 dp 胶囊轨道、20 dp 滑块、起始 4 dp、行程 21 dp、轨道颜色插值 + 180 ms 动画 |
| `basic/RadioButton.kt` | `miuix/CheckMark` | 26 dp 勾选路径（视口 56，`M 10.9 29 L 23.1 40.8 L 44 16`，描边 7/56，圆头圆角） |
| `basic/Button.kt` | `miuix/TextButton` | 圆角 16 dp、secondaryVariant 底 + onSecondaryVariant 文字 17 sp、最小高 40 dp、内边距 16/13 dp |
| `basic/Slider.kt` | `miuix/Slider` | 6 dp 圆角轨道 + 22 dp 滑块（framework SeekBar 承载） |
| `basic/TopAppBar.kt` | `miuix/SmallTopAppBar` | 56 dp 小顶栏、40 dp 返回按钮、20 sp medium 标题 |
| `overlay/OverlayDialog.kt` | `miuix/Dialogs` | 28 dp 圆角、最大宽 340 dp、遮罩 0.3（浅）/ 0.6（深）、18 sp 粗体标题、16 sp 圆角输入框 |

- 页面结构（定稿）：崩溃横幅（有崩溃时）→ 媒体通知布局预设 → 超级岛布局预设 → 息屏(AOD)禁止媒体卡片折叠 → 重新同步到LSPosed → 备份数据 / 恢复数据 → 诊断卡片；每个表面 = 预设卡片（行间 1 dp 分隔线）+ 高度卡片（标题行显示 `{n} dp` + SeekBar）。
- 行为逐条对齐 1.6.0：整行点击进编辑（无「编辑」按钮）、右侧勾选为单选、自带预设长按改名（含「用默认名称」）、用户预设长按改名 / 删除（二次确认）、保存为预设插在对应行上方并沿用当前高度、高度滑杆 80–240 dp（松手才写 prefs，拖动时只更新显示）、双表面独立、备份/恢复 SAF（`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT` + `onActivityResult`，JSON 结构不变）。
- 状态刷新：页面永远从 `Settings` 快照重读；每次写入后 `refresh()` 在下一帧重建视图（保留滚动位置），`onResume` 里 `Settings.load` + 重建 + `RemoteSync.requestSync()`。
- 备份/恢复代码独立成 `BackupStore.java`（沿用 1.6.0 的 JSON 结构：`format` / `version` / `created` / `values`，4 MB 上限）。
- 体积：`QDiyMedia_v1.7.0.apk` 618,915 字节（1.6.0 为 600,119 字节），dex 只有 classes.dex（270 KB）+ 560 B 的 classes2，无 androidx / Compose / miuix 类。
- 主题：`AppTheme` 仍是 `Theme.DeviceDefault.DayNight`，追加 `windowBackground` / `statusBarColor` / `navigationBarColor` = `@color/page_bg` 与浅色状态栏图标；`values-night` 覆盖整套配色与主题，跟随系统深浅色。

### 1.7.0 界面微调与「恢复该预设」修正

- **恢复该预设（已保存预设）**：`EditorActivity.restorePreset()` 对用户预设改为把编辑器文本重置成该预设自己保存的 XML（`UserPresets.Preset.xml`），不再调用 `PrefsStore.resetPreset`（原先会把它退回 `自定义` / `完全自定义` 的默认模板）。自带预设仍按原逻辑恢复内置文档与默认高度。
- **删除说明文字**：首页总说明、两个表面的分区说明、编辑页「正在编辑…」与属性说明卡片全部移除；`息屏显示` / `桌面图标` / `备份与恢复` / `注入诊断` 四个分区标题一并删除。
- **预设行副标题**：去掉 `· 点击编辑布局`；`完全自定义` 以及由它保存出来的用户预设（`Settings.isFullCustom` 为真）显示 `{n} dp · 整份 XML 替换`，其余只显示 `{n} dp`。
- **分区副标题字号**：`miuix/SmallTitle` 由 14 sp 提到 16 sp（`媒体通知布局预设` / `超级岛布局预设`）。
- **编辑页标题带预设名**：`媒体通知布局 XML · 大封面`、`超级岛媒体布局 · 自定义`（用 `Settings.label(preset, island)`，改名后的用户预设同样显示自己的名称）。
- **桌面图标**：删掉原「桌面图标」分区与开关，改为长按顶栏标题「超级岛与媒体组件」（`SmallTopAppBar.create(..., onTitleLongClick)`）切换 `hide_launcher_icon`，`LauncherIcon.apply` 后提示「桌面图标已隐藏」/「桌面图标已显示」。
- **息屏开关文案**：`禁止媒体卡片折叠` → `息屏(AOD)禁止媒体卡片折叠`。
- **下半部分布局**（按参考图）：AOD 开关卡片 → 整行宽 `重新同步到LSPosed` 按钮 → `备份数据` / `恢复数据` 一对 → 诊断卡片（开关、两行状态、`清空诊断记录`、日志）；`重新同步到LSPosed` 由诊断卡片内移出到 AOD 开关下方。
- **用户预设的高度快照**：`UserPresets.Preset` 新增 `savedHeight`（JSON 同名字段，旧备份/旧数据没有该字段时回退为 `height`）。`保存为预设` 时把当时的 `height` 同时写入 `savedHeight`；`保存 XML` 也刷新一次该快照（`PrefsStore.setXml` → `withSavedHeight`）；滑块只改 `height`（`withHeight`），不动快照。`恢复该预设` 对用户预设：编辑器文本 = 该预设保存的 XML，同时 `PrefsStore.setHeight(..., savedHeight, ...)` 把高度写回快照值并推送同步，提示「已恢复该预设（布局与高度）」。
- **内置「大封面」默认布局换新**：`DefaultPresets.LARGE_COVER_NORMAL` / `LARGE_COVER_ISLAND` 取自 维护者提供的 `媒体通知大封面默认布局.txt` 与 `超级岛大封面默认布局.txt`（291 行 ConstraintSet，与文件逐字符一致，dex 内已核对）。相对最初的内置默认：媒体通知侧 `media_elapsed_time` 与 `media_progress_bar` 的 `android:layout_marginStart` 恢复为 12dp（与 1.6.0 相同），超级岛侧同样由 14dp 改为 12dp；其余 289 行完全相同。
- 体积：`QDiyMedia_v1.7.0.apk` 616,335 字节。

## 1.6.0 自定义 / 完全自定义「保存为预设」、预设改名与删除

- **保存为预设**：`EditorActivity` 在「恢复该预设 / 保存 XML」下方新增整行宽的「保存为预设」按钮（只在 `custom` 与 `full` 两个预设的编辑页出现，两个表面都有）。点击弹出输入框填预设名称（默认填「自定义 N」/「完全自定义 N」，最长 24 字），把编辑器里的**当前 XML** 与**该预设当前高度**一起存成新预设，随后返回设置页即可看到。保存后当前选中的预设与布局不变。
- **插入位置**：从「自定义」保存的预设插在「自定义」行上方，从「完全自定义」保存的插在「完全自定义」行上方，两个表面各按各的列表。
- **实现方式**：新预设记录 `kind`＝`custom` 时走增量补丁（与「自定义」同一条 `ConstraintSet` 合并路径，只写 XML + 高度）；`kind`＝`full` 时走整份替换（与「完全自定义」同一条 `ConstraintsPlan.applyFull` 路径）。
- **长按**：自带预设（系统默认/紧凑/大封面/标准）长按只能改名（对话框另带「用默认名称」重置）；自己保存的预设长按弹出「更改预设名称 / 删除预设」，删除前二次确认，被删的预设若正被选中则该表面回落到「自定义」或「完全自定义」；「自定义」「完全自定义」两行无长按。行内文字列改为不可点击，和行共用点击/长按，避免吞手势。
- **存储**：`user_presets_normal` / `user_presets_island`（JSON 数组，每项 `{id,name,kind,height,xml}`，id 前缀 `u_`）、`preset_names_normal` / `preset_names_island`（自带预设的改名映射）。都走 `RemoteSync` 全量快照自动下发，并纳入备份/恢复；`RefreshRegistry.changedSurfaces()` 把两个数组算进对应表面的变化检测，改名/删除/改 XML 都会立即刷新。
- 其余查询（`presetXml` / `heightFor` / `isFullCustom` / `label`）都按预设 id 解析，用户预设不会被误当成自带预设。

## 1.5.2 按 `QDiyMedia-20261224-1117.json` 再对齐默认配置

与 1.5.1 相比两处变化：

1. `media_island_layout_preset`：`standard` → **`large_cover`**（媒体通知与超级岛默认都用大封面），`Settings` 中三处 default 同步改为 `LARGE_COVER`。
2. `large_cover_media_xml`（媒体通知侧）换成新内容：`@id/media_bg_view` → `@id/media_bg`（媒体通知表面没有 `media_bg_view`，修正了 id 引用），`DefaultPresets.LARGE_COVER_NORMAL` 已换为此文档（13898 字符）。

其余键值与 8 份 XML 的哈希保持不变（compact 双向、large_cover 超级岛、standard 超级岛、custom 媒体通知、完全自定义双向）。

## 1.5.1 超级岛默认预设改为标准（按 `QDiyMedia-20261224-1112.json`）

- 与 1.5.0 相比，`QDiyMedia-20261224-1112.json` 只有一处不同：`media_island_layout_preset` 由 `custom` 改为 `standard`（其余键值与 8 份 XML 的哈希逐一比对完全一致）。
- 因此 `Settings.mediaIslandLayoutPreset` 字段默认值、`applyValues()` 缺省回退、`activePreset(true)` 的回退值统一改成 `STANDARD`。超级岛默认回到 150 dp 的「标准」布局 + `standard_media_island_xml`。
- 该备份中不存在的键（`large_cover_media_xml`、`standard_media_*`、`system_media_island_xml`）仍按 1.5.0 的内置默认生效；其中 `large_cover_media_xml` 的内置默认正是原值，实际效果不变。

## 1.5.0 内置默认预设改为导出的那份配置

依据 `QDiyMedia-20261224-1107.json`（format=`q.diy.media.backup`）把**所有预设的默认值**整体替换。新增 `DefaultPresets.java`（Java 文本块常量，App 与 SystemUI 进程共用），`Settings` 的字段默认值与 `applyValues()` 的缺省回退、`bundledXml()`、`defaultNormalHeight()/defaultIslandHeight()` 全部同步；`Templates.forPreset/fullXml` 改为直接取 `Settings.bundledXml`。

| 项 | 默认值（来自备份） |
|---|---|
| 媒体通知预设 / 超级岛预设 | `large_cover` / `custom` |
| 媒体通知高度 | system 185、compact 84、large_cover 132、standard 150、custom 185、full 185 |
| 超级岛高度 | system 168、compact 84、large_cover 132、standard 150、custom 168、full 168 |
| 息屏显示「禁止媒体卡片折叠」 | 开 |
| 诊断记录 / 隐藏桌面图标 | 关 / 关 |
| 预设 XML | compact 双向、large_cover 双向、标准·超级岛、自定义·媒体通知、完全自定义双向（8 份，与备份逐字节一致） |

- 空值语义保持：`system_media_xml`、`custom_media_island_constraint_set_xml` 仍为默认空（走系统原值 / 最小模板）。
- 「恢复该预设」和编辑器初始文本都用新的默认文档；与默认文本相同保存时仍写空串（回落默认）。
- 清理：删除不再使用的 `FullTemplates.java`，`PresetDefaults` 只保留 `AOD_XML`（息屏折叠态用）。

## 1.4.0 备份与恢复、两种表面彻底独立、去掉「编辑」按钮

- **备份与恢复**：设置页新增「备份与恢复」区。`备份数据` 走 `Intent.ACTION_CREATE_DOCUMENT` 弹出系统文件管理选择保存位置，把本模块全部设置写成 JSON（`{"format":"q.diy.media.backup","version":1,"created":…,"values":{…}}`，初始文件名 `QDiyMedia-yyyyMMdd-HHmm.json`）；`恢复数据` 走 `Intent.ACTION_OPEN_DOCUMENT` 选文件，校验 `format` 后 `clear()` 再整体写回、`Settings.load`、`RemoteSync.requestSync()`（远程偏好 + 快照广播）并刷新页面，恢复后立即生效。
- **媒体通知与超级岛互不影响**：`Settings.activePreset(true)` 不再继承媒体通知的预设（`media_island_layout_preset` 缺省即它自己的默认 `standard`）；`Settings.heightFor(preset, true)` 不再回落到媒体通知高度，改用新增的 `defaultIslandHeight()` 表（system/full 168dp、compact 80dp、large_cover 144dp、standard/custom 150dp）；`Settings.defaultHeight()` 按表面返回各自默认值；`PrefsStore.select/setHeight` 删除了原来为"冻结"另一面而顺手写入另一面 key 的逻辑，改一次只动本表面的 key。
- **去掉「编辑」按钮**：预设行右侧的 `Button` 删除，整行（除单选按钮外，含文字列）可点，带 `selectableItemBackground` 触摸反馈；点击仍调用 `openEditor(preset, island)` 打开对应表面的 XML 编辑器；副标题保留「{n} dp · 点击编辑布局」提示。
- **页面说明**同步为「媒体通知与超级岛的预设、高度、布局互不影响」，并提到备份与恢复。

## 1.3.0 修复与 HyperTweak「隐藏控制中心日期」的冲突

- 症状：本模块启用任意预设时，HyperTweak 的「隐藏控制中心日期」失效（控制中心头部日期又显示出来）。
- 根因：`ConstraintSet.applyTo(...)` 是 SystemUI 全局方法，我们却把每一次 applyTo 都当成媒体卡片接管。
  `ControlCenterHeaderController.updateConstraint()` 每次都 `new ConstraintSet()`（含 `normal_control_center_date_view`
  约束，`PropertySet` 默认 `visibility=VISIBLE`）并 `applyTo(ControlCenterHeaderView)`；我们的钩子在
  `chain.proceed()` 之后给这份集合注册了 `PendingMediaConstraint`，post 到主线程后对**同一个对象**
  `ConstraintSet.load(media XML)`（`load` 只合并不清空，宿主约束仍在）再 `applyTo`，`applyToInternal` 就对日期执行
  `setVisibility(VISIBLE)`，正好落在 HyperTweak 的 after 钩子设 `GONE` 之后，隐藏被撤销且不会再被补上。
- 修复：新增 `RefreshRegistry.isMediaHost(view, ctx)`（子树里必须有 `media_bg` / `media_bg_view` / `album_art_image`）；
  `hookConstraintSetApply` 与 `onConstraintApplied` 都先过这道门，非媒体宿主一律不触碰；`LiveMedia.remember/refreshIfStale`
  同样加门；`PendingMediaConstraint.reload()` 改为在**新建**的 `ConstraintSet` 上 load 再 applyTo，不再污染宿主对象。
- 详见 `冲突分析_HyperTweak隐藏控制中心日期.md`。

## 1.2.0 完全自定义加高度滑杆、改动即生效、编辑器只显示所选表面

- **完全自定义也有高度滑杆**：新增键 `full_media_height`（默认 185dp，媒体通知）与 `full_media_island_height`（未设时默认 168dp，超级岛）。`Settings.fullMediaHeight/fullMediaIslandHeight`、`heightFor()`（超级岛 FULL 无显式值时回退 168 而不是 185）、`normalHeight/islandHeightRaw` 的 FULL 分支改为读这两个值；`MediaLayout.patch()` 的 FULL 分支在整份替换之后再 `setHeight(media_bg / media_bg_view, activeHeight)`，即滑杆覆盖 XML 里背景的高度；`requestedMediaIslandHeight()` 对 FULL 恢复返回滑杆高度，`ResourceOverrides` 恢复对 `qs_media_session_height_expanded` 的改写；`RefreshRegistry.changedSurfaces` 两个表面字段组加入 `fullMediaHeight` / `heightFor("full", true)`。设置页对 `完全自定义` 去掉“没有高度滑杆”的分支，副标题变成 `{n} dp · 整份 XML 替换 · 点击编辑布局`。
- **改完即生效（不用再点「重新同步到 LSPosed」）**：根因是 `RemoteSync.install()` 里 `prefs.registerOnSharedPreferenceChangeListener((p,k) -> requestSync())` 只传了内联 lambda——Android 的 `SharedPreferencesImpl` 用 **WeakHashMap** 存监听器，这个 lambda 被 GC 后自动推送就停了；`Settings.attach()` 里目标进程的监听也是同样写法。两处都改成静态字段 `listener` 强引用。另外 `PrefsStore` 的 `select / setHeight / setBoolean / setXml / resetPreset` 每次 `commit()` 后都显式 `RemoteSync.requestSync()`，写完即推送（remote preferences + `q.diy.media.SETTINGS_CHANGED` 快照广播，广播成功与否都不依赖 LSPosed 服务绑定）。
- **编辑器只显示所点表面的代码**：`SettingsActivity.openEditor(preset, island)` 带上 `EditorActivity.EXTRA_ISLAND`；`EditorActivity` 读该 extra，`buildContent()` 只添加 `editorBlock(island)` 一个代码框（不再同时显示媒体通知与超级岛两份），顶部说明也标出正在编辑哪一个文件（`miui_media_session_normal.xml` / `miui_media_session_island_normal.xml`）。
- 完全自定义的编辑器说明补充：背景高度以设置页高度滑杆为准（滑杆覆盖 XML 里背景的高度），其余视图高度与约束由 XML 决定。

## 1.1.1 修复「完全自定义」不生效（清空后 getConstraint 返回 null）

- 症状：选 `完全自定义` 并保存 XML 后，布局和之前完全一样。
- 根因：这个 ConstraintLayout 版本的 `ConstraintSet.getConstraint(int)`（已对 `mebey/decoded/.../ConstraintSet.smali` 核对）对不在 `mConstraints` 里的 id **返回 null 而不自动创建**。1.1.0 先清空 `mConstraints`，再走原来的 `getConstraint(id)` + 赋值循环，于是每个目标都被 `if (constraint == null) continue` 跳过，map 一直为空；`applyToInternal` 又只处理在 map 里的 id（其余打印 `id unknown` 后跳过），最终所有视图的 LayoutParams 原封不动 —— 看起来就是“完全没改”。
- 修法：`ConstraintPlan.applyFull()` 不再复用 `getConstraint`。改为自己 `Class.forName("…ConstraintSet$Constraint")` 的**公开无参构造**创建 Constraint（构造时已分配 layout / propertySet / transform / motion / mCustomConstraints 默认值），设好 `mViewId`、layout 字段、propertySet.visibility/alpha，全部装进临时 LinkedHashMap，最后 `mConstraints.clear() + putAll()` 一次替换。
- 诊断：`applyFull` 各失败分支写入诊断日志（`full replace ok: dropped=<n> applied=<n>` / `rejected: xmlChars=.. constraints=.. resolved=..` / `failed: ..`），限速输出（前 6 次 + 每 200 次）。
- 编辑器：`完全自定义` 保存时用 `Templates.constraintCount()` 数 `<Constraint …/>`，为 0 时提示“要的是 ConstraintSet 文档（`<ConstraintSet><Constraint …/></ConstraintSet>`），不是布局文件”，否则提示保存了多少条 Constraint。

## 1.1.0 新增「完全自定义」预设（整份替换 miui_media_session_*.xml）

- 预设列表新增 `full`（完全自定义），媒体通知与超级岛两个表面各自可选。之前的五个预设是「增量补丁」：XML 里没写的属性继续沿用系统值；`完全自定义` 是「整份替换」：`ConstraintSet.load(Context,int)` 之后先清空系统加载的全部约束（反射清 `mConstraints`），再只应用用户 XML 写出的 `<Constraint>`。未写出的视图不再有任何约束，写出的视图里省略的属性回到 `ConstraintSet` 默认值（宽高 0dp、bias 0.5、无锚点）。
- 代码：`Settings.FULL = "full"`，键 `full_media_constraint_set_xml` / `full_media_island_constraint_set_xml`（`Settings.normalXmlKey/islandXmlKey/savedXml` 特判）；`ConstraintPlan.applyFull()` + `clearConstraints()`；`MediaLayout.patch()` 最前面处理 `isFullCustom`，不再叠加 `patchStandard` 与高度；`island` 根高度与 `qs_media_session_height_expanded` dimen 改写（两个表面都是完全自定义时）都停手，几何全交给 XML。
- 解析器补上完全自定义文档里的属性：`android:alpha`（`propertySet.alpha`）、`app:layout_constrainedWidth/Height`（布尔）、`layout_constraintWidth_default/Height_default`（spread/wrap/percent）、`layout_constraintHorizontal/Vertical_weight`（浮点）。`android:gravity`、`android:singleLine` 仍不生效（编辑器里有说明）。
- 模板：`Templates.fullXml(island)` → `FullTemplates.NORMAL`（HyperOS 原版 `miui_media_session_normal.xml`，15 条 Constraint，带 singleLine/alpha/constrainedWidth）与 `FullTemplates.ISLAND`（`miui_media_session_island_normal` 的 15 条 Constraint，由 `converted/miui_media_session_island.module.xml` 补回被转换脚本丢掉的视图级属性）。两份文档由 `tools/make_full_templates.py` 生成 `FullTemplates.java`。不保存直接勾选 `完全自定义` 就是系统原样布局。
- UI：预设行副标题对 `完全自定义` 显示「整份 XML 替换 · 点击编辑布局」，编辑页给出整份替换规则与支持的属性列表，该预设不再显示高度滑杆（改为一句说明）。`RefreshRegistry` 的两个表面字段组加入 `fullMediaConstraintSetXml` / `fullMediaIslandConstraintSetXml`，保存即触发对应表面的实时重载。

## 1.0.9 图标改为自适应图标（去掉桌面白边）

- 桌面白边的来源：之前只给了旧式 PNG 图标（`mipmap-*/ic_launcher.png`），HyperOS 桌面会把旧式图标垫在一张白色底板上，于是蓝色圆角方块周围多出一圈白边。图标本身轮廓像素经统计是纯蓝/青（边界 3604 像素均值 rgb 21,136,244，亮色占比 0），并非图片带白边。
- 现在生成真正的自适应图标：`mipmap-anydpi-v26/ic_launcher.xml` = `<adaptive-icon>`，`background` 为 `@mipmap/ic_launcher_background`（取图标外圈环形像素的均值蓝色，`flat_square()` 计算），`foreground` 为 `@mipmap/ic_launcher_foreground`（108dp 画布上放 78dp 的图标，四角透明处用同一边缘色填平）。蒙版可见区是中央 72dp，78dp 的前景把蒙版完全盖住，蒙版形状由桌面决定，不再出现白底板或接缝。
- 各密度新增 `ic_launcher_foreground.png` / `ic_launcher_background.png`（108/162/216/324/432 px）；旧式 `ic_launcher.png`（48..192 px）改成满幅方图，作为 v26 以下的回退。
- `make_icon.py <源图> [预览.png]` 会输出各密度图标、自适应图层、`mipmap-anydpi-v26/ic_launcher.xml`，并按桌面 72dp squircle 蒙版合成一张预览（项目根 `icon_preview.png`）。

## 1.0.8 恢复预设含高度 + 隐藏桌面图标 + 模块图标

- 「恢复该预设」按钮（`EditorActivity`）改为 `PrefsStore.resetPreset()`：同时删除该预设的 XML 覆盖并把该表面的背景高度写回内置默认值（媒体通知：system 168 / compact 80 / large_cover 132 / standard 150 / custom 150；超级岛：large_cover 144，其余删除键、跟随媒体通知高度）。默认值来自 `Settings.defaultNormalHeight()` / `Settings.defaultHeight()`。
- 隐藏桌面图标：`Settings.KEY_HIDE_ICON = "hide_launcher_icon"`（默认 false）、`LauncherIcon` 通过 `PackageManager.setComponentEnabledSetting` 开关清单里的 `activity-alias` `q.diy.media.LauncherAlias`。`SettingsActivity` 的 intent-filter 只保留 MAIN + `de.robv.android.xposed.category.MODULE_SETTINGS` + INFO，因此桌面图标由别名提供；关闭别名后桌面无图标，LSPosed 管理器仍能打开设置页。设置页新增「桌面图标 → 隐藏桌面图标」开关，`MediaApp.onCreate` 每次启动都用已存偏好重放一次（覆盖重装后别名被重置的情况）。
- 模块图标换成新图：`tools/make_icon.py` 把源图裁到 alpha 边界、居中成正方形后输出 `mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher.png`（48/72/96/144/192）。

## 1.0.7 编辑页回到 1.0.0 的控件构造方式

- 对照 1.0.0 与 1.0.4+ 的 `EditorActivity` 字节码，唯一差异是 1.0.4 为了「代码框可滚动」加的 4 个调用（`setVerticalScrollBarEnabled(true)`、`setNestedScrollingEnabled(true)`、`setScrollbarFadingEnabled(false)`、`setOnTouchListener(...)`）以及 1.0.6 页内面板的 `setOverScrollMode`；1.0.0 的编辑器在真机上是正常的，因此这里全部去掉，回到 1.0.0 的 `EditText` 构造序列。
- 编辑入口恢复为 1.0.0 的方式：点预设行文字或行右侧「编辑」按钮 → `startActivity(EditorActivity)`；页内展开方案（`EditorPanel`）已删除。
- 查看完整代码改用布局手段：`EditText` 高度从固定 340dp 改为 `WRAP_CONTENT`，代码框随内容展开，整页由外层 `ScrollView` 上下滑动即可看到全部代码，不需要在 `EditText` 上安装任何滚动开关或触摸监听。
- `EditorActivity.onCreate` 保留 `try/catch`（不出异常时与 1.0.0 行为一致），失败时页内显示堆栈并写 `[app] editor failure`；1.0.6 起设置页顶部的崩溃横幅（`[app] crash`）保留。