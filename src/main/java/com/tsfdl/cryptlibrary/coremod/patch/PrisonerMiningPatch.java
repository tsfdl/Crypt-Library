package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;
import java.util.Arrays;
import java.util.Collections;
import static org.objectweb.asm.Opcodes.*;

/**
 * Goety 2.5.62.2 在 Prisoner.tick 的镐标签检查后还会强转 PickaxeItem 并读取材质。
 * 只放宽标签或 instanceof 不能安全通过强转，Forge 掉落事件也无法改变前置门禁。
 * 先校验完整入口和唯一的材质用途，再一起切换到真实主手栈；结构不符时保留原生方法。
 */
public final class PrisonerMiningPatch {
    private PrisonerMiningPatch() {}
    private static final String ITEM = "net/minecraft/world/item/";
    private static final String STACK = ITEM + "ItemStack";
    private static final String PICK = ITEM + "PickaxeItem";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String RULES = "com/tsfdl/cryptlibrary/common/entity/compatibility/PrisonerMiningRules";

    public static void apply(ClassNode node) {
        var ticks = node.methods.stream().filter(m -> m.desc.equals("()V")
                && (m.name.equals("tick") || m.name.equals("m_8119_"))).toList();
        if (ticks.size() != 1 || !patch(node.name, ticks.get(0))) {
            LogUtils.getLogger().warn("Crypt Library: unfamiliar Prisoner.tick mining code, retaining original");
        }
    }

    private static boolean patch(String owner, MethodNode method) {
        var insns = method.instructions;
        var a = Arrays.stream(insns.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int gate = -1, drops = -1;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) instanceof TypeInsnNode t && t.getOpcode() == INSTANCEOF && PICK.equals(t.desc)) {
                if (gate >= 0) return false;
                gate = i;
            }
            if (a.get(i) instanceof MethodInsnNode call && call.owner.equals("net/minecraftforge/common/TierSortingRegistry")
                    && call.name.equals("isCorrectTierForDrops") && call.desc.equals("(L" + ITEM + "Tier;" + STATE + ")Z")) {
                if (drops >= 0) return false;
                drops = i;
            }
        }
        if (gate < 10 || gate + 5 >= a.size() || drops < gate + 9) return false;
        boolean dev = method.name.equals("tick");
        String hand = dev ? "getMainHandItem" : "m_21205_";
        if (!slot(a.get(gate-10), ALOAD, 0)
                || !call(a.get(gate-9), owner, hand, "()L" + STACK + ";")
                || !(a.get(gate-8) instanceof FieldInsnNode tag) || tag.getOpcode() != GETSTATIC
                || !tag.desc.equals("Lnet/minecraft/tags/TagKey;")
                || !tag.owner.equals("net/minecraft/tags/ItemTags") || !tag.name.equals(dev ? "PICKAXES" : "f_271360_")
                || !call(a.get(gate-7), STACK, dev ? "is" : "m_204117_", "(Lnet/minecraft/tags/TagKey;)Z")
                || !(a.get(gate-6) instanceof JumpInsnNode fail) || fail.getOpcode() != IFEQ
                || !slot(a.get(gate-5), ALOAD, 0) || !call(a.get(gate-4), owner, hand, "()L" + STACK + ";")
                || !call(a.get(gate-3), STACK, dev ? "getItem" : "m_41720_", "()L" + ITEM + "Item;")
                || !slot(a.get(gate-2), ASTORE, 3) || !slot(a.get(gate-1), ALOAD, 3)
                || !(a.get(gate+1) instanceof JumpInsnNode reject) || reject.getOpcode() != IFEQ || reject.label != fail.label
                || !slot(a.get(gate+2), ALOAD, 3) || !(a.get(gate+3) instanceof TypeInsnNode cast)
                || cast.getOpcode() != CHECKCAST || !cast.desc.equals(PICK) || !slot(a.get(gate+4), ASTORE, 2)
                || !(a.get(gate+5) instanceof FieldInsnNode range) || range.getOpcode() != GETSTATIC
                || !range.owner.equals("com/Polarice3/Goety/config/MobsConfig") || !range.name.equals("PrisonerMiningRange")
                || !range.desc.equals("Lnet/minecraftforge/common/ForgeConfigSpec$ConfigValue;")
                || !slot(a.get(drops-3), ALOAD, 2) || !call(a.get(drops-2), PICK, dev ? "getTier" : "m_43314_", "()L" + ITEM + "Tier;")
                || !slot(a.get(drops-1), ALOAD, 8) || a.get(drops).getOpcode() != INVOKESTATIC) return false;
        // 两个失败跳转必须指向同一个出口，材质判定在此出口之前，槽 2 不得有其他用途。
        if (insns.indexOf(a.get(drops)) >= insns.indexOf(fail.label)) return false;
        for (int i = gate+5; i < a.size() && insns.indexOf(a.get(i)) < insns.indexOf(fail.label); i++) {
            if (a.get(i) instanceof VarInsnNode v && v.var == 2 && i != drops-3) return false;
        }

        // 沿用原生失败分支。原生镐和扩展工具都在出矿时重新读取真实主手栈。
        insns.remove(tag);
        insns.set(a.get(gate-7), new MethodInsnNode(INVOKESTATIC, RULES, "matches", "(L" + STACK + ";)Z", false));
        for (int i = gate-5; i <= gate+4; i++) insns.remove(a.get(i));
        insns.set(a.get(drops-3), new VarInsnNode(ALOAD, 0));
        insns.set(a.get(drops-2), new MethodInsnNode(INVOKEVIRTUAL, owner, hand, "()L" + STACK + ";", false));
        insns.set(a.get(drops), new MethodInsnNode(INVOKEVIRTUAL, STACK,
                dev ? "isCorrectToolForDrops" : "m_41735_", "(" + STATE + ")Z", false));
        // 去掉已删除的镐局部变量类型，避免后续栈帧仍要求该槽为 PickaxeItem。
        for (var n = range.getNext(); n != null && n != fail.label; n = n.getNext()) {
            if (n instanceof FrameNode f && f.local != null) Collections.replaceAll(f.local, PICK, TOP);
        }
        if (method.localVariables != null) method.localVariables.removeIf(v -> v.index == 2 && v.desc.equals("L" + PICK + ";"));
        return true;
    }

    private static boolean slot(AbstractInsnNode n, int opcode, int slot) {
        return n instanceof VarInsnNode v && v.getOpcode() == opcode && v.var == slot;
    }

    private static boolean call(AbstractInsnNode n, String owner, String name, String desc) {
        return n instanceof MethodInsnNode m && m.getOpcode() == INVOKEVIRTUAL && m.owner.equals(owner)
                && m.name.equals(name) && m.desc.equals(desc);
    }
}
