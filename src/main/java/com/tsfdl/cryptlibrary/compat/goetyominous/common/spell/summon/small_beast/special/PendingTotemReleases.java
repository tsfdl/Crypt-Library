package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.server.TickTask;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.level.ChunkEvent;

import java.util.*;

/** 分维度保存待核销的坐标与产物 UUID，不强制加载区块，不持有世界和实体引用。 */
public final class PendingTotemReleases extends SavedData {
    private static final String KEY = "crypt_library_totem_releases";
    private record Slot(BlockPos pos, UUID mob) {}
    private final Map<Long, Map<Slot, Integer>> chunks = new HashMap<>();

    private void add(Slot slot, int flags) {
        chunks.computeIfAbsent(new ChunkPos(slot.pos).toLong(), key -> new HashMap<>())
                .merge(slot, flags, (a, b) -> a | b);
    }

    private static PendingTotemReleases load(CompoundTag tag) {
        var data = new PendingTotemReleases();
        var list = tag.getList("Slots", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var slot = list.getCompound(i);
            if (slot.hasUUID("Mob")) data.add(new Slot(BlockPos.of(slot.getLong("Pos")), slot.getUUID("Mob")),
                    slot.getInt("Flags"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var entries = new ListTag();
        for (var pending : chunks.values()) pending.forEach((slot, flags) -> {
            var entry = new CompoundTag();
            entry.putLong("Pos", slot.pos.asLong());
            entry.putUUID("Mob", slot.mob);
            entry.putInt("Flags", flags);
            entries.add(entry);
        });
        tag.put("Slots", entries);
        return tag;
    }

    static void release(ServerLevel level, BlockPos pos, UUID mob, int flags) {
        var slot = new Slot(pos.immutable(), mob);
        if (clear(level, slot, flags)) return;
        var data = level.getDataStorage().computeIfAbsent(PendingTotemReleases::load, PendingTotemReleases::new, KEY);
        data.add(slot, flags);
        data.setDirty();
    }

    static boolean contains(ServerLevel level, BlockPos pos, UUID mob) {
        var data = level.getDataStorage().get(PendingTotemReleases::load, KEY);
        if (data == null) return false;
        var pending = data.chunks.get(new ChunkPos(pos).toLong());
        return pending != null && pending.containsKey(new Slot(pos, mob));
    }

    /** 同一 UUID 又绑回原图腾时，撤销该仆从在当前图腾的旧任务，防止旧任务清除新占位。 */
    static void cancel(ServerLevel level, BlockPos pos, UUID mob) {
        var data = level.getDataStorage().get(PendingTotemReleases::load, KEY);
        if (data == null) return;
        long key = new ChunkPos(pos).toLong();
        var pending = data.chunks.get(key);
        var slot = new Slot(pos, mob);
        if (pending == null || pending.remove(slot) == null) return;
        if (pending.isEmpty()) data.chunks.remove(key);
        data.setDirty();
    }

    /** 不轮询。只检查已加载的目标区块，加载回调中不直接访问尚未完成挂载的方块实体。 */
    static void loaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        long key = chunk.getPos().toLong();
        var server = level.getServer();
        if (server.isSameThread()) {
            var data = level.getDataStorage().get(PendingTotemReleases::load, KEY);
            if (data == null || !data.chunks.containsKey(key)) return;
        }
        var dimension = level.dimension();
        server.tell(new TickTask(server.getTickCount(), () -> {
            var target = server.getLevel(dimension);
            if (target == null) return;
            var data = target.getDataStorage().get(PendingTotemReleases::load, KEY);
            if (data == null) return;
            var pending = data.chunks.get(key);
            if (pending == null) return;
            if (pending.entrySet().removeIf(entry -> clear(target, entry.getKey(), entry.getValue()))) data.setDirty();
            if (pending.isEmpty()) data.chunks.remove(key);
        }));
    }

    private static boolean clear(ServerLevel level, Slot slot, int flags) {
        if (!level.hasChunkAt(slot.pos)) return false;
        if (level.getBlockEntity(slot.pos) instanceof TotemAccess totem) {
            if ((flags & 1) != 0 && slot.mob.equals(totem.getCreatedWarg())) totem.releaseWarg(slot.mob);
            if ((flags & 2) != 0 && slot.mob.equals(totem.getCreatedCerberus())) totem.releaseCerberus(slot.mob);
        }
        return true;
    }
}
