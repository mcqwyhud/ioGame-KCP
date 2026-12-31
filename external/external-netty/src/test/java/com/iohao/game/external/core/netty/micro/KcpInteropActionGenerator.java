package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.annotation.ActionController;
import com.iohao.game.action.skeleton.annotation.ActionMethod;
import com.iohao.game.action.skeleton.core.BarSkeleton;
import com.iohao.game.action.skeleton.core.doc.CsharpDocumentGenerate;
import com.iohao.game.action.skeleton.core.doc.IoGameDocumentHelper;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Runs ioGame's real C# Action generator against the minimal Action contract
 * used by the KCP echo interoperability test.
 */
public final class KcpInteropActionGenerator {
    private KcpInteropActionGenerator() {
    }

    /**
     * Mirrors the public echo route exposed by KcpInteropGameServer.InteropAction.
     * Keeping this generator fixture focused on one typed request/response avoids
     * involving FlowContext-only routes in the C# code-generation test.
     */
    @ActionController(1)
    public static final class InteropAction {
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

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected the generated C# output directory.");
        }

        Path outputDirectory = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(outputDirectory);

        BarSkeleton.newBuilder()
                .addActionController(InteropAction.class)
                .build();

        CsharpDocumentGenerate generator = new CsharpDocumentGenerate();
        generator.setPath(outputDirectory.toString());
        IoGameDocumentHelper.addDocumentGenerate(generator);
        IoGameDocumentHelper.generateDocument();

        Path generatedAction = outputDirectory.resolve("InteropAction.cs");
        if (!Files.isRegularFile(generatedAction)) {
            throw new IllegalStateException("ioGame C# generator did not create " + generatedAction);
        }

        String source = Files.readString(generatedAction);
        if (!source.contains("OfEcho(") || !source.contains("OfAwaitEcho(")) {
            throw new IllegalStateException("Generated Action is missing callback or async/await methods.");
        }

        System.out.printf("KCP_CSHARP_ACTION_GENERATED: %s%n", generatedAction);
    }
}
