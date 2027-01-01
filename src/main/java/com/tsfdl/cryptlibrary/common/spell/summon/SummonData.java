package com.tsfdl.cryptlibrary.common.spell.summon;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SpellStat;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModLoadingContext;

/** 每次通知独立持有写入目标。回调结束后释放该实体，保留事件的只读信息。 */
public final class SummonData {
    public final ServerLevel level;
    public final LivingEntity caster;
    public final ItemStack wand;
    public final ISpell spell;
    public final SpellStat stats;
    public final EntityType<?> summonedType;
    public final int potency;
    private LivingEntity summoned;

    SummonData(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell,
               SpellStat stats, LivingEntity summoned, int potency) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        this.stats = stats;
        this.summoned = summoned;
        this.summonedType = summoned.getType();
        this.potency = potency;
    }

    void close() {
        summoned = null;
    }

    private LivingEntity target() {
        if (summoned == null) throw new IllegalStateException("Summon callback has finished");
        return summoned;
    }

    public void addBuff(MobEffectInstance effect) {
        target().addEffect(new MobEffectInstance(effect));
    }

    /** 在创建写入器时绑定附属命名空间，避免派发时重新读取当前模组。 */
    public static String activeNamespace() {
        String namespace = ModLoadingContext.get().getActiveNamespace();
        if (namespace.equals("minecraft") || namespace.equals("forge")) {
            throw new IllegalStateException("No add-on mod namespace is active");
        }
        return namespace;
    }

    public void put(String namespace, String path, Tag value) {
        LivingEntity target = target();
        String key = ResourceLocation.fromNamespaceAndPath(namespace, path).getPath();
        validateValue(Objects.requireNonNull(value));
        Tag copy = value.copy();
        CompoundTag root = target.getPersistentData();
        if (root.contains(namespace) && !root.contains(namespace, Tag.TAG_COMPOUND)) {
            throw new IllegalStateException("Persistent namespace already holds non-compound data: " + namespace);
        }
        CompoundTag domain = root.getCompound(namespace);
        domain.put(key, copy);
        root.put(namespace, domain);
    }

    private static void validateValue(Tag value) {
        if (value.getId() == Tag.TAG_END) {
            throw new IllegalArgumentException("End tags cannot be stored as persistent values");
        }
        if (value instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                validateValue(compound.get(key));
            }
        } else if (value instanceof ListTag list) {
            for (Tag child : list) {
                validateValue(child);
            }
        }
    }
}
