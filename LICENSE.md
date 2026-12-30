# 版权、来源与分发范围

本快照未授予统一许可。两份脚本保留原样，未附独立许可声明。公开可读不代表取得再分发授权。

- sta_channel_single.sh 来自 Aurora v2.6.1 频宽实验，函数与 v2.6.4 模块 payload/radio.sh 中的实现逐字节匹配。test_widths.sh 是同批模拟测试。两者均未包含上游完整控制器。
- 完整控制器标注派生自 [houji-airdrop](https://github.com/ha0xin/houji-airdrop)，本地基线 a38ae10da0d2ca306aaaabcca62f5a93c99d03a8。该基线无线脚本中未找到此函数。其 Owly、Wonder、桥接和 WLAN 代码分别遵循各文件声明，均未收录。Aurora 对控制流程增加了设备检查、共存判断与恢复逻辑。
- [MiAirDrop](https://github.com/wxxsfxyzm/MiAirDrop) 项目采用 GPL-3.0，kernel/wonder 采用 GPL-2.0，补丁遵循被修改文件的许可，其他依赖另计。尚无证据表明本快照直接复用了其代码。
- 完整包中的 Hook、管理应用、驱动、固件、桥接程序和其他依赖未完成逐文件来源与对应源码核验，均不分发。上游链接不能替代实际分发版本的对应源代码。

## 构建核对

四个 Java 源文件来自 Aurora v2.5.0 共存实验。用 JDK 21 以 Java 8 为目标重编译，五个 class 文件逐一与本地构建中间件一致。该构建的 classes.dex 与最终测试 APK 内的同名文件一致，v2.5.0 和 v2.6.4 配套 APK 也逐字节相同。GateTest.java 是本次新增的离线测试。上述核对不涵盖完整 APK 的可复现性。

相对 houji-airdrop 基线，LSPosed Hook.java 增加 23 行，XosBridge.java 增加 260 行、删除 36 行。未确认这两个上游文件的独立再分发许可，故未收录。未将 MiAirDrop 的许可证套用到其他来源。
