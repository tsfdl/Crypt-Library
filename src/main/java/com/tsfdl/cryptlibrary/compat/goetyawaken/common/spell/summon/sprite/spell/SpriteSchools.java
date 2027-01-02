package com.tsfdl.cryptlibrary.compat.goetyawaken.common.spell.summon.sprite.spell;

import com.tsfdl.cryptlibrary.compat.goetyawaken.api.spell.summon.sprite.spell.AwakenSpriteVariants.School;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkRegistry;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** 觉醒编号 0 至 7 保持原义，扩展编号只在当前双端映射内使用。 */
public final class SpriteSchools {
    private SpriteSchools() {}

    public interface Numbered { int cryptLibrary$number(); }

    private static final int BASE = 8;
    private static final String KEY = "crypt_library:sprite_school";
    private static final Map<ResourceLocation, School> PENDING = new TreeMap<>(ResourceLocation::compareNamespaced);
    private record Index(List<ResourceLocation> ids, List<School> schools, Map<String, Integer> numbers) {}
    private static volatile Index index = new Index(List.of(), List.of(), Map.of());
    private static boolean frozen;

    public static synchronized void register(ResourceLocation id, School school) {
        if (frozen) throw new IllegalStateException("Sprite registration closed: " + id);
        if (!ModList.get().isLoaded("goetyawaken")) return;
        var previous = PENDING.putIfAbsent(Objects.requireNonNull(id), Objects.requireNonNull(school));
        if (previous != null) throw new IllegalArgumentException("Duplicate sprite school " + id
                + ": " + previous.texture() + " / " + school.texture());
    }

    public static synchronized void freeze() {
        if (frozen) return;
        frozen = true;
        if (PENDING.isEmpty()) return;
        var ids = List.copyOf(PENDING.keySet());
        Map<String, Integer> numbers = new HashMap<>();
        for (int i = 0; i < ids.size(); i++) numbers.put(ids.get(i).toString(), BASE + i);
        index = new Index(ids, List.copyOf(PENDING.values()), Map.copyOf(numbers));
        PENDING.clear();
        // 仅注册了扩展流派才要求双端校验。通道只参与 Forge 登录协商，不发送自定义实体数据。
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            String version = HexFormat.of().formatHex(digest.digest(ids.toString().getBytes(StandardCharsets.UTF_8)));
            NetworkRegistry.newSimpleChannel(new ResourceLocation("crypt_library", "sprite_schools"),
                    () -> version, version::equals, version::equals);
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    public static int select(int original, ItemStack wand) {
        if (original != -1) return original;
        var schools = index.schools;
        for (int i = 0; i < schools.size(); i++) if (schools.get(i).matches().test(wand)) return BASE + i;
        return original;
    }

    public static School get(int number) {
        var schools = index.schools;
        return number >= BASE && number - BASE < schools.size() ? schools.get(number - BASE) : null;
    }

    public static String[] names(String[] original) {
        var ids = index.ids;
        if (ids.isEmpty() || original.length != BASE) return original;
        var names = Arrays.copyOf(original, BASE + ids.size());
        for (int i = 0; i < ids.size(); i++) names[BASE + i] = ids.get(i).toString();
        return names;
    }

    public static void save(int number, CompoundTag tag) {
        if (get(number) != null) tag.putString(KEY, index.ids.get(number - BASE).toString());
        else tag.remove(KEY);
    }

    public static boolean remap(CompoundTag tag) {
        if (!tag.contains(KEY, Tag.TAG_STRING)) return true;
        var number = index.numbers.get(tag.getString(KEY));
        if (number == null) return false;
        tag.putInt("Variant", number);
        return true;
    }
}
