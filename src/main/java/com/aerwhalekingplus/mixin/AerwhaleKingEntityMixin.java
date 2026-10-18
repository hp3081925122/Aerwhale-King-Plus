package com.aerwhalekingplus.mixin;

import com.aerwhalekingplus.AerwhaleKingPlus;
import com.aerwhalekingplus.ai.KingBrain;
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
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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

    @Inject(method = "customServerAiStep", at = @At("TAIL"), remap = true)
    private void aerwhalekingplus$skillPhasing(CallbackInfo ci) {
        AerwhaleKingEntity king = (AerwhaleKingEntity) (Object) this;
        if (king.level().isClientSide() || king.getDungeon() == null) {
            return;
        }
        KingBrain brain = KingBrain.of(king);
        if (king.isStunned()) {
            brain.phaseTicks = 0;
            return;
        }
        if (brain.busy) {
            king.noPhysics = true;
            return;
        }
        if (brain.phaseTicks <= 0) {
            return;
        }
        king.noPhysics = true;
        brain.phaseTicks--;
        if (king.getY() > king.getDungeon().originCoordinates().y + 2.0) {
            brain.phaseTicks = 0;
        }
        if (brain.phaseTicks == 0 && KingConfig.DEBUG_LOGGING.get()) {
            AerwhaleKingPlus.LOGGER.info("[AerwhaleKingPlus] king {} phasing ended at y {}", king.getId(), String.format("%.1f", king.getY()));
        }
    }

    @ModifyConstant(method = "hurt", constant = @Constant(floatValue = 0.3F), remap = true)
    private float aerwhalekingplus$damageScale(float value) {
        if (KingConfig.DAMAGE_CAP.get()) {
            return value;
        }
        return 1.0F;
    }

    @ModifyConstant(method = "hurt", constant = {@Constant(floatValue = 5.0F), @Constant(floatValue = 18.0F)}, remap = true)
    private float aerwhalekingplus$damageLimit(float value) {
        if (KingConfig.DAMAGE_CAP.get()) {
            return value;
        }
        return Float.MAX_VALUE;
    }
}
