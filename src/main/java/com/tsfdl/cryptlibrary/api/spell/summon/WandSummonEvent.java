package com.tsfdl.cryptlibrary.api.spell.summon;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.tsfdl.cryptlibrary.common.spell.summon.SummonData;
import com.tsfdl.cryptlibrary.common.spell.summon.SummonHooks;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

/**
 * Goety 2.5.62.3 服务端魔杖直接召唤的同步通知，不可取消。按 Forge 事件优先级处理。
 * 通知发生在原生召唤流程中，不能据此认定最终入世界成功。不得跨回调持有游戏对象。
 * 每个实体在一次 SpellResult 内最多通知一次。无匹配施法上下文时不发布。
 */
public final class WandSummonEvent extends Event {
    private final SummonData data;

    private WandSummonEvent(SummonData data) {
        this.data = data;
    }

    public ServerLevel getLevel() { return data.level; }
    public LivingEntity getCaster() { return data.caster; }
    public ItemStack getWand() { return data.wand; }
    public ISpell getSpell() { return data.spell; }
    public SpellStat getStats() { return data.stats; }
    public EntityType<?> getSummonedType() { return data.summonedType; }

    /** 常规召唤与幻翼取该接点实际强效，SummonSap 补充路径只取该次 SpellStat 的强效。 */
    public int getPotency() { return data.potency; }

    /** 仅在当前通知内操作寿命，不对外暴露仆从实体。 */
    public SummonLifespan lifespan() { return new SummonLifespan(data::target); }

    /** 按原版合并规则添加效果副本，不改变实体基础属性。 */
    public void addBuff(MobEffectInstance effect) {
        data.addBuff(effect);
    }

    /** 在调用模组自己的 Forge 初始化阶段取得写入器，绑定当时的模组命名空间。 */
    public static PersistentDataWriter persistentDataWriter() {
        return new PersistentDataWriter(SummonData.activeNamespace());
    }

    public static final class PersistentDataWriter {
        private final String namespace;

        private PersistentDataWriter(String namespace) {
            this.namespace = namespace;
        }

        /** 只在同步回调内向已绑定的命名空间写入副本，拒绝结束标签及非复合根节点。 */
        public void put(WandSummonEvent event, String path, Tag value) {
            event.data.put(namespace, path, value);
        }
    }

    /** 供图书馆同步派发，回调结束后关闭写入权限。 */
    public static void fire(ServerLevel level, LivingEntity caster, ISpell spell, LivingEntity summoned, Integer potency) {
        SummonHooks.dispatch(level, caster, spell, summoned, potency, WandSummonEvent::new);
    }
}
