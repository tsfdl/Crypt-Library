package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.silverfish.spell;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import static org.objectweb.asm.Opcodes.*;

/** 只替换命中的 NEW 至构造器，后续强效、轨迹和孵化处理仍使用原方法。 */
public final class EggPatch {
    private EggPatch() {}

    private static final String HOOK = "com/tsfdl/cryptlibrary/compat/goetyawaken/common/spell/summon/silverfish/spell/EggSelection";
    private static final String ROOT = "com/k1sak1/goetyawaken/common/entities/";
    private static final String LIVING = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String EGG = "Lnet/minecraft/world/entity/projectile/ThrowableProjectile;";
    private static final String ARGS = "Lnet/minecraft/server/level/ServerLevel;" + LIVING + "Lnet/minecraft/world/phys/Vec3;Z";
    private static final String STAT = "Lcom/Polarice3/Goety/common/magic/SpellStat;";

    public static void apply(ClassNode node) {
        boolean shoot = node.name.endsWith("/InfestationSpell");
        String kind = node.name.endsWith("/SilverfishEggEntity") ? "Silverfish" : "Endermite";
        String name = shoot ? "shootEgg" : "spawn" + kind;
        String desc = shoot ? "(" + ARGS + "F" + STAT + ")V" : "()V";
        var methods = node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)
                && (m.access & ACC_STATIC) == 0).toList();
        if (methods.size() != 1 || !patch(methods.get(0), shoot, kind)) {
            LogUtils.getLogger().warn("Crypt Library: skipping unfamiliar egg construction {}", node.name);
        }
    }

    private static boolean patch(MethodNode method, boolean shoot, String kind) {
        var targets = new ArrayList<TypeInsnNode>();
        var ends = new ArrayList<MethodInsnNode>();
        String desc = "(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;" + (shoot ? LIVING : "") + ")V";
        for (var op : method.instructions) {
            if (op instanceof TypeInsnNode type && type.getOpcode() == NEW && type.desc.startsWith(ROOT)) targets.add(type);
            if (op instanceof MethodInsnNode call && call.getOpcode() == INVOKESPECIAL && call.name.equals("<init>")
                    && call.desc.equals(desc) && call.owner.startsWith(ROOT)) ends.add(call);
        }
        if (targets.size() != (shoot ? 2 : 1) || ends.size() != targets.size()) return false;
        for (int i = 0; i < targets.size(); i++) {
            String expected = ROOT + (shoot ? "projectiles/" + (i == 0 ? "Endermite" : "Silverfish") + "EggEntity"
                    : "ally/" + kind + "Servant");
            if (!targets.get(i).desc.equals(expected) || !ends.get(i).owner.equals(expected)) return false;
        }
        for (int i = 0; i < targets.size(); i++) {
            var start = targets.get(i);
            var original = new LabelNode();
            var done = new LabelNode();
            var code = new InsnList();
            if (shoot) {
                for (int slot : new int[]{1, 2, 3}) code.add(new VarInsnNode(ALOAD, slot));
                code.add(new VarInsnNode(ILOAD, 4));
                code.add(new VarInsnNode(ALOAD, 6));
            } else code.add(new VarInsnNode(ALOAD, 0));
            code.add(new LdcInsnNode(Type.getObjectType(start.desc)));
            code.add(new MethodInsnNode(INVOKESTATIC, HOOK, shoot ? "shoot" : "hatch",
                    "(" + (shoot ? ARGS + STAT : EGG) + "Ljava/lang/Class;)" + (shoot ? EGG : LIVING), false));
            code.add(new TypeInsnNode(CHECKCAST, start.desc));
            code.add(new InsnNode(DUP));
            code.add(new JumpInsnNode(IFNULL, original));
            code.add(new JumpInsnNode(GOTO, done));
            code.add(original);
            code.add(new InsnNode(POP));
            method.instructions.insertBefore(start, code);
            method.instructions.insert(ends.get(i), done);
        }
        method.maxStack = Math.max(method.maxStack, 6);
        return true;
    }
}
