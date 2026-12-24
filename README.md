# DIY Media

独立的 LSPosed 模块，只保留「超级岛与媒体组件」页面上的功能：**媒体通知布局预设** 与 **超级岛布局预设**（各 6 个自带预设：系统默认 / 紧凑 / 大封面 / 标准 / 自定义 / 完全自定义，另有自定义/完全自定义另存出来的用户预设）

- 作用域：`com.android.systemui`、`miui.systemui.plugin`


## 开源许可

本模块以 **GPL-3.0-only**（GNU General Public License v3.0）发布，许可全文见 [LICENSE](LICENSE)，
第三方来源、修改点与保留的声明见 [THIRD-PARTY.md](THIRD-PARTY.md)。

- 本模块参考了 [AritxOnly/HyperModifier](https://github.com/AritxOnly/HyperModifier) 与
  [limczhh/HyperLyric](https://github.com/limczhh/HyperLyric) 的源码与功能设计，两者均为 GPL-3.0（其
  `LICENSE` 是 FSF 原文、未声明 “or any later version”，故按 GPL-3.0-only 处理），本模块作为衍生作品
  整体按 GPL-3.0-only 发布。


## 页面

1. 媒体通知布局预设：系统默认 / 紧凑 / 大封面 / 标准 / 自定义 / 完全自定义（单选）
2. 超级岛布局预设：同上，两个表面完全独立
3. 每个表面下方一个「{预设名}高度」卡片 + 滑杆，80–240 dp
4. 整行点击 → 进入该表面该预设的 XML 编辑器（「恢复该预设」「保存 XML」，custom/full 另有「保存为预设」）
5. 长按自带预设（系统默认/紧凑/大封面/标准）→ 改名（可「用默认名称」）；长按用户预设 → 更改名称 / 删除（二次确认）；自定义/完全自定义无长按
6. 长按页面标题「DIY Media」→ 隐藏 / 显示桌面图标


## 安装

1. 安装 `DIY Media.apk`
2. LSPosed 管理器中启用模块，作用域勾选com.android.systemui、miui.systemui.plugin
3. 重启系统界面（或重启手机）
4. 打开模块设置预设与高度
5. 布局设置会实时刷新