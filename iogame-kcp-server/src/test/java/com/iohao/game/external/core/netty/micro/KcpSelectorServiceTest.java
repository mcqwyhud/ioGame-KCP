package com.iohao.game.external.core.netty.micro;

import com.iohao.game.external.core.config.ExternalJoinEnum;
import com.iohao.game.external.core.micro.join.ExternalJoinSelector;
import com.iohao.game.external.core.micro.join.ExternalJoinSelectors;
import com.iohao.game.external.core.netty.DefaultExternalCoreSetting;
import com.iohao.game.external.core.netty.DefaultExternalServer;
import com.iohao.game.external.core.netty.micro.KcpMicroBootstrap;
import com.iohao.game.external.core.netty.micro.KcpMicroBootstrapFlow;
import com.iohao.game.external.core.netty.micro.join.KcpExternalJoinSelector;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Verifies that the standalone JAR is discovered through ioGame's real ServiceLoader registry. */
public class KcpSelectorServiceTest {
    @Test
    public void shouldRegisterKcpThroughReservedExtensionSlot() throws Exception {
        // DefaultExternalServer initializes ioGame's ServiceLoader registry.
        Class.forName(DefaultExternalServer.class.getName());

        ExternalJoinSelector selector =
                ExternalJoinSelectors.getExternalJoinSelector(ExternalJoinEnum.EXT_SOCKET);

        assertNotNull(selector);
        assertTrue(selector instanceof KcpExternalJoinSelector);

        DefaultExternalCoreSetting setting = new DefaultExternalCoreSetting();
        selector.defaultSetting(setting);

        assertTrue(setting.getMicroBootstrap() instanceof KcpMicroBootstrap);
        assertTrue((Object) setting.getMicroBootstrapFlow() instanceof KcpMicroBootstrapFlow);
        assertEquals(ExternalJoinEnum.EXT_SOCKET, selector.getExternalJoinEnum());
    }
}
