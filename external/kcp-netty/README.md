# KCP Netty transport source

This module vendors the KCP Netty implementation from
https://github.com/szhnet/kcp-netty at commit
`563ef4f6de6ebf9f7bcf2407a10c0cfda704db96`.

The upstream implementation is MIT licensed; see [LICENSE](LICENSE).

## Why source is vendored here

The published `io.jpower.kcp:kcp-netty:1.5.2` artifact was compiled against
Netty 4.1.68.Final. ioGame 21.35 uses Netty 4.2.22.Final. Excluding the old
Netty dependency and substituting 4.2 at runtime is binary-incompatible:
`NoSuchMethodError` was observed in `UkcpServerChannel`.

This module recompiles the upstream KCP sources against the exact Netty version
managed by ioGame. Keep this module and the server on the same Netty version.
