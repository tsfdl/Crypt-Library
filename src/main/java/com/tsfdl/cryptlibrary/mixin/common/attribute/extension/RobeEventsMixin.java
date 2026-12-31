package com.tsfdl.cryptlibrary.mixin.common.attribute.extension;

import com.Polarice3.Goety.common.events.RobeEvents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.tsfdl.cryptlibrary.api.attribute.extension.CryptRobeAttributes.Group;
import com.tsfdl.cryptlibrary.common.attribute.extension.RobeResistances;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

// Goety 2.5.62.2 只写回一次总伤害，独立的 Forge 监听无法修改各件长袍的原生减伤乘区。
@Mixin(value = RobeEvents.class, remap = false)
abstract class RobeEventsMixin {
    private static final String HURT = "HurtEvent(Lnet/minecraftforge/event/entity/living/LivingHurtEvent;)V";
    private static final String FIND = "Lcom/Polarice3/Goety/utils/CuriosFinder;";
    private static final String CHECK = "(Lnet/minecraft/world/entity/LivingEntity;)Z";
    private static final String CURIO = FIND + "hasCurio(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/Item;)Z";

    // 保留实际穿戴结果。仅在未装备时对局部变量 2 中的当前伤害应用独立抗性。
    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasFrostRobes" + CHECK), require = 1, allow = 1)
    private static boolean cryptLibrary$frost(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(RobeResistances.withoutRobe(event, Group.FROST, damage.get()));
        return worn;
    }

    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasAbyssRobes" + CHECK), require = 1, allow = 1)
    private static boolean cryptLibrary$abyss(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(RobeResistances.withoutRobe(event, Group.DROWNING, damage.get()));
        return worn;
    }

    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasNetherRobe" + CHECK), require = 1, allow = 1)
    private static boolean cryptLibrary$nether(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                               @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(RobeResistances.withoutNetherRobe(event, damage.get()));
        return worn;
    }

    // 三个 hasCurio 调用依次判断头巾、华丽长袍和风暴长袍。跳过头巾。
    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = CURIO, ordinal = 1), require = 1, allow = 1)
    private static boolean cryptLibrary$grand(LivingEntity target, Item item, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target, item);
        if (!worn) damage.set(RobeResistances.withoutRobe(event, Group.CASTING, damage.get()));
        return worn;
    }

    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = CURIO, ordinal = 2), require = 1, allow = 1)
    private static boolean cryptLibrary$storm(LivingEntity target, Item item, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target, item);
        if (!worn) damage.set(RobeResistances.withoutRobe(event, Group.SHOCK, damage.get()));
        return worn;
    }

    // 女巫或术士的短路判断只有右侧也失败时才走无袍分支。保留后续第二次术士配置选择。
    @WrapOperation(method = HURT, at = @At(value = "INVOKE", target = FIND + "hasWarlockRobe" + CHECK, ordinal = 0), require = 1, allow = 1)
    private static boolean cryptLibrary$magic(LivingEntity target, Operation<Boolean> original, LivingHurtEvent event,
                                              @Local(index = 2) LocalFloatRef damage) {
        boolean worn = original.call(target);
        if (!worn) damage.set(RobeResistances.withoutRobe(event, Group.MAGIC, damage.get()));
        return worn;
    }

    // 局部变量 3 保存剩余倍率。第 1、2 号读取属于原生取消与狱火上限判定，只修改参与乘法的读取。
    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 0), require = 1, allow = 1)
    private static float cryptLibrary$frostFactor(float factor, LivingHurtEvent event) {
        return RobeResistances.worn(event, Group.FROST, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 3), require = 1, allow = 1)
    private static float cryptLibrary$hellfireFactor(float factor, LivingHurtEvent event) {
        return RobeResistances.worn(event, Group.HELLFIRE, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 4), require = 1, allow = 1)
    private static float cryptLibrary$fireFactor(float factor, LivingHurtEvent event) {
        return RobeResistances.worn(event, Group.FIRE, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 5), require = 1, allow = 1)
    private static float cryptLibrary$shockFactor(float factor, LivingHurtEvent event) {
        return RobeResistances.worn(event, Group.SHOCK, factor);
    }

    @ModifyVariable(method = HURT, index = 3, at = @At(value = "LOAD", ordinal = 6), require = 1, allow = 1)
    private static float cryptLibrary$magicFactor(float factor, LivingHurtEvent event) {
        return RobeResistances.worn(event, Group.MAGIC, factor);
    }

    // 在深渊长袍的乘法前修改传入倍率，允许与其他结果修改组合。
    @ModifyExpressionValue(method = HURT, at = @At(value = "CONSTANT", args = "floatValue=0.5"), require = 1, allow = 1)
    private static float cryptLibrary$drowningFactor(float factor, LivingHurtEvent event) {
        return RobeResistances.worn(event, Group.DROWNING, factor);
    }

    // 只调整施法检查后保存的减半伤害，避开头巾生命值检查，满减时不做除法。
    @ModifyVariable(method = HURT, index = 2, at = @At("STORE"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/utils/MobUtil;isSpellCasting" + CHECK),
                    to = @At(value = "INVOKE", target = CURIO, ordinal = 2)), require = 1, allow = 1)
    private static float cryptLibrary$castingDamage(float halfDamage, LivingHurtEvent event) {
        return halfDamage * (2F * RobeResistances.worn(event, Group.CASTING, 0.5F));
    }
}
