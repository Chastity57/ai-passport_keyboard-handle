[English](VALIDATION.md)


## Android 1.1.0 补充验证

Build：PASS，APK v2/v3 签名通过。已在型号 25113PN0EC 手机上覆盖安装并启动。
NFC：读写页已读到可写标签，容量 142 字节，原 NDEF 61 字节，保留其他记录后的目标消息 121 字节。Passport URI 和应用启动记录优先，其他记录保留。实际写入、读回及碰卡启动仍待验证；旧标签目前打开 TRAE。
游戏 BLE 映射：NOT RUN。用户提供的 xuanyide01/shinuyakata-rw5 为 REDMI Watch 5 Vela/RPK 工程，并非 ESP32-C3；等待正确卡片源码。识别卡片串口 COM9，未烧录固件。
下方 1.0.0 记录为历史记录，其中“未连接设备”不代表本次补充验证状态。

# 验证记录

记录时间 2026-12-07T14:59:59+08:00。App / SDK 1.0.0，Windows x64，Android SDK 35、Build Tools 35.0.0、JDK 17.0.17。固件目标 ESP32-C3 / ESP-IDF 5.5.3（标签对象 b31fcc7a314a44ad992b58f589f7d1d8a4fadff6，实际提交 2c211b236707889e8400c4dc5644dd5c4ee071e0）；板级基线 1c9e8b12c9c11a48419ea6c322c8a5d386d8ff22。

```text
Build: Android PASS；固件 PASS
Host tests: PASS
Device tests: NOT RUN
Unverified: Android 实际渲染/多点触摸、NFC 入口、真实 GitHub 下载、旧应用适配控制、同入口两个应用、BLE 延迟/距离、真机断连重连、内部堆和栈余量。
```

Android 已执行 tools/build_apk.py：aapt2、javac 17、D8、zipalign、apksigner，v2/v3 签名校验通过。包名 cn.passport.control，最低 API 26、目标 API 35、版本 1.0.0。APK SHA-256：`0f8a8b9d7d1a4edfb7664c9e6d43708d9bd7c27751b9d4b833ec4d50b26cbb4e`。

Firmware archive: `dist/firmware/3ddc2e2ad76429464840014474a8a8fc762362fb48555263d9097d8405d84119/manifest.json`

已执行主机检查：

- C/MSVC 19.44/CMake/CTest：组合键及部分松开、实体/远程所有权与两种松开顺序、摇杆与按钮并发、会话超时、短按/长按/双击、取消不合成点击、实体键待确认单击不被远程断连丢弃、空闲重连、非法长度/值域/动作/会话、序号回绕，以及 20,000 次确定性随机状态转换不变量检查。
- Java LayoutTest（org.json:json:20240303）：23 项检查，覆盖四套内置布局、准确键数、重复 ID、越界、大小限制、非法 UTF-8、格式/控件/轴中立值、GitHub 直链、已知 SHA-256、应用身份不符。
- Python test_layouts.py：4 项测试覆盖六份布局、动作与元数据一致性、60 键逐键清单、手柄位置映射、描述/摘要/头文件生成、拒绝 blob 地址。发布工具仅使用本地样例验证；OWNER/REPO 是占位地址，不声称在线可用。

只读发现未检测到 ESP32 USB 串口目标或 adb Android 手机；已有蓝牙串口不等于卡片。未打开串口烧录、未写固件、未写 NFC、未发布 GitHub。

## 待真机验收

| 场景 | 通过条件 | 结果 |
| --- | --- | --- |
| 四套布局 | 全部可选，Shift+A 部分松开，摇杆/按钮/扳机独立释放 | NOT RUN |
| 旧三键应用 | 接入并烧录后实体/手机都可控制；未适配旧固件报不支持 | NOT RUN |
| 手势 | 仅卡片识别短按、600ms 长按、可选 250ms 双击，验证来源重叠 | NOT RUN |
| NFC | 读取/保留原记录、核算容量，经许可写固定 URI，碰手机并选对卡片 | NOT RUN |
| GitHub | 实际公开发布、免登录下载、摘要一致；拒绝错摘要/格式/应用 | NOT RUN |
| 应用 A/B | 同固定入口分别获取固件登记地址；旧专属链接阻止错配 | NOT RUN |
| 缓存 | 同版不下载，升级失败保留旧版，断网打开，删除重启不恢复 | NOT RUN |
| 异常 | 按住后断连/后台，卡片按看门狗释放远程输入，重连空闲 | NOT RUN |
| 卡片 UI | 独立观察屏、电量不可用处理、事件显示、内部堆与栈余量 | NOT RUN |

每项须记录手机型号/Android 版本、板卡/固件摘要、布局修订/SHA、具体步骤与观察结果。编译/主机通过不等于硬件验收。烧录前需明确核对固件、设备和数据影响并获得许可，合并镜像可能重置数据；无需先备份原固件。
