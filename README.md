# ioGame KCP

Standalone KCP transport extension for the Java ioGame server. It does not patch or vendor the ioGame framework itself; it depends on the published `com.iohao.game:external-netty` artifact.

## Status

The standalone Maven extension targets ioGame 21.34 and Java 21. The Java ↔ C# interoperability suite passed on the historical implementation commit `2934cbafac300eecb1891114c926afbad2ec9cbc`. See [C# SDK workflow run 53077330333](https://github.com/mcqwyhud/ioGame-SDK-CSharp/actions/runs/53077330333).

The result documents that tested revision; it should not be interpreted as a new end-to-end run against every subsequent commit on `main`.

## Modules

- `kcp-netty`: the Netty KCP transport implementation and its upstream license.
- `iogame-kcp-server`: ioGame external-server KCP bootstrap, pipeline, and ServiceLoader selector.

## Integration model

ioGame exposes `ExternalJoinSelector` through Java `ServiceLoader` and reserves `ExternalJoinEnum.EXT_SOCKET` for custom transports. The upstream enum is not extensible and does not contain a KCP constant, so this extension registers its selector under `EXT_SOCKET`. No ioGame source patch is required.

When the extension JAR is present on the application's runtime classpath, Java SPI discovers `KcpExternalJoinSelector` automatically. The selector reuses ioGame's TCP selector defaults (including the existing session/authentication/heartbeat and Broker handling setup), then replaces the transport bootstrap and flow with the KCP implementations.

**You do not need to manually initialize KCP, instantiate a KCP bootstrap, or register the selector in application code.** The application still needs the normal ioGame server configuration for its deployment topology (logic server, Broker, and so on).

> `EXT_SOCKET` is a shared extension slot, not a dedicated KCP enum value. Do not use it simultaneously for another custom `ExternalJoinSelector` in the same application.

## Integrate into another ioGame project

### 1. Requirements

- JDK 21
- Maven 3.9+
- An existing ioGame application using a compatible ioGame version (this project is built against 21.34).

### 2. Make the dependency available

This project currently publishes binary artifacts through **GitHub Releases**, not Maven Central or another Maven repository. Downloading a JAR from a GitHub Release does not, by itself, make Maven resolve a normal dependency coordinate.

For development, clone this repository and install the reactor modules into your local Maven repository:

```bash
git clone https://github.com/mcqwyhud/ioGame-KCP.git
cd ioGame-KCP
mvn -B clean install
```

Run the command without skipping tests. It builds and installs the parent project, `kcp-netty`, and `iogame-kcp-server`.

Then add this dependency to the ioGame application's `pom.xml`:

```xml
<dependency>
    <groupId>io.github.mcqwyhud</groupId>
    <artifactId>iogame-kcp-server</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

The `kcp-netty` module is brought in transitively; do not add it separately unless your application has a specific reason to depend on that lower-level module.

The version above matches the repository's current development version. If you install a different checkout/version, use the exact version declared by that checkout's root `pom.xml`.

### 3. Start the KCP external server

Where your application currently creates its ioGame external server, select `ExternalJoinEnum.EXT_SOCKET`:

```java
import com.iohao.game.external.core.config.ExternalJoinEnum;
import com.iohao.game.external.core.netty.kit.ExternalServerCreateKit;

// Use this in the same place where your application currently creates
// its ioGame ExternalServer. Keep your existing logic-server/Broker setup.
int kcpPort = 10100;

var externalServer = ExternalServerCreateKit
        .newBuilder(kcpPort, ExternalJoinEnum.EXT_SOCKET)
        .build();

externalServer.startup();
```

That is the KCP-specific application code. There is no extra KCP initialization call: the dependency's SPI file makes the selector discoverable at runtime.

This snippet creates and starts the external server; it does **not** replace the rest of your application's startup. Keep the existing ioGame logic-server and Broker initialization, and configure the external server to connect to the correct Broker according to your application's existing single-process or distributed deployment setup. In a distributed deployment, run this external server in the external-server process and point it at the Broker used by the logic servers. The exact Broker configuration belongs to the ioGame deployment setup and should not be copied from an unrelated sample.

### 4. Network configuration

KCP uses UDP. Open/allow the configured KCP port (the example uses UDP `10100`) in the host firewall, cloud security group, container port mapping, and any intervening network policy. Do not configure that listener as TCP-only.

The C# client must connect to the same server address and UDP port using the compatible KCP transport and framing described below. The ioGame Action definitions and business handlers remain on the normal ioGame path; the transport choice is made when creating the external server.

## Interoperability coverage

The historical successful end-to-end run exercised:

- IPv4 and IPv6 KCP communication.
- 49-message batch, 32 KiB fragmentation, heartbeat, and reconnect.
- 0%, 1%, 5%, 10%, 20%, and 30% bidirectional UDP loss (300/300 messages recovered in every case).
- Delay/jitter scenarios, 100 reconnect cycles, outage recovery, and a 60-second soak under loss/jitter.
- Full ioGame ExternalServer → Session → authentication → Broker → Action → response/broadcast path.
- Login, protected-route rejection, reconnect and re-login, heartbeat keepalive and idle cleanup.
- Generated callback and async/await Actions, mixed concurrency, Protobuf wrapper, primitive/list payloads, large fragmented request, and queue backpressure.

The C# .NET test is not a substitute for testing Unity Editor, IL2CPP, or Godot in the actual client project.

## Protocol

KCP runs in message mode. Each KCP message carries one ioGame 4-byte big-endian length-prefixed frame, matching the existing C# KCP client framing. The Java server and C# client must use the same framing; do not send arbitrary raw ioGame payloads as separate KCP messages.

## Build and test this repository

Requires JDK 21 and Maven 3.9+.

```bash
mvn -B clean verify
```

This runs the Maven reactor build and tests for the modules.
