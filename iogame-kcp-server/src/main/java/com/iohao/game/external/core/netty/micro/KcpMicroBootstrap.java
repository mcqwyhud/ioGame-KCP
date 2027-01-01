/*
 * ioGame
 * Copyright (C) 2021 - present  渔民小镇 （262610965@qq.com、luoyizhu@gmail.com） . All Rights Reserved.
 * # iohao.com . 渔民小镇
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.toy.IoGameBanner;
import com.iohao.game.common.consts.IoGameLogName;
import com.iohao.game.external.core.micro.MicroBootstrapFlow;
import io.jpower.kcp.netty.UkcpServerChannel;
import io.netty.bootstrap.UkcpServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import lombok.extern.slf4j.Slf4j;

/**
 * KCP 玩家连接服务器。
 *
 * KCP 使用 NIO DatagramChannel，因此这里固定使用 NioEventLoopGroup，
 * 不复用可能基于 Epoll 的 TCP/WebSocket 线程组。
 */
@Slf4j(topic = IoGameLogName.ExternalTopic)
public final class KcpMicroBootstrap extends AbstractMicroBootstrap {

    @Override
    public void startup() {
        EventLoopGroup eventLoopGroup = new NioEventLoopGroup();

        try {
            UkcpServerBootstrap bootstrap = new UkcpServerBootstrap()
                    .group(eventLoopGroup)
                    .channel(UkcpServerChannel.class);

            MicroBootstrapFlow<UkcpServerBootstrap> flow = this.setting.getMicroBootstrapFlow();
            flow.createFlow(bootstrap);

            ChannelFuture channelFuture = bootstrap.bind(this.setting.getExternalCorePort());

            IoGameBanner.render();
            channelFuture.channel().closeFuture().sync();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("KCP external server interrupted", e);
        } finally {
            eventLoopGroup.shutdownGracefully();
        }
    }
}
