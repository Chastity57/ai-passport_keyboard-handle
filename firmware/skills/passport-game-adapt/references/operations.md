# 操作手册与本次排障经验

命令中的路径、端口、设备和偏移均为示例。先发现实际环境，先看当前工具 --help，不能直接执行旧卡片的写入命令。路径有空格时用 PowerShell 调用运算符 `&` 和引号；不要将 JSON 编码当 shell 转义。

## Windows 工具链

1. 优先复用本机 JDK17、Android SDK35/Build Tools35、ESP-IDF 及项目要求的 Python 环境，不重复下载。本次工具集中在 Desktop/code/passport-tools。
2. Android 的 tools/build_apk.py 支持不依赖 Gradle 的官方 aapt2/javac/D8/zipalign/apksigner 流程。设置 JAVA_HOME、ANDROID_SDK_ROOT；检查实际生成 APK 和签名后再安装。
3. 签名私钥在 Android 工程 .local，不随 ZIP 分发。换机重建会产生不同调试密钥；覆盖安装要沿用原签名，不能无提示卸载旧包。
4. ESP-IDF Windows 路径过长时，可用未占用盘符 `subst R: <工作目录>`，将工程、IDF_TOOLS_PATH、IDF_PATH、构建目录都走短路径。先确认盘符没有已有映射；所有相关进程结束后 `subst R: /D`，不删除被映射的真实目录。
5. 在当前 PowerShell 激活 IDF export.ps1，再调用 idf.py；构建记录写日志，结束检查退出码与尾部错误。独立并行只用于互不依赖的读取或检查，构建→校验→归档→批准→烧录有依赖，依次执行。
6. 本次 Python pip.ini BOM 导致 pip 失败，临时 `$env:PIP_CONFIG_FILE='NUL'` 绕过；不修改用户全局配置。若更换镜像，核对包身份/版本，不能把网络慢视为缺包。

## Host C、Git Bash 与 WSL 冲突

本次缺原生 C 编译器，安装 Zig0.13，用 `zig.exe cc` 跑主机测试；不要将这一选择强加给已有 GCC/Clang 的环境。

- Python 直接执行的 CC 可设成 `R:/passport-tools/zig/ziglang/zig.exe cc`。
- Git Bash 门禁需要一个可执行 wrapper：`exec /r/passport-tools/zig/ziglang/zig.exe cc "$@"`，CC 指向 wrapper。
- 显式调用 `C:\Program Files\Git\bin\bash.exe`，避免误入 System32 的 WSL bash.exe。
- 本次 python3 wrapper 将 MSYSTEM **设为空字符串**，再调用 Windows Python，防止测试误判为 MSYS 并嵌套调用错误 bash；unset 在此环境会被重新注入。仅在出现相同冲突时应用。
- 下载 actionlint 后先对照官方 checksums 核验，再设置 ACTIONLINT_BIN。不要为通过门禁直接跳过所需检查。

## 构建、归档与分区比对

以下是命令形状，实际输出名与选项以当前项目脚本为准：

```text
python <idf>/tools/idf.py -C <game> -B <short-build-dir> build
python <idf>/tools/idf.py -C <game> -B <short-build-dir> merge-bin -o <build>/full.bin
python <game>/tools/verify_firmware.py <build>
python <game>/tools/archive_firmware.py create <build> --archive-root <archive-root>
python <game>/tools/archive_firmware.py verify <exact-archive>
```

以 manifest 和文件哈希确定最终产物。代码改一行也需要重建/重验，早先归档不能继续当成最终固件。相同 app 大小不代表内容相同。

分区读取形状：`python -m esptool --chip esp32c3 --port <已识别端口> --before default_reset --after hard_reset read_flash <已确认分区表偏移> <长度> <本地文件>`。读取可能重启目标，提前说明。比较有效分区表字节，并检查 app offset/size、NVS 和实际 Flash 大小；不要只看读命令返回成功。

经精确授权后，应用写入形状为 `write_flash <实际app偏移> <已校验app.bin>`，不是 merged.bin。计算 `[offset, offset+size)` 与扇区擦除范围，不能越出 app 分区。应用镜像绝不写到 0x0。

## 串口与 Android 实机

- Windows 先用 `Get-CimInstance Win32_SerialPort` 或 `python -m serial.tools.list_ports -v`，根据 VID/PID/序列身份确定卡片。若没有设备，只能报告电脑当前未检测到，不能断言硬件损坏。
- 使用 Python serial 之前显式设置端口、波特率、timeout、DTR/RTS，再 open。本次 115200，DTR=false 窗口无输出，DTR=true 有运行日志；这不是所有设备的通用复位方案。
- 串口观察设时间上限，如 10–40 秒，结束 close 并留日志；不要无限 monitor 占口。若要主动复位抓启动，应说明并避免打断用户当前操作。
- adb 先 `devices -l`，绑定实际序列；`install -r <apk>`，`shell am start -W -n <包名>/<Activity>`。别因设备一台就忽略身份，别输出无关个人数据。
- UI 读取可 `shell uiautomator dump /sdcard/passport-ui.xml` 后 pull，本地 XML 提取 text/bounds。设置 PYTHONIOENCODING=utf-8 防中文乱码；启动与点击分开，等待页面可用再点。
- Canvas 控件不会逐键出现在 UIAutomator。需结合 ControlSurface 的真实 bounds 与 JSON 归一化坐标计算中心；不能硬套屏幕坐标。按下/松开通过实际 input tap；长按可用同点 `input swipe x y x y 850`，之后核对设备事件，不能仅凭 adb exit0 判控制成功。
- 不要 dump 全量 dumpsys nfc 或其他含个人应用信息的大型系统记录；只查本任务必要内容。
- 用户在操作手机时暂停 UI 自动化；用明确的下一步提示协调，避免刚打开 App 又被系统配对页覆盖。

## NFC 物理操作的协作顺序

1. 手机安装新版 App，打开 NFC 写入页。
2. 请用户解锁手机贴卡读取，显示容量/原记录后移开。
3. 检查容量足够，说明保留记录及启动优先级变化，用户确认写入。
4. 请用户再贴同卡，等“写入成功，已读回校验”。失败则记录具体提示，不能把“已读取”当“已写入”。
5. 移开至少足以触发新一次读卡的距离，退出写入页/回桌面，重新碰卡验收 App 启动及扫描；卡片深睡先实体键唤醒。
6. 记录哪些来自页面工具观察，哪些来自用户反馈；若只做了 adb URI 启动，标明物理 NFC 未测。

## 归档与状态恢复

打包排除 build、managed_components、.gradle、.git、__pycache__、.local、sdkconfig.old 等生成物；需要的最终 firmware bundle 单独复制到交付 dist/firmware，避免被 build 排除规则漏掉。源码可嵌套为独立 ZIP，保留 sdkconfig.defaults、锁文件、资源、许可及所有新组件。

更新验证记录后再打包；清单不要包含它自己的哈希。打开成品 ZIP 校验 CRC，按 SHA256SUMS 逐项验证。清理本次临时盘符映射、监视会话；保留用户源码和产物，不做未经请求的提交、推送、发布或全局环境清理。
