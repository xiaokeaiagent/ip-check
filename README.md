<img width="1220" height="2442" alt="ip-check-v121-screenshot" src="https://github.com/user-attachments/assets/e6569d7d-d529-4a3b-a5ff-3aa70e93a8c9" />
<img width="1217" height="2383" alt="ip-check-v110-screenshot" src="https://github.com/user-attachments/assets/9d581a07-b2f4-480d-926b-b97bf5a5caac" />
<img width="1220" height="2436" alt="ip-check-screenshot" src="https://github.com/user-attachments/assets/3f12b17a-285f-4f76-b64b-8496c41df495" />
# IP 纯净度检测

**打开自动测当前出口 IP，一眼看清是机房还是家宽、纯不纯净。开着节点测的就是节点 IP。**


## 这是什么

一个安卓小工具，专门给自建节点、机场节点、养号用户检测 IP 质量：

- 节点 IP 是机房还是家宽？会不会被风控拦？
- 当前出口到底走的哪个 IP、哪个国家？
- 这个 IP 有没有被标记成代理 / VPN？

不用再开一堆网站逐个查，打开 App 自动出结果。

## 功能

- **自动检测**：打开即测当前出口 IP（开节点测节点 IP，关节点测本地 IP）
- **手动查询**：输入任意 IPv4 / IPv6 查询
- **三源交叉**：ip-api.com（机房/代理/移动标记）+ ipwho.is（连接类型）+ ipapi.co（位置/运营商），免费接口、无需注册
- **纯净度评分**：0–100 分，越高越纯净；🟢 ≥75 纯净 / 🟡 45–74 一般 / 🔴 <45 高风险，附逐条评分依据
- **完整信息**：国家/城市、运营商、组织、ASN、类型（机房/家宽/移动/企业）、代理/VPN 标记、时区
- **历史记录**：自动保存最近 20 条，点一条重新查询
- **复制 / 分享**：一键复制检测结果
- 深色模式跟随系统，界面动画丝滑

## 评分怎么算（估算，非官方）

基础分 96，按标记扣分：机房标记 -45、双源交叉确认机房 -10、代理/VPN 标记 -35、云厂商特征 -15、企业网 -10、移动网络共享出口 -5。数据不足时封顶 70。

⚠️ 评分为本 App 基于公开接口标记的**估算**，不是任何平台的官方结论。同一 IP 在不同网站口径可能不同（例如有的站按风险百分比、有的按流量构成），请结合实际使用判断。免费接口有频率限制，查太频繁可能暂时失败，稍后再试。

## 用法

1. 打开 App，自动显示当前出口 IP 和评分
2. 想查别的 IP：输入框填 IP，点「查询输入的 IP」
3. 点「复制结果」把结果发给别人看

## 下载

到本仓库 **Releases** 页面下载最新版 `IpCheck-v1.0.0.apk`，安卓 9.0（API 28）及以上可装。

## 隐私

查询会把目标 IP 发送给上述三个公开接口（这是查 IP 信息的必要请求），App 本身不收集、不上传其他数据，历史记录只存在本机。

## 源码结构

- `src/com/ipcheck/app/MainActivity.java` — 界面与三源查询
- `src/com/ipcheck/app/IpScore.java` — 纯净度评分逻辑
- `test/TestScore.java` — 评分自测
- `build.sh` — 打包脚本（需 Android SDK build-tools 34 + JDK 17，签名密码用环境变量 `KEYSTORE_PASSWORD` 传入）
