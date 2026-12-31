package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.annotation.ActionController;
import com.iohao.game.action.skeleton.annotation.ActionMethod;
import com.iohao.game.action.skeleton.core.BarSkeleton;
import com.iohao.game.bolt.broker.client.AbstractBrokerClientStartup;
import com.iohao.game.bolt.broker.client.BrokerClientApplication;
import com.iohao.game.bolt.broker.core.client.BrokerClient;
import com.iohao.game.bolt.broker.core.client.BrokerClientBuilder;
import com.iohao.game.bolt.broker.server.BrokerServer;
import com.iohao.game.external.core.ExternalServer;
import com.iohao.game.external.core.config.ExternalGlobalConfig;
import com.iohao.game.external.core.config.ExternalJoinEnum;
import com.iohao.game.external.core.hook.internal.DefaultAccessAuthenticationHook;
import com.iohao.game.external.core.hook.internal.IdleProcessSetting;
import com.iohao.game.external.core.netty.kit.ExternalServerCreateKit;

import java.util.concurrent.CountDownLatch;

/**
 * Test-only complete ioGame stack for KCP interoperability:
 * KCP -> ExternalMessage codec -> Session -> access authentication ->
 * Broker -> logic Action -> Broker response -> KCP client.
 */
public final class KcpInteropGameServer {
    private KcpInteropGameServer() {
    }

    @ActionController(1)
    public static final class InteropAction {
        @ActionMethod(1)
        public String echo(String value) {
            return "echo:" + value;
        }

        @ActionMethod(2)
        public String protectedEcho(String value) {
            return "protected:" + value;
        }
    }

    private static final class InteropLogicServer extends AbstractBrokerClientStartup {
        @Override
        public BarSkeleton createBarSkeleton() {
            return BarSkeleton.newBuilder()
                    .addActionController(InteropAction.class)
                    .build();
        }

        @Override
        public BrokerClientBuilder createBrokerClientBuilder() {
            return BrokerClient.newBuilder();
        }
    }

    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 10010 : Integer.parseInt(args[0]);

        DefaultAccessAuthenticationHook authenticationHook =
                (DefaultAccessAuthenticationHook) ExternalGlobalConfig.accessAuthenticationHook;
        authenticationHook.setVerifyIdentity(true);
        // Public route; route 1-2 remains protected to verify Session/auth handling.
        authenticationHook.addIgnoreAuthCmd(1, 1);

        BrokerServer brokerServer = BrokerServer.newBuilder().build();
        brokerServer.startup();

        // Register the game Action with the real Broker.
        BrokerClientApplication.start(new InteropLogicServer());

        var externalBuilder = ExternalServerCreateKit
                .newBuilder(port, ExternalJoinEnum.KCP);
        externalBuilder.setting().setIdleProcessSetting(
                new IdleProcessSetting().setIdleTime(30)
        );
        ExternalServer externalServer = externalBuilder.build();

        Thread externalThread = new Thread(externalServer::startup, "kcp-interop-external");
        externalThread.setDaemon(false);
        externalThread.start();

        // Wait for Netty bind and the KCP ExternalServer to finish initialization.
        Thread.sleep(2500);
        System.out.printf("KCP_GAME_READY port=%d auth=enabled idleSeconds=30%n", port);
        new CountDownLatch(1).await();
    }
}
