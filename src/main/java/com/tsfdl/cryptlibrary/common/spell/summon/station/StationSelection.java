package com.tsfdl.cryptlibrary.common.spell.summon.station;

import com.Polarice3.Goety.common.blocks.entities.SpiderNestBlockEntity;
import com.tsfdl.cryptlibrary.api.spell.summon.spider.station.SpiderNestPosition;
import com.Polarice3.Goety.common.blocks.entities.GravestoneBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.FieryCrucibleBlockEntity;
import com.tsfdl.cryptlibrary.common.spell.summon.ministrosity.station.FieryCrucibleSelection;
import com.Polarice3.Goety.common.blocks.entities.OssuaryBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import com.tsfdl.cryptlibrary.api.spell.summon.skeleton.station.OssuaryPosition;
import com.tsfdl.cryptlibrary.api.spell.summon.station.StationContext;
import com.tsfdl.cryptlibrary.api.spell.summon.zombie.station.GravestonePosition;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.Predicate;

/** 在原生兵站刷新时只改变产物类型。原生负责材料、训练、名额、生成与音效。 */
public final class StationSelection<P extends Enum<P>> {
    public static final StationSelection<GravestonePosition> GRAVESTONE =
            new StationSelection<>(GravestonePosition.values());
    public static final StationSelection<OssuaryPosition> OSSUARY =
            new StationSelection<>(OssuaryPosition.values());
    public static final StationSelection<SpiderNestPosition> NEST =
            new StationSelection<>(SpiderNestPosition.values());
    private static final String SOURCE = "crypt_library:station_variant";

    public interface Extension {}

    private record Rule<P>(P position, EntityType<?> type, Predicate<StationContext> when) {}

    private final P[] positions;
    private final Map<ResourceLocation, Rule<P>> pending = new TreeMap<>(ResourceLocation::compareNamespaced);
    private volatile Map<P, List<Rule<P>>> rules = Map.of();
    private boolean frozen;

    public StationSelection(P[] positions) {
        this.positions = positions;
    }

    public synchronized void register(ResourceLocation id, P position, EntityType<?> type, Predicate<StationContext> when) {
        if (frozen) throw new IllegalStateException("Station registration is closed: " + id);
        var key = ForgeRegistries.ENTITY_TYPES.getKey(Objects.requireNonNull(type));
        if (key == null || ForgeRegistries.ENTITY_TYPES.getValue(key) != type) {
            throw new IllegalArgumentException("Unregistered station entity type: " + id);
        }
        var rule = new Rule<>(Objects.requireNonNull(position), type, Objects.requireNonNull(when));
        var previous = pending.putIfAbsent(Objects.requireNonNull(id), rule);
        if (previous != null) {
            throw new IllegalArgumentException(position.getDeclaringClass().getSimpleName() + ": duplicate " + id
                    + " (" + previous.position + " " + ForgeRegistries.ENTITY_TYPES.getKey(previous.type)
                    + " / " + position + " " + key + ")");
        }
    }

    public synchronized void freeze() {
        if (frozen) return;
        Map<P, List<Rule<P>>> grouped = new HashMap<>();
        for (var rule : pending.values()) grouped.computeIfAbsent(rule.position, ignored -> new ArrayList<>()).add(rule);
        grouped.replaceAll((position, list) -> List.copyOf(list));
        rules = Map.copyOf(grouped);
        pending.clear();
        frozen = true;
    }

    public static boolean select(TrainingBlockEntity station, ItemStack input, ServerLevel level, BlockPos pos, int index) {
        if (station instanceof SpiderNestBlockEntity) return NEST.match(station, input, level, pos, index);
        if (station instanceof GravestoneBlockEntity) return GRAVESTONE.match(station, input, level, pos, index);
        if (station instanceof OssuaryBlockEntity) return OSSUARY.match(station, input, level, pos, index);
        return false;
    }

    public boolean match(TrainingBlockEntity station, ItemStack input, ServerLevel level, BlockPos pos, int index) {
        var candidates = rules.get(positions[index]);
        if (candidates == null) return false;
        var context = new StationContext(level, station, pos.immutable(), input);
        for (var candidate : candidates) {
            if (!candidate.when.test(context)) continue;
            var data = station.getEntityToSpawn();
            String id = Objects.requireNonNull(ForgeRegistries.ENTITY_TYPES.getKey(candidate.type)).toString();
            if (!id.equals(data.getString("id")) || !id.equals(data.getString(SOURCE))) {
                station.setEntityType(candidate.type);
                station.getEntityToSpawn().putString(SOURCE, id);
                station.markUpdated();
            }
            return true;
        }
        return false;
    }

    /** 原生候选接回控制时清除库标记，即使它与上次自定义选种恰好同型。 */
    public static void nativeChoice(TrainingBlockEntity station) {
        var data = station.getEntityToSpawn();
        if (data.contains(SOURCE)) {
            data.remove(SOURCE);
            station.setChanged();
        }
    }

    public static void trackCrucible(FieryCrucibleBlockEntity station, EntityType<?> type) {
        var data = station.getEntityToSpawn();
        if (FieryCrucibleSelection.MATERIALS.contains(type) && station.getTrainMob() == type) {
            data.putString(SOURCE, data.getString("id"));
        } else {
            data.remove(SOURCE);
        }
    }

    /** 只保护本库写入的失效 ID。巫法 getTrainMob 对缺失类型会返回猪，检查必须早于扣次数。 */
    public static boolean missing(TrainingBlockEntity station) {
        if (!(station instanceof Extension || station instanceof GravestoneBlockEntity || station instanceof OssuaryBlockEntity
                || station instanceof SpiderNestBlockEntity || station instanceof FieryCrucibleBlockEntity)) return false;
        var data = station.getEntityToSpawn();
        String source = data.getString(SOURCE);
        if (source.isEmpty() || !source.equals(data.getString("id"))) return false;
        var key = ResourceLocation.tryParse(source);
        return key == null || !ForgeRegistries.ENTITY_TYPES.containsKey(key);
    }
}
