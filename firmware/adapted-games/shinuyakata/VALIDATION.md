# 死馆适配验证

- Build：PASS。ESP-IDF 5.5.3，版本 0.1.4-phone，应用 8,225,568 字节；镜像布局与调试归档校验通过。
- Host tests：PASS。原项目静态门禁及新增真实协议到游戏状态机测试通过；部分平台测试跳过，详见 validation/game-static.log。
- Device tests：COM9 实物分区表与构建完全一致。经用户授权仅写应用，esptool 数据哈希校验通过；NVS、引导程序及分区表未写入。Flash 按扇区擦除至 0x7E8FFF，仍在应用分区内。
- Device tests：Android App 1.1.0 已安装。BLE 地址 4C:11:AE:32:E4:0A；应用显示 Shinuyakata / Three Keys、0.1.4-phone，协议握手通过。串口捕获确定短按、上键长按及松开、确定长按及松开，以及持续心跳；观察窗口内未见 panic/abort。未捕获完整启动日志。
- NFC：实物读到可写标签，容量 142 字节；用户报告已完成写入及读回流程，保留原记录。
- 用户验收：用户回复“可见，所有测试均通过”，确认游戏显示、存档可见、手机短按/长按/松开及 NFC 碰卡打开 App 并扫描通过。
- Unverified：实体按键并发行为未独立观察；睡眠功耗及长期稳定性未测试。

最终应用 SHA256：452bf61e394b4387c32d94475ead258800acd9845656b9cb19919fd88a6cccec。

合并镜像 SHA256：9c8f0e625dbf28cf2da3fde0d529dfddbf835549adfafb538863395990e912e1。实物本次仅写应用镜像，未写合并镜像。

源码在 shinuyakata-0.1.4-phone-source.zip。firmware 中含同次构建的镜像、ELF、MAP、manifest；勿用旧 Input Observatory 示例代替本游戏固件。
