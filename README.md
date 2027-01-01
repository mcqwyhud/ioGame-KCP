# ioGame KCP

Standalone KCP transport extension for the Java ioGame server. It does not patch or vendor the ioGame framework itself; it depends on the published `com.iohao.game:external-netty` artifact.

## Status

The standalone Maven extension builds against ioGame 21.34 / Java 21 and has passed the full Java ↔ C# end-to-end interoperability suite. See [C# SDK workflow run 53077330333](https://github.com/mcqwyhud/ioGame-SDK-CSharp/actions/runs/53077330333), which tested this Java branch at commit `2934cbafac300eecb1891114c926afbad2ec9cbc`.

## Modules

- `kcp-netty`: the Netty KCP transport implementation and its upstream license.
- `iogame-kcp-server`: ioGame external-server KCP bootstrap, pipeline, and ServiceLoader selector.

## Integration model

ioGame currently exposes `ExternalJoinSelector` through Java `ServiceLoader`, and reserves `ExternalJoinEnum.EXT_SOCKET` for custom transports. Since the upstream enum is not extensible and does not contain a KCP constant, this extension registers its selector under `EXT_SOCKET`. This avoids changing ioGame classes.

When configuring the external server, select `ExternalJoinEnum.EXT_SOCKET`. The extension supplies the KCP bootstrap while reusing ioGame's TCP socket defaults for sessions, authentication, heartbeat hooks, and Broker handlers.

```java
ExternalServer externalServer = ExternalServerCreateKit
    .newBuilder(port, ExternalJoinEnum.EXT_SOCKET)
    .build();
```

The KCP selector is discovered automatically from the extension JAR; no source changes to ioGame are required.

## Build

Requires JDK 21 and Maven 3.9+.

```bash
mvn -B -pl iogame-kcp-server -am test
```

## Dependency

After publishing the artifacts to Maven Central, applications add one dependency (the KCP Netty module is pulled in transitively):

```xml
<dependency>
  <groupId>io.github.mcqwyhud</groupId>
  <artifactId>iogame-kcp-server</artifactId>
  <version>0.1.0</version>
</dependency>
```

The Maven Central namespace `io.github.mcqwyhud` must be claimed and the release artifacts signed before publication.

## Interoperability coverage

The successful end-to-end run exercised:

- IPv4 and IPv6 KCP communication.
- 49-message batch, 32 KiB fragmentation, heartbeat, and reconnect.
- 0%, 1%, 5%, 10%, 20%, and 30% bidirectional UDP loss (300/300 messages recovered in every case).
- Delay/jitter scenarios, 100 reconnect cycles, outage recovery, and a 60-second soak under loss/jitter.
- Full ioGame ExternalServer → Session → authentication → Broker → Action → response/broadcast path.
- Login, protected-route rejection, reconnect and re-login, heartbeat keepalive and idle cleanup.
- Generated callback and async/await Actions, mixed concurrency, Protobuf wrapper, primitive/list payloads, large fragmented request, and queue backpressure.

The C# .NET test is not a substitute for testing Unity Editor, IL2CPP, or Godot in the actual client project.

## Protocol

KCP runs in message mode. Each KCP message carries one ioGame 4-byte big-endian length-prefixed frame, matching the existing C# KCP client framing.
