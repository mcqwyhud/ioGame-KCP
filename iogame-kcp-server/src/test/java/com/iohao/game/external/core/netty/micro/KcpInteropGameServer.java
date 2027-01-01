package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.annotation.ActionController;
import com.iohao.game.action.skeleton.annotation.ActionMethod;
import com.iohao.game.action.skeleton.core.BarSkeleton;
import com.iohao.game.action.skeleton.core.CmdInfo;
import com.iohao.game.action.skeleton.core.SkeletonAttr;
import com.iohao.game.action.skeleton.core.commumication.BrokerClientContext;
import com.iohao.game.action.skeleton.core.flow.FlowContext;
import com.iohao.game.action.skeleton.protocol.wrapper.StringValue;
import com.iohao.game.action.skeleton.protocol.login.SettingUserIdMessage;
import com.iohao.game.action.skeleton.protocol.login.SettingUserIdMessageResponse;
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
import com.iohao.game.external.core.netty.session.SocketUserSessions;

import java.util.concurrent.CountDownLatch;

/**
 * Test-only complete ioGame stack for KCP interoperability:
 * KCP -> ExternalMessage codec -> Session -> access authentication ->
 * Broker -> logic Action -> response and broadcast -> KCP client.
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

        @ActionMethod(5)
        public int addInt(int value) {
            return value + 7;
        }

        @ActionMethod(6)
        public long addLong(long value) {
            return value + 11L;
        }

        @ActionMethod(7)
        public boolean invert(boolean value) {
            return !value;
        }

        @ActionMethod(8)
        public java.util.List<Integer> incrementInts(java.util.List<Integer> values) {
            return values.stream().map(value -> value + 1).toList();
        }

        @ActionMethod(9)
        public StringValue prefixValue(StringValue value) {
            return StringValue.of("protobuf:" + value.value);
        }

        @ActionMethod(10)
        public java.util.List<Long> incrementLongs(java.util.List<Long> values) {
            return values.stream().map(value -> value + 1L).toList();
        }

        @ActionMethod(11)
        public java.util.List<Boolean> invertBools(java.util.List<Boolean> values) {
            return values.stream().map(value -> !value).toList();
        }

        @ActionMethod(12)
        public java.util.List<String> prefixStrings(java.util.List<String> values) {
            return values.stream().map(value -> "list:" + value).toList();
        }

        @ActionMethod(4)
        public String login(FlowContext flowContext) throws Exception {
            BrokerClientContext brokerClientContext =
                    flowContext.getBarSkeleton().option(SkeletonAttr.brokerClientContext);
            SettingUserIdMessageResponse response = brokerClientContext.invokeSync(
                    SettingUserIdMessage.of(10001L, flowContext.getHeadMetadata())
            );
            return response.isSuccess() ? "login-ok" : "login-failed";
        }

        @ActionMethod(3)
        public String broadcast(FlowContext flowContext, String value) {
            BrokerClientContext brokerClientContext =
                    flowContext.getBarSkeleton().option(SkeletonAttr.brokerClientContext);
            brokerClientContext.getBroadcastContext().broadcast(CmdInfo.of(2, 1), StringValue.of(value));
            return "broadcast-sent";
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
            return BrokerClient.newBuilder().appName("kcp-interop-logic");
        }
    }

    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 10010 : Integer.parseInt(args[0]);

        DefaultAccessAuthenticationHook authenticationHook =
                (DefaultAccessAuthenticationHook) ExternalGlobalConfig.accessAuthenticationHook;
        authenticationHook.setVerifyIdentity(true);
        // Public test routes; route 1-2 remains protected.
        authenticationHook.addIgnoreAuthCmd(1, 1);
        authenticationHook.addIgnoreAuthCmd(1, 3);
        authenticationHook.addIgnoreAuthCmd(1, 4);

        BrokerServer brokerServer = BrokerServer.newBuilder().build();
        brokerServer.startup();

        // Register the game Action with the real Broker.
        BrokerClientApplication.start(new InteropLogicServer());

        SocketUserSessions userSessions = new SocketUserSessions();
        var externalBuilder = ExternalServerCreateKit
                .newBuilder(port, ExternalJoinEnum.EXT_SOCKET);
        externalBuilder.setting().setUserSessions(userSessions);
        externalBuilder.setting().setIdleProcessSetting(new IdleProcessSetting().setIdleTime(5));
        ExternalServer externalServer = externalBuilder.build();

        Thread externalThread = new Thread(externalServer::startup, "kcp-interop-external");
        externalThread.setDaemon(false);
        externalThread.start();

        // Wait for Netty bind and the KCP ExternalServer to finish initialization.
        Thread.sleep(2500);
        System.out.printf("KCP_GAME_READY port=%d auth=enabled idleSeconds=5%n", port);

        // The client deliberately reconnects once. Its old UDP endpoint should
        // expire, while the new endpoint remains alive by sending heartbeats.
        Thread cleanupMonitor = new Thread(() -> {
            try {
                long deadline = System.currentTimeMillis() + 300_000;
                while (userSessions.countOnline() < 2 && System.currentTimeMillis() < deadline) {
                    Thread.sleep(100);
                }

                if (userSessions.countOnline() < 2) {
                    System.out.printf("KCP_SESSION_CLEANUP_FAILED expected two sessions, online=%d%n",
                            userSessions.countOnline());
                    return;
                }

                Thread.sleep(7000);
                int online = userSessions.countOnline();
                if (online == 1) {
                    System.out.println("KCP_SESSION_CLEANUP_OK old KCP session expired; new session remained active.");
                } else {
                    System.out.printf("KCP_SESSION_CLEANUP_FAILED expected one active session, online=%d%n", online);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("KCP_SESSION_CLEANUP_FAILED monitor interrupted.");
            }
        }, "kcp-session-cleanup-check");
        cleanupMonitor.setDaemon(true);
        cleanupMonitor.start();

        new CountDownLatch(1).await();
    }
}
