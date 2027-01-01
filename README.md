# ioGame KCP

Standalone KCP transport extension for the Java ioGame server. It does not patch or vendor the ioGame framework itself; it depends on the published `com.iohao.game:external-netty` artifact.

## Status

This branch is extracting the previously tested KCP transport from the ioGame source fork into an independently buildable Maven project. The first compatibility target is ioGame 21.34 / Java 21.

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

## Protocol

KCP runs in message mode. Each KCP message carries one ioGame 4-byte big-endian length-prefixed frame, matching the existing C# KCP client framing.
