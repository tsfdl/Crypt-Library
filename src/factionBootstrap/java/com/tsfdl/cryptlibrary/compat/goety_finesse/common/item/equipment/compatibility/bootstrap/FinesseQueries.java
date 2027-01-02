package com.tsfdl.cryptlibrary.compat.goety_finesse.common.item.equipment.compatibility.bootstrap;

import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * 巧思 1.17.5 在自己的 Mixin 中直接查杖，合并后回调名会变。加载时只改这六个静态调用的所有者，
 * 保留描述符、原包和其他附属判断，不依赖双方 Mixin 的优先级，也不改全局 WandUtil。
 */
public final class FinesseQueries implements ITransformer<ClassNode> {
    private static final String PREFIX = "com/goetyfocusrevert/mixin/";
    private static final String UTILITY = "com/Polarice3/Goety/utils/WandUtil";
    private static final String BRIDGE =
            "com/tsfdl/cryptlibrary/compat/goety_finesse/common/item/equipment/compatibility/FinesseFocus";
    private static final String LOOKUP = "(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;";
    private static final String PACKET = "(Ljava/util/function/Supplier;)V";
    private static final String GRAPHICS = "(Lnet/minecraft/client/gui/GuiGraphics;IIF";
    private static final String CALLBACK = "Lorg/spongepowered/asm/mixin/injection/callback/";

    private record Site(String method, String descriptor, String lookup) {}

    private static final Map<String, List<Site>> SITES = Map.of(
            PREFIX + "FocusRadialMenuScreenMixin", List.of(
                    new Site("goetyfocusrevert$renderOldWheel", GRAPHICS + CALLBACK + "CallbackInfo;)V", "findWand"),
                    new Site("goetyfocusrevert$draw", GRAPHICS + "Lnet/minecraft/world/entity/player/Player;)V", "findWand"),
                    new Site("goetyfocusrevert$draw", GRAPHICS + "Lnet/minecraft/world/entity/player/Player;)V", "findFocus")),
            PREFIX + "TotemFinderMixin", List.of(
                    new Site("goetyfocusrevert$storedBagCanOpenWheel",
                            "(Lnet/minecraft/world/entity/player/Player;" + CALLBACK + "CallbackInfoReturnable;)V", "findFocus")),
            PREFIX + "CAddFocusToInventoryPacketMixin", List.of(
                    new Site("lambda$goetyfocusrevert$legacyConsume$0", PACKET, "findFocus")),
            PREFIX + "CBagKeyPacketMixin", List.of(
                    new Site("lambda$goetyfocusrevert$openWandBag$3", PACKET, "findWand")));

    @Override
    public Set<Target> targets() {
        return SITES.keySet().stream().map(name -> Target.targetClass(name.replace('/', '.'))).collect(Collectors.toSet());
    }

    @Override
    public TransformerVoteResult castVote(ITransformerVotingContext context) {
        return context.doesClassExist() && !"computing_frames".equals(context.getReason())
                ? TransformerVoteResult.YES : TransformerVoteResult.NO;
    }

    @Override
    public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
        List<Site> sites = SITES.get(input.name);
        if (sites == null) return input;
        List<MethodInsnNode> changes = new ArrayList<>();
        for (Site site : sites) {
            MethodInsnNode match = null;
            for (var method : input.methods) {
                if (!site.method().equals(method.name) || !site.descriptor().equals(method.desc)) continue;
                for (var insn : method.instructions) {
                    if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                            && site.lookup().equals(call.name) && LOOKUP.equals(call.desc)
                            && (UTILITY.equals(call.owner) || BRIDGE.equals(call.owner))) {
                        if (match != null) return unchanged(input, site);
                        match = call;
                    }
                }
            }
            if (match == null) return unchanged(input, site);
            changes.add(match);
        }
        // 每个类先完整核对，再修改。重复经过转换时不再追加指令。
        changes.forEach(call -> call.owner = BRIDGE);
        return input;
    }

    private static ClassNode unchanged(ClassNode input, Site site) {
        System.getLogger("CryptLibrary/Finesse").log(System.Logger.Level.WARNING,
                "Missing or ambiguous wand lookup in {0}.{1}, leaving class unchanged", input.name, site);
        return input;
    }
}
