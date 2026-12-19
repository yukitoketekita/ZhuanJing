<p align="center">
  <img src="branding/ZhuanJing.svg" width="112" height="112" alt="ZhuanJing">
</p>

<h1 align="center">转景 · ZhuanJing</h1>

<p align="center">縦画面と横画面で別々の画像を設定できる、オフラインの Android ライブ壁紙アプリです。</p>

<p align="center">
  <a href="https://github.com/yukitoketekita/ZhuanJing/releases/latest"><img src="https://img.shields.io/github/v/release/yukitoketekita/ZhuanJing?color=315B41" alt="Latest release"></a>
  <a href="https://github.com/yukitoketekita/ZhuanJing/actions/workflows/android.yml"><img src="https://github.com/yukitoketekita/ZhuanJing/actions/workflows/android.yml/badge.svg?branch=main" alt="Android build"></a>
  <a href="#インストール"><img src="https://img.shields.io/badge/Android-8.0%2B-42765B" alt="Android 8.0+"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-52665A" alt="Apache License 2.0"></a>
</p>

<p align="center">
  <a href="https://github.com/yukitoketekita/ZhuanJing/releases/latest"><strong>APK をダウンロード</strong></a> · <a href="README.md">English</a> · <a href="README.zh-CN.md">简体中文</a> · <strong>日本語</strong>
</p>

## 目次

- [インストール](#インストール)
- [使い方](#使い方)
- [メンテナー](#メンテナー)
- [謝辞](#謝辞)
- [貢献方法](#貢献方法)
- [ライセンス](#ライセンス)

## インストール

Android 8.0 以降に対応しています。更新には同じ鍵で署名した APK が必要です。アンインストールすると、取り込んだ画像のコピーと切り抜き設定が消去されます。

### ソースからビルド

JDK 17、Android SDK Platform 37.2、Build-Tools 37.0.0 を用意し、プロジェクトのルートで次のコマンドを実行します。Windows では `./gradlew` を `gradlew.bat` に置き換えてください。

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```

デバッグ版は `app/build/outputs/apk/debug/app-debug.apk` に出力されます。[Actions](../../actions) のリリース用 APK はインストール前に署名が必要です。

## 使い方

1. **竖屏**（縦）と **横屏**（横）にそれぞれ最大 30 枚の画像を取り込みます。
2. サムネイルをタップして壁紙を選び、**调整裁剪** で位置や倍率を調整して保存します。
3. サムネイルを長押しし、**移除** をタップするとアプリ内のコピーだけが削除されます。元の画像は残ります。
4. 切り替え効果を確認し、必要に応じて自動切り替えを設定します。**设置壁纸** をタップし、システムのプレビューで確定します。

[Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md)

## メンテナー

[@yukitoketekita](https://github.com/yukitoketekita)

## 謝辞

Jetpack Compose と Material 3 を使用しています。[第三者ライセンス情報](THIRD_PARTY_NOTICES.md)をご覧ください。

## 貢献方法

[Issue](../../issues) には端末名、Android バージョン、画面の向き、再現手順を記載してください。プルリクエストにはテスト結果を添え、個人の写真や署名鍵は含めないでください。

## ライセンス

[Apache-2.0](LICENSE) © 2026 ZhuanJing contributors · [NOTICE](NOTICE)
