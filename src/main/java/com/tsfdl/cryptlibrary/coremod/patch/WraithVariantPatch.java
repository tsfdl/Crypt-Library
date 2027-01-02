package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import static com.tsfdl.cryptlibrary.coremod.patch.UndeadSpellPatch.*;
import static org.objectweb.asm.Opcodes.*;

/**
 * Goety 2.5.62.3 骇人聚晶先按施法者所在格选种，再用选中的幽灵找落点。
 * Forge 事件无法在荒野、边境结构和沼泽条件之间插入。保留 typeStaff 原调用及附属的重定向。
 */
public final class WraithVariantPatch {
    private WraithVariantPatch() {}

    public static final String SPELL = GOETY + "common/magic/spells/necromancy/WraithSpell";
    public static final String WRAITH = GOETY + "common/entities/neutral/AbstractWraith";
    private static final String TYPE = "Lnet/minecraft/world/entity/EntityType;";
    private static final String TAG = "Lnet/minecraft/tags/TagKey;";
    private static final String VARIANT = "(Lnet/minecraft/world/entity/player/Player;" + WORLD + POS + ")" + TYPE;

    public static void applySpell(ClassNode node) {
        var method = find(node, "SpellResult", "(" + ARGS + "L" + GOETY + "common/magic/SpellStat;)V");
        if (method == null || !spell(method)) {
            LogUtils.getLogger().warn("Crypt Library: retaining unfamiliar WraithSpell.SpellResult");
            return;
        }
        node.interfaces.add(HOOK + "$Installed");
    }

    public static void applyEnvironment(ClassNode node) {
        var method = find(node, "getVariant", VARIANT);
        if (method == null || !environment(method)) {
            LogUtils.getLogger().warn("Crypt Library: retaining unfamiliar AbstractWraith.getVariant");
        }
    }

    private static boolean spell(MethodNode method) {
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int loop = unique(ops, op -> op.getOpcode() == IF_ICMPGE);
        int player = unique(ops, op -> op instanceof TypeInsnNode t && t.getOpcode() == INSTANCEOF
                && t.desc.equals("net/minecraft/world/entity/player/Player"));
        int wild = unique(ops, op -> field(op, GOETY + "api/magic/SpellType", "WILD"));
        int muck = unique(ops, op -> op instanceof TypeInsnNode t && t.getOpcode() == NEW
                && t.desc.equals(GOETY + "common/entities/neutral/AbstractMuckWraith"));
        int variant = unique(ops, op -> call(op, INVOKEVIRTUAL, WRAITH, "getVariant", VARIANT));
        int owner = unique(ops, op -> call(op, INVOKEVIRTUAL, WRAITH, "setTrueOwner", "(" + CASTER + ")V"));
        int radius = unique(ops, op -> call(op, INVOKESTATIC, GOETY + "utils/BlockFinder", "SummonRadius",
                "(" + POS + "Lnet/minecraft/world/entity/Entity;" + WORLD + ")" + POS));
        int life = unique(ops, op -> call(op, INVOKEVIRTUAL, WRAITH, "setLimitedLife", "(I)V"));
        int step = unique(ops, op -> op instanceof IincInsnNode inc && inc.var == 8 && inc.incr == 1);
        if (loop < 4 || player <= loop || wild < player + 4 || muck <= wild || variant < muck + 6
                || owner <= variant + 5 || radius <= owner || life < radius + 6 || step <= life || step + 1 >= ops.size()
                || ops.get(loop - 4).getOpcode() != ICONST_0 || !slot(ops.get(loop - 3), ISTORE, 8)
                || !slot(ops.get(loop - 2), ILOAD, 8) || !slot(ops.get(loop - 1), ILOAD, 7)
                || !(ops.get(step + 1) instanceof JumpInsnNode back) || back.getOpcode() != GOTO
                || first(back.label) != ops.get(loop - 2)) return false;

        // 用玩家转换后的汇合点定位荒野分支，不依赖 typeStaff 是否已被凶兆重定向。
        if (!(ops.get(player + 1) instanceof JumpInsnNode ready) || ready.getOpcode() != IFEQ
                || first(ready.label) != ops.get(wild - 2) || !slot(ops.get(wild - 3), ASTORE, 10)
                || !slot(ops.get(wild - 2), ALOAD, 0) || !slot(ops.get(wild - 1), ALOAD, 3)
                || !(ops.get(muck - 1) instanceof JumpInsnNode miss) || miss.getOpcode() != IFEQ
                || first(miss.label) != ops.get(variant - 5) || !slot(ops.get(variant - 5), ALOAD, 9)
                || !slot(ops.get(variant - 4), ALOAD, 10) || !slot(ops.get(variant - 3), ALOAD, 1)
                || !slot(ops.get(variant - 2), ALOAD, 2) || !slot(ops.get(variant + 1), ASTORE, 11)
                || !slot(ops.get(variant + 2), ALOAD, 11)
                || !(ops.get(variant + 3) instanceof JumpInsnNode empty) || empty.getOpcode() != IFNULL
                || first(empty.label) != ops.get(owner - 2) || !slot(ops.get(owner - 2), ALOAD, 9)
                || !slot(ops.get(owner - 1), ALOAD, 2) || !slot(ops.get(radius - 2), ALOAD, 9)
                || !slot(ops.get(life - 5), ALOAD, 9) || !slot(ops.get(life - 4), ALOAD, 1)
                || !call(ops.get(life - 3), INVOKESTATIC, GOETY + "utils/MobUtil", "getSummonLifespan", "(" + WORLD + ")I")
                || !slot(ops.get(life - 2), ILOAD, 6) || ops.get(life - 1).getOpcode() != IMUL) return false;

        int local = method.maxLocals++;
        method.maxStack = Math.max(method.maxStack, 4);
        code.insertBefore(ops.get(loop - 4), beginBatch(local));
        var nativeRoute = new LabelNode();
        var choice = new InsnList();
        choice.add(new VarInsnNode(ALOAD, local));
        choice.add(new VarInsnNode(ALOAD, 9));
        choice.add(hook("chooseWraith", "(" + BATCH + "L" + WRAITH + ";)Z"));
        choice.add(new JumpInsnNode(IFEQ, nativeRoute));
        choice.add(new VarInsnNode(ALOAD, local));
        choice.add(hook("create", "(" + BATCH + ")" + MOB));
        choice.add(new TypeInsnNode(CHECKCAST, WRAITH));
        choice.add(new VarInsnNode(ASTORE, 9));
        choice.add(new JumpInsnNode(GOTO, empty.label));
        choice.add(nativeRoute);
        code.insertBefore(ops.get(wild - 2), choice);

        var result = new InsnList();
        result.add(new VarInsnNode(ALOAD, local));
        result.add(new VarInsnNode(ALOAD, 11));
        result.add(hook("resolved", "(" + BATCH + TYPE + ")V"));
        code.insert(ops.get(variant + 1), result);

        var next = new LabelNode();
        code.insertBefore(ops.get(step), next);
        code.insertBefore(ops.get(owner - 2), guard(local, 9, "accept", next));
        var skip = new LabelNode();
        code.insertBefore(ops.get(life - 5), guard(local, 9, "giveLifespan", skip));
        code.insert(ops.get(life), skip);
        return true;
    }

