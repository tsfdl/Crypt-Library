package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.*;
import static org.objectweb.asm.Opcodes.*;

/**
 * 直接在循环中构造产物的法术。接点按完整方法、循环槽、构造顺序及跳转目标共同定位。
 * 先验证整个原生分支，再写入选种、首点、批次数量和寿命判断。结构不符时不启用资格表。
 */
public final class SummonLoopPatch {
    private SummonLoopPatch() {}

    private static final String G = "com/Polarice3/Goety/";
    private static final String HOOK = "com/tsfdl/cryptlibrary/common/spell/summon/variant/DirectSelection";
    private static final String SEL = "L" + HOOK + ";";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String MOB = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String ARGS = "Lnet/minecraft/server/level/ServerLevel;" + MOB + STACK;
    private static final String ALLY = G + "common/entities/ally/";

    public record Layout(int count, int counter, int entity, String base, List<String> types, int staffCount) {}

    public static void apply(ClassNode node, Layout layout) {
        var methods = node.methods.stream().filter(m -> m.name.equals("SpellResult") && (m.access & ACC_STATIC) == 0
                && m.desc.equals("(" + ARGS + "L" + G + "common/magic/SpellStat;)V")).toList();
        if (methods.size() != 1 || !patch(methods.get(0), layout)) {
            LogUtils.getLogger().warn("Crypt Library: skipping unfamiliar summon loop {}", node.name);
            return;
        }
        node.interfaces.add(HOOK + "$Installed");
    }

