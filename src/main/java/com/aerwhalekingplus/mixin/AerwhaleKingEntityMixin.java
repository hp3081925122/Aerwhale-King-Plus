package com.aerwhalekingplus.mixin;

import com.aerwhalekingplus.AerwhaleKingPlus;
import com.aerwhalekingplus.config.KingConfig;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = AerwhaleKingEntity.class, remap = false)
public abstract class AerwhaleKingEntityMixin {
    @Redirect(method = "reset", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z", remap = true))
    private boolean aerwhalekingplus$skipSongstone(Level level, BlockPos pos, BlockState state) {
        if (AerwhaleKingPlus.isVirtual((AerwhaleKingEntity) (Object) this)) {
            return false;
        }
        return level.setBlockAndUpdate(pos, state);
    }

    @Redirect(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"), remap = true)
    private boolean aerwhalekingplus$projectileImmunity(DamageSource source, TagKey<DamageType> tag) {
        if (tag == DamageTypeTags.IS_PROJECTILE && !KingConfig.PROJECTILE_IMMUNE.get() && source.getEntity() != (Object) this) {
            return false;
        }
        return source.is(tag);
    }
}
