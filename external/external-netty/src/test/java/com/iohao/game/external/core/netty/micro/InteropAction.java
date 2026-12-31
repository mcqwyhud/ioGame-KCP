package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.annotation.ActionController;
import com.iohao.game.action.skeleton.annotation.ActionMethod;

/**
 * Minimal C# code-generation fixture matching the public echo route in
 * {@link KcpInteropGameServer.InteropAction}.
 */
@ActionController(1)
public final class InteropAction {
    /**
     * Echo a string through the real ioGame Action pipeline.
     *
     * @param value request text
     * @return echoed response
     */
    @ActionMethod(1)
    public String echo(String value) {
        return "echo:" + value;
    }
}
