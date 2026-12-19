# ZhuanJing

An offline Android live wallpaper app that switches between portrait and landscape collections as you rotate your device.

[English](README.md) · [简体中文](README.zh-CN.md) · [日本語](README.ja.md)

## Contents

- [Installation](#installation)
- [Usage](#usage)
- [Maintainer](#maintainer)
- [Acknowledgments](#acknowledgments)
- [Contributing](#contributing)
- [License](#license)

## Installation

Requires Android 8.0 or later. To update an existing installation, use an APK signed with the same key. Uninstalling clears your imported copies and crop settings.

### Build from source

Install JDK 17, Android SDK Platform 37.2 and Build-Tools 37.0.0. Run the following in the project root. On Windows, use `gradlew.bat` in place of `./gradlew`.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
```

Install the debug APK from `app/build/outputs/apk/debug/app-debug.apk`. The [Actions](../../actions) release artifact is unsigned and needs signing before installation.

## Usage

1. Import up to 30 images each under **竖屏** (portrait) and **横屏** (landscape).
2. Tap a thumbnail to select it. Use **调整裁剪** to drag or zoom, then save.
3. Long-press any thumbnail and tap **移除** to remove the local copy. The original stays in your gallery.
4. Preview a transition or enable timed rotation. Tap **设置壁纸** and confirm in the system preview.

[Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md)

## Maintainer

[@yukitoketekita](https://github.com/yukitoketekita)

## Acknowledgments

The app uses Jetpack Compose and Material 3. See [third-party notices](THIRD_PARTY_NOTICES.md).

## Contributing

Include your device, Android version, orientation and steps to reproduce in an [issue](../../issues). For pull requests, describe the tests you ran. Keep personal photos and signing keys out of submissions.

## License

[Apache-2.0](LICENSE) © 2026 ZhuanJing contributors · [NOTICE](NOTICE)
