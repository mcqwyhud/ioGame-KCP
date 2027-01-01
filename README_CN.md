# ioGame-KCP

面向 Java ioGame 服务端的独立 KCP 传输扩展。项目不再 Fork 或修改 ioGame 核心源码，而是通过 Maven 依赖官方发布的 `external-netty` 构件，并通过 Java `ServiceLoader` 注册 KCP 传输实现。

## 当前状态

当前分支正在把此前已完成互通验证的 KCP 实现，从 ioGame 源码 Fork 中拆分为独立 Maven 工程。首个兼容目标为 Java 21 + ioGame 21.34。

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

## 协议

KCP 使用消息模式，每个 KCP 消息承载一个 ioGame 4 字节大端长度帧，与现有 C# KCP 客户端的帧格式一致。
