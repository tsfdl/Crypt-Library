package com.tsfdl.cryptlibrary.api.spell.summon;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.tsfdl.cryptlibrary.common.spell.casting.CastContext;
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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Goety 2.5.62.2 服务端魔杖直接召唤的同步通知，不可取消。按 Forge 事件优先级处理。
 * 通知发生在原生召唤流程中，不能据此认定最终入世界成功。不得跨回调持有游戏对象。
 * 每个实体在一次 SpellResult 内最多通知一次。无匹配施法上下文时不发布。
 */
public final class WandSummonEvent extends Event {
    private final ServerLevel level;
    private final LivingEntity caster;
    private final ItemStack wand;
    private final ISpell spell;
    private final SpellStat stats;
    private final LivingEntity summoned;
    private final int potency;
    private boolean open = true;

    private WandSummonEvent(ServerLevel level, LivingEntity caster, ItemStack wand, ISpell spell,
                            SpellStat stats, LivingEntity summoned, int potency) {
        this.level = level;
        this.caster = caster;
        this.wand = wand;
        this.spell = spell;
        this.stats = stats;
        this.summoned = summoned;
        this.potency = potency;
    }

    public ServerLevel getLevel() { return level; }
    public LivingEntity getCaster() { return caster; }
    public ItemStack getWand() { return wand; }
    public ISpell getSpell() { return spell; }
    public SpellStat getStats() { return stats; }
    public EntityType<?> getSummonedType() { return summoned.getType(); }

    /** 常规召唤与幻翼取该接点实际强效，SummonSap 补充路径只取该次 SpellStat 的强效。 */
    public int getPotency() { return potency; }

    /** 按原版合并规则添加效果副本，不改变实体基础属性。 */
    public void addBuff(MobEffectInstance effect) {
        checkOpen();
        summoned.addEffect(new MobEffectInstance(effect));
    }

    /** 在调用模组自己的 Forge 初始化阶段取得写入器，绑定当时的模组命名空间。 */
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

        /** 只在同步回调内向已绑定的命名空间写入副本，拒绝结束标签及非复合根节点。 */
        public void put(WandSummonEvent event, String path, Tag value) {
            event.checkOpen();
            String key = ResourceLocation.fromNamespaceAndPath(namespace, path).getPath();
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

    /** 供图书馆同步派发，回调结束后关闭写入权限。 */
    public static void fire(ServerLevel level, LivingEntity caster, ISpell spell, LivingEntity summoned, Integer potency) {
        var cast = CastContext.claimSummon(level, caster, spell, summoned);
        if (cast == null) return;
        var event = new WandSummonEvent(level, caster, cast.wand(), spell, cast.stats(), summoned,
                potency != null ? potency : cast.stats().getPotency());
        try {
            MinecraftForge.EVENT_BUS.post(event);
        } finally {
            event.open = false;
        }
    }
}
