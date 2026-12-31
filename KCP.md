# ioGame KCP server transport

This branch adds a KCP/UDP external transport to ioGame's Netty External Server.
It reuses the normal ioGame business pipeline; it does not introduce a separate
request protocol.

## Start an External Server with KCP

Use the existing External Server builder and select `ExternalJoinEnum.KCP`:

```java
ExternalServer externalServer = ExternalServerCreateKit
        .newBuilder(port, ExternalJoinEnum.KCP)
        .build();

externalServer.startup();
```

When using a RunOne bootstrap, pass this External Server to the normal
RunOne configuration in place of the TCP External Server. The Broker and game
logic server do not need KCP-specific changes.

## Pipeline and wire format

The KCP flow reuses the normal External Server processing stages:

1. KCP message reassembly.
2. ioGame four-byte big-endian length-frame decoding.
3. `ExternalMessage` decoding.
4. User Session creation and metadata population.
5. `CmdAccessAuthHandler` authentication checks.
6. Request dispatch through Broker to the game logic Action.
7. Response and broadcast delivery back through the KCP channel.

KCP runs in **message mode** (`UKCP_STREAM=false`). Each KCP message contains
one complete ioGame length-prefixed frame. This is intentionally aligned with
the C# `KcpNetChannel` implementation.

## KCP settings

The flow configures the KCP child channel with message mode and automatic
conversation-ID adoption. The current client/server interoperability settings
use MTU 1200, send window 32, receive window 128, and nodelay with a 20 ms
update interval and fast-resend threshold 2.

Do not enable stream mode, FEC, or CRC on only one side. The C# SDK currently
implements the plain KCP message protocol and the ioGame length frame; it does
not implement an additional FEC or CRC envelope.

## Heartbeat and idle cleanup

If the application configures ioGame's `IdleProcessSetting`, the KCP flow uses
the same idle handler as the TCP flow. The client should send the reserved
ioGame idle command (`CmdCode=0`) at a cadence shorter than the configured
idle timeout. The handler can echo the idle command as a pong.

The C# SDK exposes `KcpNetChannel.SendHeartbeat()`; the application owns the
timer/cadence. On reconnect, the application must run its login flow again.
The old KCP Session is removed when the configured idle timeout expires if the
old UDP endpoint no longer sends traffic.

## Build and interoperability tests

Requirements: Java 21 and the repository's Maven build.

The upstream `kcp-netty` implementation is vendored under
`external/kcp-netty` and compiled against the same Netty 4.2 version used by
ioGame. This avoids the binary Netty 4.1 linkage incompatibility in the older
published artifact.

The cross-language test workflow in
[ioGame-SDK-CSharp](https://github.com/mcqwyhud/ioGame-SDK-CSharp) starts both
a raw KCP echo endpoint and a complete ioGame Broker/logic/External stack. It
checks Action request/response, real `SettingUserIdMessage` login, auth
rejection, protected Action access, broadcast, heartbeat pong, reconnect,
Session idle cleanup, IPv4/IPv6 loopback, deterministic UDP loss, ordered
message stress, and client send-queue backpressure.

## Security and deployment limitations

KCP provides reliable message delivery over UDP; it does not provide
confidentiality or application authentication by itself. Keep ioGame's
authentication checks enabled and use an application-level secure transport
or encryption strategy when the deployment requires confidentiality.

The current implementation does not include NAT rebinding/migration, automatic
client reconnect, request replay, or FEC. Validate public-network MTU, UDP
firewall rules, packet loss/jitter, and deployment-specific IPv6 routing before
production use. Unity Editor, IL2CPP, and Godot runtime verification must be
performed by the application owner in the actual client project.
