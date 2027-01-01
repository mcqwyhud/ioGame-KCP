package com.iohao.game.external.core.netty.micro;

import io.jpower.kcp.netty.ChannelOptionHelper;
import io.jpower.kcp.netty.UkcpChannel;
import io.jpower.kcp.netty.UkcpChannelOption;
import io.jpower.kcp.netty.UkcpServerChannel;
import io.netty.bootstrap.UkcpServerBootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelException;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;

import java.net.InetSocketAddress;
import java.net.StandardProtocolFamily;
import java.nio.channels.DatagramChannel;

/**
 * Test-only raw KCP echo endpoint for cross-language wire interoperability.
 * It deliberately does not install ioGame's ExternalMessage pipeline.
 */
public final class KcpInteropEchoServer {
    private static final int PORT = 10009;

    private KcpInteropEchoServer() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? PORT : Integer.parseInt(args[0]);
        String bindHost = args.length < 2 ? "127.0.0.1" : args[1];
        EventLoopGroup group = new NioEventLoopGroup(1);
        Channel server = null;

        try {
            UkcpServerBootstrap bootstrap = new UkcpServerBootstrap()
                    .group(group);

            if (bindHost.contains(":")) {
                bootstrap.channelFactory(() -> {
                    try {
                        return new UkcpServerChannel(DatagramChannel.open(StandardProtocolFamily.INET6));
                    } catch (Exception error) {
                        throw new ChannelException("Unable to open IPv6 KCP datagram channel", error);
                    }
                });
            } else {
                bootstrap.channel(UkcpServerChannel.class);
            }

            ChannelOptionHelper.nodelay(bootstrap, true, 20, 2, false);
            bootstrap.childOption(UkcpChannelOption.UKCP_STREAM, false)
                    .childOption(UkcpChannelOption.UKCP_AUTO_SET_CONV, true)
                    .childOption(UkcpChannelOption.UKCP_MTU, 1200)
                    .childOption(UkcpChannelOption.UKCP_SND_WND, 32)
                    .childOption(UkcpChannelOption.UKCP_RCV_WND, 128)
                    .childHandler(new ChannelInitializer<UkcpChannel>() {
                        @Override
                        protected void initChannel(UkcpChannel channel) {
                            channel.pipeline().addLast(new SimpleChannelInboundHandler<ByteBuf>() {
                                @Override
                                public void channelActive(io.netty.channel.ChannelHandlerContext ctx) throws Exception {
                                    System.out.println("KCP_ECHO_CONNECTED " + channel.remoteAddress());
                                    super.channelActive(ctx);
                                }

                                @Override
                                protected void channelRead0(
                                        io.netty.channel.ChannelHandlerContext ctx,
                                        ByteBuf message
                                ) {
                                    System.out.println("KCP_ECHO_RX bytes=" + message.readableBytes());
                                    ByteBuf echo = ctx.alloc().buffer(message.readableBytes());
                                    echo.writeBytes(message, message.readerIndex(), message.readableBytes());
                                    ctx.writeAndFlush(echo);
                                }

                                @Override
                                public void exceptionCaught(
                                        io.netty.channel.ChannelHandlerContext ctx,
                                        Throwable cause
                                ) {
                                    System.err.println("KCP_ECHO_EXCEPTION " + cause);
                                    cause.printStackTrace(System.err);
                                    ctx.close();
                                }
                            });
                        }
                    });

            server = bootstrap.bind(new InetSocketAddress(bindHost, port)).sync().channel();
            System.out.printf("KCP_ECHO_READY local=%s stream=false mtu=1200%n", server.localAddress());
            server.closeFuture().sync();
        } finally {
            if (server != null) {
                server.close().sync();
            }
            group.shutdownGracefully().sync();
        }
    }
}
