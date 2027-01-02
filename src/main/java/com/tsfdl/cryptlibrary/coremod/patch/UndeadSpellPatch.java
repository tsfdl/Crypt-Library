package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.objectweb.asm.Opcodes.*;

/**
 * 2.5.62.3 腐烂和骨质的原生选种分两路。Forge 事件无法在多个短路条件之间插入。
 * 只在完整匹配后写入，环境路线不替换 getVariant 调用，允许附属重定向它。
 */
public final class UndeadSpellPatch {
    private UndeadSpellPatch() {}

    static final String GOETY = "com/Polarice3/Goety/";
    static final String HOOK = "com/tsfdl/cryptlibrary/common/spell/summon/variant/UndeadSelection";
    static final String BATCH = "L" + HOOK + ";";
    private static final String BASE = GOETY + "common/entities/ally/Summoned";
    static final String MOB = "L" + BASE + ";";
    static final String LEVEL = "Lnet/minecraft/server/level/ServerLevel;";
    static final String WORLD = "Lnet/minecraft/world/level/Level;";
    static final String POS = "Lnet/minecraft/core/BlockPos;";
    static final String CASTER = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    static final String ARGS = LEVEL + CASTER + STACK;
    private static final List<String> STAFFS = List.of("FROST", "STORM", "WILD", "NETHER", "ABYSS");

