# BandAiProbe · 手环小爱联调

[下载 1.6.10 APK](https://github.com/Pb-ctrl/DefaultAppPlus/releases/download/v0.5.22/BandAiProbe-1.6.10.apk) · [四件套与校验值](https://github.com/Pb-ctrl/DefaultAppPlus/releases/tag/v0.5.22) · [MIT 许可证](LICENSE)

> 安装到手机，在 LSPosed 勾选小米运动健康和超级小爱，然后重启两个宿主。配合默认应用增强 0.5.22 和 KA Music Build 11，可测试耳机断连后的首次外放。

在小米手环 9 上点一下小爱图标，说出问题，让手机上的超级小爱处理，再在手环原生小爱页面阅读回答。

这是一个运行在 Android 手机上的 LSPosed 实验模块。手环继续使用原生收音和语音识别，模块把**最终识别文字**交给手机超级小爱，回答生成时逐步更新手环正文。无需替换表盘固件，也无需另装手环快应用。

> **当前源码版本为 1.6.10。** 需要手动打开手环小爱。抬腕后直接喊“小爱同学”唤醒、离线关键词识别和后台监听尚未实现。

## 使用体验

1. 从手环应用列表打开「小爱同学」，或点击可编辑表盘上的小爱图标。
2. 自然说出问题，例如“七乘以八等于多少”或“用两百字分五段介绍杭州西湖”。说完后自然停顿。
3. 提交后，手环会尝试显示「等待回复中」，随后用带有「【手机答案】」前缀的正文替换。长回答可上下滑动查看。
4. 单轮对话结束后，模块不会自动重新收音。需要继续提问时，再次打开小爱。

常规问答尽量保持手机息屏。打开微信、计算器等界面操作可能点亮手机并要求解锁。具体可执行的操作由手机超级小爱、应用权限及锁屏状态决定。

## 适配范围

| 组件 | 开发和联调环境 |
| --- | --- |
| 手环 | 小米手环 9 陶瓷特别版，固件 3.1.16 |
| 手机 | REDMI K80 |
| 小米运动健康 | 3.59.2，`com.mi.health` |
| 超级小爱 | 8.2.65.4714，`com.miui.voiceassist` |
| 模块 | `local.band.xiaoaitest`，versionCode 74 |
| 环境 | 已配置 LSPosed 的 Android 手机，模块声明最低 Android 11、Xposed API 82 |

模块依赖宿主应用的内部类和方法，包含版本检查。其他设备及版本未经保证。升级运动健康或超级小爱后若功能消失，先核对版本和作用域。

## 安装与验证

1. 先确认手环已通过小米运动健康连接手机，原生小爱已授权，手机超级小爱本身可正常使用。
2. 点开 BandAiProbe-1.6.10.apk 安装到手机。也可直接下载 APK 或自行构建。使用自己的签名时，无法直接覆盖其他签名的同包名安装包。
3. 在 LSPosed 中启用「手环小爱联调 1.6.10」，作用域只选择**小米运动健康**和**超级小爱**。找不到超级小爱时检查系统应用显示选项。
4. 重新启动这两个应用的进程，等待手环重新连接。也可以重启手机。
5. 保持手机息屏，先问“七乘以八等于多少”。确认手环出现「【手机答案】56」，再试长回答。

**表盘快捷入口**　长按手环表盘，找到「同心圆」，点编辑，选择一个可替换组件，设为「小爱同学」，保存并应用。只有删除按钮时请换到可编辑表盘，无需删除原表盘。

此前实机联调中，从表盘图标或应用列表进入完整小爱，息屏约 5 秒后抬腕曾保留原阅读位置。约 10 秒后可能已退出。左右滑动进入的快捷卡片更容易返回小爱主页。页面保留由固件决定，模块不会修改其他界面的息屏时间。

## 运行边界与隐私

- **不要根据回执重复执行操作。** 请求超时约 13 秒时，可能提示「执行结果未知」或「回复未完成」。模块不会自动重放超时指令。设置闹钟等操作请先在手机上核实结果。
- 手环正文有长度限制。部分回复在原生会话结束、显示失败或内容过长时会尝试使用手机通知补充。通知可见性受系统权限和锁屏设置影响。
- 识别文字和回答会在宿主进程中处理。模块的事件日志不保存语音、问题正文或回答正文。宿主应用和在线语音服务仍按各自的设置处理数据。
- 模块包含表盘信息只读检查，不会自动替换表盘。它不提供本地唤醒词监听，也不绕过手机解锁。
- 这是个人实验项目，与小米官方无隶属关系。遇到宿主异常时，在 LSPosed 中停用模块并重启相关进程即可回退。

## 从源码构建

Windows、PowerShell 7、JDK 17、Android SDK Platform 35、Build Tools 37.0.0，以及包含 `de.robv.android.xposed` 接口的 [Xposed API 82 JAR](https://api.xposed.info/repo/de/robv/android/xposed/api/82/api-82.jar)。请自行准备签名密钥库，使用构建工具可非交互读取的签名配置。仓库不包含密钥、SDK 或第三方应用安装包。

在仓库根目录执行，按实际位置替换示例路径。构建脚本通过进程环境变量 `BAND_PASS` 读取密钥库密码。

```powershell
$env:BAND_PASS = Read-Host 'Keystore password' -MaskInput
try {
    ./build.ps1 -sdk "$env:LOCALAPPDATA/Android/Sdk" -api "D:/deps/api-82.jar" -key "D:/keys/band.jks"
} finally {
    Remove-Item Env:BAND_PASS -ErrorAction SilentlyContinue
}
```

构建输出为根目录下的 `BandAiProbe.apk`。请勿提交签名密钥或密码。

## 测试与排查

在 PowerShell 7 中运行本地逻辑测试和独立日志测试。测试使用模拟对象，不能替代真实手环、蓝牙连接和锁屏环境验证。

```powershell
./test.ps1
javac --release 8 -encoding UTF-8 -d testbin src/Journal.java LogTest.java
java -cp testbin local.band.xiaoaitest.LogTest testbin
```

连接已授权 ADB 的手机后，使用 `adb logcat -s BandAiProbe` 查看实时事件。运动健康和超级小爱各自在私有 `no_backup` 目录写入 `bandai-events.log`，单文件约 128 KiB 后轮换，保留一份旧文件，写入时检查 7 天过期时间。

| 现象 | 优先检查 |
| --- | --- |
| 手环能回答却没有「【手机答案】」 | 核对两个作用域、应用版本，以及日志中的 `health-ready` 和 `phone-ready` |
| 手机已执行，手环提示未知 | 先核实手机实际状态，再查超时、会话结束和通知权限 |
| 长回答息屏后回到起始页 | 从应用列表或表盘图标进入完整小爱，确认是否使用了左右滑动的快捷卡片 |

## 源码导航

- [Entry.java](src/Entry.java) 负责宿主挂钩、请求转发、回答归集和原生卡片显示。
- [Journal.java](src/Journal.java) 负责事件筛选、异步写入和日志轮换。
- [AndroidManifest.xml](src/AndroidManifest.xml) 和 [xposed_init](src/assets/xposed_init) 声明模块及入口。
- [测试模板](tests/)、[测试脚本](test.ps1) 和 [日志测试](LogTest.java) 用于本地回归检查。

## 音乐联调

构建产物位于仓库根目录 BandAiProbe.apk。[MusicResume.java](src/MusicResume.java) 与 [PlayPolicy.java](src/PlayPolicy.java) 处理播放恢复和判断。先确认手机播放器可手动播放，再用手环播放、耳机暂停。耳机入盒断开后用手环发一次播放指令，确认持续外放。结果未知时请先确认实际出声，避免重复指令。
