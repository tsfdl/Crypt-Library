package com.tsfdl.cryptlibrary.api.item.equipment.compatibility;

import com.Polarice3.Goety.api.magic.SpellType;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandRegistry;
import java.util.List;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Goety 2.5.62.2 的魔杖功能委托。物品注册完成后在两端的公共初始化阶段注册一次。
 * 只接受最大堆叠数为 1 的物品，建议用于装备，其他用途及自定义同步由接入方维护。
 * 原物品决定何时使用魔杖功能。每个回调只转发一次，不要同时再调用 DarkWand。
 * 持续使用期间还须转发时长、动画、每刻使用、释放、完成和停止回调。
 * 已有 IWand 沿用其原生聚晶容器和同步方法。注册不会改变物品类型。
 * 对已有 IWand，加载服务仅在无参调用能唯一追溯到 ItemStack.getItem() 时接入注册派系。
 * 来源不明时沿用原结果。持有实际栈的接入方可直接使用本接口的带栈查询。
 */
public interface WandProxy {
    /** 优先推荐普通派系。按实际栈动态计算，重复注册返回同一代理，普通派系取并集。 */
    static WandProxy register(Item item, Function<ItemStack, List<SpellType>> types) {
        return WandRegistry.register(item, types, null, null);
    }

    /**
     * 只有确实需要单值查询时才指定主派系。传入提供者的模组 ID 用于冲突诊断。
     * 同一物品只能有一个主派系提供者，第二次声明立即抛错。主派系同时计入派系列表。
     */
    static WandProxy register(Item item, Function<ItemStack, List<SpellType>> types,
                              String modId, Function<ItemStack, SpellType> primary) {
        return WandRegistry.register(item, types, java.util.Objects.requireNonNull(modId),
                java.util.Objects.requireNonNull(primary));
    }

    /** 只追加普通派系，不赋予魔杖功能。允许先于注册调用，也可用于已有 IWand。 */
    static void addSpellTypes(Item item, Function<ItemStack, List<SpellType>> types) {
        WandRegistry.append(item, types);
    }

    /** 无主派系时沿用原生单值，非 IWand 返回 null，不从普通列表推断。 */
    @Nullable SpellType getSpellType(ItemStack stack);
    /** 合并原生列表、主派系和普通派系，按首次出现顺序去重。 */
    List<SpellType> getSpellTypes(ItemStack stack);

    InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand);

    /** 即便释放事件被取消，原物品也应在 onStopUsing 中转发此回调。 */
    void onStopUsing(ItemStack stack, LivingEntity entity, int remaining);

    void onCraftedBy(ItemStack stack, Level level, Player player);
    /** 即使未选中也要转发，本体在此更新聚晶、施法时长及消耗。 */
    void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected);
    InteractionResult useOn(UseOnContext context);
    InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand);
    boolean onLeftClickEntity(ItemStack stack, Player player, Entity target);
    int getUseDuration(ItemStack stack);
    UseAnim getUseAnimation(ItemStack stack);
    void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining);
    void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining);
    ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity);
    void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flags);
    int SoulUse(LivingEntity entity, ItemStack stack);
    int SoulCost(ItemStack stack);
    int CastDuration(ItemStack stack);
    int Cooldown(ItemStack stack);
    int ShotsFired(ItemStack stack);
}
