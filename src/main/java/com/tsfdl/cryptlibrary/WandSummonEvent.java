package com.tsfdl.cryptlibrary;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.entities.neutral.Minion;
import com.Polarice3.Goety.common.magic.SpellStat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModLoadingContext;

import java.util.Objects;

/** Restricted operations for one new servant during a real wand cast. */
public final class WandSummonEvent extends Event {
    private final CastContext cast;
    private final LivingEntity summoned;
    private final int potency;
    private boolean open = true;

    private WandSummonEvent(CastContext cast, LivingEntity summoned, int potency) {
        this.cast = cast;
        this.summoned = summoned;
        this.potency = potency;
    }

    public ServerLevel getLevel() { return cast.level; }
    public LivingEntity getCaster() { return cast.caster; }
    public ItemStack getWand() { return cast.wand; }
    public ISpell getSpell() { return cast.spell; }
    public SpellStat getStats() { return cast.stats; }
    public EntityType<?> getSummonedType() { return summoned.getType(); }
    /** SummonSap has no final potency argument; there this is the cast's SpellStat value only. */
    public int getPotency() { return potency; }

    public static void onMinionSummon(ISpell spell, LivingEntity caster, LivingEntity summoned) {
        if (!(summoned instanceof Minion minion) || caster == null || minion.isAddedToWorld()
                || minion.isRemoved() || !(minion.level() instanceof ServerLevel level)
                || !caster.getUUID().equals(minion.getOwnerId())) return;
        var cast = CastContext.match(level, caster, spell);
        if (cast != null) fire(level, caster, spell, minion, cast.stats.getPotency());
    }

    public void addBuff(MobEffectInstance effect) {
        checkOpen();
        summoned.addEffect(new MobEffectInstance(effect));
    }

    /** Obtain a writer during your Forge mod initialization, while its container is active. */
    public static PersistentDataWriter persistentDataWriter() {
        String namespace = ModLoadingContext.get().getActiveNamespace();
        if (namespace.equals("minecraft") || namespace.equals("forge")) {
            throw new IllegalStateException("No add-on mod namespace is active");
        }
        return new PersistentDataWriter(namespace);
    }

    public static final class PersistentDataWriter {
        private final String namespace;

        private PersistentDataWriter(String namespace) {
            this.namespace = namespace;
        }

        /** Store a copy beneath the namespace bound during initialization. End tags are not values. */
        public void put(WandSummonEvent event, String path, Tag value) {
            event.checkOpen();
            String key = new ResourceLocation(namespace, path).getPath();
            validateValue(Objects.requireNonNull(value));
            Tag copy = value.copy();
            CompoundTag root = event.summoned.getPersistentData();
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

    private void checkOpen() {
        if (!open) throw new IllegalStateException("Summon callback has finished");
    }

    public static void fire(ServerLevel level, LivingEntity caster, ISpell spell, LivingEntity summon, int potency) {
        var cast = CastContext.match(level, caster, spell);
        if (cast == null || summon.level() != level) return;
        if (summon instanceof Minion && !cast.claimMinion(summon)) return;
        var event = new WandSummonEvent(cast, summon, potency);
        try {
            MinecraftForge.EVENT_BUS.post(event);
        } finally {
            event.open = false;
        }
    }
}
