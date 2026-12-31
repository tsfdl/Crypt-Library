package com.tsfdl.cryptlibrary.common.item.equipment.compatibility;

import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.items.ModItems;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.tsfdl.cryptlibrary.api.item.equipment.compatibility.WandProxy;
import java.util.List;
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

/** 委托真实手持栈，沿用已接入条件、余额和法术派发事件的 DarkWand 调用链。 */
final class WandDelegate implements WandProxy {
    private final Item item;

    WandDelegate(Item item) {
        this.item = item;
    }

    static DarkWand wand() {
        return (DarkWand) ModItems.DARK_WAND.get();
    }

    private ItemStack check(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != item || stack.getMaxStackSize() != 1) {
            throw new IllegalArgumentException("魔杖代理与实际物品栈不匹配：" + item);
        }
        return stack;
    }

    @Override
    public @Nullable SpellType getSpellType(ItemStack stack) {
        return WandRegistry.primary(check(stack));
    }

    @Override
    public List<SpellType> getSpellTypes(ItemStack stack) {
        return WandRegistry.types(check(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = check(player.getItemInHand(hand));
        boolean idle = !player.isUsingItem();
        try (var ignored = WandUse.enter(player, stack)) {
            var result = wand().use(level, player, hand);
            // consume 也可能是瞬发或未成功使用，只有服务端实际开始使用才建立持续状态。
            if (idle && player.isUsingItem() && player.getUseItem() == stack && player.getUsedItemHand() == hand) {
                WandUse.started(player, hand, stack);
            }
            return result;
        }
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int remaining) {
        if (stack.isEmpty() || stack.getItem() == item) WandUse.stopped(entity, item);
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        try (var ignored = WandUse.enter(player, check(stack))) {
            wand().onCraftedBy(stack, level, player);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        try (var ignored = WandUse.enter(entity instanceof LivingEntity living ? living : null, check(stack))) {
            wand().inventoryTick(stack, level, entity, slot, selected);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        try (var ignored = WandUse.enter(context.getPlayer(), check(context.getItemInHand()))) {
            return wand().useOn(context);
        }
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        try (var ignored = WandUse.enter(player, check(stack))) {
            return wand().interactLivingEntity(stack, player, target, hand);
        }
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        try (var ignored = WandUse.enter(player, check(stack))) {
            return wand().onLeftClickEntity(stack, player, target);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        check(stack);
        return wand().getUseDuration(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        check(stack);
        return wand().getUseAnimation(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        try (var ignored = WandUse.enter(entity, check(stack))) {
            wand().onUseTick(level, entity, stack, remaining);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        try (var ignored = WandUse.enter(entity, check(stack))) {
            wand().releaseUsing(stack, level, entity, remaining);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        try (var ignored = WandUse.enter(entity, check(stack))) {
            return wand().finishUsingItem(stack, level, entity);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flags) {
        check(stack);
        wand().appendHoverText(stack, level, lines, flags);
    }

    @Override
    public int SoulUse(LivingEntity entity, ItemStack stack) {
        try (var ignored = WandUse.enter(entity, check(stack))) {
            return wand().SoulUse(entity, stack);
        }
    }

    @Override
    public int SoulCost(ItemStack stack) {
        check(stack);
        return wand().SoulCost(stack);
    }

    @Override
    public int CastDuration(ItemStack stack) {
        check(stack);
        return wand().CastDuration(stack);
    }

    @Override
    public int Cooldown(ItemStack stack) {
        check(stack);
        return wand().Cooldown(stack);
    }

    @Override
    public int ShotsFired(ItemStack stack) {
        check(stack);
        return wand().ShotsFired(stack);
    }
}
