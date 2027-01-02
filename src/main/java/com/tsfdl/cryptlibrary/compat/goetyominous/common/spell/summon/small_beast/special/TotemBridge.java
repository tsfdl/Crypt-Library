package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import com.Polarice3.Goety.common.blocks.entities.TrainingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * 凶兆不在编译类路径中。只在使用其功能时按 3.1.4 公开方法的完整参数取得句柄。
 * 仅缓存类与方法，不保留服务器、世界、玩家、图腾或存档数据。
 */
final class TotemBridge {
    private TotemBridge() {}

    private static final String ROOT = "com.qiuyue.goetyominous.common.";
    private static final Class<?> HOOKS = type("blocks.entities.WolfTotemHooks");
    static final Class<?> WARG = type("entities.ally.mobs.Warg");
    static final Class<?> FUSION = type("entities.ally.mobs.Cerberus");
    private static final Method GET = method(HOOKS, "getTotem", LivingEntity.class);
    private static final Method CAN_USE = method(HOOKS, "canUseTotem", LivingEntity.class);
    static final Slots WARGS = new Slots(type("world.WargTotemData"));
    static final Slots FUSIONS = new Slots(type("world.CerberusTotemData"));

    static TrainingBlockEntity get(LivingEntity mob) {
        return (TrainingBlockEntity) call(GET, null, mob);
    }

    static boolean eligible(LivingEntity mob) {
        return (boolean) call(CAN_USE, null, mob);
    }

    static final class Slots {
        private final Method get, canCreate, register, unregister;

        Slots(Class<?> owner) {
            get = method(owner, "get", ServerLevel.class);
            canCreate = method(owner, "canCreate", UUID.class, ResourceKey.class, BlockPos.class);
            register = method(owner, "register", UUID.class, UUID.class, ResourceKey.class, BlockPos.class);
            unregister = method(owner, "unregister", UUID.class);
        }

        boolean available(ServerLevel level, UUID owner, BlockPos pos) {
            return (boolean) call(canCreate, call(get, null, level), owner, level.dimension(), pos);
        }

        void register(ServerLevel level, LivingEntity mob, UUID owner, BlockPos pos) {
            call(register, call(get, null, level), mob.getUUID(), owner, level.dimension(), pos);
        }

        void release(ServerLevel level, UUID id) {
            call(unregister, call(get, null, level), id);
        }
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(ROOT + name, false, TotemBridge.class.getClassLoader());
        } catch (ClassNotFoundException failure) {
            throw new IllegalStateException("Missing Ominous totem class " + name, failure);
        }
    }

    private static Method method(Class<?> owner, String name, Class<?>... args) {
        try {
            return owner.getMethod(name, args);
        } catch (NoSuchMethodException failure) {
            throw new IllegalStateException("Missing Ominous totem method " + name, failure);
        }
    }

    private static Object call(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Ominous totem call failed: " + method, failure);
        }
    }
}
