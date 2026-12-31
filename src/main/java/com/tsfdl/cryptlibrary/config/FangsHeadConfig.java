package com.tsfdl.cryptlibrary.config;

import com.mojang.logging.LogUtils;
import com.tsfdl.cryptlibrary.data.spell.compatibility.FangsHeadLoader;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** 简单追加的精确实体掉落，不参与 Java 和数据包的 ID 覆盖。 */
public final class FangsHeadConfig {
    private static final Logger LOG = LogUtils.getLogger();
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

    private FangsHeadConfig() {}

    public record Extra(EntityType<?> entity, Item item) {}

    public static List<Extra> extras() {
        return extras;
    }

    public static void init(FMLJavaModLoadingContext context) {
        context.getModEventBus().addListener(FangsHeadConfig::configChanged);
        context.registerConfig(ModConfig.Type.COMMON, SPEC, "crypt_library-fangs_heads.toml");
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
}
