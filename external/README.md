参考文档 [游戏对外服使用](https://iohao.github.io/game/docs/overall/external_intro)


![image](https://github.com/iohao/ioGame/assets/26356013/72ba5121-204b-43a7-85b3-3db051725f02)

**连接方式的支持、切换**

ioGame 已提供了 TCP、WebSocket、UDP 连接方式的支持，并提供了灵活的方式来实现连接方式的切换。可以将 TCP、WebSocket、UDP 连接方式与业务代码进行无缝衔接。开发者可以用一套业务代码，无需任何改动，同时支持多种通信协议。

KCP 扩展通过 Netty 生态的 [kcp-netty](https://github.com/szhnet/kcp-netty) 提供可靠 UDP 传输。选择 `ExternalJoinEnum.KCP` 即可启用，原有 Action、Session 消息处理、权限校验和 Broker 转发流程无需修改。

KCP 使用与 TCP 相同的 ioGame 长度前缀消息格式。服务端默认启用 KCP stream 模式、20ms 更新间隔和快速重传；客户端必须使用兼容的 KCP stream 模式，并使用稳定的 conv 值。KCP 使用独立 UDP 端口，不与 TCP/WebSocket 端口复用。

KCP 依赖 `io.jpower.kcp:kcp-netty:1.5.2`（MIT License）。

**游戏对外服的核心接口**

- ExternalServer：游戏对外服，由 ExternalCore 和 ExternalBrokerClientStartup 组成的一个整体。
- ExternalCore：帮助开发者屏蔽各通信框架的细节，如 Netty、mina、smart-socket 等通信框架，ioGame 默认提供了基于 Netty 的实现。
- MicroBootstrap：真实玩家连接的服务器，服务器的创建由 MicroBootstrap 完成，MicroBootstrap 帮助开发者屏蔽连接方式的细节，如 TCP、WebSocket、UDP、KCP 等。
- MicroBootstrapFlow：与真实玩家连接服务器的启动流程，开发者可通过此接口对服务器做编排，编排分为构建时、新建连接时两种。

连接方式的切换对业务代码没有影响，无需对 Action 做任何改动即可切换。
