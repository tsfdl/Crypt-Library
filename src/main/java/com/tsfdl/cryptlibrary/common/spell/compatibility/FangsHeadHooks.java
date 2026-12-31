package com.tsfdl.cryptlibrary.common.spell.compatibility;

import com.Polarice3.Goety.common.entities.projectiles.Fangs;
import com.mojang.logging.LogUtils;
import com.tsfdl.cryptlibrary.api.spell.compatibility.FangsHeadRegistry.Context;
import com.tsfdl.cryptlibrary.config.FangsHeadConfig;
import com.tsfdl.cryptlibrary.data.spell.compatibility.FangsHeadLoader;
import net.minecraft.advancements.critereon.NbtPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/** 管理尖牙规则和服务端掉落结算。 */
public final class FangsHeadHooks {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<ResourceLocation, Rule> DEFAULTS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Class<? extends LivingEntity>> PARENTS = new HashMap<>();

    // 服务端切换资源后才使用新规则。值不能持有对应的 RecipeManager，以便旧资源被回收。
    private static final Map<RecipeManager, Map<ResourceLocation, Rule>> ACTIVE =
            Collections.synchronizedMap(new WeakHashMap<>());

    private FangsHeadHooks() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(FangsHeadHooks::reload);
    }

    public static synchronized void register(ResourceLocation id, Predicate<Context> condition,
                                             Function<Context, ItemStack> resultFactory) {
        Objects.requireNonNull(condition);
        Objects.requireNonNull(resultFactory);
        Rule rule = new Rule(r -> condition.test(r.context), r -> resultFactory.apply(r.context));
        if (DEFAULTS.putIfAbsent(Objects.requireNonNull(id), rule) != null)
            throw new IllegalArgumentException("Duplicate fang head ID: " + id);
    }

    public static synchronized void registerParent(ResourceLocation id, Class<? extends LivingEntity> parent) {
        if (PARENTS.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(parent)) != null)
            throw new IllegalArgumentException("Duplicate fang parent ID: " + id);
    }

    /** 同一次斩首的所有规则共享一份按需读取的实体 NBT。 */
    public static final class Roll {
        public final Context context;
        private CompoundTag snapshot;
        Roll(Context context) { this.context = context; }
        public CompoundTag nbt() {
            if (snapshot == null) snapshot = NbtPredicate.getEntityTagToCompare(context.killed());
            return snapshot;
        }
    }

    public record Rule(Predicate<Roll> condition, Function<Roll, ItemStack> result) {}

    private static synchronized void reload(AddReloadListenerEvent event) {
        var manager = event.getServerResources().getRecipeManager();
        event.addListener(new FangsHeadLoader(Map.copyOf(DEFAULTS), Map.copyOf(PARENTS),
                rules -> ACTIVE.put(manager, rules)));
    }

    /** 只在原生掷骰成功时追加掉落，单条异常不影响其他规则或原生结算。 */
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
        for (var extra : FangsHeadConfig.extras()) {
            if (killed.getType() != extra.entity()) continue;
            try {
                killed.spawnAtLocation(new ItemStack(extra.item()));
            } catch (RuntimeException ex) {
                LOG.error("Failed configured fang head {}", extra, ex);
            }
        }
    }
}
