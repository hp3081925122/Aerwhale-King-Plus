package com.aerwhalekingplus.mixin;

import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.legacy.lost_aether.entity.AerwhaleKingEntity$ChargeTargetGoal", remap = false)
public interface ChargeGoalAccessor {
    @Accessor(value = "finalTargetPos", remap = false)
    Vec3 aerwhalekingplus$getFinalTargetPos();
}
