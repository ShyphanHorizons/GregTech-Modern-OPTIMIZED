package com.gregtechceu.gtceu.build;

import org.gradle.api.GradleException;
import org.gradle.api.artifacts.transform.TransformAction;
import org.gradle.api.artifacts.transform.TransformOutputs;
import org.gradle.api.artifacts.transform.TransformParameters;
import org.gradle.api.file.FileSystemLocation;
import org.gradle.api.provider.Provider;
import org.gradle.api.artifacts.transform.InputArtifact;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Removes ModularUI's blanket "any mod-loading error disables every MUI mixin"
 * gate. That gate silently removes Component.asModular(), among other required
 * library mixins, when an unrelated mod reports an error during discovery.
 *
 * The compatibility-specific checks later in shouldApplyMixin remain intact.
 */
public abstract class PatchModularUiTransform implements TransformAction<TransformParameters.None> {
    private static final String PLUGIN_CLASS =
            "brachy/modularui/core/ModularUIMixinPlugin.class";

    @InputArtifact
    @PathSensitive(PathSensitivity.NONE)
    public abstract Provider<FileSystemLocation> getInputArtifact();

    @Override
    public void transform(TransformOutputs outputs) {
        File input = getInputArtifact().get().getAsFile();
        File output = outputs.file("patched-" + input.getName());
        boolean patched = false;

        try (ZipFile source = new ZipFile(input);
             OutputStream fileOut = Files.newOutputStream(output.toPath());
             ZipOutputStream target = new ZipOutputStream(fileOut)) {
            Enumeration<? extends ZipEntry> entries = source.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                ZipEntry copy = new ZipEntry(entry.getName());
                if (entry.getTime() >= 0) copy.setTime(entry.getTime());
                if (entry.getComment() != null) copy.setComment(entry.getComment());

                target.putNextEntry(copy);
                try (InputStream in = source.getInputStream(entry)) {
                    if (PLUGIN_CLASS.equals(entry.getName())) {
                        target.write(removeGlobalLoadErrorGate(in.readAllBytes()));
                        patched = true;
                    } else {
                        in.transferTo(target);
                    }
                }
                target.closeEntry();
            }
        } catch (IOException e) {
            throw new GradleException("Failed to patch ModularUI artifact " + input, e);
        }

        // Other transitive jars pass through this transform unchanged.
        if (!patched) {
            try {
                Files.deleteIfExists(output.toPath());
                Files.copy(input.toPath(), output.toPath());
            } catch (IOException e) {
                throw new GradleException("Failed to copy non-ModularUI artifact " + input, e);
            }
        }
    }

    private static byte[] removeGlobalLoadErrorGate(byte[] original) {
        ClassNode node = new ClassNode(Opcodes.ASM9);
        new ClassReader(original).accept(node, 0);

        MethodNode target = null;
        for (MethodNode method : node.methods) {
            if ("shouldApplyMixin".equals(method.name)
                    && "(Ljava/lang/String;Ljava/lang/String;)Z".equals(method.desc)) {
                target = method;
                break;
            }
        }
        if (target == null) {
            throw new GradleException("ModularUI mixin plugin has no shouldApplyMixin method; refusing unsafe patch");
        }

        AbstractInsnNode first = null;
        AbstractInsnNode last = null;
        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (!(insn instanceof MethodInsnNode call)
                    || call.getOpcode() != Opcodes.INVOKESTATIC
                    || !"net/neoforged/fml/loading/FMLLoader".equals(call.owner)
                    || !"getLoadingModList".equals(call.name)) {
                continue;
            }

            AbstractInsnNode hasErrors = nextOpcode(insn);
            AbstractInsnNode branch = nextOpcode(hasErrors);
            AbstractInsnNode falseValue = nextOpcode(branch);
            AbstractInsnNode returnFalse = nextOpcode(falseValue);

            if (hasErrors instanceof MethodInsnNode check
                    && check.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && "net/neoforged/fml/loading/LoadingModList".equals(check.owner)
                    && "hasErrors".equals(check.name)
                    && branch != null && branch.getOpcode() == Opcodes.IFEQ
                    && falseValue != null && falseValue.getOpcode() == Opcodes.ICONST_0
                    && returnFalse != null && returnFalse.getOpcode() == Opcodes.IRETURN) {
                first = insn;
                last = returnFalse;
                break;
            }
        }

        if (first == null || last == null) {
            throw new GradleException(
                    "Expected ModularUI global LoadingModList.hasErrors() gate was not found; refusing to ship an unpatched dependency");
        }

        for (AbstractInsnNode insn = first; insn != null;) {
            AbstractInsnNode next = insn.getNext();
            target.instructions.remove(insn);
            if (insn == last) break;
            insn = next;
        }

        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call && "hasErrors".equals(call.name)
                    && "net/neoforged/fml/loading/LoadingModList".equals(call.owner)) {
                throw new GradleException("ModularUI load-error gate remains after patch");
            }
        }

        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode nextOpcode(AbstractInsnNode node) {
        if (node == null) return null;
        AbstractInsnNode next = node.getNext();
        while (next != null && next.getOpcode() < 0) next = next.getNext();
        return next;
    }
}
