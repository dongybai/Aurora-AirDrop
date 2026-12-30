# Aurora AirDrop · 小米 14 Ultra 的 Wi-Fi 共存与信道识别

在川西拍摄，每天约有 30 GB 影像要分给同行的队友。我希望用小米手机直接收发，让拿 iPhone 的队友不用再装软件。这是个人适配实验，与小米、Apple 均无官方关联。

**公开范围**包括 [5 GHz 共存策略](src/org/rider/auroradrop/coex/CoexGate.java)、[策略测试](GateTest.java)，以及 v2.6.4 中实际使用的[单链路信道解析函数](sta_channel_single.sh)和[离线测试](test_widths.sh)。这里没有 APK、刷机包或完整协议栈。请先看[来源与许可边界](LICENSE.md)和[版本记录](CHANGELOG.md)。

## 从源码运行

### 信道识别

在 Linux 或 Git Bash 中进入仓库根目录，执行 `bash ./test_widths.sh`。需要 awk 和 dirname，无需编译、Root 或手机。预期末行是 `RESULT widths=31 failures=0`。测试用模拟的 iw 输出覆盖正常频宽、错误中心频率和双链路拒绝等情况。

实际函数用 iw 读取 wlan0 的 link 和 info。只有已关联、频率和信道记录各一条且主频一致时，才继续检查频宽和中心频率组合。成功输出以 `2g|` 或 `5g|` 开头的记录，失败返回非零。函数不修改网络设置，也不判断当地频谱法规。

### 5 GHz 共存策略

CoexGate 读取一条状态快照，检查版本、开关、能力集合、就绪标志、心跳时效和频率。缺字段、重复字段、过期或不满足条件时拒绝启用实验策略。这里提供判断逻辑、结果类型、时钟和状态源接口，不含实际 Hook。源码注释提及的内部 REPORT.md 未收录，快照示例见 GateTest.java。

在仓库根目录用 JDK 21 运行以下命令，预期输出为 `8 gate checks passed`。

```sh
javac --release 8 -d out -sourcepath src GateTest.java src/org/rider/auroradrop/coex/CoexClock.java src/org/rider/auroradrop/coex/CoexStateSource.java
java -cp out GateTest
```

## 完整实验系统（未随仓库分发）

Android 管理应用和 LSPosed 兼容层配合小米互传。KernelSU 模块负责设备检查、无线驱动切换及恢复，桥接服务连接 Owly 与系统服务。MLO 实验在切换前临时调整运行时设置，进入单链路后检查信道及网关，退出时恢复 MLO。公开函数只参与信道检查。

仅一台小米 14 Ultra（aurora）实测，HyperOS 4.0.2.0.XNACNXM，内核 6.1.157-android14-11-g2de7246565ac-mi，小米互传 5.5.1（versionCode 50501）。完整实验需要 Root、KernelSU 和 LSPosed。跨机型、跨内核和升级后的兼容性未知。

## 已持有合法匹配版本的用户

先备份个人数据、当前系统对应的原厂启动镜像和模块配置，确认可进入救援环境。停用并卸载旧模块，重启后再安装同版配套组件，在 LSPosed 核对小米互传作用域并重启。各版本不要叠加。遇到网络异常先停用 LSPosed 组件和 KernelSU 模块并重启，必要时通过 KernelSU 安全模式禁用模块，再恢复已备份配置。无法启动时按对应系统的官方恢复流程处理。

完整构建还缺少可核对的驱动源码、补丁基线和依赖清单。原厂应用与固件仅可从本人有权使用的匹配设备或官方系统包自行准备。仅凭这些文件和本仓库无法复现完整版本。

## English

Unofficial Xiaomi 14 Ultra experiment for sharing footage with iPhone users. This snapshot contains the 5 GHz coexistence policy, single-link channel parser and offline tests. Run `bash ./test_widths.sh`. No installable build is provided. End-to-end iPhone transfers in MLO mode remain unverified.
