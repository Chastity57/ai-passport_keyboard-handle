# AI Passport 手机键盘与手柄

用 Android 手机触屏，通过 BLE 控制已适配的 FoloToy AI Passport 卡片应用。支持默认三按键、美式 60 键、PlayStation、Xbox 和自定义布局；NFC 碰卡可打开手机 App 并进入扫描连接流程。

**手机 App 与卡片适配固件必须配套使用。仅安装 App 无法控制未适配的旧游戏。** 当前已完成《死馆》卡片版三键适配并经过实际设备验收。

## 下载

在 [正式下载页](https://github.com/Chastity57/ai-passport_keyboard-handle/releases/tag/v1.1.0) 获取：

| 文件 | 内容 |
| --- | --- |
| [AI-Passport-Android.zip](https://github.com/Chastity57/ai-passport_keyboard-handle/releases/download/v1.1.0/AI-Passport-Android.zip) | Passport Control 1.1.0 调试签名 APK、Android 源码及说明 |
| [AI-Passport-Input-SDK.zip](https://github.com/Chastity57/ai-passport_keyboard-handle/releases/download/v1.1.0/AI-Passport-Input-SDK.zip) | 输入 SDK、接入文档、示例、《死馆》0.1.4-phone 完整适配源码及固件、匹配调试文件、AI Skill |

Release 附带 SHA256SUMS.txt；两个 ZIP 内也有文件级 SHA256SUMS.json。下载 GitHub 自动生成的 Source code ZIP 与上述安装交付包的内容不同；安装和烧录请使用对应发布资产。

## 从哪里开始

- 手机用户：[Android App 安装与操作](android/README.md)。最低 Android 8.0 / API 26。
- 卡片用户与游戏作者：[卡片固件、存档及适配说明](firmware/README.md)。目标 ESP32-C3、8 MB Flash、ESP-IDF 5.5.3。
- 使用 AI 适配其他游戏：[passport-game-adapt Skill](firmware/skills/passport-game-adapt/SKILL.md)。包含本次操作记录与 Windows 排障经验。

安装 App → 给目标游戏接入 SDK 并构建、核验固件 → 在确认设备、镜像及存档影响后烧录 → App 扫描并核对卡片 → 握手成功后选择布局控制。NFC 是可选入口，也能手动扫描。

## 当前支持与验证

| 对象 | 状态 |
| --- | --- |
| Android App 1.1.0 | 已构建、签名校验、升级安装并连接真实卡片 |
| 四套内置布局及自定义布局机制 | 已实现；能否控制取决于卡片声明的动作 |
| 《死馆》0.1.4-phone | 仅声明默认三键；构建、主机测试、烧录校验、BLE 握手及输入事件观察通过 |
| 游戏画面、存档可见、三键短按/长按/松开、NFC 碰卡启动扫描 | 设备所有者验收通过 |
| Input Observatory 通用示例 | 提供用于开发，不能替代《死馆》游戏固件；未执行该示例实机验收 |
| 实体键并发、长期稳定性、睡眠功耗 | 未独立完成实机测量；不能由本次验收推断 |

通信使用自定义 BLE GATT，当前协议不提供加密配对或访问控制，适用于附近可信环境。NFC 不能唤醒深睡的卡片，也不能绕过 Android 的权限和设备选择。

## 源码与许可

`android/` 为 Android 工程，`firmware/` 为固件 SDK、示例、文档及 Skill。第三方驱动许可见 [LICENSE.upstream](firmware/LICENSE.upstream)；《死馆》源自 [Shinku-Chen/ai-passport](https://github.com/Shinku-Chen/ai-passport/tree/feature/port-shinuyakata)，固定提交与资源许可保留在游戏源码包中。使用或再分发前请分别查看各组件和游戏资源的许可；本仓库不将第三方游戏资源统一重新授权。
