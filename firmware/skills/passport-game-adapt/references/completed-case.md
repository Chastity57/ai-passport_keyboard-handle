# 本次完整操作记录：死馆 + Passport Control

这是已发生工作的归纳，不是新设备的执行参数。不要沿用下列设备身份、端口和哈希。

## 需求与交付基础

用户提供 app_readme.md，要求开发手机 App 与固件适配层，分别 ZIP 放桌面。已确认 Android，准确美式 60 键采用 61 键去掉右 Ctrl。

完成 Android 原生 App、默认三键/60 键/PlayStation/Xbox 布局、多点触摸、BLE 握手及声明动作启用、布局导入/摘要校验/缓存、后台释放；完成可复用 passport_input C 状态机、NimBLE 适配、接入文档、布局示例与 Input Observatory 示例。自定义布局未发布到 GitHub，不能声称公网发布链路已完成。随后用户要求安装 App、适配 USB 卡片当前游戏、修改 NFC。

## 定位卡片版源码

- 用户初给 xuanyide01/shinuyakata-rw5，检查 README 后发现为 REDMI Watch 5 的 Vela/RPK，包名 com.codex.yakata.rw5，不能作为卡片固件。
- 用户补充 https://ai-passport.folotoy.cn/plays/2018/ 。查询公开 https://ai-passport.folotoy.cn/api/plays/id/2018 ，找到 https://github.com/Shinku-Chen/ai-passport/tree/feature/port-shinuyakata 。
- 固定提交 e4aac27c3b0f79a41b2b64efe9f2121c98fe19ca，下载树与源码并核对 Git blob 哈希，补齐缺失文件。原版 0.1.3-shinuyakata，适配版 0.1.4-phone。
- 本地工作目录曾为 Desktop/code/shinuyakata-card，分支 codex/shinuyakata-phone，未提交、未推送、未发布。

## 游戏接入与修正

- 添加 components/passport_input、main/phone_keymap.h、真实游戏集成测试和中英 phone-input 文档。
- 修改 main/main.c、main/CMakeLists.txt、根 CMakeLists.txt、sdkconfig.defaults、tools/validate.sh、双语 README。
- metadata：cn.shinku.shinuyakata，Shinuyakata / Three Keys，0.1.4-phone，动作 1/2/3，threeButton=true，layout=null。
- 实体 PRESS/RELEASE 和远程键统一由 SDK 识别 600ms 长按，关闭双击；保留原阅读器短按、长按上快进/松手停止、长按下自动阅读、长按确定菜单/返回。
- 回调只入队，队列 8→32，溢出清队并取消快进；就绪检查放在唤醒守卫消费之后；BLE 失败保留实体按键回退。
- 断连和 1200ms 心跳超时清远程持有，不伪造短按；实体仍持有时不提前释放。
- 原版约 32KB 可用堆。为容纳 BLE：LVGL 系统堆，场景 RGB565 缓存 256×192→192×144（98,304→55,296 字节），屏幕仍铺满 320×240，美术源文件和鉴赏缩略图不变；已告知画面稍软。
- 开体积优化、静默断言（仍启用断言），禁用本协议不用的 SMP 配对。第一版超 Flash 约 11KB，优化后通过。
- 尺寸优化暴露原代码 snprintf 截断告警，将 gal_app.c 中 values[4][16] 扩为 [4][32]，未压制编译告警。

## App 与 NFC 实作

- Passport Control 升级 1.1.0/code 2，包名 cn.passport.control。增加非导出 NfcSetupActivity、底部 NFC 写入入口及 manifest 声明。
- 页面先读 UID/NDEF/容量/可写状态；用户确认后重碰同卡，检查内容未变，不自动格式化；写完按字节读回校验。
- 标签容量 142 字节，原消息 61 字节，目标消息 121 字节。原有 traemobile://open 与 TRAE AAR 保留。
- 初版自身 AAR 在其他 AAR 后，碰卡仍进 TRAE；修正顺序为 Passport URI 第一、自身 AAR 第二、其他原记录随后，去重自身记录。重建签名验证、覆盖安装，再请用户完成读写。
- 固定 passport://connect 入口直接触发扫描；仍在 App 内核对目标卡片。用户反馈写入完成，最终又反馈物理碰卡启动测试通过。
- 手机型号 25113PN0EC，adb 序列号曾为 9711023a。完成 APK v2/v3 签名验证、升级安装、主页面与 NFC 页启动；不把这些结果代替真实 NFC 测试。

