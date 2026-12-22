# Feature Manager

[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](https://github.com/the-shop/mitnc/blob/main/LICENSE)
[![libxposed API 102](https://img.shields.io/badge/libxposed-API%20102-blue.svg)](https://github.com/JingMatrix/libxposed-api)

Feature Manager 是一个基于 [libxposed API 102](https://github.com/JingMatrix/libxposed-api) 的 Android Xposed 模块。它按应用覆写 `PackageManager` 对系统特性（system feature）的视图：为指定应用强制开启、屏蔽或补充特性，从而让该应用将设备识别为 PC、电视、平板、车机等不同形态，或验证应用对特定硬件/系统特性的依赖，同时不影响其他应用看到设备原始状态。

主要能力：

- **按应用生效**：每条规则只作用于目标应用进程，不会全局修改设备特性；
- **三态覆盖**：每个特性支持默认（调用原方法）、强制开启、强制关闭三种规则；
- **可复用模板**：将一组规则保存为模板，批量应用到多个应用，支持 patch 合并或整组替换；
- **特性目录管理**：内置特性目录、当前设备动态扫描到的特性以及自定义特性统一管理，应用规则页和模板编辑页可直接选择；
- **配置持久化与导入导出**：规则、模板、自定义特性与外观设置保存在本地，支持本地 JSON 导入导出。

## 功能页面

- **首页**：以网格展示已配置规则的应用，显示启用/禁用规则数量与生效状态；支持搜索和“仅已生效”筛选，长按应用可执行更多操作。
- **应用**：已安装应用列表，可按用户应用、系统应用、已配置筛选；显示 Xposed 作用域和进程状态，支持申请作用域、刷新列表及进入单个应用的规则编辑页。
- **特性**：独立管理所有特性，支持搜索及“全部 / 内置 / 自定义”筛选。内置特性包含模块精选目录与当前设备实际声明的特性；宽屏采用左列表右详情布局，详情显示特性标识、分类、本机声明状态/版本，以及引入或弃用该特性的 Android API 版本。自定义特性在此添加和删除，应用规则页与模板编辑页仅负责为已有特性设置规则。
- **模板**：模板即一组可复用规则。内置 PC / TV / 平板 / 手机 / 车机模板，支持新建、编辑、复制和删除自定义模板；应用模板时可多选目标应用，默认按 patch 语义合并规则。
- **设置**：主题、动态取色、纯黑深色、首页网格列数、紧凑卡片、默认显示系统应用、保存后自动申请作用域，以及配置导入/导出、模块连接状态和版本信息。

## 规则语义

这里的 feature 指应用通过 `context.packageManager.getSystemAvailableFeatures()` 与 `hasSystemFeature()` 看到的系统特性。

| 规则 | `hasSystemFeature(name)` / `(name, version)` | `getSystemAvailableFeatures()` |
| --- | --- | --- |
| 默认 | 调用原方法 | 保留原数组项 |
| 强制开启 | 直接返回 `true` | 若原数组不存在该项，补入 `FeatureInfo(name, version=0, flags=0)` |
| 强制关闭 | 直接返回 `false` | 从原数组中移除该项 |

应用模板采用 **patch 语义**：只覆盖模板中显式声明的特性，目标应用的其他规则保持不变；勾选“替换现有规则”才会全量替换。

## 内置特性目录与 Android 版本

不同 Android 版本支持的系统特性并不一致：新版本会新增 `PackageManager.FEATURE_*`，旧特性会被弃用；不同厂商 ROM 与硬件还会声明各自的特性和版本号。特性目录由三部分组成：

1. **内置精选目录**：模块维护的特性名称、分类与说明，并附带从 Android SDK 生成的 API 引入/弃用信息；
2. **当前设备动态扫描**：启动模块、进入特性页或点击刷新时调用 `getSystemAvailableFeatures()`，读取本机实际声明的特性及版本；
3. **自定义特性**：在“特性”页手动添加的特性名称与显示名，保存在本地，不依赖当前设备是否声明。

仅依赖动态扫描并不够：`getSystemAvailableFeatures()` 只返回设备当前已有的特性，而本模块的用途之一正是为应用强制开启设备原本没有的特性，因此需要一份稳定的内置目录作为基础。规则按特性名称字符串通用匹配，即使某个特性未收录在内置目录中，也可以通过自定义特性或直接输入名称进行配置。

## 内置模板

| 模板 | 主要行为 |
| --- | --- |
| PC 桌面端 (Desktop / ARC) | 开启 `android.hardware.type.pc`、`org.chromium.arc`、`org.chromium.arc.device_management`、`com.google.desktop.gms`、自由窗口、副屏、横屏、USB Host、以太网；关闭 TV / 手表 / 车机 / 电话标识 |
| TV 电视端 (Leanback) | 开启 `android.software.leanback`、`android.hardware.type.television`、横屏与以太网；关闭触摸屏与电话标识 |
| 平板 / 折叠屏 | 开启多点触控、自由窗口与横竖屏；关闭 PC / TV / 电话标识 |
| 标准手机 | 开启触摸屏与电话；关闭 PC / TV / 车机标识 |
| 车载 | 开启 `android.hardware.type.automotive`、横屏与 GPS；关闭 PC / TV 标识 |

## 快速开始

1. 构建并安装 APK（见下方“构建”）。
2. 在 Xposed 管理器中启用模块，并将目标应用加入作用域。`module.prop` 中 `staticScope=false`，模块不预置作用域；也可以在“应用”页申请。
3. 打开模块进行配置：
   - 仅调整单个应用的一两个特性：“应用”→ 选择目标应用 → 设置“默认 / 开启 / 关闭”；
   - 批量套用形态：“模板”→ 选择模板 → “应用”→ 勾选目标应用；
   - 添加目录中没有的特性名：先在“特性”页右上角 + 创建自定义特性，再回到应用或模板中启用。
4. **强制停止并重新打开目标应用**。目标进程重新加载规则后，首页会显示“已生效”及加载时间。
5. 若作用域已添加但规则仍未生效，请检查模块是否已在 Xposed 管理器中启用、框架是否已连接，以及目标应用是否确实重新启动。

## 使用示例：让 Google Play 提供 PC 版 Chrome

以下是一个具体的组合用法示例。Chrome 在 Google Play 上会按设备形态提供不同版本：普通手机版与 PC / 桌面版并非同一安装包，PC 版提供扩展支持。要获取 PC 版，需要让 Google Play 商店在判断设备形态时看到 PC 特性：

1. 在 Xposed 管理器（如 LSPosed）中启用本模块，并将 Google Play 商店（`com.android.vending`）加入作用域。也可以在模块的“应用”页中找到该应用，点击右侧的 + 申请作用域。
2. 打开“模板”，将内置的 **PC 桌面端 (Desktop / ARC)** 模板应用到 Google Play 商店。
   - 该模板会强制启用 `android.hardware.type.pc`、`org.chromium.arc`、`com.google.desktop.gms` 等 PC / 桌面特性，同时关闭电视、手表、车机与蜂窝电话标识。
   - 仅启用 `android.hardware.type.pc` 通常不足以触发 PC 版本；PC 版应用的清单与商店判断还会检查 ARC、Desktop GMS、自由窗口等特性，建议直接使用完整 PC 模板。
3. 强制停止并重新打开 Google Play 商店。Google Play 会缓存设备画像，必要时可清除商店缓存/数据或重新登录以触发重新评估；清除数据会导致账号退出，操作前请评估影响。
4. 在 Google Play 中搜索 Chrome（Canary / Dev / Beta 亦可尝试），查看是否提供 PC / 桌面版本并下载。
5. 若安装后 Chrome 仍以手机界面运行或扩展支持未启用，通常是因为 Chrome 自身也会查询这些系统特性。将同一 PC 模板（或所需特性）应用到 Chrome，并强制停止后重新打开即可。

该思路同样适用于其他形态模拟场景，如 Android TV、平板/折叠屏或车机。规则按应用生效，不会改变其他应用看到的系统特性。

> 说明：Google Play 最终下发的版本还受服务端设备认证、账号、地区及应用自身策略影响；本模块只改变目标进程内的 `PackageManager` 查询结果，无法保证服务端一定返回特定版本。

## 工作原理

Hook 点位于目标进程的 `android.app.ApplicationPackageManager`：

- `hasSystemFeature(String)`
- `hasSystemFeature(String, int)`
- `getSystemAvailableFeatures()`

配置不通过 `getRemotePreferences` 读取。模块通过 `ContentResolver.call` 向设置页的 `ConfigProvider` 请求：

```kotlin
context.contentResolver.call(
    "io.github.indusy55.featuremanager.config", // authority
    "resolve",
    targetPackageName,
    null
)
```

返回 `add` / `remove` 两组特性名，以及配置版本和 `configured` 标记。模块加载配置后发送 `io.github.indusy55.featuremanager.CONFIG_LOADED` 广播，设置页据此更新生效状态；模块侧带有短 TTL 缓存，避免每次特性查询都跨进程通信。

作用域状态通过 `io.github.libxposed:service:102.0.0` 获取：`getScope()` 判断是否在作用域内，`getRunningTargets()` 判断进程是否已被 hook，并支持申请与移除作用域。

关键源码：

- `xposed/FeatureManagerModule.kt` — Xposed 入口与 hook
- `xposed/ConfigClient.kt` — 跨进程配置读取、缓存与 LOADED 广播
- `service/ConfigProvider.kt`、`service/LoadedReceiver.kt` — 配置提供者与状态接收
- `core/` — 特性目录、API 元数据与 IPC 常量
- `data/` — 规则、模板、自定义特性、应用列表与持久化
- `ui/` — Compose 页面、组件与导航

## 构建

需要 JDK 17+ 与 Android SDK Platform 37。Gradle Wrapper 会下载 Gradle 9.4.1，AGP 版本为 9.2.1，Kotlin 为 2.3.20。

```bash
./gradlew :app:assembleDebug
# Debug APK: app/build/outputs/apk/debug/app-debug.apk

./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

模块元数据位于 `app/src/main/resources/META-INF/xposed/`：

- `java_init.list` → `io.github.indusy55.featuremanager.xposed.FeatureManagerModule`
- `module.prop` → `minApiVersion=102`、`targetApiVersion=102`、`staticScope=false`、`autoHotReload=true`
- `scope.list` → 空文件（目标应用全部通过作用域动态加入）

## 隐私

模块不请求网络权限，也不会上传任何配置。应用规则、模板、自定义特性与外观设置均保存在应用私有 `SharedPreferences` 中；导入/导出使用本地 JSON，仅在用户主动操作时读取或复制。

## 免责声明

本项目依赖 Xposed 框架，通常需要 root 或相应的定制环境。修改应用看到的系统特性可能导致应用异常、账号风险或违反第三方服务条款。请仅在可承担后果的设备上测试和使用，作者不对使用造成的问题负责。

## 开源协议

[MIT + NO CLAUDE License (MITNC-1.0)](LICENSE) © 2026 indusy55
