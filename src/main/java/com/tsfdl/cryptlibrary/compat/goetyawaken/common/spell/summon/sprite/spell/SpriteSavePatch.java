package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell;

import org.objectweb.asm.tree.*;

import java.util.Arrays;
import static org.objectweb.asm.Opcodes.*;

/** 觉醒不是编译依赖。按完整存档描述符、Variant 键和觉醒实际读写调用核对两个存档方法。 */
public final class SpriteSavePatch {
    private SpriteSavePatch() {}

    private static final String TAG = "Lnet/minecraft/nbt/CompoundTag;";
    private static final String HOOK = "com/tsfdl/cryptlibrary/compat/goetyawaken/common/spell/summon/sprite/spell/SpriteSchools";

    public static void apply(ClassNode node) {
        var saves = node.methods.stream().filter(m -> matches(node, m, "getVariant", "()I")).toList();
        var reads = node.methods.stream().filter(m -> matches(node, m, "setVariant", "(I)V")).toList();
        if (saves.size() != 1 || reads.size() != 1) {
            com.mojang.logging.LogUtils.getLogger().warn("Crypt Library: skipping unfamiliar Awaken sprite save format");
            return;
        }
        var save = saves.get(0);
        var code = new InsnList();
        code.add(new VarInsnNode(ALOAD, 0));
        code.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, "getVariant", "()I", false));
        code.add(new VarInsnNode(ALOAD, 1));
        code.add(new MethodInsnNode(INVOKESTATIC, HOOK, "save", "(I" + TAG + ")V", false));
        save.instructions.insert(code);
        save.maxStack = Math.max(save.maxStack, 2);
        var read = new InsnList();
        read.add(new VarInsnNode(ALOAD, 1));
        read.add(new MethodInsnNode(INVOKESTATIC, HOOK, "remap", "(" + TAG + ")Z", false));
        read.add(new InsnNode(POP));
        reads.get(0).instructions.insert(read);
    }

    private static boolean matches(ClassNode node, MethodNode method, String name, String desc) {
        if ((method.access & ACC_STATIC) != 0 || !method.desc.equals("(" + TAG + ")V")) return false;
        var ops = Arrays.asList(method.instructions.toArray());
        return ops.stream().anyMatch(op -> op instanceof LdcInsnNode key && "Variant".equals(key.cst))
                && ops.stream().filter(op -> op instanceof MethodInsnNode call && call.owner.equals(node.name)
                && call.name.equals(name) && call.desc.equals(desc)).count() == 1;
    }
}
