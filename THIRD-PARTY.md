# 第三方来源与许可（Third-Party Notices）

本模块 `q.diy.media`（应用名 **DIY Media**）整体以 **GPL-3.0-only** 发布：GNU General Public
License 第 3 版，全文见 [`LICENSE`](LICENSE)。本文件列出参考过源码的项目、移植的组件与打包的
第三方库，以及各自的许可与保留的声明。

> 两个上游关键项目（HyperModifier、HyperLyric）仓库里的 `LICENSE` 都是 FSF 的 GPLv3 原文，
> 文件与各源码头部均未写 “or (at your option) any later version”，因此按 **GPL-3.0-only**
> 处理，本模块也按 `GPL-3.0-only` 发布。若上游日后改为 “or later”，本模块可随之放宽。

---

## 1. AritxOnly/HyperModifier — GPL-3.0-only

- 仓库：<https://github.com/AritxOnly/HyperModifier>
- 许可：GNU General Public License v3.0（全文见 `LICENSE`；与 FSF `gpl-3.0.txt` 字节一致，35,149 字节）
- 使用方式：本模块的「超级岛与媒体组件」页面范围与功能设计（两种表面各自的预设、背景高度滑杆、
  ConstraintSet XML 覆盖编辑、息屏(AOD)展开、诊断日志、LSPosed 远程偏好同步等）参考了该项目的
  「超级岛与媒体组件」页及其 SystemUI 侧实现；hook 目标、ConstraintSet 打补丁与实时刷新路径
  （`RefreshRegistry` / `PendingMediaConstraint` / `LiveMedia` / `ResourceOverrides` 等）参照其
  源码改写为 libxposed API 102 + remote-preferences 的纯 Java 实现。
- 对应源码：本仓库全部内容（`app/src/main/java/q/diy/media/`）。

## 2. limczhh/HyperLyric — GPL-3.0-only

- 仓库：<https://github.com/limczhh/HyperLyric>
- 许可：GNU General Public License v3.0（同为 35,149 字节的 FSF 原文）
- 使用方式：「息屏(AOD)禁止媒体卡片折叠」相关逻辑参考了该项目的
  `NotificationMediaFullAodHook`、`NotificationMediaFullAodAnimatedHeightHook` 与
  `MediaCardRuntimeConfig.AlwaysOnDisplay`：对应本仓库的 `AodKeepExpanded.java`、`AodPreparation.java`、
  `AodLayoutTransition.java`，以及 `SystemUiHooks.java` 中对
  `MiuiMediaViewControllerImpl.onFullAodStateChanged(boolean)` 与
  `MiuiMediaHeaderView.setAnimateHeight(int)` 的处理。
- 对应源码：本仓库全部内容（`app/src/main/java/q/diy/media/`）。

## 3. compose-miuix-ui/miuix — Apache-2.0

- 仓库：<https://github.com/compose-miuix-ui/miuix>（v0.9.5-rc06）
- 许可：Apache License 2.0；全文见 [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt)
- 使用方式：**未**以依赖形式引入该库（不打包 Compose / miuix 运行时）。只在 `q.diy.media.miuix`
  包里按 `theme/Colors.kt`、`theme/TextStyles.kt`、`basic/Card.kt`、`basic/SmallTitle.kt`、
  `basic/Component.kt`、`basic/Switch.kt`、`basic/RadioButton.kt`、`basic/Button.kt`、
  `basic/Slider.kt`、`basic/TopAppBar.kt`、`overlay/OverlayDialog.kt` 的配色、字阶与度量，用
  framework View 重写为 Java（`Theme` / `Card` / `SmallTitle` / `BasicComponent` / `SmallTopAppBar` /
  `MiuixSwitch` / `CheckMark` / `Slider` / `TextButton` / `Dialogs`）。修改：去掉 Compose 依赖、按本
  模块需要精简、尺寸单位由 dp 常量改为运行时 `dp()` 换算；每个移植文件头部保留来源与许可说明。
- 兼容性：Apache-2.0 与 GPLv3 兼容（Apache-2.0 → GPLv3 单向），整份作品以 GPL-3.0-only 发布，
  并保留 Apache-2.0 的署名与许可全文（`licenses/Apache-2.0.txt`）。

## 4. libxposed/api 与 service — Apache-2.0

- 仓库：<https://github.com/libxposed/api>
- 许可：Apache License 2.0；全文见 [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt)
- 使用方式：`app/libs/libxposed-api-102.jar`（compileOnly，不打进 APK）、
  `app/libs/libxposed-service-102.jar` 与 `app/libs/libxposed-service-interface-102.jar`（打包进
  APK）。未修改其字节码与接口，仅按 Apache-2.0 原样再分发并保留署名。

## 5. 构建工具（不随源码再分发）

Android Gradle Plugin 8.9.3、Gradle 8.11.1、Android SDK platform 35、JDK 17 字节码目标。使用者按
各自许可获取即可，仓库里不含它们的二进制。

---

## 本模块的源码即“对应源码”

- 每个 Release 在 GitHub 上都会自动附带该 tag 的 **Source code (zip / tar.gz)**；请在 Release
  说明里固定写明「对应源码 = 本仓库该 tag」，保证 APK 与源码一一对应。
- 构建方式见 `README.md` 的「构建」一节；`local.properties`、签名 keystore 不含在仓库里，重新
  构建时用你自己的 keystore 签名（签名不同只会导致覆盖安装失败，不影响功能）。
- 本模块不添加 GPLv3 之外的任何限制：不限制再分发、修改、商用或收费分发；没有 “禁止转载 /
  禁止二改 / 需授权” 之类的附加条款。
