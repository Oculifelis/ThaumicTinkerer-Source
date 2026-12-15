package com.thaumaturgictinkerer.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The number of equal-value pickups represented by one merged orb entity. */
@Mixin(ExperienceOrb.class)
public interface ExperienceOrbAccessor {
    @Accessor("count")
    int tinkerer$getCount();

    @Accessor("count")
    void tinkerer$setCount(int count);
}
