package com.tsfdl.cryptlibrary.coremod.patch;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;

import java.util.Arrays;
import java.util.List;

import static org.objectweb.asm.Opcodes.*;

/**
 * Goety 2.5.62.3 的狩猎、猛击、黏泞和小兽选种是连续的条件跳转。Forge 事件只看得到选完的实体，
 * 在构造器或 typeStaff 返回处接入也会漏掉天气、群系等短路路径。
 * 先核对整个循环，再在各条件开始前分流，保留原生初始化、强化和入世界流程。
 */
public final class DirectSpellPatch {
    private DirectSpellPatch() {}

    private static final String GOETY = "com/Polarice3/Goety/";
    private static final String HOOK = "com/tsfdl/cryptlibrary/common/spell/summon/variant/DirectSelection";
    private static final String SELECTION = "L" + HOOK + ";";
    private static final String SUMMONED = GOETY + "common/entities/ally/Summoned";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String WORLD = "Lnet/minecraft/world/level/Level;";
    private static final String LEVEL = "Lnet/minecraft/server/level/ServerLevel;";
    private static final String CASTER = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String ARGS = LEVEL + CASTER + STACK;
    private static final String SCHOOL = GOETY + "api/magic/SpellType";
    private static final List<String> ORDER = List.of("NECROMANCY", "STORM", "WIND", "ABYSS", "FROST", "NETHER");

