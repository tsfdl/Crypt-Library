package com.tsfdl.cryptlibrary.mixin;

import com.mojang.logging.LogUtils;
import com.tsfdl.cryptlibrary.coremod.patch.DirectSpellPatch;
import com.tsfdl.cryptlibrary.coremod.patch.SummonLoopPatch;
import com.tsfdl.cryptlibrary.coremod.patch.SummonLoopPatch.Layout;
import com.tsfdl.cryptlibrary.coremod.patch.SlimeBlockPatch;
import com.tsfdl.cryptlibrary.coremod.patch.UndeadEnvironmentPatch;
import com.tsfdl.cryptlibrary.coremod.patch.UndeadSpellPatch;
import com.tsfdl.cryptlibrary.coremod.patch.StationVariantPatch;
import com.tsfdl.cryptlibrary.coremod.patch.WraithVariantPatch;
import com.tsfdl.cryptlibrary.coremod.patch.PrisonerMiningPatch;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.util.Annotations;

public final class CryptMixinPlugin implements IMixinConfigPlugin {
    private static final String PRISONER_MIXIN =
            "com.tsfdl.cryptlibrary.mixin.common.entity.compatibility.PrisonerMiningMixin";
    private static final String SUMMON_MIXIN =
            "com.tsfdl.cryptlibrary.mixin.common.spell.summon.MinionSummonMixin";
    private static final String SUMMON_HOOKS =
            "com/tsfdl/cryptlibrary/common/spell/summon/SummonHooks";
    private static final String SPELL_MIXIN =
            "com.tsfdl.cryptlibrary.mixin.common.attribute.extension.SpellInterfaceMixin";
    private static final String SPELL_ATTRIBUTES =
            "com/tsfdl/cryptlibrary/common/attribute/extension/CryptSpellAttributes";
    private static final String CAST_MIXIN =
            "com.tsfdl.cryptlibrary.mixin.common.spell.casting.WandCastMixin";
    private static final String GHAST_MIXIN =
            "com.tsfdl.cryptlibrary.compat.revelationfix.mixin.common.spell.summon.RevelationGhastMixin";
    private static final String FIX_GHAST_MIXIN = "com.mega.revelationfix.mixin.gr.GhastSpellMixin";
    private static final String OPERATION = "com/llamalad7/mixinextras/injector/wrapoperation/Operation";
    private static final String LEVEL = "Lnet/minecraft/server/level/ServerLevel;";
    private boolean hasRevelationFix;
    private boolean supportsGhastSelection;
    private static final String FINESSE_PACKAGE = "com.tsfdl.cryptlibrary.compat.goety_finesse.mixin";
    private boolean supportsFinesse;
    private static final String CONDITION_MIXIN =
            "com.tsfdl.cryptlibrary.mixin.common.spell.casting.WandConditionMixin";
    private static final String CONDITION_EVENT =
            "com/tsfdl/cryptlibrary/api/spell/casting/WandConditionEvent";
    private static final String CASTER = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String SPELL = "com/Polarice3/Goety/api/magic/ISpell";
    private static final String WAND = "com/Polarice3/Goety/api/items/magic/IWand";
    private static final String SCHOOL = "Lcom/Polarice3/Goety/api/magic/SpellType;";
    private static final String WAND_REGISTRY =
            "com/tsfdl/cryptlibrary/common/item/equipment/compatibility/WandRegistry";
    private static final String ARGUMENTS = CASTER + STACK + "L" + SPELL + ";";
    private static final String CONDITION = "(Lnet/minecraft/server/level/ServerLevel;" + CASTER + ")Z";

