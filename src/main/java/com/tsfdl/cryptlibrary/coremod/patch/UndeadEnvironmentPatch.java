package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.objectweb.asm.Opcodes.*;

/** 两种 getVariant 的环境候选先汇合，再由季节联动决定最终类型。不能在 RETURN 覆盖。 */
public final class UndeadEnvironmentPatch {
    private UndeadEnvironmentPatch() {}

    private static final String LEVEL = "Lnet/minecraft/world/level/Level;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String TYPE = "Lnet/minecraft/world/entity/EntityType;";
    private static final String PLAYER = "Lnet/minecraft/world/entity/player/Player;";
    private static final String HOOK = "com/tsfdl/cryptlibrary/common/spell/summon/variant/UndeadSelection";
    private static final List<String> ZOMBIE = List.of("DROWNED", "HUSK", "ZPIGLIN", "ZPIGLIN_BRUTE",
            "ZOMBIE_VINDICATOR", "ZOMBIE_VILLAGER", "FROZEN_ZOMBIE", "JUNGLE_ZOMBIE", "FRAYED");
    private static final List<String> SKELETON = List.of("STRAY", "SKELETON_PILLAGER", "WITHER_SKELETON",
            "MOSSY_SKELETON", "SUNKEN_SKELETON", "RATTLED");

    public static void apply(ClassNode node) {
        boolean skeleton = node.name.endsWith("/AbstractSkeletonServant");
        String desc = "(" + (skeleton ? PLAYER : "") + LEVEL + POS + ")" + TYPE;
        var methods = node.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0
                && m.name.equals("getVariant") && m.desc.equals(desc)).toList();
        if (methods.size() != 1 || !patch(methods.get(0), skeleton)) {
            LogUtils.getLogger().warn("Crypt Library: retaining unfamiliar {}.getVariant", node.name);
        }
    }

    private static boolean patch(MethodNode method, boolean skeleton) {
        var order = skeleton ? SKELETON : ZOMBIE;
        int level = skeleton ? 2 : 1;
        int type = level + 2;
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int season = -1, first = -1;
        for (int i = 1; i < ops.size(); i++) {
            if (ops.get(i) instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                    && field.owner.equals("com/Polarice3/Goety/compat/serene_seasons/SSeasonsLoaded")
                    && field.name.equals("SERENE_SEASONS")) {
                if (season != -1) return false;
                season = i;
            }
            if (store(ops.get(i), type + 1) && ops.get(i - 1) instanceof TypeInsnNode cast
                    && cast.getOpcode() == CHECKCAST && cast.desc.equals("net/minecraft/server/level/ServerLevel")) {
                if (first != -1) return false;
                first = i + 1;
            }
        }
        if (first < 2 || season <= first || !store(ops.get(season - 1), type)) return false;
        var starts = new ArrayList<AbstractInsnNode>();
        starts.add(ops.get(first));
        var misses = new ArrayList<JumpInsnNode>();
        int fields = 0;
        LabelNode join = null;
        for (int i = first; i < season; i++) {
            var op = ops.get(i);
            if (op instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                    && field.owner.equals("com/Polarice3/Goety/common/entities/ModEntityType")) {
                if (fields >= order.size() || starts.size() != fields + 1
                        || !field.name.equals(order.get(fields) + "_SERVANT")) return false;
                fields++;
                // 僵尸猪灵是下界分支的默认值。蛮兵候选只在这个分支内部参与。
                if (field.name.equals("ZPIGLIN_SERVANT")) {
                    if (i + 4 >= season || !store(ops.get(i + 3), type + 2)) return false;
                    starts.add(ops.get(i + 4));
                }
            }
            if (!(op instanceof JumpInsnNode jump)) continue;
            AbstractInsnNode target = jump.label;
            while (target != null && target.getOpcode() < 0) target = target.getNext();
            if (target != ops.get(season)) continue;
            if (join != null && join != jump.label) return false;
            join = jump.label;
            if (jump.getOpcode() == GOTO) {
                if (!store(ops.get(i - 1), type)) return false;
                starts.add(ops.get(i + 1));
            } else if (jump.getOpcode() == IFEQ && fields == order.size() - 1) {
                misses.add(jump);
            } else return false;
        }
        if (fields != order.size() || starts.size() != fields || misses.size() != 3 || join == null) return false;

        // 前七项为杖路线。仅雷暴三个失败出口进入环境 LAST，雷暴命中直接进入季节判定。
        for (int i = 0; i < fields; i++) code.insertBefore(starts.get(i), choose(level, type, i + 7, join));
        var fallback = new LabelNode();
        for (var miss : misses) miss.label = fallback;
        var last = new InsnList();
        last.add(new JumpInsnNode(GOTO, join));
        last.add(fallback);
        last.add(choose(level, type, fields + 7, join));
        code.insertBefore(join, last);
        method.maxStack = Math.max(method.maxStack, 4);
        return true;
    }

    private static boolean store(AbstractInsnNode op, int slot) {
        return op instanceof VarInsnNode var && var.getOpcode() == ASTORE && var.var == slot;
    }

    private static InsnList choose(int level, int type, int index, LabelNode join) {
        var next = new LabelNode();
        var code = new InsnList();
        for (int slot : new int[]{0, level, level + 1}) code.add(new VarInsnNode(ALOAD, slot));
        code.add(new IntInsnNode(BIPUSH, index));
        code.add(new MethodInsnNode(INVOKESTATIC, HOOK, "environment",
                "(Lcom/Polarice3/Goety/common/entities/ally/Summoned;" + LEVEL + POS + "I)" + TYPE, false));
        code.add(new InsnNode(DUP));
        code.add(new JumpInsnNode(IFNULL, next));
        code.add(new VarInsnNode(ASTORE, type));
        code.add(new JumpInsnNode(GOTO, join));
        code.add(next);
        code.add(new InsnNode(POP));
        return code;
    }
}
