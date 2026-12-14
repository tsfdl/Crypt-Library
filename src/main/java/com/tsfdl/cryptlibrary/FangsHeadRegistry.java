package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.common.entities.projectiles.Fangs;
import com.mojang.logging.LogUtils;
import net.minecraft.advancements.critereon.NbtPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

/** Register during mod initialization, before the first server resource reload. */
public final class FangsHeadRegistry {
    static final Logger LOG = LogUtils.getLogger();
    private static final Map<ResourceLocation, Rule> DEFAULTS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Class<? extends LivingEntity>> PARENTS = new HashMap<>();
    // The active recipe manager identifies one resource generation. Failed reloads
    // cannot replace the live server's rules. Values never retain their manager.
    private static final Map<RecipeManager, Map<ResourceLocation, Rule>> ACTIVE =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> HEADS;
    private static final ForgeConfigSpec SPEC;
    private static volatile List<Extra> extras = List.of();
    static {
        var builder = new ForgeConfigSpec.Builder();
        HEADS = builder.comment("Additional fang heads: entity_id=item_id, one per entry. Duplicates stack.",
                "Example: minecraft:blaze=example:blaze_head")
                .defineListAllowEmpty("fangs_heads.heads", List.<String>of(), v -> v instanceof String);
        SPEC = builder.build();
    }

    private FangsHeadRegistry() {}

    static void init(FMLJavaModLoadingContext context) {
        context.getModEventBus().addListener(FangsHeadRegistry::configChanged);
        context.registerConfig(ModConfig.Type.COMMON, SPEC, "crypt_library-fangs_heads.toml");
        MinecraftForge.EVENT_BUS.addListener(FangsHeadRegistry::reload);
    }

    /** Per-roll, server-only view. Do not retain entities or mutate them in callbacks. */
    public record Context(LivingEntity killed, Player player, Fangs fangs, DamageSource source, ServerLevel level) {}

    /** Unique ID. Same-ID JSON can replace the factory alone, replace the whole rule,
     * or disable it. All matching IDs run independently. Return EMPTY for no drop. */
    public static synchronized void register(ResourceLocation id, Predicate<Context> condition,
                                             Function<Context, ItemStack> resultFactory) {
        Objects.requireNonNull(condition);
        Objects.requireNonNull(resultFactory);
        Rule rule = new Rule(r -> condition.test(r.context), r -> resultFactory.apply(r.context));
        if (DEFAULTS.putIfAbsent(Objects.requireNonNull(id), rule) != null)
            throw new IllegalArgumentException("Duplicate fang head ID: " + id);
    }

    /** Stable alias for JSON parent selectors, including subclasses. Register before reload. */
    public static synchronized void registerParent(ResourceLocation id, Class<? extends LivingEntity> parent) {
        if (PARENTS.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(parent)) != null)
            throw new IllegalArgumentException("Duplicate fang parent ID: " + id);
    }

    static final class Roll {
        final Context context;
        private CompoundTag snapshot;
        Roll(Context context) { this.context = context; }
        CompoundTag nbt() {
            if (snapshot == null) snapshot = NbtPredicate.getEntityTagToCompare(context.killed());
            return snapshot;
        }
    }
    record Rule(Predicate<Roll> condition, Function<Roll, ItemStack> result) {}
    private record Extra(EntityType<?> entity, Item item) {}

    private static synchronized void reload(AddReloadListenerEvent event) {
        var manager = event.getServerResources().getRecipeManager();
        event.addListener(new FangsHeadLoader(Map.copyOf(DEFAULTS), Map.copyOf(PARENTS),
                rules -> ACTIVE.put(manager, rules)));
    }

    private static void configChanged(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) return;
        if (event instanceof ModConfigEvent.Unloading) {
            extras = List.of();
            return;
        }
        var next = new ArrayList<Extra>();
        for (String line : HEADS.get()) {
            try {
                String[] pair = line.split("=", -1);
                if (pair.length != 2) throw new IllegalArgumentException("Expected entity_id=item_id");
                next.add(new Extra(FangsHeadLoader.entity(pair[0].trim()), FangsHeadLoader.item(pair[1].trim())));
            } catch (IllegalArgumentException ex) {
                LOG.warn("Ignoring fang head entry '{}': {}", line, ex.getMessage());
            }
        }
        extras = List.copyOf(next);
    }

    /** Internal injection bridge, called only in Goety's successful fang roll. */
    public static void onSuccessfulRoll(LivingDeathEvent event) {
        var killed = event.getEntity();
        var source = event.getSource();
        if (!(killed.level() instanceof ServerLevel level) || !(source.getEntity() instanceof Player player)
                || !(source.getDirectEntity() instanceof Fangs fangs)) return;
        var rules = ACTIVE.get(level.getRecipeManager());
        if (rules != null && !rules.isEmpty()) {
            var roll = new Roll(new Context(killed, player, fangs, source, level));
            rules.forEach((id, rule) -> {
                try {
                    if (!rule.condition.test(roll)) return;
                    var stack = rule.result.apply(roll).copy();
                    if (!stack.isEmpty()) killed.spawnAtLocation(stack);
                } catch (RuntimeException ex) {
                    LOG.error("Failed fang head rule {}", id, ex);
                }
            });
        }
        for (Extra extra : extras) {
            if (killed.getType() != extra.entity) continue;
            try {
                killed.spawnAtLocation(new ItemStack(extra.item));
            } catch (RuntimeException ex) {
                LOG.error("Failed configured fang head {}", extra, ex);
            }
        }
    }
}
