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

import com.iohao.game.external.core.config.ExternalGlobalConfig;
import com.iohao.game.external.core.hook.internal.IdleProcessSetting;
import com.iohao.game.external.core.micro.PipelineContext;
import com.iohao.game.external.core.netty.SettingOption;
import com.iohao.game.external.core.netty.handler.*;
import com.iohao.game.external.core.netty.handler.codec.TcpExternalCodec;
import io.jpower.kcp.netty.ChannelOptionHelper;
import io.jpower.kcp.netty.UkcpChannel;
import io.jpower.kcp.netty.UkcpChannelOption;
import io.netty.bootstrap.UkcpServerBootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.timeout.IdleStateHandler;

import java.util.Objects;

/**
 * KCP 连接启动流程。KCP 采用 stream 模式承载 ioGame 原有的长度帧协议，
 * 后续消息解码、会话、鉴权和 Broker 转发均复用 TCP 的处理器。
 */
public final class KcpMicroBootstrapFlow extends AbstractMicroBootstrapFlow<UkcpServerBootstrap> {

    @Override
    public void option(UkcpServerBootstrap bootstrap) {
        // 低延迟模式：20ms 更新间隔、2 次快速重传；保留拥塞控制。
        ChannelOptionHelper.nodelay(bootstrap, true, 20, 2, false);

        // 保持 KCP 消息模式：每次 writeAndFlush 对应一个可靠 KCP 消息。
        // TcpExternalCodec 自带 4 字节长度前缀，LengthFieldBasedFrameDecoder
        // 会在 KCP 消息解码后处理该帧；这也与 C# KCP 的消息模式互通。
        // 服务端从首个有效 KCP 数据包学习 conv，客户端需在同一会话内保持 conv 不变。
        bootstrap.childOption(UkcpChannelOption.UKCP_STREAM, false)
                .childOption(UkcpChannelOption.UKCP_AUTO_SET_CONV, true);
    }

    @Override
    public void channelInitializer(UkcpServerBootstrap bootstrap) {
        bootstrap.childHandler(new ChannelInitializer<UkcpChannel>() {
            @Override
            protected void initChannel(UkcpChannel channel) {
                PipelineContext pipelineContext = new DefaultPipelineContext(channel, setting);
                pipelineFlow(pipelineContext);
            }
        });
    }

    @Override
    public void pipelineCodec(PipelineContext context) {
        context.addLast("kcp-frame-decoder", new LengthFieldBasedFrameDecoder(
                ExternalGlobalConfig.CoreOption.packageMaxSize,
                0,
                4,
                0,
                0
        ));
        context.addLast("codec", new TcpExternalCodec());
    }

    @Override
    public void pipelineIdle(PipelineContext context) {
        IdleProcessSetting idleProcessSetting = this.setting.getIdleProcessSetting();
        if (Objects.isNull(idleProcessSetting)) {
            context.addLast("SocketIdleExcludeHandler", SocketIdleExcludeHandler.me());
            return;
        }

        context.addLast("idleStateHandler", new IdleStateHandler(
                idleProcessSetting.getReaderIdleTime(),
                idleProcessSetting.getWriterIdleTime(),
                idleProcessSetting.getAllIdleTime(),
                idleProcessSetting.getTimeUnit()
        ));

        SocketIdleHandler socketIdleHandler = setting.option(SettingOption.socketIdleHandler);
        context.addLast("idleHandler", socketIdleHandler);
    }

    @Override
    public void pipelineCustom(PipelineContext context) {
        if (ExternalGlobalConfig.enableLoggerHandler) {
            context.addLast("SimpleLoggerHandler", SimpleLoggerHandler.me());
        }

        context.addLast("CmdCheckHandler", CmdCheckHandler.me());

        SocketUserSessionHandler userSessionHandler = setting.option(SettingOption.socketUserSessionHandler);
        context.addLast("UserSessionHandler", userSessionHandler);

        SocketCmdAccessAuthHandler accessAuthHandler = setting.option(SettingOption.socketCmdAccessAuthHandler);
        context.addLast("CmdAccessAuthHandler", accessAuthHandler);

        if (Objects.nonNull(ExternalGlobalConfig.externalCmdCache)) {
            context.addLast("CmdCacheHandler", CmdCacheHandler.me());
        }

        SocketRequestBrokerHandler requestBrokerHandler = setting.option(SettingOption.socketRequestBrokerHandler);
        context.addLast("RequestBrokerHandler", requestBrokerHandler);
    }
}
