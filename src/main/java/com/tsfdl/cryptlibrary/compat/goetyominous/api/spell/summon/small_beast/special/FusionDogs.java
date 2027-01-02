package com.tsfdl.cryptlibrary.compat.goetyominous.api.spell.summon.small_beast.special;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special.FusionSelection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.function.*;

/**
 * 凶兆 3.1.4 融合犬。公共初始化按唯一稳定 ID 登记，交互时按命名空间、路径顺序检查。
 * 母体计入总数和各类用量，按具体实体类型统计。材料和母体都未匹配时继续凶兆原逻辑。
 * 工厂仅创建未入世界的新仆从，不得消耗材料。产物须实现 IServant、能认主、能绑定图腾，
 * 并继承 Cerberus 或加入 crypt_library:fusion_dogs。另有坐狼身份时加入 crypt_library:wargs。
 * 两类分别检查，基类和同类标签同时命中只登记一次。特效仅在融合成功后调用。
 */
public final class FusionDogs {
    private FusionDogs() {}

    public record Context(ServerLevel level, Player owner, TrainingBlockEntity totem,
                          LivingEntity mother, List<LivingEntity> participants) {}

    public static void register(ResourceLocation id, Predicate<LivingEntity> mother, Predicate<ItemStack> material,
                                int materialCount, int total, Map<EntityType<?>, Integer> counts,
                                Function<Context, ? extends LivingEntity> factory,
                                BiConsumer<ServerLevel, LivingEntity> effect) {
        FusionSelection.register(id, mother, material, materialCount, total, counts, factory, effect);
    }
}