    private static boolean patch(MethodNode method, Layout layout) {
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int start = -1, step = -1, life = -1, radius = -1, water = -1, owner = -1;
        int slot = layout.entity;
        String base = ALLY + layout.base;
        var creations = new ArrayList<Integer>();
        for (int i = 0; i < ops.size(); i++) {
            var op = ops.get(i);
            if (i >= 4 && op.getOpcode() == IF_ICMPGE && var(ops.get(i - 1), ILOAD, layout.count)
                    && var(ops.get(i - 2), ILOAD, layout.counter) && var(ops.get(i - 3), ISTORE, layout.counter)
                    && ops.get(i - 4).getOpcode() == ICONST_0) {
                if (start >= 0) return false;
                start = i - 4;
            }
            if (start < 0) continue;
            if (op instanceof IincInsnNode inc && inc.var == layout.counter && inc.incr == 1) {
                step = i;
                break;
            }
            if (op instanceof TypeInsnNode type && type.getOpcode() == NEW && owner < 0) {
                int index = creations.size();
                if (index >= layout.types.size() || !type.desc.endsWith("/" + layout.types.get(index))
                        || i + 7 >= ops.size() || !(ops.get(i + 6) instanceof MethodInsnNode ctor)
                        || ctor.getOpcode() != INVOKESPECIAL || !ctor.name.equals("<init>") || !ctor.owner.equals(type.desc)
                        || !ctor.desc.equals("(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V")) return false;
                creations.add(i);
            }
            if (!(op instanceof MethodInsnNode call)) continue;
            if (call.owner.equals(base) && call.name.equals("setLimitedLife") && call.desc.equals("(I)V")) {
                if (life >= 0) return false;
                life = i;
            }
            if (call.owner.equals(base) && call.name.equals("setTrueOwner") && call.desc.equals("(" + MOB + ")V")) owner = i;
            if (call.owner.equals(G + "utils/BlockFinder") && call.name.equals("SummonRadius")
                    && call.desc.equals("(" + POS + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;)" + POS)) radius = i;
            if (call.owner.equals(G + "utils/BlockFinder") && call.name.equals("SummonWaterRadius")
                    && call.desc.equals("(" + MOB + "Lnet/minecraft/world/level/Level;)" + POS)) water = i;
        }
        if (start < 0 || owner <= start + 5 || life <= owner + 5 || step <= life || step + 1 >= ops.size()
                || !(ops.get(step + 1) instanceof JumpInsnNode back) || back.getOpcode() != GOTO
                || first(back.label) != ops.get(start + 2) || creations.size() != layout.types.size()
                || !var(ops.get(owner - 2), ALOAD, slot) || !var(ops.get(owner - 1), ALOAD, 2)) return false;
        int lifeStart = life - (var(ops.get(life - 1), ILOAD, 13) ? 2 : 5);
        if (!var(ops.get(lifeStart), ALOAD, slot)) return false;
        int last = creations.get(creations.size() - 1);
        int join = last + 8;
        if (join > owner - 2 || !var(ops.get(last + 7), ASTORE, slot)) return false;

        boolean split = layout.staffCount > 0;
        var entries = new LinkedHashMap<Integer, Integer>();
        var misses = new LinkedHashMap<JumpInsnNode, Integer>();
        if (split) {
            if (radius <= start + 9 || water <= radius || water + 6 != creations.get(1) - 5
                    || !var(ops.get(radius - 4), ALOAD, 2) || !var(ops.get(radius - 2), ALOAD, slot)
                    || !var(ops.get(radius + 1), ASTORE, 10) || !var(ops.get(water + 1), ASTORE, 10)
                    || !(ops.get(water + 4) instanceof MethodInsnNode staff) || !staff.name.equals("specialStaffs")
                    || !staff.desc.equals("(" + STACK + ")Z") || !(ops.get(water + 5) instanceof JumpInsnNode env)
                    || env.getOpcode() != IFEQ || first(env.label) != ops.get(creations.get(layout.staffCount) + 9)) return false;
            entries.put(water + 2, -1);
            int entry = water + 6;
            for (int i = 1; i < creations.size(); i++) {
                int at = creations.get(i);
                entries.put(entry, i <= layout.staffCount ? i - 1 : i);
                if (!(ops.get(at - 1) instanceof JumpInsnNode miss) || !var(ops.get(at + 7), ASTORE, slot)
                        || miss.getOpcode() != (at == last ? IF_ACMPNE : IFEQ)) return false;
                if (i == layout.staffCount || at == last) {
                    if (first(miss.label) != ops.get(join)) return false;
                    misses.put(miss, i == layout.staffCount ? i : i + 1);
                } else if (first(miss.label) != ops.get(at + 9)) return false;
                if (at != last && !goesTo(ops.get(at + 8), ops.get(join))) return false;
                entry = at + 9;
            }
        } else if (creations.size() == 1) {
            entries.put(last, -1);
        } else {
            // 末项为默认构造。二选一的三元表达式只在汇合后执行一次 ASTORE。
            int entry = creations.get(0) - 2;
            if (entry <= start + 4 || ops.get(entry).getOpcode() != ILOAD) return false;
            for (int i = 0; i < creations.size() - 1; i++) {
                int at = creations.get(i);
                if (!(ops.get(at - 1) instanceof JumpInsnNode miss)
                        || miss.getOpcode() != IFEQ && miss.getOpcode() != IF_ACMPNE) return false;
                entries.put(entry, i);
                entry = ops.indexOf(first(miss.label));
                if (entry <= at || entry > creations.get(i + 1)
                        || !goesTo(ops.get(entry - 1), ops.get(creations.size() == 2 ? join - 1 : join))) return false;
            }
            if (entry != last) return false;
            entries.put(last, creations.size() - 1);
        }

        int local = method.maxLocals++;
        method.maxStack = Math.max(method.maxStack, 4);
        var begin = new InsnList();
        for (int v : new int[]{1, 2, 3, 0}) begin.add(new VarInsnNode(ALOAD, v));
        begin.add(call("begin", "(" + ARGS + "L" + G + "api/magic/ISpell;)" + SEL));
        begin.add(new VarInsnNode(ASTORE, local));
        begin.add(new VarInsnNode(ILOAD, layout.count));
        begin.add(new VarInsnNode(ALOAD, local));
        begin.add(call("count", "(I" + SEL + ")I"));
        begin.add(new VarInsnNode(ISTORE, layout.count));
        code.insertBefore(ops.get(start), begin);
        var done = new LabelNode();
        var advance = new LabelNode();
        code.insertBefore(ops.get(step), advance);
        if (split) {
            var seek = new LabelNode();
            var ready = new LabelNode();
            var point = new InsnList();
            point.add(new VarInsnNode(ALOAD, local));
            point.add(call("first", "(" + SEL + ")" + POS));
            point.add(new InsnNode(DUP));
            point.add(new JumpInsnNode(IFNULL, seek));
            point.add(new VarInsnNode(ASTORE, 10));
            point.add(new JumpInsnNode(GOTO, ready));
            point.add(seek);
            point.add(new InsnNode(POP));
            code.insertBefore(ops.get(radius - 4), point);
            code.insertBefore(ops.get(water + 2), ready);
        }
        for (var item : entries.entrySet()) {
            code.insertBefore(ops.get(item.getKey()), choice(local, layout, item.getValue(), done, advance));
        }
        // 只有各自序列的失败边进入末项。成功跳转及自然落入的路径都不得再次选种。
        if (!misses.isEmpty()) {
            var end = new InsnList();
            end.add(new JumpInsnNode(GOTO, done));
            for (var item : misses.entrySet()) {
                var entry = new LabelNode();
                item.getKey().label = entry;
                end.add(entry);
                end.add(choice(local, layout, item.getValue(), done, advance));
                end.add(new JumpInsnNode(GOTO, done));
            }
            code.insert(ops.get(join - 1), end);
        }
        code.insertBefore(ops.get(join), done);
        var skip = new LabelNode();
        var guard = new InsnList();
        guard.add(new VarInsnNode(ALOAD, local));
        guard.add(new VarInsnNode(ALOAD, slot));
        guard.add(call("allowLife", "(" + SEL + MOB + ")Z"));
        guard.add(new JumpInsnNode(IFEQ, skip));
        code.insertBefore(ops.get(lifeStart), guard);
        code.insert(ops.get(life), skip);
        return true;
    }

    private static InsnList choice(int local, Layout layout, int index, LabelNode done, LabelNode advance) {
        var code = new InsnList();
        var next = new LabelNode();
        code.add(new VarInsnNode(ALOAD, local));
        if (layout.staffCount > 0) code.add(new VarInsnNode(ALOAD, 10));
        else if (layout.counter == 11) {
            code.add(new VarInsnNode(ALOAD, 2));
            code.add(call("origin", "(" + MOB + ")" + POS));
        } else code.add(new InsnNode(ACONST_NULL));
        code.add(new IntInsnNode(BIPUSH, index));
        code.add(call("choose", "(" + SEL + POS + "I)Z"));
        code.add(new JumpInsnNode(IFEQ, next));
        code.add(new VarInsnNode(ALOAD, local));
        code.add(call("entity", "(" + SEL + ")" + MOB));
        code.add(new TypeInsnNode(CHECKCAST, ALLY + layout.base));
        code.add(new VarInsnNode(ASTORE, layout.entity));
        code.add(new VarInsnNode(ALOAD, layout.entity));
        code.add(new JumpInsnNode(IFNULL, advance));
        code.add(new JumpInsnNode(GOTO, done));
        code.add(next);
        return code;
    }

    private static MethodInsnNode call(String name, String desc) {
        return new MethodInsnNode(INVOKESTATIC, HOOK, name, desc, false);
    }

    private static boolean var(AbstractInsnNode op, int opcode, int slot) {
        return op instanceof VarInsnNode v && v.getOpcode() == opcode && v.var == slot;
    }

    private static boolean goesTo(AbstractInsnNode op, AbstractInsnNode expected) {
        return op instanceof JumpInsnNode jump && jump.getOpcode() == GOTO && first(jump.label) == expected;
    }

    private static AbstractInsnNode first(AbstractInsnNode op) {
        while (op != null && op.getOpcode() < 0) op = op.getNext();
        return op;
    }
}
