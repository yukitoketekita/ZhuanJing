# 0.2.1 验证记录

日期：2026-11-22（用户所在时区）。

## 发布检查

- assembleRelease、testDebugUnitTest、lintDebug：通过。
- 36 项测试，0 失败、0 错误、0 跳过。
- CropMath：5 项；旧版 Android 配置/文件保留：4 项；序列化与选图兼容：8 项；原生像素渲染及取色：6 项；动画计算：5 项；中断/连续切换：5 项；Compose 界面交互：3 项。
- Lint：0 错误，13 项依赖版本或代码风格警告。未屏蔽 Lint 错误。
- zipalign -c -P 16 4：通过。
- APK v2/v3 签名验证：通过。
- 包名 app.zhuanjing.wallpaper，versionCode=3、versionName=0.2.1，minSdk=26、targetSdk=36。
- 本次重新验证 0.1.0、0.2.0 和 0.2.1 的证书 SHA-256 一致：e94d19aaa624a1a17f78c15e04a3df13f7519de6ca9967b432d7d2609c6cb99c。
- APK 大小：7722357 字节。
- APK SHA-256：6809c8d4432941fc4a6b9eb786b7f1e123e9329853fec2896f5130fad5d70302。

## 本版四项修改的检查

1. 大预览只在解码完成后切换 Photo 与 Bitmap；读取期间保留上一完整画面。缩略图局部关闭波纹遮罩，点击仍由 Material 3 可点击卡片处理。
2. Compose 交互测试实际滚动到缩略图并触摸，确认“图片 2 / 图片 1”标签不变，保存的选图序号正确，不出现“已选 N”标签。
3. 原生图形测试比较动画起止像素；对每种动画中途换图，确认新过渡首帧与当前混合画面一致；模拟 15 次连续点选并验证最后画面。检查缓动端点与软边揭幕。服务采用 Choreographer 与优先硬件画布，图片和配置读取移出逐帧路径；硬件画布不可用时回退软件绘制。
4. Compose 界面测试点击效果/速度和重播，确认保存的图片与裁剪未改动；在模拟 Android 视图中绘制大预览并采样中心像素，观察到所选红图 → 混入蓝图 → 回到红图。该检查验证即时演示确实运行，不能替代真机流畅度测量。

## 数据保留证据

LegacyStoreUpgradeTest 以旧版 scenes 键名及 files/images 布局创建样本，确认重新打开不会改写图片字节或配置；选择图片不改裁剪；单张编辑不改变另一方向或当前选图；新增开关不改旧列表和计时状态。生产存储文件及 PhotoCodec 格式沿用旧版，本版未修改 SceneStore。

沿用同一包名和签名，覆盖安装升级。未在用户真机上执行安装升级；卸载或清除应用数据仍会删除应用副本与设置。

## 测试环境

Robolectric Android 9 原生图形运行时与 Compose UI Test。受限 Windows 环境阻止 Java ZIP 文件系统解析原生运行库，测试时将原运行库完整解压到工作目录，通过本地 Gradle init 脚本调整测试 classpath；未改运行库代码、生产 APK 或跳过测试。

模拟环境的窗口截图接口等待重绘超时，界面像素测试改用原生 Android View.draw(Canvas) 取得画面，仍检查实际 Compose 预览的像素变化。普通构建不需要本机的运行库路径调整。

## 最终权限

~~~text
package: app.zhuanjing.wallpaper
uses-permission: name='android.permission.FOREGROUND_SERVICE'
uses-permission: name='android.permission.FOREGROUND_SERVICE_SPECIAL_USE'
uses-permission: name='android.permission.POST_NOTIFICATIONS'
uses-permission: name='android.permission.RECEIVE_BOOT_COMPLETED'
permission: app.zhuanjing.wallpaper.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: name='app.zhuanjing.wallpaper.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
~~~

没有 INTERNET、照片库、位置、通讯录、录音或读取应用列表权限。前台服务、通知和开机接收权限仅供已存在的可选保活功能使用。

## 签名验证原文

~~~text
Verifies
Verified using v1 scheme (JAR signing): false
Verified using v2 scheme (APK Signature Scheme v2): true
Verified using v3 scheme (APK Signature Scheme v3): true
Verified using v3.1 scheme (APK Signature Scheme v3.1): false
Verified using v4 scheme (APK Signature Scheme v4): false
Verified for SourceStamp: false
Number of signers: 1
Signer #1 certificate DN: CN=ZhuanJing Local Build, O=ZhuanJing, C=CN
Signer #1 certificate SHA-256 digest: e94d19aaa624a1a17f78c15e04a3df13f7519de6ca9967b432d7d2609c6cb99c
Signer #1 certificate SHA-1 digest: 95377b7e5c7af776d13ef1f5ea52e24b22bb7cf7
Signer #1 certificate MD5 digest: 71292ec9293cc9bed3d59a62add60d2d
Signer #1 key algorithm: RSA
Signer #1 key size (bits): 3072
Signer #1 public key SHA-256 digest: 2260b7ac25bd9ffbe40e2b2682e98bf65928003c7e77e270f5418ea564113284
Signer #1 public key SHA-1 digest: e0f0f0eebdee0c42689efbbe01c8360a824d9ddf
Signer #1 public key MD5 digest: c4803541d185160be381227cb92c8fe3
~~~

## 设备验证边界

未安装到用户设备，未实测真机帧率/触感、厂商省电下长期保活、开机恢复、最近任务/桌面模式、锁屏、主题取色采用或完整安装升级。自动检查通过不等于各机型已经完成验收，见 DEVICE_TEST_CHECKLIST.md。

参考：[Choreographer](https://developer.android.com/reference/android/view/Choreographer)、[SurfaceHolder](https://developer.android.com/reference/android/view/SurfaceHolder)、[Compose 动画](https://developer.android.com/develop/ui/compose/animation/value-based)。
