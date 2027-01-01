package com.iohao.game.external.core.netty.micro;

import com.iohao.game.action.skeleton.core.BarSkeleton;
import com.iohao.game.action.skeleton.core.doc.CsharpDocumentGenerate;
import com.iohao.game.action.skeleton.core.doc.ActionCommandDocKit;
import com.iohao.game.action.skeleton.core.doc.IoGameDocumentHelper;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Runs ioGame's real C# Action generator against the minimal top-level Action
 * contract used by the KCP echo interoperability test.
 */
public final class KcpInteropActionGenerator {
    private KcpInteropActionGenerator() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected the generated C# output directory.");
        }

        // ioGame's default source resolver handles Maven main classes; this
        // test fixture lives under target/test-classes and needs the matching
        // src/test/java source tree for QDox documentation parsing.
        ActionCommandDocKit.setSourceFilePathFun(resourceUrl -> {
            String path = resourceUrl.getPath();
            if (path.contains("/target/test-classes/")) {
                return path.replace("/target/test-classes/", "/src/test/java/");
            }
            if (path.contains("target/classes")) {
                return path.replace("target/classes", "src/main/java");
            }
            return path.replace("build/classes", "src/main/java");
        });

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
