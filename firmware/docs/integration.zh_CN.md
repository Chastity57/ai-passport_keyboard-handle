[English](integration.md)

# 卡片应用接入

基线：ESP-IDF 5.5.3、ESP32-C3、8 MiB Flash、无 PSRAM；上游 FoloToy/ai-passport 1c9e8b12c9c11a48419ea6c322c8a5d386d8ff22。硬件引脚以上游 BSP 为准，不新增接线、ADC、共享 I2C 总线，不改变分区策略或复用原演示 UI。

1. 将 `components/passport_input` 放入基于该版本的应用。启用 BT/NimBLE Peripheral、Broadcaster、单连接；无需 Central/Observer，参考 `examples/observatory/sdkconfig.defaults`。不得同时启动 `demo_ble` 或第二个 NimBLE 栈。
2. 定义启动后固定的元数据 JSON 和对应 `kinds[128]`（0 不支持、1 按钮、2 摇杆、3 扳机）。参考 `examples/metadata.json`、`metadata.h`、`actions.json`。仅声明应用真实处理的动作；手机禁用未声明或类型不符的控件。
3. 初始化应用后调用一次 `passport_ble_start(metadata,kinds,double_click,handler,context)`，创建有界队列、输入任务及 NimBLE host。NVS 错误直接上报，不擦除用户数据恢复。启动失败不得声称已支持连接。服务与应用同生命周期，无动态停止 API；回调应投递到稳定的应用队列，不引用会销毁的页面。
4. 实体键只将原始 PRESS/RELEASE 转发给 `passport_ble_physical(action,pressed)`。不再分派 BSP 的 CLICK/LONG/DOUBLE，由共享核心统一识别两种来源，避免重复识别。`examples/three_button.c` 提供至现有 `app_handle_key` 入口的最小桥接，UP=1、DOWN=2、OK=3。采用文档中长按 600ms、双击 250ms 时应核对旧应用语义；不需要双击时关闭。
5. 应用同时处理 PRESS/RELEASE，轴和扳机处理 MOVE 与归零。`examples/observatory` 将 81 个动作投递到有界 UI 队列并打印日志。任务回调只入队；其他任务访问 LVGL 需 `bsp_lvgl_lock()`。销毁页面前禁用/注销目标并清理其事件，BLE 服务仍跨页面存活。
6. 按发布指南创建并托管自定义布局。登记 descriptor 后须重新生成 `metadata.h`；仅改 JSON 不会改变编译固件。变更动作声明须重新连接握手。未经适配的旧固件没有服务，单装 App 无法控制。

## 参考应用

打开 `examples/observatory`，激活 IDF 5.5.3，执行 `idf.py set-target esp32c3`、`idf.py build`。包内保留上游 BSP、许可证与依赖锁。独立深色遥测屏显示右上电量（不可用显示 --）、最近动作/事件/轴值及事件数，无原演示菜单或视觉外壳。UI 与应用同生命周期，没有删页路径；主任务持 LVGL 锁消费事件，电量 I2C 读取在锁外。初始化失败真实报错。

纳入上游维护的项目还须执行上游 `tools/validate.sh` 完整门禁、合并镜像校验和归档。独立 SDK 使用自身主机测试与参考 IDF 工程，不复制上游发行流水线；源码交付不得称为已校验烧录镜像。正式硬件发行应将匹配的合并镜像、ELF、MAP、烧录参数、分区检查及 SHA-256 放在同一个按内容寻址的归档中。`idf.py merge-bin -o Passport-Input-Observatory-full.bin` 生成开发合并镜像；校验后才可写在 0x0，不能在那里写应用独立 bin。

## 内置动作与 60 键清单

精确数字 ID 见 `examples/actions.json`。键盘 ID 10–69 按下面从左到右、从上到下顺序分配，准确 60 键，不以百分比代替键数：

```text
Esc 1 2 3 4 5 6 7 8 9 0 - = Backspace
Tab Q W E R T Y U I O P [ ] Backslash
Caps A S D F G H J K L ; Quote Enter
LShift Z X C V B N M , . / RShift
LCtrl LMeta LAlt Space RAlt Fn Menu
```

采用确认的 61 键基底去掉右 Ctrl，保留 Fn/Menu，无独立方向键。Fn 是普通应用动作，不在手机隐式换层。发送物理动作 ID，不自动注入系统文字或模拟 HID；大小写、重复和修饰语义由卡片应用决定。字母释放不影响仍按住的 Shift；持续重复在应用按 held 状态实现。

手柄 ID 100–113：方向上/下/左/右、面键南/东/西/北、左右肩、选择/开始、左右摇杆按下；120/121 左右摇杆，122/123 左右扳机。PlayStation 南键为 ×，Xbox 南键为 A，按位置映射，不按标签。可将空格 ID 66 与南键 ID 104 同时映射到游戏 jump（改布局后先核对 actions.json），两种绑定可能同时保持时还需在游戏层保留各绑定所有权。当前参考应用只观察输入，不实现游戏。