## 构建与测试

- ESP-IDF v5.5.3；Windows GCC 长路径问题用临时 R: subst 缩短路径，最终解除。构建最终 app、合并镜像、分区，验证并归档匹配 ELF/MAP。
- 原静态门禁与新增真实协议→游戏测试通过。测试涵盖 OK 短按/长按、UP 快进/停止、断连、实体重叠、心跳超时、重连、DOWN 自动阅读及无效事件。
- 原项目报告 53,703 个 C/source transitions 通过；有平台相关跳过，保留原日志，不把跳过说成通过。
- Host C 使用 Zig 0.13 cc；actionlint 1.7.12 先核验发布摘要。Windows/Git Bash 兼容处理见 operations.md。

## 烧录与实机证据

- 只读识别 ESP32-C3 USB Serial/JTAG：VID303A/PID1001，COM9，芯片 MAC 4C:11:AE:32:E4:08。COM3–8 为其他蓝牙虚拟串口，未随意打开。
- 卡片曾休眠/消失；读分区尝试因 COM9 不存在而失败，没有写入。用户开机后重新枚举，再读取 0x8000 的 4096 字节；前 3072 字节与最终分区表一致。
- 分区：NVS 0x9000/0x6000，PHY 0xF000/0x1000，factory 0x10000/0x7F0000。
- 最终 app 8,225,568 字节，分区 8,323,072 字节。app SHA256：452bf61e394b4387c32d94475ead258800acd9845656b9cb19919fd88a6cccec。
- 合并镜像 8,291,104 字节，SHA256：9c8f0e625dbf28cf2da3fde0d529dfddbf835549adfafb538863395990e912e1；ELF SHA256：844d9667d6155967e2e0fece8beff841eb4b2e0c4dd7c7abb7e3a7e5fb8b7df2。
- 核验 manifest/archive 后，明确告知端口、版本、应用哈希、写入范围和存档影响，用户回复“同意烧录并继续测试”。仅 app 写 0x10000，数据结束 0x7E8320（不含），工具按扇区擦除至 0x7E8FFF，均在 factory 内；NVS/分区表/bootloader 未写，无整片擦除。
- esptool 写入后返回 Hash of data verified，硬复位。先前 12 秒 DTR=false 串口窗口无内容；后用 DTR=true 收到运行日志。未捕获完整启动日志，不能宣称完整启动日志验收。
- App 扫描到 Passport Input，BLE 地址 4C:11:AE:32:E4:0A（与 USB MAC 不同）。App 内确认连接后显示游戏名/0.1.4-phone/协议握手通过。
- 通过 adb 实际触摸发送短按确定、长按上/松开、长按确定/松开；串口记录 action=3 click、action=1 long/release、action=3 long/release 和持续心跳，窗口内无 panic/abort。
- 手机曾进入系统蓝牙配对页，返回 App 后按应用流程连接。未把系统配对成功当 GATT 握手成功。
- 用户最终回复“可见，所有测试均通过”，确认屏幕、存档可见、手机按键与物理 NFC 碰卡启动扫描。实体键并发行为没有独立实机观察；长期稳定性/睡眠功耗未测试。

## 交付落地

桌面保持两个 ZIP：AI-Passport-Android.zip、AI-Passport-Input-SDK.zip。适配层中 adapted-games/shinuyakata 含完整游戏源码 ZIP、最终固件/ELF/MAP/manifest、使用说明、验证记录及日志；排除旧中间固件、工具链和密钥。刷新 SHA256SUMS.json，检查 ZIP CRC 与文件摘要。后续增加本技能也要重新生成清单与 ZIP，旧 ZIP 摘要随之失效。
