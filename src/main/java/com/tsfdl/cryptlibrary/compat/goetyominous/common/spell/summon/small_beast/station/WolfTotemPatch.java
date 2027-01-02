package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.station;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.*;
import static org.objectweb.asm.Opcodes.*;

/** 原生先暂存黑狼，再走五项环境判断。只有雷暴的两条失败边可以进入 LAST。 */
public final class WolfTotemPatch {
    private WolfTotemPatch() {}

    private static final String STATION = "Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String DESC = "(" + STACK + "Lnet/minecraft/world/level/Level;" + POS + ")V";
    private static final String ROOT = "com/tsfdl/cryptlibrary/";

    public static void apply(ClassNode node) {
        var methods = node.methods.stream().filter(m -> m.name.equals("setVariant") && m.desc.equals(DESC)
                && (m.access & ACC_STATIC) == 0).toList();
        if (methods.size() != 1 || !patch(methods.get(0))) {
            LogUtils.getLogger().warn("Crypt Library: skipping unfamiliar wolf totem selection");
        }
    }

    private static boolean patch(MethodNode method) {
        var ops = Arrays.stream(method.instructions.toArray()).filter(op -> op.getOpcode() >= 0).toList();
        var order = List.of("BLACK_WOLF", "HELLHOUND", "SKELETON_WOLF", "WINTER_WOLF", "SWAMP_WOLF", "STORMHOUND");
        var starts = new ArrayList<AbstractInsnNode>();
        LabelNode join = null;
        for (int i = 0; i < ops.size(); i++) {
            if (!(ops.get(i) instanceof FieldInsnNode field) || field.getOpcode() != GETSTATIC
                    || !order.contains(field.name)) continue;
            int n = starts.size();
            if (n >= order.size() || !order.get(n).equals(field.name) || i + 7 >= ops.size()
                    || !(ops.get(i + 3) instanceof VarInsnNode store) || store.getOpcode() != ASTORE || store.var != 5) return false;
            if (n == 0) {
                if (!(ops.get(i + 6) instanceof VarInsnNode pos) || pos.var != 6 || pos.getOpcode() != ASTORE) return false;
                starts.add(ops.get(i + 7));
            } else if (n < 5) {
                if (!(ops.get(i + 4) instanceof JumpInsnNode jump) || jump.getOpcode() != GOTO
                        || join != null && join != jump.label) return false;
                join = jump.label;
                starts.add(ops.get(i + 5));
            } else {
                if (join == null || !(ops.get(i + 6) instanceof MethodInsnNode call)
                        || !call.name.equals("setEntityType") || !call.desc.equals("(Lnet/minecraft/world/entity/EntityType;)V")) return false;
                starts.add(ops.get(i + 4));
            }
        }
        if (starts.size() != 6 || join == null) return false;
        var failures = new ArrayList<JumpInsnNode>();
        for (var op : ops.subList(ops.indexOf(starts.get(4)), ops.indexOf(starts.get(5)))) {
            if (op instanceof JumpInsnNode jump && jump.getOpcode() == IFEQ && jump.label == join) failures.add(jump);
        }
        if (failures.size() != 2) return false;
        for (int i = 0; i < 5; i++) method.instructions.insertBefore(starts.get(i), choice(i));
        var fallback = new LabelNode();
        for (var failure : failures) failure.label = fallback;
        var last = new InsnList();
        last.add(new JumpInsnNode(GOTO, join));
        last.add(fallback);
        last.add(choice(5));
        method.instructions.insertBefore(join, last);
        var clear = new InsnList();
        clear.add(new VarInsnNode(ALOAD, 0));
        clear.add(new MethodInsnNode(INVOKESTATIC, ROOT + "common/spell/summon/station/StationSelection",
                "nativeChoice", "(" + STATION + ")V", false));
        method.instructions.insertBefore(starts.get(5), clear);
        method.maxStack = Math.max(method.maxStack, 5);
        return true;
    }

    private static InsnList choice(int index) {
        var code = new InsnList();
        var next = new LabelNode();
        for (int slot : new int[]{0, 1, 4, 3}) code.add(new VarInsnNode(ALOAD, slot));
        code.add(new IntInsnNode(BIPUSH, index));
        code.add(new MethodInsnNode(INVOKESTATIC, ROOT + "compat/goetyominous/common/spell/summon/small_beast/station/WolfTotemSelection",
                "select", "(" + STATION + STACK + "Lnet/minecraft/server/level/ServerLevel;" + POS + "I)Z", false));
        code.add(new JumpInsnNode(IFEQ, next));
        code.add(new InsnNode(RETURN));
        code.add(next);
        return code;
    }
}
