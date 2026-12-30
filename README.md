# 山岚桌面 RC23.13｜车友源码与 AI 交接包

这是 WEY 初代 VV5/VV7 后装安卓车机桌面的可修改源码快照。`APK/Shanlan-RC23.13.apk` 是当前车上测试用的安装包；`source/` 是对应的 Java、网页和素材源码。两者都保留了当前开发状态，尚未标记为最终版。

## 给车友

1. 想先体验，使用 `APK/Shanlan-RC23.13.apk`。安装前保留你原来的桌面入口和恢复办法。
2. 想让 AI 帮你改，**解压整个文件夹**，把 `给AI的提示词.md` 和文件夹一起交给 AI。不要只发送 APK；APK 不是方便修改的源码。
3. 修改后用 `tools/build.ps1` 构建。它默认生成包名 `cn.vv5.shanlan.community` 的独立测试包，能与原版并存；不会使用原版签名文件。

## 文件结构

| 路径 | 用途 |
| --- | --- |
| `APK/` | 已构建的 RC23.13 安装包 |
| `source/AndroidManifest.xml` | Android 权限、桌面入口、服务声明 |
| `source/src/` | Android Java 代码、车辆/媒体/应用接口 |
| `source/assets/` | 桌面网页、主题、图标、字体和图片素材 |
| `source/res/` | Android 图标资源 |
| `tools/build.ps1` | Windows 构建脚本，使用 Android SDK 与 JDK |
| `给AI的提示词.md` | 可以直接复制给其他 AI 的任务开场说明 |
| `项目地图.md` | 常改文件与功能位置 |
| `实车边界.md` | 已验证能力、未解决项和 VV7 适配边界 |

## 构建

在 Windows 安装 JDK 17 和 Android SDK（Android Studio 的 SDK Manager 可安装 Platform、Build Tools）。设置 `JAVA_HOME`、`ANDROID_HOME` 后，在本文件夹运行：

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\build.ps1
```

生成文件：`dist/Shanlan-community-debug.apk`。默认包名与原版不同，便于对照测试。若要覆盖安装原版，必须使用原版签名；**签名密钥不在本包内**。直接用新签名、相同包名安装通常会被 Android 拒绝；卸载原版会清除该应用本地数据。

构建脚本会在本机 `%LOCALAPPDATA%\ShanlanCommunity\Signing\debug.jks` 创建测试签名，不会把密钥写进分享包。源码不依赖云端构建服务。

本次交接已核对源码文件与 RC23.13 工作目录逐一一致、APK 与原测试包哈希一致，压缩包完整性检查通过。构建脚本通过 PowerShell 语法检查；制作分享包的环境没有可用 JDK/Android SDK，因此尚未在这份独立目录里重新编译，首次改版仍需执行一次构建验证。

## 使用范围

这份源码用于车友个人研究和适配。字体、图标等第三方资源的许可文本随素材保留；其他图片素材尚未逐项完成公开再分发授权核对。若要在群外公开发布改版，请先核对素材来源和许可。

## 核心原则

- UI 可以按个人喜好修改；车辆控制必须逐项实车验证。
- 这份代码以当前 VV5 后装机测试为依据，**VV7 未完成同等实车验证**。
- 原车底部空调栏没有找到独立显隐接口，正式版保留它；不要使用 `wm overscan` 裁切屏幕，输入法会缺失底部。


---

## GitHub 自动构建与车机 OTA 推送更新

本项目已接入 GitHub Actions 自动构建（`.github/workflows/release.yml`）与 App 内置 OTA 更新（`source/src/Updater.java` + `ApkFileProvider.java`）。

### 发布新版本（自动推送到车机 App）

1. 修改 `version.json`：将 `versionCode` 加 1，更新 `versionName`、`tag` 与 `notes`；
2. 提交并推送标签：
   ```bash
   git add -A && git commit -m "release: v1.0.2"
   git push origin main
   git tag v1.0.2 && git push origin v1.0.2
   ```
3. GitHub Actions 会使用同一份签名密钥自动编译、签名并发布 Release（含 `Jesson-desktop.apk` 与 `latest.json`）；
4. 车机打开 **Jesson桌面** 后会自动检测新版本并弹窗推送，点击 **立即更新** 即可下载并覆盖安装（也可在 **设置 → 系统维护 → 软件更新** 手动检查）。
