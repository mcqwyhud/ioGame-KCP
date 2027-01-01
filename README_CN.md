# ioGame-KCP

面向 Java ioGame 服务端的独立 KCP 传输扩展。项目不再 Fork 或修改 ioGame 核心源码，而是通过 Maven 依赖官方发布的 `external-netty` 构件，并通过 Java `ServiceLoader` 注册 KCP 传输实现。

## 当前状态

独立 Maven 工程已通过 Java 21 + ioGame 21.34 的构建，并且已经通过真实 Java ↔ C# 端到端互通测试。测试使用的独立项目提交为 `2934cbafac300eecb1891114c926afbad2ec9cbc`，详见 [C# SDK CI 运行记录](https://github.com/mcqwyhud/ioGame-SDK-CSharp/actions/runs/53077330333)。

## 模块

- `kcp-netty`：Netty KCP 传输实现，保留对应上游许可证。
- `iogame-kcp-server`：ioGame 外部服 KCP Bootstrap、Pipeline 和 SPI Selector。

## 接入方式

ioGame 提供 `ExternalJoinSelector` 的 `ServiceLoader` 扩展点，同时预留 `ExternalJoinEnum.EXT_SOCKET`。由于官方连接枚举是固定 enum，不能由第三方 JAR 增加 `KCP` 枚举值，因此本项目将 KCP Selector 注册到 `EXT_SOCKET`，不修改官方类。

启动外部服时选择 `ExternalJoinEnum.EXT_SOCKET`：

```java
ExternalServer externalServer = ExternalServerCreateKit
    .newBuilder(port, ExternalJoinEnum.EXT_SOCKET)
    .build();
```

扩展会自动安装 KCP Bootstrap 和 KCP Pipeline，同时复用 ioGame TCP 连接方式的 Session、鉴权、心跳钩子和 Broker Handler 默认配置。

## 构建

需要 JDK 21 和 Maven 3.9+：

```bash
mvn -B -pl iogame-kcp-server -am test
```

## Maven 依赖

发布到 Maven Central 后，业务项目只需添加：

```xml
<dependency>
  <groupId>io.github.mcqwyhud</groupId>
  <artifactId>iogame-kcp-server</artifactId>
  <version>0.1.0</version>
</dependency>
```

该依赖会传递引入 `kcp-netty`。正式发布前需要完成 Maven Central namespace 认领和制品签名。

## 端到端测试覆盖

CI 已经实际验证：

- IPv4、IPv6 通信，49 条批量消息和 32 KiB 分片消息。
- 0%、1%、5%、10%、20%、30% 双向 UDP 丢包，每种场景均恢复 300/300 条消息。
- 延迟/抖动、100 次重连、UDP 中断恢复、60 秒丢包压力测试。
- 完整 ioGame ExternalServer → Session → 鉴权 → Broker → Action → 响应/广播流程。
- 登录、受保护路由拒绝、重连重新登录、心跳保活和旧 Session 清理。
- 官方生成的 C# Callback、async/await Action、混合并发、Protobuf 包装类型、基础类型和集合、超大分片请求、队列背压。

测试记录：[C# SDK CI run 53077330333](https://github.com/mcqwyhud/ioGame-SDK-CSharp/actions/runs/53077330333)。

.NET 测试不能替代实际 Unity Editor、IL2CPP 和 Godot 客户端环境测试。

## 协议

KCP 使用消息模式，每个 KCP 消息承载一个 ioGame 4 字节大端长度帧，与现有 C# KCP 客户端的帧格式一致。
