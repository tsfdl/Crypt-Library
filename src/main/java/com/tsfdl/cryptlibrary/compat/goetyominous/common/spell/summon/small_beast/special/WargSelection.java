package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.small_beast.special.WargUpgrades.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** 规则只在本次升级的方法局部变量中暂存，未登记或未匹配时走原生创建。 */
public final class WargSelection {
    private WargSelection() {}

    public record Rule(EntityType<? extends LivingEntity> type, Predicate<Context> when,
                       BiConsumer<ServerLevel, LivingEntity> effect) {}
    private static final Map<ResourceLocation, Rule> PENDING = new TreeMap<>(ResourceLocation::compareNamespaced);
    private static volatile List<Rule> rules;

    public static synchronized void register(ResourceLocation id, EntityType<? extends LivingEntity> type,
                                             Predicate<Context> when, BiConsumer<ServerLevel, LivingEntity> effect) {
        if (rules != null) throw new IllegalStateException("Warg registration closed: " + id);
        var key = ForgeRegistries.ENTITY_TYPES.getKey(Objects.requireNonNull(type));
        if (key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != type) throw new IllegalArgumentException("Invalid warg: " + id);
        var old = PENDING.putIfAbsent(Objects.requireNonNull(id), new Rule(type, Objects.requireNonNull(when), effect));
        if (old != null) throw new IllegalArgumentException("Duplicate warg " + id + ": " + old.type + " / " + key);
    }

    public static synchronized void freeze() {
        if (rules != null) return;
        rules = List.copyOf(PENDING.values());
        PENDING.clear();
    }

    public static Rule select(Player owner, LivingEntity source, TrainingBlockEntity totem, ServerLevel level) {
        if (rules == null || rules.isEmpty()) return null;
        var context = new Context(level, owner, source, totem);
        for (var rule : rules) if (rule.when.test(context)) return rule;
        return null;
    }

    public static LivingEntity create(Rule rule, ServerLevel level, Class<?> warg, TrainingBlockEntity station, Player owner) {
        var mob = rule.type.create(level);
        if (!warg.isInstance(mob) || mob.getType() != rule.type || !(station instanceof TotemAccess totem)) return null;
        if (TotemSlots.fusion(mob) && !TotemSlots.canFuse(level, station, totem, owner.getUUID())) return null;
        return mob;
    }

    /** 注册的子类可能被入世界事件拒绝。确认成功后才解绑原狼和掉落胸甲。 */
    public static boolean accepted(boolean added, Rule rule, LivingEntity source, LivingEntity mob,
                                   TrainingBlockEntity station, Player player, ServerLevel level) {
        if (rule == null) return true;
        if (!added || mob.isRemoved()) return false;
        var previous = TotemBridge.get(source);
        if (previous instanceof TotemAccess old) {
            old.removeServant(source);
            previous.markUpdated();
        }
        var chest = source.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.isEmpty()) source.spawnAtLocation(chest.copy());
        TotemSlots.upgraded(level, station, mob, player.getUUID());
        return true;
    }

    public static boolean effect(Rule rule, ServerLevel level, LivingEntity mob) {
        if (rule == null || rule.effect == null) return false;
        if (mob.isAddedToWorld()) rule.effect.accept(level, mob);
        return true;
    }
}
