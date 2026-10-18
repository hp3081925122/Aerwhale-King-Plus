package com.aerwhalekingplus.ai;

import com.aerwhalekingplus.config.KingConfig;
import com.aetherteam.aether.entity.monster.AbstractWhirlwind;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;

import java.util.List;

public final class KingCombat {
    private KingCombat() {
    }

    public static boolean isValidTarget(Entity e) {
        if (!(e instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }
        if (e instanceof AerwhaleKingEntity || e instanceof AbstractWhirlwind) {
            return false;
        }
        if (e instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return true;
    }

    public static List<LivingEntity> enemies(Level level, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        double r2 = radius * radius;
        return level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(e) && e.position().add(0, e.getBbHeight() * 0.5, 0).distanceToSqr(center) <= r2);
    }

    public static List<LivingEntity> enemiesIn(Level level, AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box, KingCombat::isValidTarget);
    }

    public static double attack(LivingEntity attacker) {
        if (attacker.getAttribute(Attributes.ATTACK_DAMAGE) == null) {
            return KingConfig.ATTACK_DAMAGE.get();
        }
        return attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    public static boolean strike(AerwhaleKingEntity king, LivingEntity target, float amount) {
        if (amount <= 0.0F) {
            return false;
        }
        return target.hurt(king.damageSources().mobAttack(king), amount);
    }

    public static boolean ramShielded(AerwhaleKingEntity king, LivingEntity target) {
        if (!(target instanceof Player player) || !player.isBlocking()) {
            return false;
        }
        ItemStack use = player.getUseItem();
        if (use.isEmpty() || !use.canPerformAction(ToolActions.SHIELD_BLOCK)) {
            return false;
        }
        king.doHurtTarget(player);
        return true;
    }

    public static double resistFactor(LivingEntity target) {
        double res = 0.0;
        if (target.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) {
            res = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        }
        return Mth.clamp(1.0 - res, 0.0, 1.0);
    }

    public static void push(LivingEntity target, Vec3 dir, double strength, double up) {
        double factor = resistFactor(target) * KingConfig.KNOCKBACK_MULTIPLIER.get();
        if (factor <= 0.0) {
            return;
        }
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        if (flat.lengthSqr() > 1.0E-6) {
            flat = flat.normalize();
        }
        Vec3 add = flat.scale(strength * factor);
        Vec3 vel = target.getDeltaMovement().add(add.x, up * factor, add.z);
        double maxUp = KingConfig.MAX_LAUNCH_VELOCITY.get();
        if (vel.y > maxUp) {
            vel = new Vec3(vel.x, maxUp, vel.z);
        }
        target.setDeltaMovement(vel);
        target.hasImpulse = true;
        if (target instanceof ServerPlayer) {
            target.hurtMarked = true;
        }
    }

    public static double groundY(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        for (int i = 0; i < 64; i++) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return pos.getY() + 1.0;
            }
            pos.move(0, -1, 0);
        }
        return y - 20.0;
    }

    public static Vec3 onGround(Level level, Vec3 p) {
        return new Vec3(p.x, groundY(level, p.x, p.y + 1.0, p.z), p.z);
    }
}
