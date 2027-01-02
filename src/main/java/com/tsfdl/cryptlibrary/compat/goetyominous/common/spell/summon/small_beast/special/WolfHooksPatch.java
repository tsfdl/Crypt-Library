package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.Arrays;
import java.util.List;
import static org.objectweb.asm.Opcodes.*;

/** 凶兆 3.1.4。只在原生资格之后选升级产物，换绑保留原生的主人、图腾资格和坐狼名额流程。 */
public final class WolfHooksPatch {
    private WolfHooksPatch() {}

    private static final String ROOT = "com/tsfdl/cryptlibrary/compat/goetyominous/common/spell/summon/small_beast/special/";
    private static final String SELECT = ROOT + "WargSelection";
    private static final String SLOTS = ROOT + "TotemSlots";
    private static final String RULE = "L" + SELECT + "$Rule;";
    private static final String LIVING = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String PLAYER = "Lnet/minecraft/world/entity/player/Player;";
    private static final String STATION = "Lcom/Polarice3/Goety/common/blocks/entities/TrainingBlockEntity;";
    private static final String WORLD = "Lnet/minecraft/server/level/ServerLevel;";
    private static final String HAND = "Lnet/minecraft/world/InteractionHand;";
    private static final String RESULT = "Lnet/minecraft/world/InteractionResult;";
    private static final String TOTEM = "com/qiuyue/goetyominous/common/blocks/entities/WolfTotemBlockEntity";
    private static final String WARG = "com/qiuyue/goetyominous/common/entities/ally/mobs/Warg";

    public static void apply(ClassNode node) {
        var upgrade = find(node, "tryTransformWarg", "(" + PLAYER + LIVING + "L" + TOTEM + ";" + HAND + ")Z");
        var link = find(node, "tryLinkToTotem", "(Lnet/minecraft/world/item/ItemStack;" + PLAYER + LIVING + HAND + ")" + RESULT);
        if (upgrade == null || !upgrade(upgrade)) LogUtils.getLogger().warn("Crypt Library: skipping unfamiliar warg upgrade");
        if (link == null || !link(link)) LogUtils.getLogger().warn("Crypt Library: skipping unfamiliar totem link");
    }

