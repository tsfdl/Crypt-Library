package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.objectweb.asm.Opcodes.*;

/** 三座兵站各自的 setVariant 没有分支事件。沿着原生成功出口定位下一项，保留所有短路判断。 */
public final class StationVariantPatch {
    private StationVariantPatch() {}

    private static final String HOOK = "com/tsfdl/cryptlibrary/common/spell/summon/station/StationSelection";
    private static final String STATION = "Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String LEVEL = "Lnet/minecraft/server/level/ServerLevel;";
    private static final String DESC = "(" + STACK + "Lnet/minecraft/world/level/Level;" + POS + ")V";
    private static final List<String> GRAVE = List.of("DROWNED", "HUSK", "FROZEN_ZOMBIE", "JUNGLE_ZOMBIE",
            "FRAYED", "ZOMBIE_VINDICATOR", "ZPIGLIN_BRUTE", "ZPIGLIN", "ZOMBIE_VILLAGER", "ZOMBIE");
    private static final List<String> URN = List.of("SUNKEN_SKELETON", "STRAY", "MOSSY_SKELETON", "RATTLED",
            "SKELETON_PILLAGER", "WITHER_SKELETON", "SKELETON");

    private static final List<String> NEST = List.of("BONE_SPIDER", "ICY_SPIDER", "CAVE_SPIDER", "WEB_SPIDER", "SPIDER");

    public static void apply(ClassNode node) {
        var methods = node.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0 && m.name.equals("setVariant")
                && m.desc.equals(DESC)).toList();
        var order = node.name.endsWith("/SpiderNestBlockEntity") ? NEST
                : node.name.endsWith("/GravestoneBlockEntity") ? GRAVE : URN;
        if (methods.size() != 1 || !patch(methods.get(0), order)) {
            LogUtils.getLogger().warn("Crypt Library: retaining unfamiliar {}.setVariant", node.name);
        }
    }

    private static boolean patch(MethodNode method, List<String> order) {
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        var starts = new ArrayList<AbstractInsnNode>();
        var nativeChoices = new ArrayList<AbstractInsnNode>();
        LabelNode end = null;
        for (int i = 2; i < ops.size(); i++) {
            if (order == NEST && ops.get(i) instanceof VarInsnNode level && level.getOpcode() == ASTORE
                    && level.var == 4 && ops.get(i - 1) instanceof TypeInsnNode cast && cast.getOpcode() == CHECKCAST
                    && cast.desc.equals("net/minecraft/server/level/ServerLevel") && i + 1 < ops.size()) {
                starts.add(ops.get(i + 1));
            }
            if (order != NEST && ops.get(i) instanceof VarInsnNode store && store.getOpcode() == ASTORE && store.var == 5
                    && ops.get(i - 1) instanceof MethodInsnNode state
                    && state.desc.equals("(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
                    && i + 1 < ops.size()) starts.add(ops.get(i + 1));
            if (!(ops.get(i) instanceof MethodInsnNode call) || !call.name.equals("getTrainMob")
                    || !call.desc.equals("()Lnet/minecraft/world/entity/EntityType;")) continue;
            int index = nativeChoices.size();
            if (index >= order.size() || starts.size() != index + 1 || i + 3 >= ops.size()
                    || !(ops.get(i - 1) instanceof VarInsnNode load) || load.getOpcode() != ALOAD || load.var != 0
                    || !(ops.get(i + 1) instanceof FieldInsnNode field) || field.getOpcode() != GETSTATIC
                    || !field.owner.equals("com/Polarice3/Goety/common/entities/ModEntityType")
                    || !field.name.equals(order.get(index) + "_SERVANT")
                    || !(ops.get(i + 3) instanceof JumpInsnNode jump) || jump.getOpcode() != IF_ACMPEQ
                    || end != null && end != jump.label) return false;
            end = jump.label;
            nativeChoices.add(load);
            if (index + 1 == order.size()) continue;
            int j = i + 4;
            while (j < ops.size() && ops.get(j).getOpcode() != GOTO) j++;
            if (j + 1 >= ops.size() || ((JumpInsnNode) ops.get(j)).label != end
                    || !(ops.get(j - 1) instanceof MethodInsnNode mark) || !mark.name.equals("markUpdated")) return false;
            starts.add(ops.get(j + 1));
        }
        if (nativeChoices.size() != order.size() || starts.size() != order.size() || end == null) return false;

        for (int i = 0; i < order.size(); i++) {
            var match = new InsnList();
            for (int slot : new int[]{0, 1, 4, 3}) match.add(new VarInsnNode(ALOAD, slot));
            match.add(new IntInsnNode(BIPUSH, i));
            match.add(new MethodInsnNode(INVOKESTATIC, HOOK, "select", "(" + STATION + STACK + LEVEL + POS + "I)Z", false));
            match.add(new JumpInsnNode(IFNE, end));
            code.insertBefore(starts.get(i), match);

            var clear = new InsnList();
            clear.add(new VarInsnNode(ALOAD, 0));
            clear.add(new MethodInsnNode(INVOKESTATIC, HOOK, "nativeChoice", "(" + STATION + ")V", false));
            code.insertBefore(nativeChoices.get(i), clear);
        }
        method.maxStack = Math.max(method.maxStack, 5);
        return true;
    }
}
