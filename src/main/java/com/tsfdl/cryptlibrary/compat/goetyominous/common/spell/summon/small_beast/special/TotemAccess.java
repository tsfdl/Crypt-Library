package com.tsfdl.cryptlibrary.compat.goetyominous.common.spell.summon.small_beast.special;

import com.tsfdl.cryptlibrary.common.spell.summon.station.StationSelection;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.UUID;

/** 由狼性图腾自身的公开方法实现。只声明实际使用的原生签名。 */
public interface TotemAccess extends StationSelection.Extension {
    List<LivingEntity> getServants();
    void addServant(LivingEntity mob);
    void removeServant(LivingEntity mob);
    boolean hasSpace();
    UUID getCreatedWarg();
    UUID getCreatedCerberus();
    void setCreatedWarg(UUID id);
    void setCreatedCerberus(UUID id);
    void releaseWarg(UUID id);
    void releaseCerberus(UUID id);
}
