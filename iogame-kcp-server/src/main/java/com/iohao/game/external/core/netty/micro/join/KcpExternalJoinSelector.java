package com.iohao.game.external.core.netty.micro.join;

import com.iohao.game.external.core.ExternalCoreSetting;
import com.iohao.game.external.core.config.ExternalJoinEnum;
import com.iohao.game.external.core.netty.DefaultExternalCoreSetting;
import com.iohao.game.external.core.micro.join.ExternalJoinSelector;
import com.iohao.game.external.core.netty.micro.KcpMicroBootstrap;
import com.iohao.game.external.core.netty.micro.KcpMicroBootstrapFlow;

/**
 * Standalone KCP selector.
 *
 * The upstream enum is intentionally not modified: EXT_SOCKET is ioGame's
 * reserved extension slot. ServiceLoader registers this selector under it.
 */
public final class KcpExternalJoinSelector implements ExternalJoinSelector {
    @Override
    public ExternalJoinEnum getExternalJoinEnum() {
        return ExternalJoinEnum.EXT_SOCKET;
    }

    @Override
    public void defaultSetting(ExternalCoreSetting coreSetting) {
        DefaultExternalCoreSetting setting = (DefaultExternalCoreSetting) coreSetting;

        // Reuse ioGame's public TCP selector for its socket session, auth,
        // heartbeat and handler defaults, then replace only the transport.
        new TcpExternalJoinSelector().defaultSetting(coreSetting);
        setting.setMicroBootstrap(new KcpMicroBootstrap());
        if (setting.getMicroBootstrapFlow() == null) {
            setting.setMicroBootstrapFlow(new KcpMicroBootstrapFlow());
        }
    }
}