    private static MethodNode find(ClassNode node, String name, String desc) {
        var methods = node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)
                && (m.access & ACC_STATIC) != 0).toList();
        return methods.size() == 1 ? methods.get(0) : null;
    }

    private static boolean upgrade(MethodNode method) {
        var ops = instructions(method);
        int create = -1, register = -1, sound = -1, detach = -1, move = -1, add = -1;
        for (int i = 0; i < ops.size(); i++) {
            var op = ops.get(i);
            if (op instanceof FieldInsnNode f && f.name.equals("WARG") && f.getOpcode() == GETSTATIC) {
                if (create != -1) return false;
                create = i;
            }
            if (!(op instanceof MethodInsnNode call)) continue;
            if (call.name.equals("getTotem") && call.desc.equals("(" + LIVING + ")L" + TOTEM + ";")) detach = i;
            if (call.owner.equals(WARG) && call.desc.equals("(DDDFF)V")) move = i;
            if (call.owner.equals("net/minecraft/server/level/ServerLevel")
                    && call.desc.equals("(Lnet/minecraft/world/entity/Entity;)Z")) add = i;
            if (call.owner.equals("com/qiuyue/goetyominous/common/world/WargTotemData") && call.name.equals("register")
                    && call.desc.equals("(Ljava/util/UUID;Ljava/util/UUID;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;)V")) register = i;
            if (call.owner.equals(WARG) && call.desc.equals("(Lnet/minecraft/sounds/SoundEvent;FF)V")) sound = i;
        }
        if (create < 0 || detach <= create + 9 || move <= detach + 12 || add <= move || register <= add + 1
                || !slot(ops.get(detach - 1), ALOAD, 1) || !slot(ops.get(move - 11), ALOAD, 8)
                || ops.get(move - 12).getOpcode() != POP || ops.get(add + 1).getOpcode() != POP
                || !slot(ops.get(add - 1), ALOAD, 8) || sound <= register + 4 || sound + 3 >= ops.size()
                || !slot(ops.get(create + 3), ALOAD, 4)
                || !(ops.get(create + 4) instanceof MethodInsnNode factory)
                || !factory.owner.equals("net/minecraft/world/entity/EntityType")
                || !factory.desc.equals("(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;")
                || !(ops.get(create + 5) instanceof TypeInsnNode cast) || cast.getOpcode() != CHECKCAST || !cast.desc.equals(WARG)
                || !slot(ops.get(create + 6), ASTORE, 8) || !slot(ops.get(create + 7), ALOAD, 8)
                || ops.get(create + 8).getOpcode() != IFNONNULL
                || !slot(ops.get(register + 1), ALOAD, 1) || ops.get(register + 3).getOpcode() != ICONST_0
                || !slot(ops.get(sound + 1), ALOAD, 0) || !slot(ops.get(sound + 2), ALOAD, 3)
                || !(ops.get(sound + 3) instanceof MethodInsnNode swing) || !swing.desc.equals("(" + HAND + ")V")) return false;

        int rule = method.maxLocals++;
        var code = new InsnList();
        var original = new LabelNode();
        var ready = new LabelNode();
        for (int i : new int[]{0, 1, 2, 4}) code.add(new VarInsnNode(ALOAD, i));
        code.add(hook(SELECT, "select", "(" + PLAYER + LIVING + STATION + WORLD + ")" + RULE));
        code.add(new VarInsnNode(ASTORE, rule));
        code.add(new VarInsnNode(ALOAD, rule));
        code.add(new JumpInsnNode(IFNULL, original));
        code.add(new VarInsnNode(ALOAD, rule));
        code.add(new VarInsnNode(ALOAD, 4));
        code.add(new LdcInsnNode(Type.getObjectType(WARG)));
        code.add(new VarInsnNode(ALOAD, 2));
        code.add(new VarInsnNode(ALOAD, 0));
        code.add(hook(SELECT, "create", "(" + RULE + WORLD + "Ljava/lang/Class;" + STATION + PLAYER + ")" + LIVING));
        code.add(new JumpInsnNode(GOTO, ready));
        code.add(original);
        method.instructions.insertBefore(ops.get(create), code);
        method.instructions.insertBefore(cast, ready);
        // 原生未选中时完全保留原方法。仅注册产物延后处理旧狼。
        var keep = new LabelNode();
        var delay = new InsnList();
        delay.add(new VarInsnNode(ALOAD, rule));
        delay.add(new JumpInsnNode(IFNONNULL, keep));
        method.instructions.insertBefore(ops.get(detach - 1), delay);
        method.instructions.insertBefore(ops.get(move - 11), keep);
        var checked = new InsnList();
        for (int i : new int[]{rule, 1, 8, 2, 0, 4}) checked.add(new VarInsnNode(ALOAD, i));
        checked.add(hook(SELECT, "accepted", "(Z" + RULE + LIVING + LIVING + STATION + PLAYER + WORLD + ")Z"));
        var success = new LabelNode();
        checked.add(new JumpInsnNode(IFNE, success));
        checked.add(new InsnNode(ICONST_0));
        checked.add(new InsnNode(IRETURN));
        checked.add(success);
        method.instructions.insertBefore(ops.get(add + 1), checked);
        method.instructions.remove(ops.get(add + 1));
        var effect = new InsnList();
        var done = new LabelNode();
        for (int i : new int[]{rule, 4, 8}) effect.add(new VarInsnNode(ALOAD, i));
        effect.add(hook(SELECT, "effect", "(" + RULE + WORLD + LIVING + ")Z"));
        effect.add(new JumpInsnNode(IFNE, done));
        method.instructions.insertBefore(ops.get(register + 3), effect);
        method.instructions.insertBefore(ops.get(sound + 1), done);
        method.maxStack = Math.max(method.maxStack, 7);
        return true;
    }

    private static boolean link(MethodNode method) {
        var ops = instructions(method);
        int identity = -1, bind = -1, promotion = -1;
        for (int i = 0; i < ops.size(); i++) {
            if (ops.get(i) instanceof TypeInsnNode type && type.getOpcode() == INSTANCEOF && type.desc.equals(WARG)) {
                if (identity >= 0) return false;
                identity = i;
            }
            if (!(ops.get(i) instanceof MethodInsnNode call)) continue;
            if (call.owner.equals(TOTEM) && call.name.equals("addServant") && call.desc.equals("(" + LIVING + ")V")) bind = i;
            if (call.name.equals("isWargPromotionCandidate") && call.desc.equals("(" + LIVING + ")Z")) promotion = i;
        }
        if (identity < 1 || promotion <= identity + 2 || bind <= promotion || !slot(ops.get(identity - 1), ALOAD, 2)
                || !slot(ops.get(identity + 1), ISTORE, 8) || !slot(ops.get(bind - 2), ALOAD, 7)
                || !slot(ops.get(bind - 1), ALOAD, 2) || !slot(ops.get(promotion - 1), ALOAD, 2)) return false;
        // 此处原生只保存布尔值，后续不会把带标签的独立实体强转为 Warg。
        method.instructions.set(ops.get(identity), hook(SLOTS, "warg", "(" + LIVING + ")Z"));
        var check = new InsnList();
        var ok = new LabelNode();
        for (int i : new int[]{2, 7, 1}) check.add(new VarInsnNode(ALOAD, i));
        check.add(hook(SLOTS, "canLink", "(" + LIVING + STATION + PLAYER + ")Z"));
        check.add(new JumpInsnNode(IFNE, ok));
        check.add(hook(SLOTS, "fail", "()" + RESULT));
        check.add(new InsnNode(ARETURN));
        check.add(ok);
        method.instructions.insertBefore(ops.get(promotion - 1), check);
        var candidate = new InsnList();
        candidate.add(new VarInsnNode(ALOAD, 2));
        candidate.add(hook(SLOTS, "promotion", "(Z" + LIVING + ")Z"));
        method.instructions.insert(ops.get(promotion), candidate);
        var linked = new InsnList();
        for (int i : new int[]{2, 7, 1}) linked.add(new VarInsnNode(ALOAD, i));
        linked.add(hook(SLOTS, "linked", "(" + LIVING + STATION + PLAYER + ")V"));
        method.instructions.insert(ops.get(bind), linked);
        method.maxStack = Math.max(method.maxStack, 3);
        return true;
    }

    private static List<AbstractInsnNode> instructions(MethodNode method) {
        return Arrays.stream(method.instructions.toArray()).filter(i -> i.getOpcode() >= 0).toList();
    }

    private static boolean slot(AbstractInsnNode op, int opcode, int index) {
        return op instanceof VarInsnNode var && op.getOpcode() == opcode && var.var == index;
    }

    private static MethodInsnNode hook(String owner, String name, String desc) {
        return new MethodInsnNode(INVOKESTATIC, owner, name, desc, false);
    }
}
