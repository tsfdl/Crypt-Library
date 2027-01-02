package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.fml.ModList;

import java.util.UUID;

/** 图腾资格仍由凶兆处理。具体身份分别判断，持久化仅保存本库需要补充释放的名额。 */
public final class TotemSlots {
    private TotemSlots() {}

    private static final TagKey<EntityType<?>> WARGS = TagKey.create(Registries.ENTITY_TYPE,
            new ResourceLocation("crypt_library", "wargs"));
    private static final TagKey<EntityType<?>> FUSIONS = TagKey.create(Registries.ENTITY_TYPE,
            new ResourceLocation("crypt_library", "fusion_dogs"));
    private static final String FLAGS = "crypt_library:totem_slots";
    private static final String LOCATION = "crypt_library:totem_location";
    private static final String DIMENSION = "crypt_library:totem_dimension";

    public static void init() {
        if (!ModList.get().isLoaded("goetyominous")) return;
        MinecraftForge.EVENT_BUS.addListener(TotemSlots::leave);
        MinecraftForge.EVENT_BUS.addListener(PendingTotemReleases::loaded);
    }

    public static boolean warg(LivingEntity mob) {
        return TotemBridge.WARG.isInstance(mob) || mob.getType().is(WARGS);
    }

    static boolean fusion(LivingEntity mob) {
        return TotemBridge.FUSION.isInstance(mob) || mob.getType().is(FUSIONS);
    }

    static boolean canFuse(ServerLevel level, TrainingBlockEntity station, TotemAccess totem, UUID owner) {
        return totem.getCreatedCerberus() == null && TotemBridge.FUSIONS.available(level, owner, station.getBlockPos());
    }

    static boolean canRide(ServerLevel level, TrainingBlockEntity station, TotemAccess totem, UUID owner) {
        return totem.getCreatedWarg() == null && TotemBridge.WARGS.available(level, owner, station.getBlockPos());
    }

    /** 成功后立即占位。原生 Warg 首次更新按相同 UUID 写回，不会重复计数。 */
    static void bind(ServerLevel level, TrainingBlockEntity station, TotemAccess totem, LivingEntity mob, UUID owner) {
        totem.setCreatedCerberus(mob.getUUID());
        TotemBridge.FUSIONS.register(level, mob, owner, station.getBlockPos());
        if (warg(mob)) {
            totem.setCreatedWarg(mob.getUUID());
            TotemBridge.WARGS.register(level, mob, owner, station.getBlockPos());
        }
        remember(level, station, mob);
    }

    public static InteractionResult fail() { return InteractionResult.FAIL; }

    /** 换绑时凶兆仍负责坐狼检查。只为库登记的融合犬或带融合犬标签的独立实体补融合名额。 */
    public static boolean canLink(LivingEntity mob, TrainingBlockEntity station, Player player) {
        UUID owner = player.getUUID();
        if (!(station instanceof TotemAccess totem) || !(station.getLevel() instanceof ServerLevel level)) return true;
        // 已绑定过普通仆从并不代表已有任一专属名额。标签新增的身份须重新检查。
        int previous = mob.getPersistentData().getInt(FLAGS);
        if (!TotemBridge.WARG.isInstance(mob) && warg(mob) && (previous & 1) == 0) {
            var slot = totem.getCreatedWarg();
            if (slot != null && !slot.equals(mob.getUUID())) return false;
            if (!TotemBridge.WARGS.available(level, owner, station.getBlockPos())) return false;
        }
        if (!managedFusion(mob)) return true;
        UUID slot = totem.getCreatedCerberus();
        if (slot != null && !slot.equals(mob.getUUID())) return false;
        return (previous & 2) != 0 || TotemBridge.FUSIONS.available(level, owner, station.getBlockPos());
    }

    private static boolean managedFusion(LivingEntity mob) {
        return mob.getPersistentData().contains(FLAGS) && fusion(mob)
                || mob.getType().is(FUSIONS) && !TotemBridge.FUSION.isInstance(mob);
    }

