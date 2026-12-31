package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.annotation.ActionController;
import com.iohao.game.action.skeleton.annotation.ActionMethod;
import com.iohao.game.action.skeleton.protocol.wrapper.StringValue;

import java.util.List;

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
    public List<Integer> incrementInts(List<Integer> values) {
        return values.stream().map(value -> value + 1).toList();
    }

    @ActionMethod(9)
    public StringValue prefixValue(StringValue value) {
        return StringValue.of("protobuf:" + value.value);
    }

    @ActionMethod(10)
    public List<Long> incrementLongs(List<Long> values) {
        return values.stream().map(value -> value + 1L).toList();
    }

    @ActionMethod(11)
    public List<Boolean> invertBools(List<Boolean> values) {
        return values.stream().map(value -> !value).toList();
    }

    @ActionMethod(12)
    public List<String> prefixStrings(List<String> values) {
        return values.stream().map(value -> "list:" + value).toList();
    }
}