    public static void apply(ClassNode node) {
        String desc = "(" + ARGS + "L" + GOETY + "common/magic/SpellStat;)V";
        var methods = node.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0
                && m.name.equals("SpellResult") && m.desc.equals(desc)).toList();
        if (methods.size() != 1 || !patch(methods.get(0), node.name)) {
            LogUtils.getLogger().warn("Crypt Library: retaining unfamiliar {}.SpellResult", node.name);
            return;
        }
        node.interfaces.add(HOOK + "$Installed");
    }

    private static boolean patch(MethodNode method, String owner) {
        String mob = owner.endsWith("/SkeletonSpell")
                ? GOETY + "common/entities/ally/undead/skeleton/AbstractSkeletonServant" : BASE;
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int loop = -1, radius = -1, water = -1, life = -1, advance = -1, init = -1, resolved = -1;
        var starts = new ArrayList<AbstractInsnNode>();
        var failed = new ArrayList<JumpInsnNode>();
        for (int i = 0; i < ops.size(); i++) {
            var op = ops.get(i);
            if (op.getOpcode() == IF_ICMPGE && i >= 4 && slot(ops.get(i - 1), ILOAD, 7)
                    && slot(ops.get(i - 2), ILOAD, 8) && slot(ops.get(i - 3), ISTORE, 8)
                    && ops.get(i - 4).getOpcode() == ICONST_0) {
                if (loop >= 0) return false;
                loop = i - 4;
            }
            if (op instanceof IincInsnNode step && step.var == 8 && step.incr == 1) {
                if (advance >= 0) return false;
                advance = i;
            }
            if (call(op, INVOKESTATIC, GOETY + "utils/BlockFinder", "SummonRadius",
                    "(" + POS + "Lnet/minecraft/world/entity/Entity;" + WORLD + ")" + POS)) {
                if (radius >= 0) return false;
                radius = i;
            }
            if (call(op, INVOKESTATIC, GOETY + "utils/BlockFinder", "SummonWaterRadius",
                    "(" + CASTER + WORLD + ")" + POS)) {
                if (water >= 0) return false;
                water = i;
            }
            if (call(op, INVOKEVIRTUAL, mob, "setLimitedLife", "(I)V")) {
                if (life >= 0) return false;
                life = i;
            }
            if (call(op, INVOKEVIRTUAL, mob, "setTrueOwner", "(" + CASTER + ")V")) {
                if (init >= 0) return false;
                init = i;
            }
            if (slot(op, ASTORE, 9) && i + 2 < ops.size() && slot(ops.get(i + 1), ALOAD, 9)
                    && ops.get(i + 2).getOpcode() == IFNULL) {
                if (resolved >= 0) return false;
                resolved = i;
            }
            if (call(op, INVOKEVIRTUAL, owner, "typeStaff", "(" + STACK + "L" + GOETY + "api/magic/SpellType;)Z")) {
                if (i < 3 || i + 1 >= ops.size() || starts.size() >= STAFFS.size()
                        || !(ops.get(i - 1) instanceof FieldInsnNode field) || field.getOpcode() != GETSTATIC
                        || !field.owner.equals(GOETY + "api/magic/SpellType") || !field.name.equals(STAFFS.get(starts.size()))
                        || !slot(ops.get(i - 3), ALOAD, 0) || !slot(ops.get(i - 2), ALOAD, 3)
                        || !(ops.get(i + 1) instanceof JumpInsnNode jump) || jump.getOpcode() != IFEQ) return false;
                starts.add(ops.get(i - 3));
                failed.add(jump);
            }
            if (op instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                    && field.owner.equals(GOETY + "common/items/ModItems") && field.name.equals("OMINOUS_STAFF")) {
                if (i < 1 || i + 4 >= ops.size() || !slot(ops.get(i - 1), ALOAD, 3)
                        || !(ops.get(i + 4) instanceof JumpInsnNode jump) || jump.getOpcode() != IFEQ) return false;
                starts.add(ops.get(i - 1));
                failed.add(jump);
            }
        }
        if (loop < 0 || radius < loop + 6 || water <= radius || resolved <= water + 6 || init <= resolved + 2
                || life <= init + 5 || advance <= life || advance + 1 >= ops.size() || starts.size() != 6
                || !(ops.get(advance + 1) instanceof JumpInsnNode back) || back.getOpcode() != GOTO
                || first(back.label) != ops.get(loop + 2)
                || !slot(ops.get(radius - 5), ASTORE, 10) || !slot(ops.get(radius - 4), ALOAD, 2)
                || !slot(ops.get(radius - 2), ALOAD, 10) || !slot(ops.get(radius - 1), ALOAD, 1)
                || !slot(ops.get(radius + 1), ASTORE, 11) || !slot(ops.get(water + 1), ASTORE, 11)
                || !slot(ops.get(water + 2), ALOAD, 0) || !slot(ops.get(water + 3), ALOAD, 3)
                || !call(ops.get(water + 4), INVOKEVIRTUAL, owner, "specialStaffs", "(" + STACK + ")Z")
                || ops.get(water + 5).getOpcode() != IFEQ || ops.get(water + 6) != starts.get(0)
                || !slot(ops.get(init - 2), ALOAD, 10) || !slot(ops.get(init - 1), ALOAD, 2)
                || !slot(ops.get(life - 5), ALOAD, 10) || !slot(ops.get(life - 4), ALOAD, 1)
                || !call(ops.get(life - 3), INVOKESTATIC, GOETY + "utils/MobUtil", "getSummonLifespan", "(" + WORLD + ")I")
                || !slot(ops.get(life - 2), ILOAD, 6) || ops.get(life - 1).getOpcode() != IMUL) return false;
        for (int i = 0; i < 5; i++) if (first(failed.get(i).label) != starts.get(i + 1)) return false;
        var last = failed.get(5);
        var join = last.label;
        if (first(join) != ops.get(init - 2) || ((JumpInsnNode) ops.get(resolved + 2)).label != join) return false;

        int local = method.maxLocals++;
        method.maxStack = Math.max(method.maxStack, 4);
        code.insertBefore(ops.get(loop), beginBatch(local));

        var ready = new LabelNode();
        var calculate = new LabelNode();
        var point = new InsnList();
        point.add(new VarInsnNode(ALOAD, local));
        point.add(hook("first", "(" + BATCH + ")" + POS));
        point.add(new InsnNode(DUP));
        point.add(new JumpInsnNode(IFNULL, calculate));
        point.add(new VarInsnNode(ASTORE, 11));
        point.add(new JumpInsnNode(GOTO, ready));
        point.add(calculate);
        point.add(new InsnNode(POP));
        code.insertBefore(ops.get(radius - 4), point);

        var create = new LabelNode();
        code.insertBefore(ops.get(water + 2), ready);
        code.insertBefore(ops.get(water + 2), choice(local, -1, create));
        for (int i = 0; i < starts.size(); i++) code.insertBefore(starts.get(i), choice(local, i, create));

        // 只读环境路线实际返回的类型，不取代凶兆的重定向或原生创建调用。
        var result = new InsnList();
        result.add(new VarInsnNode(ALOAD, local));
        result.add(new VarInsnNode(ALOAD, 9));
        result.add(hook("resolved", "(" + BATCH + "Lnet/minecraft/world/entity/EntityType;)V"));
        code.insert(ops.get(resolved), result);

        // 环境路线原生成功时从上方落入汇合点，绝不能经过 STAFF_LAST。
        var branch = new InsnList();
        branch.add(new JumpInsnNode(GOTO, join));
        last.label = new LabelNode();
        branch.add(last.label);
        branch.add(choice(local, 6, create));
        branch.add(new JumpInsnNode(GOTO, join));
        branch.add(create);
        branch.add(new VarInsnNode(ALOAD, local));
        branch.add(hook("create", "(" + BATCH + ")" + MOB));
        if (!mob.equals(BASE)) branch.add(new TypeInsnNode(CHECKCAST, mob));
        branch.add(new VarInsnNode(ASTORE, 10));
        code.insertBefore(join, branch);

        var next = new LabelNode();
        code.insertBefore(ops.get(advance), next);
        code.insertBefore(ops.get(init - 2), guard(local, 10, "accept", next));
        var skip = new LabelNode();
        code.insertBefore(ops.get(life - 5), guard(local, 10, "giveLifespan", skip));
        code.insert(ops.get(life), skip);
        return true;
    }

    private static InsnList choice(int local, int index, LabelNode create) {
        var code = new InsnList();
        for (int slot : new int[]{local, 10, 11}) code.add(new VarInsnNode(ALOAD, slot));
        code.add(new IntInsnNode(BIPUSH, index));
        code.add(hook("choose", "(" + BATCH + MOB + POS + "I)Z"));
        code.add(new JumpInsnNode(IFNE, create));
        return code;
    }

    // 三种亡灵法术的批次数量都在槽 7，开始循环前原生数量与魔杖修正已经完成。
    static InsnList beginBatch(int local) {
        var begin = new InsnList();
        for (int slot : new int[]{1, 2, 3, 0}) begin.add(new VarInsnNode(ALOAD, slot));
        begin.add(hook("begin", "(" + ARGS + "L" + GOETY + "api/magic/ISpell;)" + BATCH));
        begin.add(new VarInsnNode(ASTORE, local));
        begin.add(new VarInsnNode(ILOAD, 7));
        begin.add(new VarInsnNode(ALOAD, local));
        begin.add(hook("count", "(I" + BATCH + ")I"));
        begin.add(new VarInsnNode(ISTORE, 7));
        return begin;
    }

    static InsnList guard(int local, int entity, String name, LabelNode skip) {
        var code = new InsnList();
        code.add(new VarInsnNode(ALOAD, local));
        code.add(new VarInsnNode(ALOAD, entity));
        code.add(hook(name, "(" + BATCH + MOB + ")Z"));
        code.add(new JumpInsnNode(IFEQ, skip));
        return code;
    }

    static AbstractInsnNode first(AbstractInsnNode node) {
        while (node != null && node.getOpcode() < 0) node = node.getNext();
        return node;
    }

    static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(INVOKESTATIC, HOOK, name, desc, false);
    }

    static boolean slot(AbstractInsnNode op, int opcode, int index) {
        return op instanceof VarInsnNode var && op.getOpcode() == opcode && var.var == index;
    }

    static boolean call(AbstractInsnNode op, int opcode, String owner, String name, String desc) {
        return op instanceof MethodInsnNode call && call.getOpcode() == opcode && call.owner.equals(owner)
                && call.name.equals(name) && call.desc.equals(desc);
    }
}