    private static boolean environment(MethodNode method) {
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int border = unique(ops, op -> call(op, INVOKESTATIC, GOETY + "utils/BlockFinder", "findStructure",
                "(" + LEVEL + POS + TAG + ")Z"));
        int swamp = unique(ops, op -> field(op, "net/minecraftforge/common/Tags$Biomes", "IS_SWAMP"));
        if (border < 3 || swamp <= border + 4 || swamp + 2 >= ops.size()
                || !slot(ops.get(border - 3), ALOAD, 5) || !slot(ops.get(border - 2), ALOAD, 3)
                || !field(ops.get(border - 1), GOETY + "init/ModTags$Structures", "CAN_SUMMON_BORDER_WRAITHS")
                || !(ops.get(border + 1) instanceof JumpInsnNode notBorder) || notBorder.getOpcode() != IFEQ
                || first(notBorder.label) != ops.get(swamp - 3)
                || !slot(ops.get(swamp - 3), ALOAD, 2) || !slot(ops.get(swamp - 2), ALOAD, 3)
                || !(ops.get(swamp + 2) instanceof JumpInsnNode notSwamp) || notSwamp.getOpcode() != IFEQ
                || !slot(first(notSwamp.label), ALOAD, 4)) return false;

        var join = notSwamp.label;
        code.insertBefore(ops.get(border - 3), candidate(1, join));
        code.insertBefore(ops.get(swamp - 3), candidate(2, join));

        // 秽灵命中后直接使用原生结果。只有沼泽判定失败的边进入 LAST。
        var fallback = new InsnList();
        fallback.add(new JumpInsnNode(GOTO, join));
        notSwamp.label = new LabelNode();
        fallback.add(notSwamp.label);
        fallback.add(candidate(3, join));
        code.insertBefore(join, fallback);
        method.maxStack = Math.max(method.maxStack, 4);
        return true;
    }

    private static InsnList candidate(int index, LabelNode join) {
        var next = new LabelNode();
        var code = new InsnList();
        for (int slot : new int[]{0, 2, 3}) code.add(new VarInsnNode(ALOAD, slot));
        code.add(new IntInsnNode(BIPUSH, index));
        code.add(hook("environment", "(" + MOB + WORLD + POS + "I)" + TYPE));
        code.add(new InsnNode(DUP));
        code.add(new JumpInsnNode(IFNULL, next));
        code.add(new VarInsnNode(ASTORE, 4));
        code.add(new JumpInsnNode(GOTO, join));
        code.add(next);
        code.add(new InsnNode(POP));
        return code;
    }

    private static MethodNode find(ClassNode node, String name, String desc) {
        var methods = node.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0
                && m.name.equals(name) && m.desc.equals(desc)).toList();
        return methods.size() == 1 ? methods.get(0) : null;
    }

    private static int unique(List<AbstractInsnNode> ops, Predicate<AbstractInsnNode> predicate) {
        int index = -1;
        for (int i = 0; i < ops.size(); i++) {
            if (!predicate.test(ops.get(i))) continue;
            if (index >= 0) return -1;
            index = i;
        }
        return index;
    }

    private static boolean field(AbstractInsnNode node, String owner, String name) {
        return node instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                && field.owner.equals(owner) && field.name.equals(name);
    }
}
