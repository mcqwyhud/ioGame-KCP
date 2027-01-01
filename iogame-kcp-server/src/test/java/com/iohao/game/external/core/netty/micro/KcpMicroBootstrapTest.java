package com.iohao.game.external.core.netty.micro;

import io.jpower.kcp.netty.UkcpChannel;
import io.jpower.kcp.netty.UkcpServerChannel;
import io.netty.bootstrap.UkcpServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import org.junit.Test;

import java.net.InetSocketAddress;

import static org.junit.Assert.assertTrue;

/**
 * Verifies that the KCP transport can start on the Netty version selected by ioGame.
 */
public class KcpMicroBootstrapTest {

    @Test
    public void shouldBindKcpServerChannel() throws Exception {
        EventLoopGroup eventLoopGroup = new NioEventLoopGroup(1);
        Channel serverChannel = null;

        try {
            ChannelFuture bindFuture = new UkcpServerBootstrap()
                    .group(eventLoopGroup)
                    .channel(UkcpServerChannel.class)
                    .childHandler(new ChannelInitializer<UkcpChannel>() {
                        @Override
                        protected void initChannel(UkcpChannel channel) {
                            // The test only verifies transport bootstrap compatibility.
                        }
                    })
                    .bind(new InetSocketAddress("127.0.0.1", 0))
                    .sync();

            serverChannel = bindFuture.channel();
            assertTrue(serverChannel.isActive());
        } finally {
            if (serverChannel != null) {
                serverChannel.close().sync();
            }
            eventLoopGroup.shutdownGracefully().sync();
        }
    }
}
