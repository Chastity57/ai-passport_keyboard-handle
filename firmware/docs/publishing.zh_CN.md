[English](publishing.md)

# 布局发布与 NFC

自定义布局仅为 UTF-8 JSON 数据：formatVersion=1、appId、layoutId、正修订号 revision、name、type（keyboard/gamepad/three）、controls。控件包含唯一稳定 id、唯一数字 action、label、位于 [0,1] 内的归一化 x/y/w/h、button/stick/trigger 类型，不允许脚本、图片、表达式或下载代码。限制 64 KiB、1–96 控件、动作 ID 1–127，重复控件/动作 ID 拒绝。轴须声明 min/max、neutral=0、[0,1) 内死区；摇杆 -32767..32767，扳机 0..32767。示例 compatibleFirmware=["1.0.0"] 用于发布说明；当前 App 验证协议、应用身份、修订、摘要、动作，不解释固件语义版本范围。作者须保证所列固件实现所声明动作。

## 键盘与手柄各自接入流程

1. 使用 `examples/layouts/example.keyboard60.json` 或 `example.gamepad.json`，二者应用 ID 为 org.passport.input-demo，动作表见 examples/actions.json。接自己的应用时同时改布局和元数据 appId。游戏可把 key.Space（66）或 face.south（104）绑定 jump，保留各绑定的按住所有权；参考 Input Observatory 仅显示原始输入事件。
2. 将原始文件上传到自己的公开 GitHub 仓库固定提交，或版本化 Release 附件；必须免登录。仓库首页、`/blob/` 不是有效直链。托管需所有者账号；本次交付尚未上传这些示例。
3. 对键盘、手柄分别执行下面命令，OWNER/REPO/COMMIT 和文件路径替换为真实公开直链：

```text
python tools/release_layout.py examples/layouts/example.keyboard60.json --url https://raw.githubusercontent.com/OWNER/REPO/COMMIT/keyboard.json --output release/keyboard --metadata examples/metadata.json --header examples/metadata.h
python tools/release_layout.py examples/layouts/example.gamepad.json --url https://raw.githubusercontent.com/OWNER/REPO/COMMIT/gamepad.json --output release/gamepad --metadata examples/metadata.json --header examples/metadata.h
```

每次生成 descriptor.json（精确 SHA-256、修订号）和 nfc-link.txt；可选参数登记首选布局并更新编译头文件。一次只能广播一个首选 descriptor，最后执行手柄命令则手柄优先；键盘仍可用自己的 descriptor 手动导入。工具不上传 GitHub、不写 NFC。占位地址是模板，不是真实已验证资源。切换应用 B 时同时修改 appId、动作、布局和编译元数据，重建并重连。固定 NFC 入口会读取 B 的描述；旧 A 专属链接会报身份不匹配，不会自动控制 B。
4. 头文件更新后重建固件，在产品说明/README/发行说明按下方模板公开支持情况。安装 APK，扫描核对卡片，再粘贴 descriptor JSON 或完整链接导入。App 通过 HTTPS 下载，校验摘要与身份后原子缓存。同版本同摘要复用缓存；相同版本改摘要拒绝，需递增修订。失败保留旧缓存，离线可从列表打开；删除跨重启持久生效，删除当前项先释放输入。
5. 真机检查手机下载、NFC 打开、appId 对应、实际动作、组合输入、部分释放、断连/超时清零及空闲重连。使用同一固定 NFC 入口再验证 B 应用。将精确固件/App 版本、手机型号/Android 版本和结果记录到验证文档。本次尚未完成这些步骤。

## NFC 标签所有权与容量

NTAG213 推荐写短 NDEF URI `passport://connect`；被动标签不能由卡片固件改写。使用手机 NFC 工具或外部写卡器前，读取并导出全部原记录、检查只读/锁定状态及实际编码容量、保留其他用途的记录、计算含记录头在内的总 NDEF 字节数，放不下则中止。NTAG213 用户区为 144 字节，扣除 TLV/记录头后更少，不假设 SHA-256/下载地址长链接能容纳，不以格式化/擦卡作捷径。写后回读并实际碰手机验证。

App 支持自定义 scheme 的 VIEW 和 NDEF_DISCOVERED 入口，无内置写卡器、网站、应用商店落地页或经验证 HTTPS App Links 域名。未装 App 的手机可能需要先手动安装。系统提示、权限、NFC 开关、旧 Android 定位服务和卡片选择依系统要求；蓝牙需明确核对设备地址，NFC 地址不是身份认证。固定入口通过 BLE 获得布局，专属链接换应用后须另行更新，不依赖官方服务器。

## 产品介绍必填模板

```text
手机键盘/手柄映射：支持 / 不支持
支持布局：默认三按键 / 美式键盘 / PlayStation / Xbox / 自定义
手机 App 与版本：<名称、安装地址、版本>
适配固件及应用 ID：<版本、appId>
布局文件版本：<layoutId、revision、兼容固件>
布局下载地址：<公开 GitHub HTTPS 文件直链；内置布局无需下载>
布局 SHA-256：<摘要；仅内置布局不适用>
使用方法：<安装、碰卡/手动连接、导入、适用应用>
```

只列实际支持范围；仅支持三按键应如实注明，未适配固件标不支持。将这些内容发布到外部平台是所有者的独立操作。
