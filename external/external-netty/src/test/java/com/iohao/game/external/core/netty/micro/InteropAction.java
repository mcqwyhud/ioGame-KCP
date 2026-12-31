package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.annotation.ActionController;
import com.iohao.game.action.skeleton.annotation.ActionMethod;

/** Minimal C# code-generation fixture matching the public echo route exposed by the KCP interoperability server. */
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

    /**
     * Protected echo route used to verify generated Action error responses.
     *
     * @param value request text
     * @return protected response
     */
    @ActionMethod(2)
    public String protectedEcho(String value) {
        return "protected:" + value;
    }
}
