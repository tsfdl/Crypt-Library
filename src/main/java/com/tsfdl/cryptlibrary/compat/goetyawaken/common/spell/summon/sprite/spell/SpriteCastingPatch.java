package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.util.Annotations;

import static org.objectweb.asm.Opcodes.*;

/**
 * 觉醒在轻灵 HEAD 先决定是否接管。仅处理其合并后的处理器，独立特殊表命中时直接返回处理器，
 * 不取消原法术。原生风暴放行保持不变，七个内置流派都失败才试扩展。
 */
public final class SpriteCastingPatch {
    private SpriteCastingPatch() {}

    private static final String SOURCE = "com.k1sak1.goetyawaken.mixin.SpriteSpellMixin";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String ARGS = "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;" + STACK;
    private static final String DESC = "(" + ARGS + "Lcom/Polarice3/Goety/common/magic/SpellStat;"
            + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    public static boolean apply(ClassNode node) {
        var matches = node.methods.stream().filter(m -> m.desc.equals(DESC) && (m.access & ACC_STATIC) == 0
                && m.name.contains("injectCustomSpriteSummon") && fromAwaken(m)).toList();
        // 仅在觉醒已安装时执行。找不到来源明确的处理器时不能启用独立特殊表。
        if (matches.size() != 1 || !patch(node, matches.get(0))) {
            LogUtils.getLogger().warn("Crypt Library: unfamiliar Awaken sprite handler, retaining original selection");
            return false;
        }
        return true;
    }

    private static boolean fromAwaken(MethodNode method) {
        var merged = Annotations.get(method.visibleAnnotations,
                "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;");
        return merged != null && SOURCE.equals(Annotations.getValue(merged, "mixin"));
    }

    private static boolean patch(ClassNode node, MethodNode handler) {
        MethodInsnNode target = null;
        for (var op : handler.instructions) {
            if (!(op instanceof MethodInsnNode call) || !call.owner.equals(node.name)
                    || !call.desc.equals("(" + STACK + ")I") || !call.name.contains("getVariantByStaff")) continue;
            if (target != null || node.methods.stream().noneMatch(m -> m.name.equals(call.name)
                    && m.desc.equals(call.desc) && fromAwaken(m))) return false;
            target = call;
        }
        if (target == null) return false;
        var original = new LabelNode();
        var guard = new InsnList();
        for (int slot : new int[]{1, 2, 3, 0}) guard.add(new VarInsnNode(ALOAD, slot));
        guard.add(new MethodInsnNode(INVOKESTATIC, "com/tsfdl/cryptlibrary/common/spell/casting/CastContext",
                "hasSpecial", "(" + ARGS + "Lcom/Polarice3/Goety/api/magic/ISpell;)Z", false));
        guard.add(new JumpInsnNode(IFEQ, original));
        guard.add(new InsnNode(RETURN));
        guard.add(original);
        handler.instructions.insert(guard);
        var extra = new InsnList();
        extra.add(new VarInsnNode(ALOAD, 3));
        extra.add(new MethodInsnNode(INVOKESTATIC,
                "com/tsfdl/cryptlibrary/compat/goetyawaken/common/spell/summon/sprite/spell/SpriteSchools",
                "select", "(I" + STACK + ")I", false));
        handler.instructions.insert(target, extra);
        handler.maxStack = Math.max(handler.maxStack, 4);
        return true;
    }
}
