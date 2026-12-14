package com.tsfdl.cryptlibrary;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tsfdl.cryptlibrary.FangsHeadRegistry.Roll;
import com.tsfdl.cryptlibrary.FangsHeadRegistry.Rule;
import net.minecraft.advancements.critereon.NbtPredicate;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.commands.arguments.NbtPathArgument.NbtPath;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction.MergeStrategy;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** data/<namespace>/fangs_heads/<path>.json. Only the winning file for an ID is read. */
final class FangsHeadLoader extends SimplePreparableReloadListener<Map<ResourceLocation, Rule>> {
    private static final Gson GSON = new Gson();

    private static JsonObject document(java.io.Reader reader) throws IOException {
        var input = new JsonReader(reader);
        var json = GSON.getAdapter(JsonObject.class).read(input);
        if (json == null || input.peek() != JsonToken.END_DOCUMENT)
            throw new IllegalArgumentException("Expected a single JSON object");
        return json;
    }

    private static final FileToIdConverter FILES = FileToIdConverter.json("fangs_heads");
    private final Map<ResourceLocation, Rule> defaults;
    private final Map<ResourceLocation, Class<? extends LivingEntity>> parents;
    private final Consumer<Map<ResourceLocation, Rule>> publish;

    FangsHeadLoader(Map<ResourceLocation, Rule> defaults,
                    Map<ResourceLocation, Class<? extends LivingEntity>> parents,
                    Consumer<Map<ResourceLocation, Rule>> publish) {
        this.defaults = defaults;
        this.parents = parents;
        this.publish = publish;
    }

    @Override
    protected Map<ResourceLocation, Rule> prepare(ResourceManager manager, ProfilerFiller profiler) {
        var next = new LinkedHashMap<>(defaults);
        FILES.listMatchingResources(manager).forEach((file, resource) -> {
            var key = FILES.fileToId(file);
            // Even a malformed override shadows the Java default until removed.
            Rule original = next.remove(key);
            try (var reader = resource.openAsReader()) {
                var json = document(reader);
                if (json.has("enabled") && !GsonHelper.isBooleanValue(json, "enabled"))
                    throw new IllegalArgumentException("Expected boolean enabled");
                if (!GsonHelper.getAsBoolean(json, "enabled", true)) return;
                next.put(key, parse(json, original));
            } catch (IOException | RuntimeException | CommandSyntaxException ex) {
                next.remove(key);
                FangsHeadRegistry.LOG.warn("Ignoring fang head {}: {}", file, ex.getMessage());
            }
        });
        return Map.copyOf(next);
    }

    @Override
    protected void apply(Map<ResourceLocation, Rule> rules, ResourceManager manager, ProfilerFiller profiler) {
        publish.accept(rules);
    }

    private Rule parse(JsonObject json, Rule original) throws CommandSyntaxException {
        fields(json, "enabled", "entity", "tag", "parent", "entity_nbt", "result");
        int selectors = (json.has("entity") ? 1 : 0) + (json.has("tag") ? 1 : 0) + (json.has("parent") ? 1 : 0);
        Predicate<Roll> condition;
        if (selectors == 0 && original != null && !json.has("entity_nbt")) {
            condition = original.condition();
        } else if (selectors != 1) {
            throw new IllegalArgumentException("Expected one entity, tag or parent selector");
        } else if (json.has("entity")) {
            var type = entity(GsonHelper.getAsString(json, "entity"));
            condition = r -> r.context.killed().getType() == type;
        } else if (json.has("tag")) {
            var tag = TagKey.create(Registries.ENTITY_TYPE, id(GsonHelper.getAsString(json, "tag")));
            condition = r -> r.context.killed().getType().is(tag);
        } else {
            var key = id(GsonHelper.getAsString(json, "parent"));
            var parent = parents.get(key);
            if (parent == null) throw new IllegalArgumentException("Unknown parent " + key);
            condition = r -> parent.isInstance(r.context.killed());
        }
        if (json.has("entity_nbt")) {
            var predicate = new NbtPredicate(CraftingHelper.getNBT(json.get("entity_nbt")));
            condition = condition.and(r -> predicate.matches(r.nbt()));
        }
        return new Rule(condition, result(GsonHelper.getAsJsonObject(json, "result")));
    }

    private static Function<Roll, ItemStack> result(JsonObject json) throws CommandSyntaxException {
        fields(json, "item", "count", "nbt", "copy_nbt");
        var item = item(GsonHelper.getAsString(json, "item"));
        int count = json.has("count") ? GsonHelper.getAsBigDecimal(json, "count").intValueExact() : 1;
        if (count <= 0) throw new IllegalArgumentException("Expected positive count");
        CompoundTag fixed = json.has("nbt") ? CraftingHelper.getNBT(json.get("nbt")) : null;
        var copies = new ArrayList<Copy>();
        if (json.has("copy_nbt")) {
            for (var element : GsonHelper.getAsJsonArray(json, "copy_nbt")) {
                var op = element.getAsJsonObject();
                fields(op, "source", "target", "op");
                var strategy = MergeStrategy.getByName(GsonHelper.getAsString(op, "op", "replace"));
                copies.add(new Copy(path(op, "source"), path(op, "target"), Objects.requireNonNull(strategy)));
            }
        }
        return roll -> {
            var stack = new ItemStack(item, count);
            if (fixed != null) stack.setTag(fixed.copy());
            for (var copy : copies) copy.apply(roll.nbt(), stack);
            return stack;
        };
    }

    private record Copy(NbtPath source, NbtPath target, MergeStrategy strategy) {
        void apply(CompoundTag snapshot, ItemStack stack) {
            try {
                var values = source.get(snapshot);
                if (!values.isEmpty()) strategy.merge(stack.getOrCreateTag(), target, values);
            } catch (CommandSyntaxException ignored) {
                // Match vanilla CopyNbtFunction: a missing path skips this operation only.
            }
        }
    }

    private static NbtPath path(JsonObject op, String key) throws CommandSyntaxException {
        if (!GsonHelper.isStringValue(op, key) || op.get(key).getAsString().isBlank())
            throw new IllegalArgumentException("Expected nonblank NBT path in " + key);
        var reader = new StringReader(op.get(key).getAsString());
        var path = NbtPathArgument.nbtPath().parse(reader);
        if (reader.canRead()) throw new IllegalArgumentException("Trailing input in " + key);
        return path;
    }

    private static void fields(JsonObject json, String... allowed) {
        var keys = List.of(allowed);
        for (String key : json.keySet()) {
            if (!keys.contains(key)) throw new IllegalArgumentException("Unknown field " + key);
        }
    }

    private static ResourceLocation id(String name) {
        var id = ResourceLocation.tryParse(name);
        if (id == null || id.getPath().isEmpty()) throw new IllegalArgumentException("Invalid ID " + name);
        return id;
    }

    static EntityType<?> entity(String name) {
        var key = id(name);
        if (!ForgeRegistries.ENTITY_TYPES.containsKey(key)) throw new IllegalArgumentException("Unknown entity " + key);
        return ForgeRegistries.ENTITY_TYPES.getValue(key);
    }

    static Item item(String name) {
        var key = id(name);
        if (!ForgeRegistries.ITEMS.containsKey(key) || ForgeRegistries.ITEMS.getValue(key) == Items.AIR)
            throw new IllegalArgumentException("Invalid item " + key);
        return ForgeRegistries.ITEMS.getValue(key);
    }
}
