package com.tsfdl.cryptlibrary.mixin;

import com.tsfdl.cryptlibrary.PrisonerMiningPatch;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class CryptMixinPlugin implements IMixinConfigPlugin {
    private static final String CASTER = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String SPELL = "com/Polarice3/Goety/api/magic/ISpell";
    private static final String LIB = "com/tsfdl/cryptlibrary/";
    private String fixVersion;

    @Override public void onLoad(String mixinPackage) {
        var fix = LoadingModList.get().getModFileById("revelationfix");
        if (fix == null) return;
        fixVersion = fix.getMods().stream().filter(mod -> mod.getModId().equals("revelationfix"))
                .map(mod -> mod.getVersion().toString()).findFirst().orElse("unknown");
        if (!fixVersion.equals("4.9")) {
            LogUtils.getLogger().warn("Crypt Library: disabling four wand cast hooks for RevelationFix {}", fixVersion);
        }
    }

    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (mixin.endsWith(".WandCastMixin")) return fixVersion == null;
        if (mixin.endsWith(".RevelationCastMixin")) return "4.9".equals(fixVersion);
        return true;
    }

    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".PrisonerMiningMixin")) {
            PrisonerMiningPatch.apply(node);
        } else if (mixin.endsWith(".MinionSummonMixin")) {
            // Vex and Scorch skip buffSummon. No Forge callback carries the spell here;
            // patch the shared interface default once, before its own conditional logic.
            for (MethodNode method : node.methods) {
                if (!method.name.equals("SummonSap") || !method.desc.equals("(" + CASTER + CASTER + ")V")
                        || (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0
                        || method.instructions.size() == 0) continue;
                var code = new InsnList();
                for (int slot = 0; slot <= 2; slot++) code.add(new VarInsnNode(Opcodes.ALOAD, slot));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, LIB + "WandSummonEvent", "onMinionSummon",
                        "(L" + SPELL + ";" + CASTER + CASTER + ")V", false));
                method.instructions.insert(code);
                method.maxStack = Math.max(method.maxStack, 3);
                return;
            }
            LogUtils.getLogger().warn("Crypt Library: missing SummonSap default on {}, retaining original", node.name);
        } else if (mixin.endsWith(".SpellInterfaceMixin")) {
            var code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new VarInsnNode(Opcodes.ALOAD, 1));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, LIB + "CryptSpellAttributes", "resolveCastingSpeed",
                    "(DL" + SPELL + ";" + CASTER + ")D", false));
            insert(node, "castDuration", "(" + CASTER + STACK + ")I", Opcodes.INVOKESTATIC,
                    "com/Polarice3/Goety/init/ModAttributes", "getCastingSpeed", "(" + CASTER + ")D", code, 2);
        } else if (mixin.endsWith(".WandConditionMixin")) {
            var code = new InsnList();
            for (int slot = 1; slot <= 3; slot++) code.add(new VarInsnNode(Opcodes.ALOAD, slot));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, LIB + "WandConditionEvent", "afterNativeCondition",
                    "(Z" + CASTER + STACK + "L" + SPELL + ";)Z", false));
            insert(node, "cannotCast", "(" + CASTER + STACK + "L" + SPELL + ";)Z", Opcodes.INVOKEINTERFACE,
                    SPELL, "conditionsMet", "(Lnet/minecraft/server/level/ServerLevel;" + CASTER + ")Z", code, 3);
        }
    }

    // Mixin 0.8.5 cannot inject normally into these Goety interface defaults.
    private static void insert(ClassNode node, String method, String methodDesc, int opcode, String owner,
                               String call, String callDesc, InsnList patch, int extraStack) {
        for (MethodNode candidate : node.methods) {
            if (!candidate.name.equals(method) || !candidate.desc.equals(methodDesc)) continue;
            List<MethodInsnNode> hits = new ArrayList<>();
            for (var instruction : candidate.instructions) {
                if (instruction instanceof MethodInsnNode invocation && invocation.getOpcode() == opcode
                        && invocation.owner.equals(owner) && invocation.name.equals(call)
                        && invocation.desc.equals(callDesc)) hits.add(invocation);
            }
            if (hits.size() == 1) {
                candidate.instructions.insert(hits.get(0), patch);
                candidate.maxStack += extraStack;
                return;
            }
        }
        LogUtils.getLogger().warn("Crypt Library: expected one {} call in {}.{}, retaining original", call, node.name, method);
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> other) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
