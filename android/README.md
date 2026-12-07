# Passport Control · Android

面向 AI Passport 的 Android 原生手机控制器，版本 1.1.0，Android 8.0 / API 26 及以上。

[返回项目首页](../README.md) · [卡片固件与适配](../firmware/README.md)

## 下载

下载 [AI-Passport-Android.zip](https://github.com/Chastity57/ai-passport_keyboard-handle/releases/download/v1.1.0/AI-Passport-Android.zip)，解压后在 `dist/` 找到 APK。本仓库不包含签名私钥。

## 安装与操作

1. 将下载 ZIP 内的 `dist/Passport-Control-1.1.0-debug.apk` 复制到手机安装；这是本地调试签名包，需允许该来源安装应用。无需账号、服务器或登录。
2. 卡片应用必须接入另一压缩包的 `passport_input` 组件并重新编译烧录。原广播固件不能控制。
3. 开启蓝牙，点击“扫描连接”，授权扫描与连接权限；Android 11 及以下还需位置权限和系统定位服务。核对设备地址后连接。未适配固件不会显示控制成功。
4. 界面分别显示卡片应用、BLE 连接与布局下载状态。四套内置布局可离线使用；只有与卡片声明匹配的动作会亮起。
5. 支持默认三键、准确 60 键、PlayStation、Xbox。手机多点触控，按住 Shift 再按/松开字母不会释放 Shift；手柄按钮、双摇杆和扳机可独立保持。键盘建议横屏，横屏“布局库”内也能选扫描到的设备。
6. “导入布局”接受 GitHub HTTPS 地址（补充作者公布的身份、修订号、SHA-256）、`passport://connect?...` 链接或 descriptor JSON（appId、layoutId、revision、url、sha256）。GitHub HTTPS Raw/Release 直链下载，最大 64 KiB，摘要/格式/身份检查通过才原子替换缓存。同版本不重复下载、禁止同版本不同摘要覆盖，失败保留旧版本。
7. 缓存自定义布局可预览、选择、删除。删除当前布局先释放输入。无网时从列表打开已缓存布局；下载重试不影响已有缓存。后台、失焦、旋转、切换布局均释放输入；后台直接断开，返回后重新扫描。

## NFC

App 注册 `passport://connect` 固定入口；标签中可保留固定入口，连接后由 BLE 提供当前应用的布局地址。携带完整 descriptor 的链接也能处理，但 NTAG213 通常放不下，优先使用固定入口。点击底部“NFC 写入”，先碰卡读取容量、可写性和原记录，移开卡片后确认写入，再次碰同一张卡。仅更新 Passport 入口并添加 App 启动记录，保留其他记录；容量不足、只读或内容变化时停止，不自动格式化标签。写入后读回校验。固件无法自动改写被动标签。首次启动、权限和设备选择可能需要用户操作。

固定入口打开 App 后直接启动 BLE 扫描，仍需用户核对目标卡片并选择连接。App 不托管 HTTPS 域名 App Links。开发者可自行配置经 Android 域名验证的 HTTPS 跳转入口。

## 开发与构建

无需第三方运行时依赖。Android Studio 可打开根目录，使用 JDK 17、SDK 35、Build Tools 35.0.0、Gradle 8.9 / Android Gradle Plugin 8.7.3；执行 `gradle :app:assembleDebug`。也提供已实际执行的无 Gradle 构建路径：

```powershell
$env:JAVA_HOME = '你的 JDK 17 目录'
$env:ANDROID_SDK_ROOT = '你的 Android SDK 目录'
python tools/build_apk.py
```

脚本调用官方 aapt2/javac/D8/zipalign/apksigner，私有调试密钥生成在 `.local/`，不随 ZIP 交付。再次构建会生成新密钥；与本包 APK 覆盖安装前需改用同一签名或卸载旧版（卸载会删除缓存）。正式发行请配置自己的签名、测试并维护升级密钥。

主机布局测试使用公开 `org.json:json:20240303` JAR：

```text
javac -encoding UTF-8 -cp json-20240303.jar -d test-classes app/src/main/java/cn/passport/control/Layout.java tests/LayoutTest.java
java -ea -cp "test-classes;json-20240303.jar" cn.passport.control.LayoutTest app/src/main/assets
```

Linux/macOS 的 classpath 分隔符改为 `:`。源码和 APK 均在包内；协议、固件接入、发布要求及真机验收步骤在固件适配层包的 `docs/`。测试结论见 `VALIDATION.md`。

## 当前边界

通信采用可连接 BLE 自定义 GATT，协议会话 token 用于避免旧事件串入，不提供加密配对或访问控制；请在可信近距离环境下使用。《死馆》适配固件已通过 BLE 握手与真实触摸事件观察；设备所有者已确认游戏显示、存档可见、三键操作及 NFC 碰卡启动扫描通过。其他游戏需单独适配验收。Canvas 控件目前面向触屏，尚未提供逐键 TalkBack 虚拟节点。没有发布 GitHub 示例到用户账户。

## 与当前卡片游戏配套

《死馆》使用 0.1.4-phone、appId `cn.shinku.shinuyakata`，选择默认三按键。短按按页面推进/选择/确认；长按上快进，松手停止；长按下切换自动阅读；长按确定打开菜单或返回。长按阈值 600ms。该游戏仅声明三键，不能用其他布局推断全键盘/手柄支持。

NFC 标签先读取、检查容量，再按页面确认写入，写完读回校验。固定入口 URI 在第一条，本 App 的 Android Application Record 第二条，其他原记录保留。碰卡进入扫描流程，仍须核对卡片并选择连接。请勿在系统蓝牙设置中将配对结果当作 App 的协议握手结果。

本次设备验证详见 [卡片验证记录](../firmware/adapted-games/shinuyakata/VALIDATION.md)；完整安装和文件摘要在 Release ZIP 内。
