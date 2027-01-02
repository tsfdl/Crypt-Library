package com.tsfdl.cryptlibrary.compat.goety_finesse.common.item.equipment.compatibility;

import com.Polarice3.Goety.utils.FocusReservation;
import com.Polarice3.Goety.utils.WandUtil;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandData;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandRegistry;
import com.tsfdl.cryptlibrary.common.item.equipment.compatibility.WandUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.config.ConfigTracker;

/** 巧思 1.17.5 的聚晶管理入口。只在巧思自己的操作中补充代理，不改变全局查杖行为。 */
public final class FinesseFocus {
    private FinesseFocus() {}

    // 调用点来自巧思自己的 Mixin，签名与原 WandUtil 一致。原生魔杖保留其他附属的查找行为。
    public static ItemStack findWand(LivingEntity entity) {
        return WandUse.selectWand(entity, args -> WandUtil.findWand(entity));
    }

    public static ItemStack findFocus(LivingEntity entity) {
        return WandUse.selectFocus(entity, args -> WandUtil.findFocus(entity));
    }

    public static void releaseReservation(Player player, ItemStack wand) {
        if (player.level().isClientSide || !WandRegistry.needsProxy(wand)) return;
        var data = WandData.read(wand, wand.getTag());
        if (data == null || !data.hasUUID("BindToken")) return;

        // 读取巧思实际加载的 COMMON 配置，未就绪时保持原数据。切换时只解约，不复制聚晶。
        var config = ConfigTracker.INSTANCE.fileMap().get("goety_finesse-common.toml");
        if (config == null || !"goety_finesse".equals(config.getModId())) return;
        var values = config.getConfigData();
        if (values == null || !Boolean.FALSE.equals(values.get("focusRevert.restoreVanilla"))) return;
        FocusReservation.release(player, wand);
        data.remove("BindToken");
        data.remove("FocusDisplay");
        WandData.clearReservationCache(wand);
    }
}
