# ioGame KCP standalone transport

This repository packages the previously tested KCP/UDP transport as an independent Maven extension. It depends on the published ioGame artifacts and does not modify or bundle the ioGame framework source.

## Compatibility

- Java 21
- ioGame 21.34 (first compatibility target)
- Netty version aligned with the ioGame 21.34 dependency graph

## Add the dependency

After the release is published to Maven Central:

```xml
<dependency>
    <groupId>io.github.mcqwyhud</groupId>
    <artifactId>iogame-kcp-server</artifactId>
    <version>0.1.0</version>
</dependency>
```

The server extension transitively brings in the `kcp-netty` module and depends on ioGame's published `external-netty` artifact.

## Start an External Server with KCP

ioGame exposes a `ServiceLoader` extension point for `ExternalJoinSelector`, and reserves `ExternalJoinEnum.EXT_SOCKET` for custom transports. The upstream enum is a fixed Java enum and cannot be extended by a third-party library, so this extension registers its selector under `EXT_SOCKET` instead of patching ioGame to add a `KCP` enum member.

```java
ExternalServer externalServer = ExternalServerCreateKit
        .newBuilder(port, ExternalJoinEnum.EXT_SOCKET)
        .build();

externalServer.startup();
```

The selector is discovered automatically from the extension JAR. It installs the KCP bootstrap and pipeline while reusing ioGame's TCP socket defaults for Session management, authentication, heartbeat hooks, and Broker handlers. The Broker and game logic server do not need KCP-specific changes.

**Note:** `EXT_SOCKET` is a single reserved extension slot in the current ioGame API. If an application already uses that slot for another custom transport, the two selectors cannot both own it without an upstream extension API change.

## Pipeline and wire format

The KCP flow reuses the normal External Server processing stages:

1. KCP message reassembly.
2. ioGame four-byte big-endian length-frame decoding.
3. `ExternalMessage` decoding.
4. User Session creation and metadata population.
5. `CmdAccessAuthHandler` authentication checks.
6. Request dispatch through Broker to the game logic Action.
7. Response and broadcast delivery back through the KCP channel.

KCP runs in **message mode** (`UKCP_STREAM=false`). Each KCP message contains one complete ioGame length-prefixed frame. This is aligned with the existing C# `KcpNetChannel` implementation.

## KCP settings

The flow configures KCP message mode and automatic conversation-ID adoption. The interoperability settings use MTU 1200, send window 32, receive window 128, and nodelay with a 20 ms update interval and fast-resend threshold 2.

Do not enable stream mode, FEC, or CRC on only one side. The C# SDK currently implements the plain KCP message protocol and ioGame length frame; it does not implement an additional FEC or CRC envelope.

## Heartbeat and idle cleanup

If the application configures ioGame's `IdleProcessSetting`, the KCP flow uses the same idle handler as the TCP flow. The client should send the reserved ioGame idle command (`CmdCode=0`) at a cadence shorter than the configured idle timeout. The handler can echo the idle command as a pong.

The C# SDK exposes `KcpNetChannel.SendHeartbeat()`; the application owns the timer/cadence. On reconnect, the application must run its login flow again. The old KCP Session is removed when the configured idle timeout expires if the old UDP endpoint no longer sends traffic.

## Build and tests

Requirements: Java 21 and Maven 3.9+.

```bash
mvn -B -pl iogame-kcp-server -am test
```

The standalone build compiles against the published ioGame 21.34 artifacts. The automated smoke tests verify KCP Netty binding and discovery/configuration of the KCP selector through ioGame's actual `ServiceLoader` registry.

The original cross-language test fixtures are retained under `iogame-kcp-server/src/test`. Full Java ↔ C# interoperability was rerun against the standalone Maven extension (tested Java commit `2934cbafac300eecb1891114c926afbad2ec9cbc`) and passed in [C# SDK workflow run 53077330333](https://github.com/mcqwyhud/ioGame-SDK-CSharp/actions/runs/53077330333). This used the actual standalone JAR build, ioGame's generated C# Action source, the complete ExternalServer/Broker/Action pipeline, and the C# KCP client. The run covered IPv4/IPv6, 0–30% bidirectional UDP loss, delay/jitter, reconnect stress, a 60-second soak, authentication/login, broadcast, heartbeat/idle cleanup, callback and async/await Actions, fragmentation, and queue limits.

## Security and deployment limitations

KCP provides reliable message delivery over UDP; it does not provide confidentiality or application authentication by itself. Keep ioGame's authentication checks enabled and use an application-level secure transport or encryption strategy when deployment requires confidentiality.

The current implementation does not include NAT rebinding/migration, automatic client reconnect, request replay, or FEC. Validate public-network MTU, UDP firewall rules, packet loss/jitter, and deployment-specific IPv6 routing before production use. Unity Editor, IL2CPP, and Godot runtime verification must be performed in the actual client project.