    public static void apply(ClassNode node) {
        var methods = node.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0 && m.name.equals("SpellResult")
                && m.desc.equals("(" + ARGS + "L" + GOETY + "common/magic/SpellStat;)V")).toList();
        if (methods.size() != 1 || !patch(node.name, methods.get(0))) {
            LogUtils.getLogger().warn("Crypt Library: unfamiliar {} selection, retaining original", node.name);
            return;
        }
        // 标记与分支一起生效，定位失败时不允许提前变更名额或资格。
        node.interfaces.add(HOOK + "$Installed");
    }

    private static boolean patch(String owner, MethodNode method) {
        boolean slime = owner.endsWith("/SlimySpell");
        boolean small = owner.endsWith("/MinistrousSpell");
        String entity = slime ? GOETY + "common/entities/ally/SlimeServant" : SUMMONED;
        var code = method.instructions;
        var ops = Arrays.stream(code.toArray()).filter(i -> i.getOpcode() >= 0).toList();
        int loop = -1, radius = -1, water = -1, life = -1, increment = -1;
        for (int i = 0; i < ops.size(); i++) {
            var op = ops.get(i);
            if (op instanceof IincInsnNode step && step.var == 8 && step.incr == 1) {
                if (increment >= 0) return false;
                increment = i;
            }
            if (op.getOpcode() == IF_ICMPGE && i >= 4 && slot(ops.get(i - 2), ILOAD, 8)
                    && slot(ops.get(i - 1), ILOAD, 7) && slot(ops.get(i - 3), ISTORE, 8)
                    && ops.get(i - 4).getOpcode() == ICONST_0) {
                if (loop >= 0) return false;
                loop = i - 4;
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
            if (call(op, INVOKEVIRTUAL, entity, "setLimitedLife", "(I)V")) {
                if (life >= 0) return false;
                life = i;
            }
        }
        if (loop < 0 || radius < loop + 6 || life <= radius + 6
                || increment <= life || increment + 1 >= ops.size()
                || !(ops.get(increment + 1) instanceof JumpInsnNode back) || back.getOpcode() != GOTO
                || executable(back.label) != ops.get(loop + 2)
                || !slot(ops.get(radius - 4), ALOAD, 2)
                || !slot(ops.get(radius - 2), ALOAD, 9) || !slot(ops.get(radius - 1), ALOAD, 1)
                || !slot(ops.get(radius + 1), ASTORE, 10)
                || !slot(ops.get(life - 5), ALOAD, 9)
                || !slot(ops.get(life - 4), ALOAD, 1)
                || !call(ops.get(life - 3), INVOKESTATIC, GOETY + "utils/MobUtil", "getSummonLifespan", "(" + WORLD + ")I")
                || !slot(ops.get(life - 2), ILOAD, 6) || ops.get(life - 1).getOpcode() != IMUL) return false;

        Branches branches;
        if (small) {
            if (water != -1) return false;
            branches = ministrous(ops, owner, radius);
        } else {
            if (water <= radius || life <= water + 6 || !slot(ops.get(radius - 5), ASTORE, 9)
                    || !slot(ops.get(water + 1), ASTORE, 10)) return false;
            branches = slime ? slimy(ops, owner, water + 2)
                    : owner.endsWith("/MaulingSpell") ? mauling(ops, owner, water + 2) : hunting(ops, owner);
            if (branches == null || branches.starts[0] != ops.get(water + 2)) return false;
        }
        if (branches == null) return false;
        var join = branches.misses.get(0).label;
        int init = small ? radius + 2 : ops.indexOf(executable(join));
        if (init < 0 || init + 2 >= life || !slot(ops.get(init), ALOAD, 9) || !slot(ops.get(init + 1), ALOAD, 2)
                || !call(ops.get(init + 2), INVOKEVIRTUAL, entity, "setTrueOwner", "(" + CASTER + ")V")) return false;

        int local = method.maxLocals++;
        method.maxStack = Math.max(method.maxStack, 4);
        var begin = new InsnList();
        for (int slot : new int[]{1, 2, 3, 0}) begin.add(new VarInsnNode(ALOAD, slot));
        begin.add(hook("begin", "(" + ARGS + "L" + GOETY + "api/magic/ISpell;)" + SELECTION));
        begin.add(new VarInsnNode(ASTORE, local));
        begin.add(new VarInsnNode(ILOAD, 7));
        begin.add(new VarInsnNode(ALOAD, local));
        begin.add(hook("count", "(I" + SELECTION + ")I"));
        begin.add(new VarInsnNode(ISTORE, 7));
        code.insertBefore(ops.get(loop), begin);

        if (!small) {
            // 仅首只复用资格阶段的坐标，跳过两次找点。之后逐只照常执行。
            var ready = new LabelNode();
            var calculate = new LabelNode();
            var first = new InsnList();
            first.add(new VarInsnNode(ALOAD, local));
            first.add(hook("first", "(" + SELECTION + ")" + POS));
            first.add(new InsnNode(DUP));
            first.add(new JumpInsnNode(IFNULL, calculate));
            first.add(new VarInsnNode(ASTORE, 10));
            first.add(new JumpInsnNode(GOTO, ready));
            first.add(calculate);
            first.add(new InsnNode(POP));
            code.insertBefore(ops.get(radius - 4), first);
            code.insertBefore(branches.starts[0], ready);
        }
        // 工厂没有产生有效仆从时跳至原生循环递增处，既不改选也不把空值传给初始化。
        var advance = new LabelNode();
        code.insertBefore(ops.get(increment), advance);
        for (int i = 0; i < branches.starts.length; i++) {
            // 黏泞在 specialStaffs 之前只试整批特殊表，普通表分别插入两条互斥路线。
            int index = slime && i < 4 ? i - 1 : i;
            code.insertBefore(branches.starts[i], choice(local, index, join, advance, small, slime));
        }

        // 成功分支直接落到汇合点。仅将各自路线的末项失败边转入 LAST。
        var fallback = new InsnList();
        fallback.add(new JumpInsnNode(GOTO, join));
        if (slime) {
            var staffLast = new LabelNode();
            branches.staffMiss.label = staffLast;
            fallback.add(staffLast);
            fallback.add(choice(local, 3, join, advance, false, true));
            fallback.add(new JumpInsnNode(GOTO, join));
        }
        var last = new LabelNode();
        for (var miss : branches.misses) miss.label = last;
        fallback.add(last);
        fallback.add(choice(local, branches.starts.length, join, advance, small, slime));
        code.insertBefore(join, fallback);

        var skip = new LabelNode();
        var guard = new InsnList();
        guard.add(new VarInsnNode(ALOAD, local));
        guard.add(new VarInsnNode(ALOAD, 9));
        guard.add(hook("giveLifespan", "(" + SELECTION + "L" + SUMMONED + ";)Z"));
        guard.add(new JumpInsnNode(IFEQ, skip));
        code.insertBefore(ops.get(life - 5), guard);
        code.insert(ops.get(life), skip);
        return true;
    }

    private record Branches(AbstractInsnNode[] starts, List<JumpInsnNode> misses, JumpInsnNode staffMiss) {
        Branches(AbstractInsnNode[] starts, List<JumpInsnNode> misses) {
            this(starts, misses, null);
        }
    }

    /** 小兽在选种后才调用 SummonRadius。铜与红石均未命中才选默认石料。 */
    private static Branches ministrous(List<AbstractInsnNode> ops, String owner, int radius) {
        int storm = unique(ops, owner, "typeStaff", "(" + STACK + "L" + SCHOOL + ";)Z");
        int geo = unique(ops, owner, "GeoPower", "(" + CASTER + ")Z");
        if (storm < 4 || geo < storm + 4 || radius <= geo + 5 || !slot(ops.get(storm - 4), ASTORE, 9)
                || !slot(ops.get(storm - 3), ALOAD, 0) || !slot(ops.get(storm - 2), ALOAD, 3)
                || !school(ops.get(storm - 1), "STORM")
                || !(ops.get(storm + 1) instanceof JumpInsnNode copper) || copper.getOpcode() != IFEQ
                || executable(copper.label) != ops.get(geo - 2) || !slot(ops.get(geo - 2), ALOAD, 0)
                || !slot(ops.get(geo - 1), ALOAD, 2)
                || !(ops.get(geo + 1) instanceof JumpInsnNode redstone) || redstone.getOpcode() != IFEQ
                || executable(redstone.label) != ops.get(radius - 4) || !slot(ops.get(radius - 5), ASTORE, 9)
                || !(ops.get(geo - 3) instanceof JumpInsnNode success) || success.getOpcode() != GOTO
                || success.label != redstone.label) return null;
        return new Branches(new AbstractInsnNode[]{ops.get(storm - 3), ops.get(geo - 2)}, List.of(redstone));
    }

    private static Branches slimy(List<AbstractInsnNode> ops, String owner, int start) {
        var starts = new AbstractInsnNode[7];
        starts[0] = ops.get(start);
        if (start + 4 >= ops.size() || !slot(ops.get(start), ALOAD, 0) || !slot(ops.get(start + 1), ALOAD, 3)
                || !call(ops.get(start + 2), INVOKEVIRTUAL, owner, "specialStaffs", "(" + STACK + ")Z")
                || !(ops.get(start + 3) instanceof JumpInsnNode route) || route.getOpcode() != IFEQ) return null;
        String[] names = {"ABYSS", "NECROMANCY", "NETHER"};
        String[] types = {"TropicalSlimeServant", "CryptSlimeServant", "MagmaCubeServant",
                "TropicalSlimeServant", "MagmaCubeServant", "CryptSlimeServant"};
        starts[1] = ops.get(start + 4);
        starts[4] = executable(route.label);
        int branch = 0;
        JumpInsnNode staff = null;
        LabelNode join = null;
        for (int i = start + 4; i < ops.size(); i++) {
            if (!(ops.get(i) instanceof TypeInsnNode creation) || creation.getOpcode() != NEW) continue;
            if (branch >= 6 || !creation.desc.equals(GOETY + "common/entities/ally/" + types[branch])
                    || !(ops.get(i - 1) instanceof JumpInsnNode miss) || miss.getOpcode() != (branch == 4 ? IF_ACMPNE : IFEQ)
                    || i + 8 >= ops.size() || !slot(ops.get(i + 7), ASTORE, 9)) return null;
            if (branch < 3 && (starts[branch + 1] != ops.get(i - 5)
                    || !slot(ops.get(i - 5), ALOAD, 0) || !slot(ops.get(i - 4), ALOAD, 3)
                    || !school(ops.get(i - 3), names[branch])
                    || !call(ops.get(i - 2), INVOKEVIRTUAL, owner, "typeStaff", "(" + STACK + "L" + SCHOOL + ";)Z"))) return null;
            if (branch == 5) {
                if (staff == null || miss.label != join || staff.label != join || executable(join) != ops.get(i + 8)
                        || !call(ops.get(i - 2), INVOKESTATIC, GOETY + "utils/BlockFinder", "findStructure",
                        "(" + LEVEL + POS + "Lnet/minecraft/tags/TagKey;)Z")) return null;
                return new Branches(starts, List.of(miss), staff);
            }
            if (!(ops.get(i + 8) instanceof JumpInsnNode success) || success.getOpcode() != GOTO
                    || join != null && success.label != join || i + 9 >= ops.size()) return null;
            join = success.label;
            if (branch == 2) {
                if (starts[4] != ops.get(i + 9)) return null;
                staff = miss;
            } else {
                if (executable(miss.label) != ops.get(i + 9)) return null;
                starts[branch + 2] = executable(miss.label);
            }
            branch++;
        }
        return null;
    }

    private static boolean school(AbstractInsnNode op, String name) {
        return op instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                && SCHOOL.equals(field.owner) && name.equals(field.name);
    }

    private static int unique(List<AbstractInsnNode> ops, String owner, String name, String desc) {
        int result = -1;
        for (int i = 0; i < ops.size(); i++) {
            if (!call(ops.get(i), INVOKEVIRTUAL, owner, name, desc)) continue;
            if (result != -1) return -1;
            result = i;
        }
        return result;
    }

    private static Branches hunting(List<AbstractInsnNode> ops, String owner) {
        int branch = 0;
        var starts = new AbstractInsnNode[ORDER.size()];
        var failures = new JumpInsnNode[ORDER.size()];
        for (int i = 0; i < ops.size(); i++) {
            var op = ops.get(i);
            if (!call(op, INVOKEVIRTUAL, owner, "typeStaff", "(" + STACK + "L" + SCHOOL + ";)Z")) continue;
            if (branch >= ORDER.size() || i < 3 || i + 1 >= ops.size()
                    || !(ops.get(i - 1) instanceof FieldInsnNode field) || field.getOpcode() != GETSTATIC
                    || !SCHOOL.equals(field.owner) || !ORDER.get(branch).equals(field.name)
                    || !slot(ops.get(i - 3), ALOAD, 0) || !slot(ops.get(i - 2), ALOAD, 3)
                    || !(ops.get(i + 1) instanceof JumpInsnNode fail) || fail.getOpcode() != IFEQ) return null;
            starts[branch] = branch == 0 ? ops.get(i - 3) : executable(failures[branch - 1].label);
            if (starts[branch] == null || ops.indexOf(starts[branch]) > i - 3
                    || ops.indexOf(executable(fail.label)) <= i) return null;
            failures[branch++] = fail;
        }
        return branch == ORDER.size() ? new Branches(starts, List.of(failures[branch - 1])) : null;
    }

    /** 三种替换产物各有一条成功跳转。洞穴熊只修改原熊状态，不能靠实体类型判断成功。 */
    private static Branches mauling(List<AbstractInsnNode> ops, String owner, int start) {
        String ally = GOETY + "common/entities/ally/";
        String bear = ally + "BearServant";
        String[] schools = {"NETHER", "ABYSS", "FROST"};
        String[] variants = {"HoglinServant", "Gnasher", "BearServant"};
        int[] failOpcodes = {IF_ACMPNE, IFEQ, IFEQ};
        var starts = new AbstractInsnNode[4];
        starts[0] = ops.get(start);
        LabelNode join = null;
        int branch = 0;
        int tests = 0;
        int cave = -1;
        for (int i = start; i < ops.size(); i++) {
            var op = ops.get(i);
            if (call(op, INVOKEVIRTUAL, owner, "typeStaff", "(" + STACK + "L" + SCHOOL + ";)Z")) {
                if (branch >= 3 || tests != branch || !(ops.get(i - 1) instanceof FieldInsnNode school)
                        || school.getOpcode() != GETSTATIC || !school.owner.equals(SCHOOL)
                        || !school.name.equals(schools[branch]) || !slot(ops.get(i - 2), ALOAD, 3)
                        || !slot(ops.get(i - 3), ALOAD, 0)) return null;
                tests++;
            }
            if (call(op, INVOKEVIRTUAL, bear, "setBearCave", "()V")) {
                if (cave >= 0) return null;
                cave = i;
            }
            if (!(op instanceof TypeInsnNode creation) || op.getOpcode() != NEW) continue;
            if (branch >= 3 || tests != branch + 1 || !creation.desc.equals(ally + variants[branch])
                    || !(ops.get(i - 1) instanceof JumpInsnNode fail) || fail.getOpcode() != failOpcodes[branch]
                    || i + 9 >= ops.size() || !slot(ops.get(i + 7), ASTORE, 9)
                    || !(ops.get(i + 8) instanceof JumpInsnNode success) || success.getOpcode() != GOTO
                    || join != null && join != success.label || executable(fail.label) != ops.get(i + 9)) return null;
            join = success.label;
            starts[++branch] = executable(fail.label);
        }
        if (branch != 3 || cave < 15 || cave + 1 >= ops.size() || executable(join) != ops.get(cave + 1)
                || starts[3] != ops.get(cave - 15) || !slot(starts[3], ALOAD, 10)
                || !(ops.get(cave - 12) instanceof JumpInsnNode high) || high.getOpcode() != IF_ICMPGT
                || !(ops.get(cave - 8) instanceof JumpInsnNode sky) || sky.getOpcode() != IFNE
                || !(ops.get(cave - 6) instanceof TypeInsnNode check) || check.getOpcode() != INSTANCEOF
                || !check.desc.equals(bear) || !(ops.get(cave - 5) instanceof JumpInsnNode other)
                || other.getOpcode() != IFEQ || high.label != join || sky.label != join || other.label != join) return null;
        return new Branches(starts, List.of(high, sky, other));
    }

    private static InsnList choice(int local, int position, LabelNode join, LabelNode advance,
                                   boolean small, boolean slime) {
        var next = new LabelNode();
        var code = new InsnList();
        code.add(new VarInsnNode(ALOAD, local));
        if (small) code.add(new InsnNode(ACONST_NULL));
        else code.add(new VarInsnNode(ALOAD, 10));
        code.add(new IntInsnNode(BIPUSH, position));
        code.add(hook("choose", "(" + SELECTION + POS + "I)Z"));
        code.add(new JumpInsnNode(IFEQ, next));
        code.add(new VarInsnNode(ALOAD, local));
        code.add(hook("selected", "(" + SELECTION + ")L" + SUMMONED + ";"));
        if (slime) code.add(new TypeInsnNode(CHECKCAST, GOETY + "common/entities/ally/SlimeServant"));
        code.add(new VarInsnNode(ASTORE, 9));
        code.add(new VarInsnNode(ALOAD, 9));
        code.add(new JumpInsnNode(IFNULL, advance));
        code.add(new JumpInsnNode(GOTO, join));
        code.add(next);
        return code;
    }

    private static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(INVOKESTATIC, HOOK, name, desc, false);
    }

    private static AbstractInsnNode executable(AbstractInsnNode node) {
        while (node != null && node.getOpcode() < 0) node = node.getNext();
        return node;
    }

    private static boolean slot(AbstractInsnNode op, int opcode, int index) {
        return op instanceof VarInsnNode var && op.getOpcode() == opcode && var.var == index;
    }

    private static boolean call(AbstractInsnNode op, int opcode, String owner, String name, String desc) {
        return op instanceof MethodInsnNode call && call.getOpcode() == opcode && call.owner.equals(owner)
                && call.name.equals(name) && call.desc.equals(desc);
    }
}
