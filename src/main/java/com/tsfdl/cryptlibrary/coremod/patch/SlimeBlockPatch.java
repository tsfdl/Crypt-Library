package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.Arrays;

import static org.objectweb.asm.Opcodes.*;

/**
 * Goety 2.5.62.3 的活力核心和赋魂器共用 spawnServant。Forge 生成事件已晚于原生选种。
 * 在原生黏液分支插入候选，保留岩浆块、名额、认主、方块移除和材料扣除的原有顺序。
 */
public final class SlimeBlockPatch {
    private SlimeBlockPatch() {}

    private static final String GOETY = "com/Polarice3/Goety/";
    private static final String OWNER = GOETY + "common/magic/construct/SpawnFromBlock";
    private static final String HOOK = "com/tsfdl/cryptlibrary/common/spell/summon/slime/special/SlimeBlockSelection";
    private static final String LEVEL = "Lnet/minecraft/world/level/Level;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String TYPE = "Lnet/minecraft/world/entity/EntityType;";
    private static final String ARGS = "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;" + LEVEL + POS;

    public static void apply(ClassNode node) {
        var targets = node.methods.stream().filter(m -> (m.access & ACC_STATIC) != 0 && m.name.equals("spawnServant")
                && m.desc.equals("(" + ARGS + ")Z")).toList();
        if (!node.name.equals(OWNER) || targets.size() != 1 || !patch(targets.get(0))) {
            LogUtils.getLogger().warn("Crypt Library: retaining unfamiliar SpawnFromBlock.spawnServant");
        }
    }

    private static boolean patch(MethodNode method) {
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int start = -1, water = -1, crypt = -1, check = -1;
        for (int i = 2; i < ops.size(); i++) {
            if (slot(ops.get(i), ASTORE, 5) && ops.get(i - 1).getOpcode() == ACONST_NULL) {
                if (start >= 0) return false;
                start = i + 1;
            }
            if (!(ops.get(i) instanceof MethodInsnNode call) || call.getOpcode() != INVOKESTATIC) continue;
            if (call.owner.equals(OWNER) && call.name.equals("surroundedWater") && call.desc.equals("(" + LEVEL + POS + ")Z")) {
                if (water >= 0) return false;
                water = i;
            }
            if (call.owner.equals(GOETY + "utils/BlockFinder") && call.name.equals("findStructure")
                    && call.desc.equals("(" + LEVEL + POS + "Lnet/minecraft/resources/ResourceKey;)Z")) {
                if (crypt >= 0) return false;
                crypt = i;
            }
            if (call.owner.equals(OWNER) && call.name.equals("conditionsMet")
                    && call.desc.equals("(" + LEVEL + "Lnet/minecraft/world/entity/LivingEntity;)Z")) {
                if (check >= 0) return false;
                check = i;
            }
        }
        if (start < 0 || water < start + 4 || crypt < water + 5 || check < crypt + 6
                || !slot(ops.get(start), ALOAD, 4) || !slot(ops.get(water - 3), ASTORE, 5)
                || !slot(ops.get(water - 2), ALOAD, 2) || !slot(ops.get(water - 1), ALOAD, 3)
                || !(ops.get(water + 1) instanceof JumpInsnNode dry) || dry.getOpcode() != IFEQ
                || first(dry.label) != ops.get(crypt - 3) || !slot(ops.get(crypt - 3), ALOAD, 2)
                || !slot(ops.get(crypt - 2), ALOAD, 3) || !(ops.get(crypt - 1) instanceof FieldInsnNode field)
                || !field.name.equals("CRYPT_KEY") || !(ops.get(crypt + 1) instanceof JumpInsnNode outside)
                || outside.getOpcode() != IFEQ || first(outside.label) != ops.get(check - 4)
                || !slot(ops.get(check - 4), ALOAD, 5) || ops.get(check - 3).getOpcode() != IFNULL) return false;

        var join = outside.label;
        int local = method.maxLocals++;
        var environment = new LabelNode();
        var entry = new InsnList();
        entry.add(new VarInsnNode(ALOAD, 4));
        entry.add(hook("base", "(" + STATE + ")" + TYPE));
        entry.add(new VarInsnNode(ASTORE, local));
        entry.add(new VarInsnNode(ALOAD, local));
        entry.add(new JumpInsnNode(IFNONNULL, environment));
        code.insertBefore(ops.get(start), entry);
        code.insertBefore(ops.get(water - 2), environment);
        code.insertBefore(ops.get(water - 2), candidate(0, join));
        code.insertBefore(ops.get(crypt - 3), candidate(1, join));

        // 岩浆块命中时从上方落入汇合点，只有墓穴未命中的路径进入 LAST。
        var last = new InsnList();
        last.add(new JumpInsnNode(GOTO, join));
        outside.label = new LabelNode();
        last.add(outside.label);
        last.add(candidate(2, join));
        last.add(new VarInsnNode(ALOAD, local));
        last.add(new JumpInsnNode(IFNULL, join));
        last.add(new VarInsnNode(ALOAD, local));
        create(last, join);
        code.insertBefore(join, last);
        method.maxStack = Math.max(method.maxStack, 6);
        return true;
    }

    private static InsnList candidate(int index, LabelNode join) {
        var code = new InsnList();
        var next = new LabelNode();
        for (int i = 0; i <= 4; i++) code.add(new VarInsnNode(ALOAD, i));
        code.add(new IntInsnNode(BIPUSH, index));
        code.add(hook("candidate", "(" + ARGS + STATE + "I)" + TYPE));
        code.add(new InsnNode(DUP));
        code.add(new JumpInsnNode(IFNULL, next));
        create(code, join);
        code.add(next);
        code.add(new InsnNode(POP));
        return code;
    }

    private static void create(InsnList code, LabelNode join) {
        code.add(new VarInsnNode(ALOAD, 2));
        code.add(hook("create", "(" + TYPE + LEVEL + ")L" + GOETY + "common/entities/ally/SlimeServant;"));
        code.add(new VarInsnNode(ASTORE, 5));
        code.add(new JumpInsnNode(GOTO, join));
    }

    private static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(INVOKESTATIC, HOOK, name, desc, false);
    }

    private static AbstractInsnNode first(AbstractInsnNode op) {
        while (op != null && op.getOpcode() < 0) op = op.getNext();
        return op;
    }

    private static boolean slot(AbstractInsnNode op, int opcode, int slot) {
        return op instanceof VarInsnNode var && var.getOpcode() == opcode && var.var == slot;
    }
}