    /** 原生绑定成功后才更新标签身份；旧图腾未加载时也保存待核销记录。 */
    public static void linked(LivingEntity mob, TrainingBlockEntity station, Player player) {
        UUID owner = player.getUUID();
        if (!(station instanceof TotemAccess totem) || !(station.getLevel() instanceof ServerLevel level)) return;
        // 解绑全部身份后仍可能在区块加载回调结算前回到原图腾。此时只有待核销表保留着旧身份。
        if (!mob.getPersistentData().contains(FLAGS) && !managedFusion(mob)
                && !(mob.getType().is(WARGS) && !TotemBridge.WARG.isInstance(mob))
                && !PendingTotemReleases.contains(level, station.getBlockPos(), mob.getUUID())) return;
        var tag = mob.getPersistentData();
        if (tag.contains(FLAGS) && (tag.getLong(LOCATION) != station.getBlockPos().asLong()
                || !level.dimension().location().toString().equals(tag.getString(DIMENSION)))) {
            releaseLocal(level, mob, tag.getInt(FLAGS));
        }
        // 标签被移除后，按旧身份注销全局记录。只清类别槽，不能把刚绑好的普通仆从也移除。
        int previous = tag.getInt(FLAGS);
        if (!warg(mob)) {
            if ((previous & 1) != 0) TotemBridge.WARGS.release(level, mob.getUUID());
            if (mob.getUUID().equals(totem.getCreatedWarg())) totem.setCreatedWarg(null);
        }
        if (!fusion(mob)) {
            if ((previous & 2) != 0) TotemBridge.FUSIONS.release(level, mob.getUUID());
            if (mob.getUUID().equals(totem.getCreatedCerberus())) totem.setCreatedCerberus(null);
        }
        if (managedFusion(mob)) {
            totem.setCreatedCerberus(mob.getUUID());
            TotemBridge.FUSIONS.register(level, mob, owner, station.getBlockPos());
        }
        remember(level, station, mob);
    }

    static void upgraded(ServerLevel level, TrainingBlockEntity station, LivingEntity mob, UUID owner) {
        if (fusion(mob) && station instanceof TotemAccess totem) {
            totem.setCreatedCerberus(mob.getUUID());
            TotemBridge.FUSIONS.register(level, mob, owner, station.getBlockPos());
        }
        remember(level, station, mob);
    }

    public static boolean promotion(boolean original, LivingEntity mob) {
        return original && !warg(mob) && !fusion(mob);
    }

    private static void remember(ServerLevel level, TrainingBlockEntity station, LivingEntity mob) {
        int flags = (warg(mob) ? 1 : 0) | (fusion(mob) ? 2 : 0);
        var tag = mob.getPersistentData();
        PendingTotemReleases.cancel(level, station.getBlockPos(), mob.getUUID());
        if (flags == 0) {
            tag.remove(FLAGS);
            tag.remove(LOCATION);
            tag.remove(DIMENSION);
            return;
        }
        tag.putInt(FLAGS, flags);
        tag.putLong(LOCATION, station.getBlockPos().asLong());
        tag.putString(DIMENSION, level.dimension().location().toString());
    }

    private static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof LivingEntity mob)) return;
        var reason = mob.getRemovalReason();
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) return;
        int flags = mob.getPersistentData().getInt(FLAGS);
        if (flags == 0) return;
        // 复活不会移除实体，区块卸载与换维度不进入这里。原生已清的槽只做 UUID 核对。
        if ((flags & 1) != 0 && (reason == Entity.RemovalReason.DISCARDED || !TotemBridge.WARG.isInstance(mob))) TotemBridge.WARGS.release(level, mob.getUUID());
        if ((flags & 2) != 0 && (reason == Entity.RemovalReason.DISCARDED || !TotemBridge.FUSION.isInstance(mob))) TotemBridge.FUSIONS.release(level, mob.getUUID());
        releaseLocal(level, mob, flags);
    }

    private static void releaseLocal(ServerLevel level, LivingEntity mob, int flags) {
        var tag = mob.getPersistentData();
        var dimension = ResourceLocation.tryParse(tag.getString(DIMENSION));
        if (dimension == null) return;
        var target = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (target == null) return;
        var pos = BlockPos.of(tag.getLong(LOCATION));
        PendingTotemReleases.release(target, pos, mob.getUUID(), flags);
    }
}
