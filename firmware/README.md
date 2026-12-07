# Passport Input SDK 1.0.0

AI Passport 手机键盘 / 手柄输入适配层，基于 FoloToy/ai-passport `1c9e8b12c9c11a48419ea6c322c8a5d386d8ff22`。目标 ESP32-C3、ESP-IDF 5.5.3、8 MB Flash、无 PSRAM。

本包包含可连接 NimBLE GATT 服务、纯 C 输入状态机、上游 BSP 原样副本、独立设计的 Input Observatory 应用、三按键最小接入示例、键盘/手柄布局、发布辅助工具及中英接入文档。

- [接入指南（中文）](docs/integration.zh_CN.md) / [English](docs/integration.md)
- [协议（中文）](docs/protocol.zh_CN.md) / [English](docs/protocol.md)
- [发布与 NFC（中文）](docs/publishing.zh_CN.md) / [English](docs/publishing.md)
- [验证记录（中文）](docs/validation.zh_CN.md) / [English](docs/validation.md)

[返回项目首页](../README.md) · [Android App](../android/README.md)

## 下载与目录

下载 [AI-Passport-Input-SDK.zip](https://github.com/Chastity57/ai-passport_keyboard-handle/releases/download/v1.1.0/AI-Passport-Input-SDK.zip)。仓库提供可浏览的 SDK 源码与文档；体积较大的游戏完整源码 ZIP、固件 BIN/ELF/MAP 和原始验证日志放在发布包 `adapted-games/shinuyakata/` 中。

## 快速开始

激活 ESP-IDF 5.5.3，在 `examples/observatory` 执行：

```text
idf.py set-target esp32c3
idf.py build
idf.py merge-bin -o Passport-Input-Observatory-full.bin
```

确认构建、分区和合并镜像后，获得设备所有者明确许可才烧录。合并镜像用于偏移 `0x0`；应用独立 bin 不能写在 `0x0`。烧录会替换原固件，整合并镜像可能重置数据；此处为开发命令，不会自动烧录。已完成的《死馆》实机仅更新应用区，具体结果见下文。

主机测试：

```text
cmake -S tests -B build-host
cmake --build build-host --config Debug
ctest --test-dir build-host -C Debug --output-on-failure
```

完整独立 SDK 门禁：在已激活 IDF 5.5.3 的终端执行 `python tools/validate.py`，覆盖 C/Python 主机检查、固件构建、合并镜像校验和匹配调试归档；只跑主机检查可加 `--host-only`。可用 `--build-dir <短路径>` 指定构建目录。工具链建议放在短路径下，避免 Windows GCC 内部路径超过系统限制。验证通过的固件交付物位于 `dist/firmware/<合并镜像 SHA-256>/`；其中 manifest.json 记录镜像、ELF、MAP、分区与烧录参数的对应摘要。`tools/verify_firmware.py` 与 `archive_firmware.py` 由同基线上游工具仅替换应用文件名适配，保留 MIT 许可。

`components/passport_input` 为可复用组件；`components/bsp` 为上游 MIT 驱动，许可证见 `LICENSE.upstream`。本 SDK 为启动一次、与应用同生命周期的服务；退出页面不销毁它，回调不得引用已销毁的 UI。当前不提供动态卸载 BLE API。

手机键盘/手柄映射：支持（需手机 App 与已适配固件）
支持布局：默认三按键 / 美式 60 键 / PlayStation / Xbox / 自定义布局
手机 App：另一 ZIP 中 Passport Control 1.1.0 / Android API 26+
适配应用：Input Observatory / org.passport.input-demo / 1.0.0
布局：四套内置，无需下载；自定义示例尚未在线发布
安装：编译并经许可烧录卡片；手机安装 APK，扫描核对地址后连接
真机验证：独立 Input Observatory 示例未执行。本次死馆游戏适配已烧录并通过 BLE 握手，详见 adapted-games/shinuyakata/VALIDATION.md。

## 当前卡片游戏：死馆

`adapted-games/shinuyakata/` 包含 0.1.4-phone 游戏完整源码 ZIP、经校验的固件与配套 ELF/MAP、三键说明和验证记录。游戏仅声明默认三按键；其他布局控件按声明禁用。原有 SDK 示例继续保留用于开发参考。

## 后续游戏适配 AI Skill

将本包解压后，让 AI 阅读并使用 [passport-game-adapt](skills/passport-game-adapt/SKILL.md)。技能涵盖源码定位、输入与手势接入、内存和 Flash、Android/NFC、保留存档烧录、真机验收及交付；references 中附本次完整操作记录和 Windows 排障经验。需要安装为 Codex 技能时，把整个 `skills/passport-game-adapt` 文件夹复制到该环境的技能目录；无需安装也可明确让 AI 读取此文件。示例设备与哈希均为历史记录，下次须重新发现和校验。

## 《死馆》安装与使用

手机键盘/手柄映射：支持默认三按键；该游戏未声明完整键盘或手柄动作。

- 手机：Passport Control 1.1.0，Android API 26+。
- 固件：0.1.4-phone，appId `cn.shinku.shinuyakata`，内置三键无需联网下载布局。
- 上游：[feature/port-shinuyakata](https://github.com/Shinku-Chen/ai-passport/tree/feature/port-shinuyakata)，固定提交 `e4aac27c3b0f79a41b2b64efe9f2121c98fe19ca`。
- 操作：短按上/下/确定按当前页面执行；长按上快进且松手停止，长按下自动阅读，长按确定菜单/返回；阈值 600ms。

发布包内的 `adapted-games/shinuyakata/firmware/9c8f0e625dbf28cf2da3fde0d529dfddbf835549adfafb538863395990e912e1/` 含最终镜像和 manifest。应用 `FoloToy-AI-Passport.bin` 的 SHA256 为 `452bf61e394b4387c32d94475ead258800acd9845656b9cb19919fd88a6cccec`，大小 8,225,568 字节。

**先核对自己卡片的分区，不能仅凭同型号保留存档刷入。** 本次实物布局为 NVS `0x9000/0x6000`、PHY `0xF000/0x1000`、factory `0x10000/0x7F0000`。仅在确认完全兼容后，将已校验的应用镜像写到实际应用偏移；本次为 `0x10000`。独立应用 BIN 不能写 `0x0`。合并镜像从 `0x0` 写入会覆盖引导程序/分区等范围，不作为默认保留存档方案；不要默认整片擦除。

适配保留剧情、美术原文件及存档格式。为给 BLE 留出内存，场景缓存由 256×192 改为 192×144 RGB565，再铺满屏幕，画面略软；鉴赏缩略图保持不变。当前协议不使用 SMP 加密配对。

### 已完成验证

Build：ESP-IDF 5.5.3 构建、布局、镜像及匹配调试归档验证通过。Host tests：原静态门禁及真实协议到游戏状态机测试通过，部分平台相关用例跳过。Device tests：实物分区比对、仅应用烧录与哈希校验、App BLE 握手和短/长/松开事件观察通过；设备所有者确认画面、存档和手机控制、物理 NFC 碰卡启动扫描通过。Unverified：实体键并发未独立实机观察，未测试长期稳定性和睡眠功耗，未捕获完整启动日志。

详见 [VALIDATION.md](adapted-games/shinuyakata/VALIDATION.md)。上述结果仅针对这次设备与精确构建；其他游戏仍需分别验证。

## 为其他游戏接入

从 [接入指南](docs/integration.zh_CN.md) 和 [AI Skill](skills/passport-game-adapt/SKILL.md) 开始。先找目标游戏的真正 ESP32-C3 卡片版源码，固定提交，接入共享输入队列和手势识别；保留原实体键与唤醒守卫。断连/1200ms 无心跳清远程按住，不合成短按；实体仍持有时不能提前释放。

自定义布局的作者应托管 GitHub HTTPS 直链，并登记 appId、layoutId、revision、SHA256。仓库自带示例用于开发演示，尚未声称完成全部自定义布局下载与实机验收。
