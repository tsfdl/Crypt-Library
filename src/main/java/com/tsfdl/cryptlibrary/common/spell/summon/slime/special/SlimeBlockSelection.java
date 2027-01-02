package com.tsfdl.cryptlibrary.common.spell.summon.slime.special;

import com.Polarice3.Goety.api.magic.GolemType;
import com.Polarice3.Goety.common.entities.ally.SlimeServant;
import com.mojang.logging.LogUtils;
import com.tsfdl.cryptlibrary.api.spell.summon.slime.special.SlimeBlockContext;
import com.tsfdl.cryptlibrary.api.spell.summon.slime.special.SlimeBlockPosition;
import com.tsfdl.cryptlibrary.common.spell.summon.variant.VariantTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** 仅扩展 SpawnFromBlock 的黏液路线。保持岩浆块和有模具的方块原有行为。 */
public final class SlimeBlockSelection {
    private SlimeBlockSelection() {}

    private record Entry(ResourceLocation id, EntityType<? extends SlimeServant> type) {}

    public static final VariantTypeRegistry<SlimeBlockPosition, SlimeBlockContext> ENVIRONMENT = new VariantTypeRegistry<>();
    private static final SlimeBlockPosition[] ORDER = SlimeBlockPosition.values();
    private static final Map<Block, Entry> PENDING = new HashMap<>();
    private static volatile Map<Block, Entry> blocks;

    public static synchronized void registerBlock(ResourceLocation id, Block block, EntityType<? extends SlimeServant> type) {
        if (blocks != null) throw new IllegalStateException("Slime block registration is closed: " + id);
        Objects.requireNonNull(id);
        var key = ForgeRegistries.BLOCKS.getKey(Objects.requireNonNull(block));
        var entity = ForgeRegistries.ENTITY_TYPES.getKey(Objects.requireNonNull(type));
        if (key == null || ForgeRegistries.BLOCKS.getValue(key) != block || block == Blocks.SLIME_BLOCK
                || block == Blocks.MAGMA_BLOCK || block == Blocks.AIR || entity == null
                || ForgeRegistries.ENTITY_TYPES.getValue(entity) != type) {
            throw new IllegalArgumentException("Invalid slime block variant " + id + ": " + key + " / " + entity);
        }
        for (var pair : PENDING.entrySet()) {
            var previous = pair.getValue();
            if (previous.id.equals(id) || pair.getKey() == block) {
                throw new IllegalArgumentException("Conflicting slime block variants " + previous.id + " ("
                        + ForgeRegistries.BLOCKS.getKey(pair.getKey()) + ") / " + id + " (" + key + ")");
            }
        }
        PENDING.put(block, new Entry(id, type));
    }

    public static synchronized void freeze() {
        if (blocks != null) return;
        ENVIRONMENT.freeze();
        blocks = Map.copyOf(PENDING);
        PENDING.clear();
    }

    public static EntityType<?> base(BlockState state) {
        var table = blocks;
        var entry = table == null ? null : table.get(state.getBlock());
        return entry == null || GolemType.hasMold(state) ? null : entry.type;
    }

    public static EntityType<?> candidate(Player player, ItemStack input, Level level, BlockPos pos, BlockState state, int index) {
        if (ENVIRONMENT.isEmpty() || !(level instanceof ServerLevel server)) return null;
        return ENVIRONMENT.match(ORDER[index], new SlimeBlockContext(server, pos.immutable(), state, player, input));
    }

    public static SlimeServant create(EntityType<?> type, Level level) {
        var entity = type.create(level);
        if (entity instanceof SlimeServant slime && slime.getType() == type) return slime;
        LogUtils.getLogger().error("Crypt Library: invalid slime block variant {}, skipping conversion", type);
        return null;
    }
}
