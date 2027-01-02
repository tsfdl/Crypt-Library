package com.tsfdl.cryptlibrary.common.spell.summon.block_monster.special;

import com.Polarice3.Goety.api.magic.GolemType;
import com.Polarice3.Goety.api.magic.IMold;
import com.Polarice3.Goety.common.entities.ally.Summoned;
import com.tsfdl.cryptlibrary.api.spell.summon.block_monster.special.BlockMonsterContext;
import com.tsfdl.cryptlibrary.api.spell.summon.block_monster.special.BlockMonsterVariants.Structure;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.Predicate;

/** 复用巫法模具优先级。单块沿用红石怪的初始化、成功后消耗和进度触发顺序。 */
public final class BlockMonsterSelection {
    private BlockMonsterSelection() {}

    private record Rule(Block block, EntityType<? extends Summoned> type, Predicate<BlockMonsterContext> test) {}
    private static final Map<ResourceLocation, Rule> PENDING = new TreeMap<>(ResourceLocation::compareNamespaced);
    private static final Map<ResourceLocation, BlockState> STRUCTURES = new HashMap<>();
    private static volatile Map<Block, List<Rule>> rules;

    private static void check(ResourceLocation id, Block block) {
        if (rules != null) throw new IllegalStateException("Block monster registration is closed: " + id);
        var key = ForgeRegistries.BLOCKS.getKey(Objects.requireNonNull(block));
        if (key == null || ForgeRegistries.BLOCKS.getValue(key) != block || block == Blocks.AIR) {
            throw new IllegalArgumentException("Invalid block monster source " + id + ": " + block);
        }
        var old = PENDING.get(Objects.requireNonNull(id));
        if (old != null || STRUCTURES.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate block monster " + id + ": "
                    + (old == null ? STRUCTURES.get(id) : old.block) + " / " + key);
        }
    }

    public static synchronized void register(ResourceLocation id, Block block, EntityType<? extends Summoned> type,
                                             Predicate<BlockMonsterContext> test) {
        check(id, block);
        var key = ForgeRegistries.ENTITY_TYPES.getKey(Objects.requireNonNull(type));
        if (key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != type) {
            throw new IllegalArgumentException("Unregistered block monster: " + id);
        }
        PENDING.put(id, new Rule(block, type, Objects.requireNonNull(test)));
    }

    public static synchronized void structure(ResourceLocation id, BlockState state, Structure mold) {
        check(id, state.getBlock());
        Objects.requireNonNull(mold);
        String name = "CRYPT_LIBRARY_" + HexFormat.of().formatHex(id.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        GolemType.create(name, () -> state, new RegisteredMold(mold));
        STRUCTURES.put(id, state);
    }

    /** 原生无匹配时仍会调用第一个模具。此时不能无条件调用结构的生成方法。 */
    public record RegisteredMold(Structure delegate) implements IMold {
        @Override
        public boolean isStructureValid(Level level, BlockPos pos) { return level instanceof ServerLevel && delegate.isStructureValid(level, pos); }

        @Override
        public boolean spawnServant(Player owner, ItemStack input, Level level, BlockPos pos) {
            return level instanceof ServerLevel && delegate.spawnServant(owner, input, level, pos);
        }
    }

    public static synchronized void freeze() {
        if (rules != null) return;
        Map<Block, List<Rule>> grouped = new HashMap<>();
        for (var rule : PENDING.values()) grouped.computeIfAbsent(rule.block, key -> new ArrayList<>()).add(rule);
        grouped.replaceAll((block, list) -> List.copyOf(list));
        rules = Map.copyOf(grouped);
        PENDING.clear();
        STRUCTURES.clear();
    }

    /** null 表示没有命中。命中后即使生成失败也不继续尝试其他产物。 */
    public static Boolean convert(Player owner, ItemStack input, Level level, BlockPos pos, boolean fallback) {
        var table = rules;
        if (table == null || table.isEmpty() || !(level instanceof ServerLevel server)) return null;
        var state = server.getBlockState(pos);
        var choices = table.get(state.getBlock());
        if (choices == null || !fallback && GolemType.hasMold(state)) return null;
        var context = new BlockMonsterContext(server, pos.immutable(), state, owner, input);
        for (var rule : choices) {
            if (!rule.test.test(context)) continue;
            var mob = rule.type.create(server);
            if (mob == null || mob.getType() != rule.type) return false;
            mob.finalizeSpawn(server, server.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            mob.setTrueOwner(owner);
            mob.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, 0, 0);
            if (!server.addFreshEntity(mob)) return false;
            server.levelEvent(2001, pos, Block.getId(state));
            server.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            input.shrink(1);
            if (owner instanceof ServerPlayer player) CriteriaTriggers.SUMMONED_ENTITY.trigger(player, mob);
            return true;
        }
        return null;
    }
}