    @Override
    public void onLoad(String mixinPackage) {
        if (FINESSE_PACKAGE.equals(mixinPackage)) {
            var file = LoadingModList.get().getModFileById("goety_finesse");
            supportsFinesse = file != null && file.getMods().stream().anyMatch(mod ->
                    "goety_finesse".equals(mod.getModId()) && "1.17.5".equals(mod.getVersion().toString()));
            if (file != null && !supportsFinesse) {
                LogUtils.getLogger().warn("Crypt Library: skipping unverified Goety Finesse wand hooks");
            }
            return;
        }
        // RevelationFix 4.9 在 Mixin 前替换四类 ISpell 调用。只切换这四个阶段，
        // 余额、条件和目标检查仍走 Goety，不能放宽原生注入的匹配次数。
        var fix = LoadingModList.get().getModFileById("revelationfix");
        hasRevelationFix = fix != null;
        if (fix == null) return;
        var version = fix.getMods().stream().filter(mod -> "revelationfix".equals(mod.getModId()))
                .map(mod -> mod.getVersion().toString()).findFirst().orElse("unknown");
        supportsGhastSelection = "4.9".equals(version);
        if (!supportsGhastSelection && "com.tsfdl.cryptlibrary.mixin".equals(mixinPackage)) {
            // 未核实版本可能已移除原生接点，沿用只执行法术、不发布四阶段事件的回退。
            LogUtils.getLogger().warn("Crypt Library: skipping four wand cast events for unverified RevelationFix {}", version);
        }
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (mixin.startsWith("com.tsfdl.cryptlibrary.compat.goetyominous.mixin.")) {
            return LoadingModList.get().getModFileById("goetyominous") != null;
        }
        if (mixin.startsWith("com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.")) {
            return LoadingModList.get().getModFileById("goetyawaken") != null;
        }
        if (mixin.startsWith(FINESSE_PACKAGE + ".")) return supportsFinesse;
        if (GHAST_MIXIN.equals(mixin)) return supportsGhastSelection;
        return !hasRevelationFix || !CAST_MIXIN.equals(mixin);
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.OwnedLifespanMixin".equals(mixin)) {
            String owned = "com/Polarice3/Goety/api/entities/IOwned";
            var patch = new InsnList();
            patch.add(new VarInsnNode(Opcodes.ALOAD, 0));
            patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "com/tsfdl/cryptlibrary/common/spell/summon/LifespanControl", "shouldTick", "(ZL" + owned + ";)Z", false));
            insertAfterUniqueCall(node, "ownedTick", "()V", Opcodes.INVOKEINTERFACE,
                    owned, "hasLifespan", "()Z", patch, 1);
        } else if ("com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.spider.spell.SpiderSpellMixin".equals(mixin)) {
            SummonLoopPatch.apply(node, new Layout(7, 8, 9, "spider/SpiderServant", List.of("SpiderServant",
                    "WebSpiderServant", "BoneSpiderServant", "IcySpiderServant", "CaveSpiderServant", "CrimsonSpiderServant",
                    "IcySpiderServant", "WebSpiderServant", "CaveSpiderServant", "BoneSpiderServant", "CrimsonSpiderServant"), 5));
        } else if ("com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.block_monster.spell.RedstoneSpellMixin".equals(mixin)) {
            SummonLoopPatch.apply(node, new Layout(9, 10, 11, "Summoned", List.of("GraveCube", "RedstoneCube"), 0));
        } else if ("com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.creeper.spell.CreeperSpellMixin".equals(mixin)) {
            SummonLoopPatch.apply(node, new Layout(7, 11, 15, "Summoned", List.of("StatueCreeper",
                    "PoisonousPotatoCreeperServant", "JITBZombieServant", "SpiderCreeder", "IceCreeperServant", "CreeperServant"), 0));
        } else if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.sprite.spell.SpriteSpellMixin".equals(mixin)) {
            if (LoadingModList.get().getModFileById("goetyawaken") == null
                    || com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteCastingPatch.apply(node)) {
                SummonLoopPatch.apply(node, new Layout(7, 8, 10, "SpriteMob", List.of("SpriteMob"), 0));
            }
        } else if (mixin.equals("com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.silverfish.spell.InfestationSpellMixin")
                || mixin.equals("com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.silverfish.spell.InfestationEggMixin")) {
            com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.silverfish.spell.EggPatch.apply(node);
        } else if (mixin.equals("com.tsfdl.cryptlibrary.compat.goetyawaken.mixin.common.spell.summon.sprite.spell.SpritesMixin")) {
            com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell.SpriteSavePatch.apply(node);
        } else if (mixin.equals("com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.small_beast.station.WolfTotemMixin")) {
            com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.station.WolfTotemPatch.apply(node);
        } else if (mixin.equals("com.tsfdl.cryptlibrary.compat.goetyominous.mixin.common.spell.summon.small_beast.special.WolfHooksMixin")) {
            com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.WolfHooksPatch.apply(node);
        } else if (PRISONER_MIXIN.equals(mixin)) {
            PrisonerMiningPatch.apply(node);
        } else if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.small_beast.spell.HuntingSpellMixin".equals(mixin)
                || "com.tsfdl.cryptlibrary.mixin.common.spell.summon.large_beast.spell.MaulingSpellMixin".equals(mixin)
                || "com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant.DirectSpellMixin".equals(mixin)) {
            DirectSpellPatch.apply(node);
        } else if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.slime.special.SlimeBlockMixin".equals(mixin)) {
            SlimeBlockPatch.apply(node);
        } else if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant.UndeadSpellMixin".equals(mixin)) {
            if (WraithVariantPatch.SPELL.equals(node.name)) WraithVariantPatch.applySpell(node);
            else UndeadSpellPatch.apply(node);
        } else if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.variant.UndeadEnvironmentMixin".equals(mixin)) {
            if (WraithVariantPatch.WRAITH.equals(node.name)) WraithVariantPatch.applyEnvironment(node);
            else UndeadEnvironmentPatch.apply(node);
        } else if ("com.tsfdl.cryptlibrary.mixin.common.spell.summon.station.StationVariantMixin".equals(mixin)) {
            StationVariantPatch.apply(node);
        } else if (SUMMON_MIXIN.equals(mixin)) {
            injectSummonSap(node);
        } else if (GHAST_MIXIN.equals(mixin)) {
            if (!injectGhastSelection(node)) {
                LogUtils.getLogger().warn("Crypt Library: missing or ambiguous RevelationFix 4.9 ghast hooks on {}, retaining SummonSap", node.name);
            }
        } else if (SPELL_MIXIN.equals(mixin)) {
            injectWandCheck(node, false);
            // 保留原生减半、乘法、取整及 RevelationFix 在返回前的时长修正。
            // 栈顶为 getCastingSpeed 的 double 倍率，追加当前法术和施法者，仍返回 double。
            var patch = new InsnList();
            patch.add(new VarInsnNode(Opcodes.ALOAD, 0));
            patch.add(new VarInsnNode(Opcodes.ALOAD, 1));
            patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SPELL_ATTRIBUTES, "resolveCastingSpeed",
                    "(DL" + SPELL + ";" + CASTER + ")D", false));
            insertAfterUniqueCall(node, "castDuration", "(" + CASTER + STACK + ")I", Opcodes.INVOKESTATIC,
                    "com/Polarice3/Goety/init/ModAttributes", "getCastingSpeed", "(" + CASTER + ")D", patch, 2);
        } else if (CONDITION_MIXIN.equals(mixin)) {
            injectWandCheck(node, true);
            // Goety 2.5.62.2 仅在这里保留纯条件结果，cannotCast 返回时已合并冷却。
            var patch = new InsnList();
            for (int slot = 1; slot <= 3; slot++) {
                patch.add(new VarInsnNode(Opcodes.ALOAD, slot));
            }
            patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CONDITION_EVENT, "afterNativeCondition",
                    "(Z" + ARGUMENTS + ")Z", false));
            insertAfterUniqueCall(node, "cannotCast", "(" + ARGUMENTS + ")Z", Opcodes.INVOKEINTERFACE,
                    SPELL, "conditionsMet", CONDITION, patch, 3);
            // 同一处唯一调用传入真实杖栈，返回值仍交给上面的条件事件。
            for (var method : node.methods) {
                if (!"cannotCast".equals(method.name) || !("(" + ARGUMENTS + ")Z").equals(method.desc)
                        || (method.access & Opcodes.ACC_STATIC) != 0) continue;
                var call = uniqueCall(method, Opcodes.INVOKEINTERFACE, SPELL, "conditionsMet", CONDITION);
                if (call == null) break;
                method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 2));
                method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "com/tsfdl/cryptlibrary/common/spell/summon/variant/SummonSelectionContext",
                        "check", "(L" + SPELL + ";" + LEVEL + CASTER + STACK + ")Z", false));
                break;
            }
        }
    }

    // 4.9 的 createGhast 在合并时已重命名。按来源、完整描述符及唯一调用定位，
    // 不猜生成名或局部变量槽位。原生事件看不到替换结果，两个接点必须一起生效。
    private static boolean injectGhastSelection(ClassNode node) {
        String resultDesc = "(" + LEVEL + CASTER + STACK + "Lcom/Polarice3/Goety/common/magic/SpellStat;)V";
        String wrapDesc = "(" + LEVEL + "Lnet/minecraft/world/entity/Entity;L" + OPERATION + ";)Z";
        MethodNode result = null;
        MethodNode wrapper = null;
        for (var method : node.methods) {
            if ((method.access & Opcodes.ACC_STATIC) != 0) continue;
            if ("SpellResult".equals(method.name) && resultDesc.equals(method.desc)) {
                if (result != null) return false;
                result = method;
            } else if (wrapDesc.equals(method.desc)) {
                // Mixin 0.8.5 未导出 transformer.meta 包，只读注解描述符。
                var merged = Annotations.get(method.visibleAnnotations,
                        "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;");
                if (!FIX_GHAST_MIXIN.equals(Annotations.getValue(merged, "mixin"))) continue;
                if (wrapper != null) return false;
                wrapper = method;
            }
        }
        if (result == null || wrapper == null) return false;
        String sapDesc = "(" + CASTER + CASTER + ")V";
        var start = uniqueCall(result, Opcodes.INVOKEVIRTUAL, node.name, "SummonSap", sapDesc);
        var replacement = uniqueCall(wrapper, Opcodes.INVOKEVIRTUAL, node.name, "SummonSap", sapDesc);
        var commit = uniqueCall(wrapper, Opcodes.INVOKEINTERFACE, OPERATION, "call", "([Ljava/lang/Object;)Ljava/lang/Object;");
        if (start == null || replacement == null || commit == null
                || wrapper.instructions.indexOf(replacement) >= wrapper.instructions.indexOf(commit)) return false;

        var begin = new InsnList();
        begin.add(new VarInsnNode(Opcodes.ALOAD, 0));
        begin.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/tsfdl/cryptlibrary/common/spell/casting/CastContext", "beginGhastSelection", "(L" + SPELL + ";)V", false));
        result.instructions.insertBefore(start, begin);
        result.maxStack++;

        // 栈上保留原 Operation 和参数数组，仅将数组引用副本与当前法术交给桥接。
        var finish = new InsnList();
        finish.add(new InsnNode(Opcodes.DUP));
        finish.add(new VarInsnNode(Opcodes.ALOAD, 0));
        finish.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/tsfdl/cryptlibrary/compat/revelationfix/common/spell/summon/RevelationGhastBridge",
                "beforeCall", "([Ljava/lang/Object;L" + SPELL + ";)V", false));
        wrapper.instructions.insertBefore(commit, finish);
        wrapper.maxStack += 2;
        return true;
    }

    private static MethodInsnNode uniqueCall(MethodNode method, int opcode, String owner, String name, String desc) {
        MethodInsnNode hit = null;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && call.getOpcode() == opcode
                    && owner.equals(call.owner) && name.equals(call.name) && desc.equals(call.desc)) {
                if (hit != null) return null;
                hit = call;
            }
        }
        return hit;
    }

    // 在 SummonSap 自身的召唤削弱条件之前通知。原生施法事件未提供该次召出的实体。
    private static void injectSummonSap(ClassNode node) {
        for (var method : node.methods) {
            if (!"SummonSap".equals(method.name) || !("(" + CASTER + CASTER + ")V").equals(method.desc)
                    || (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0
                    || method.instructions.size() == 0) continue;
            var patch = new InsnList();
            for (int slot = 0; slot <= 2; slot++) {
                patch.add(new VarInsnNode(Opcodes.ALOAD, slot));
            }
            patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SUMMON_HOOKS, "onSummonSap",
                    "(L" + SPELL + ";" + CASTER + CASTER + ")V", false));
            method.instructions.insert(patch);
            method.maxStack = Math.max(method.maxStack, 3);
            return;
        }
        LogUtils.getLogger().warn("Crypt Library: missing SummonSap default on {}, retaining original", node.name);
    }

    // Goety 2.5.62.2 的这两个接点位于接口内，没有 Forge 回调。复用接口标记 Mixin，
    // 只补 resolveFocus 的判型及 typeStaff 的原生末尾结果，保留启示录在方法头的提前成功。
    private static void injectWandCheck(ClassNode node, boolean focus) {
        String name = focus ? "resolveFocus" : "typeStaff";
        String desc = focus ? "(" + STACK + CASTER + ")" + STACK : "(" + STACK + SCHOOL + ")Z";
        for (var method : node.methods) {
            if (!method.name.equals(name) || !method.desc.equals(desc)
                    || ((method.access & Opcodes.ACC_STATIC) != 0) != focus) continue;
            var code = method.instructions;
            org.objectweb.asm.tree.AbstractInsnNode anchor = null;
            int count = 0;
            for (var insn : code) {
                if (focus && insn instanceof TypeInsnNode check && check.getOpcode() == Opcodes.INSTANCEOF
                        && WAND.equals(check.desc)) {
                    anchor = check;
                    count++;
                } else if (!focus && insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEINTERFACE
                        && "java/util/List".equals(call.owner) && "contains".equals(call.name)
                        && "(Ljava/lang/Object;)Z".equals(call.desc)) {
                    anchor = call;
                    count++;
                }
            }
            if (count != 1 || anchor == null) break;
            var patch = new InsnList();
            patch.add(new VarInsnNode(Opcodes.ALOAD, focus ? 0 : 1));
            if (focus) {
                patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WAND_REGISTRY, "acceptFocus",
                        "(Z" + STACK + ")Z", false));
                code.insert(anchor, patch);
            } else {
                // 非 IWand 在 contains 前就已短路。仅在汇合后补代理，不重复解析真实魔杖。
                InsnNode result = null;
                for (var next = anchor.getNext(); next != null; next = next.getNext()) {
                    if (next instanceof InsnNode ret && ret.getOpcode() == Opcodes.IRETURN) {
                        if (result != null) throw new IllegalStateException("Ambiguous ISpell.typeStaff return");
                        result = ret;
                    }
                }
                if (result == null) break;
                patch.add(new VarInsnNode(Opcodes.ALOAD, 2));
                patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WAND_REGISTRY, "matchesProxy",
                        "(Z" + STACK + SCHOOL + ")Z", false));
                code.insertBefore(result, patch);
            }
            method.maxStack += focus ? 1 : 2;
            return;
        }
        throw new IllegalStateException("Missing or ambiguous Goety 2.5.62.2 hook: " + node.name + "." + name + desc);
    }

    // 两个接口默认方法都只接受唯一匹配。若其他转换改变调用次数，保留原有指令。
    private static void insertAfterUniqueCall(ClassNode node, String name, String desc, int opcode,
                                              String owner, String callName, String callDesc,
                                              InsnList patch, int extraStack) {
        for (var method : node.methods) {
            if (!method.name.equals(name) || !method.desc.equals(desc)
                    || (method.access & Opcodes.ACC_STATIC) != 0) continue;

            MethodInsnNode hit = null;
            int count = 0;
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.getOpcode() == opcode
                        && owner.equals(call.owner) && callName.equals(call.name) && callDesc.equals(call.desc)) {
                    hit = call;
                    count++;
                }
            }
            if (count != 1) break;

            method.instructions.insert(hit, patch);
            method.maxStack += extraStack;
            return;
        }
        LogUtils.getLogger().warn("Crypt Library: expected one {}.{} call in {}.{}, retaining original",
                owner, callName, node.name, name);
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> other) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
