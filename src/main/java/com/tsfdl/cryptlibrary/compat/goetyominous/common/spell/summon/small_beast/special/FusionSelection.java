package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import com.Polarice3.Goety.api.entities.ally.IServant;
import com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.small_beast.special.FusionDogs.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.*;

/** 只处理已登记母体与材料组合，原生三头犬事件保持原样。 */
public final class FusionSelection {
    private FusionSelection() {}

    private record Recipe(Predicate<LivingEntity> mother, Predicate<ItemStack> material, int cost, int total,
                          Map<EntityType<?>, Integer> counts, Function<Context, ? extends LivingEntity> factory,
                          BiConsumer<ServerLevel, LivingEntity> effect) {}
    private static final Map<ResourceLocation, Recipe> PENDING = new TreeMap<>(ResourceLocation::compareNamespaced);
    private static volatile List<Recipe> recipes;

    public static synchronized void register(ResourceLocation id, Predicate<LivingEntity> mother, Predicate<ItemStack> material,
                                             int cost, int total, Map<EntityType<?>, Integer> counts,
                                             Function<Context, ? extends LivingEntity> factory,
                                             BiConsumer<ServerLevel, LivingEntity> effect) {
        if (recipes != null) throw new IllegalStateException("Fusion registration closed: " + id);
        long sum = 0;
        for (var entry : counts.entrySet()) {
            var key = ForgeRegistries.ENTITY_TYPES.getKey(entry.getKey());
            if (entry.getValue() <= 0 || key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != entry.getKey()) {
                throw new IllegalArgumentException("Invalid fusion participant: " + id);
            }
            sum += entry.getValue();
        }
        if (cost <= 0 || total <= 0 || sum != total) throw new IllegalArgumentException("Invalid fusion counts: " + id);
        var recipe = new Recipe(Objects.requireNonNull(mother), Objects.requireNonNull(material), cost, total,
                Map.copyOf(counts), Objects.requireNonNull(factory), effect);
        var old = PENDING.putIfAbsent(Objects.requireNonNull(id), recipe);
        if (old != null) throw new IllegalArgumentException("Duplicate fusion " + id + ": " + old.counts + " / " + counts);
    }

    public static synchronized void freeze() {
        if (recipes != null) return;
        recipes = List.copyOf(PENDING.values());
        PENDING.clear();
    }

    public static boolean handle(EntityInteract event) {
        if (recipes == null || recipes.isEmpty() || event.isCanceled()
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !(event.getTarget() instanceof LivingEntity mother) || !(mother instanceof IServant source)
                || source.getTrueOwner() != event.getEntity() || !mother.isAlive()) return false;
        var stack = event.getItemStack();
        for (var recipe : recipes) {
            if (!recipe.counts.containsKey(mother.getType()) || !recipe.material.test(stack) || !recipe.mother.test(mother)) continue;
            if (stack.getCount() >= recipe.cost) fuse(event, level, mother, source, recipe);
            return true;
        }
        return false;
    }

    private static void fuse(EntityInteract event, ServerLevel level, LivingEntity mother, IServant source, Recipe recipe) {
        var player = event.getEntity();
        var station = TotemBridge.get(mother);
        if (!(station instanceof TotemAccess totem) || station.getLevel() != level || station.getTrueOwner() != player
                || !totem.hasSpace() || !totem.getServants().contains(mother)) return;
        var remaining = new HashMap<>(recipe.counts);
        var selected = new LinkedHashMap<UUID, LivingEntity>();
        selected.put(mother.getUUID(), mother);
        remaining.computeIfPresent(mother.getType(), (type, n) -> n - 1);
        for (var mob : totem.getServants()) {
            if (selected.size() == recipe.total) break;
            if (mob == null || !mob.isAlive() || mob.isRemoved() || mob.level() != level || selected.containsKey(mob.getUUID())
                    || remaining.getOrDefault(mob.getType(), 0) <= 0 || !(mob instanceof IServant servant)
                    || servant.getTrueOwner() != player || TotemBridge.get(mob) != station) continue;
            selected.put(mob.getUUID(), mob);
            remaining.computeIfPresent(mob.getType(), (type, n) -> n - 1);
        }
        if (selected.size() != recipe.total || !TotemSlots.canFuse(level, station, totem, player.getUUID())) return;
        var mob = recipe.factory.apply(new Context(level, player, station, mother, List.copyOf(selected.values())));
        if (!(mob instanceof IServant result) || mob.level() != level || mob.isAddedToWorld() || !mob.isAlive()
                || selected.containsKey(mob.getUUID()) || !TotemBridge.eligible(mob) || !TotemSlots.fusion(mob)
                || TotemSlots.warg(mob) && !TotemSlots.canRide(level, station, totem, player.getUUID())) return;

        mob.moveTo(mother.getX(), mother.getY(), mother.getZ(), mother.getYRot(), mother.getXRot());
        result.setTrueOwner(player);
        if (!player.getUUID().equals(result.getOwnerId())) return;
        result.setUpgraded(source.isUpgraded());
        result.setHostile(source.isHostile());
        if (mother.hasCustomName()) {
            mob.setCustomName(mother.getCustomName());
            mob.setCustomNameVisible(mother.isCustomNameVisible());
        }
        var pos = station.getBlockPos();
        result.setRevivePos(pos);
        result.setReviveDim(level.dimension());
        mob.getPersistentData().putLong("GoetyOminousTotemRevivePos", pos.asLong());
        mob.getPersistentData().putString("GoetyOminousTotemReviveDim", level.dimension().location().toString());
        result.setWandering(false);
        result.setStaying(false);
        if (!level.addFreshEntity(mob) || mob.isRemoved()) return;

        for (var old : selected.values()) {
            totem.removeServant(old);
            if (old == mother) {
                var chest = old.getItemBySlot(EquipmentSlot.CHEST);
                if (!chest.isEmpty()) old.spawnAtLocation(chest.copy());
            }
            old.discard();
        }
        totem.addServant(mob);
        TotemSlots.bind(level, station, totem, mob, player.getUUID());
        station.markUpdated();
        if (!player.getAbilities().instabuild) event.getItemStack().shrink(recipe.cost);
        player.swing(event.getHand(), true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (recipe.effect != null) recipe.effect.accept(level, mob);
    }
}
