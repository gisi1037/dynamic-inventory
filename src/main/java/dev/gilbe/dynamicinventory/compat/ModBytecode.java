package dev.gilbe.dynamicinventory.compat;

import java.io.IOException;
import java.io.InputStream;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Read optional APIs without loading or transforming their classes during mixin selection. */
final class ModBytecode {

    private ModBytecode() {}

    static InputStream open(String internalName) {
        return ModBytecode.class.getClassLoader()
            .getResourceAsStream(internalName + ".class");
    }

    static ClassNode read(String internalName) {
        try (InputStream input = open(internalName)) {
            if (input == null) return null;
            ClassNode node = new ClassNode();
            new ClassReader(input).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        } catch (IOException | IllegalArgumentException invalid) {
            return null;
        }
    }

    static MethodNode method(ClassNode type, String descriptor, String... names) {
        if (type == null) return null;
        for (MethodNode method : type.methods) {
            if (!descriptor.equals(method.desc)) continue;
            for (String name : names) if (name.equals(method.name)) return method;
        }
        return null;
    }

    static long calls(MethodNode method, String owner, String name, String descriptor) {
        if (method == null) return 0;
        long matches = 0;
        for (var instruction = method.instructions.getFirst(); instruction
            != null; instruction = instruction.getNext()) {
            if (instruction instanceof MethodInsnNode call && owner.equals(call.owner)
                && name.equals(call.name)
                && descriptor.equals(call.desc)) matches++;
        }
        return matches;
    }
}
