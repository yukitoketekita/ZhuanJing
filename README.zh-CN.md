<p align="center">
  <img src="branding/ZhuanJing.svg" width="112" height="112" alt="ZhuanJing">
</p>

<h1 align="center">转景 · ZhuanJing</h1>

<p align="center">离线 Android 动态壁纸应用，横竖屏分别设置图库，旋转设备时自动切换壁纸。</p>

<p align="center">
  <a href="https://github.com/yukitoketekita/ZhuanJing/releases/latest"><img src="https://img.shields.io/github/v/release/yukitoketekita/ZhuanJing?color=315B41" alt="Latest release"></a>
  <a href="https://github.com/yukitoketekita/ZhuanJing/actions/workflows/android.yml"><img src="https://github.com/yukitoketekita/ZhuanJing/actions/workflows/android.yml/badge.svg?branch=main" alt="Android build"></a>
  <a href="#安装"><img src="https://img.shields.io/badge/Android-8.0%2B-42765B" alt="Android 8.0+"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-52665A" alt="Apache License 2.0"></a>
</p>

<p align="center">
  <a href="https://github.com/yukitoketekita/ZhuanJing/releases/latest"><strong>下载 APK</strong></a> · <a href="README.md">English</a> · <strong>简体中文</strong> · <a href="README.ja.md">日本語</a>
</p>

## 目录

- [安装](#安装)
- [使用说明](#使用说明)
- [维护者](#维护者)
- [致谢](#致谢)
- [参与贡献](#参与贡献)
- [许可证](#许可证)

## 安装

支持 Android 8.0 及以上版本。覆盖更新需要使用相同签名的安装包。卸载会清除已导入的副本和裁剪设置。

### 从源码构建

准备 JDK 17、Android SDK Platform 37.2 和 Build-Tools 37.0.0。在项目根目录执行以下命令。Windows 下请将 `./gradlew` 换成 `gradlew.bat`。

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```

调试版安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。[Actions](../../actions) 生成的 Release 包未签名，需签名后安装。

## 使用说明

1. 在 **竖屏** 和 **横屏** 页分别导入图片，每个方向最多 30 张。
2. 轻点缩略图选择壁纸，点 **调整裁剪**，拖动或缩放后保存。
3. 长按任意缩略图，点 **移除** 即可删除转景内的副本。相册原图会保留。
4. 预览切换效果，也可以开启定时轮换。点 **设置壁纸**，在系统预览页确认应用。

[Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md)

## 维护者

[@yukitoketekita](https://github.com/yukitoketekita)

## 致谢

界面使用 Jetpack Compose 和 Material 3。详见[第三方声明](THIRD_PARTY_NOTICES.md)。

## 参与贡献

提交 [Issue](../../issues) 时，请注明设备型号、Android 版本、屏幕方向和复现步骤。提交 Pull Request 时，请说明测试情况。请勿上传私人照片或签名密钥。

## 许可证

[Apache-2.0](LICENSE) © 2026 ZhuanJing contributors · [NOTICE](NOTICE)
