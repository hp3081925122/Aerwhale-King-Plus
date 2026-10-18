package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingCombat;
import com.aerwhalekingplus.ai.KingSkillGoal;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.fx.FxType;
import com.aerwhalekingplus.fx.KingFx;
import com.aetherteam.aether.entity.AetherEntityTypes;
import com.aetherteam.aether.entity.monster.PassiveWhirlwind;
import com.legacy.lost_aether.entity.FallingRockEntity;
import com.legacy.lost_aether.mixin.AbstractWhirlwindAccessor;
import com.legacy.lost_aether.registry.LCSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class SkyFallSkill extends KingSkill {
    private static final int RISE = 0;
    private static final int WARN = 1;
    private static final int FALL = 2;
    private static final int RISE_HEIGHT = 26;
    private static final int WARN_TICKS = 36;
    private static final int FALL_MAX = 24;

    private Vec3 spot = Vec3.ZERO;
    private Vec3 center = Vec3.ZERO;
    private float radius;

    public SkyFallSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        Vec3 o = this.g.origin();
        this.center = this.g.floorCenter();
        this.spot = new Vec3(o.x, this.center.y + RISE_HEIGHT, o.z);
        this.radius = (float) (double) KingConfig.SKY_FALL_RADIUS.get();
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 4.0F, 0.6F);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 4.0F, 0.5F);
        this.setState(RISE);
    }

    @Override
    protected void tick() {
        ServerLevel level = this.g.level();
        if (this.state == RISE) {
            this.g.hold(this.spot, 2.2);
            this.g.faceDir(this.g.forward(), -30.0F, 6.0F);
            if (this.st % 2 == 0) {
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 1.0, 0), 8, 2.0, 0.05);
            }
            if (this.st >= 50 || this.g.pos().distanceTo(this.spot) < 3.0) {
                KingFx.circle(level, this.center.add(0, 0.05, 0), this.radius, WARN_TICKS + FALL_MAX, FxType.DANGER);
                KingFx.circle(level, this.center.add(0, 0.07, 0), this.radius * 0.35F, WARN_TICKS + FALL_MAX, FxType.GOLD);
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE_DISTANT, 5.0F, 0.6F);
                this.setState(WARN);
            }
            return;
        }
        if (this.state == WARN) {
            this.g.hold(this.spot, 0.3);
            Vec3 down = this.center.subtract(this.g.pos());
            this.g.faceDir(new Vec3(down.x + this.g.forward().x * 0.01, 0, down.z + this.g.forward().z * 0.01), 75.0F, 5.0F);
            if (this.st % 4 == 0) {
                for (int i = 0; i < 6; i++) {
                    double a = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
                    double d = this.g.king.getRandom().nextDouble() * this.radius;
                    level.sendParticles(ParticleTypes.END_ROD, this.center.x + Math.cos(a) * d, this.center.y + 0.3, this.center.z + Math.sin(a) * d, 1, 0.0, 0.6, 0.0, 0.05);
                }
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 2.0, 0), 10, 2.5, 0.08);
            }
            if (this.st % 12 == 0) {
                KingFx.shake(level, this.center, 0.15F + this.st * 0.01F, this.radius + 10.0F, 12);
            }
            if (this.st >= WARN_TICKS) {
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 4.0F, 1.0F);
                this.g.event(7);
                this.setState(FALL);
            }
            return;
        }
        Vec3 d = this.center.subtract(this.g.pos());
        this.g.king.setDeltaMovement(new Vec3(d.x * 0.2, Math.max(-2.8, d.y + 0.05), d.z * 0.2));
        this.g.faceDir(new Vec3(d.x + this.g.forward().x * 0.01, 0, d.z + this.g.forward().z * 0.01), 80.0F, 10.0F);
        KingFx.beam(level, this.g.pos().add(0, 10.0, 0), this.g.pos().add(0, 2.0, 0), 1.6F, 0.0F, 6, FxType.CLOUD);
        if (this.g.pos().y <= this.center.y + 0.3 || this.g.king.onGround() || this.st >= FALL_MAX) {
            if (this.g.pos().y < this.center.y) {
                this.g.king.setPos(this.g.pos().x, this.center.y, this.g.pos().z);
            }
            this.impact();
            this.finish();
        }
    }

    private void impact() {
        ServerLevel level = this.g.level();
        Vec3 c = this.g.groundAt(this.g.pos().add(0, 2.0, 0));
        KingFx.shockwave(level, c.add(0, 0.1, 0), this.radius, 22, FxType.DANGER);
        KingFx.shockwave(level, c.add(0, 0.12, 0), this.radius * 0.6F, 16, FxType.CLOUD);
        KingFx.ripple(level, c.add(0, 0.08, 0), this.radius + 4.0F, 1.6F, 26, FxType.SKY);
        KingFx.column(level, c, 3.5F, 12.0F, 30, FxType.CLOUD);
        KingFx.shake(level, c, 1.3F, 48.0F, 30);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.0, c.z, 2, 1.0, 0.2, 1.0, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.5, c.z, 120, this.radius * 0.35, 0.6, this.radius * 0.35, 0.3);
        level.sendParticles(ParticleTypes.POOF, c.x, c.y + 0.5, c.z, 60, 3.0, 0.5, 3.0, 0.3);
        this.g.soundAt(c, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
        this.g.soundAt(c, LCSounds.ENTITY_AERWHALE_KING_HURT, 4.0F, 0.6F);
        float base = (float) this.g.damage(KingConfig.SKY_FALL);
        for (LivingEntity e : KingCombat.enemies(level, c, this.radius + 1.0)) {
            if (e.getY() > c.y + 6.0 || e.getY() < c.y - 3.0) {
                continue;
            }
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            float scale = (float) Math.max(0.4, 1.0 - 0.6 * dist / this.radius);
            KingCombat.strike(this.g.king, e, base * scale);
            KingCombat.push(e, new Vec3(dx, 0, dz), 1.0 * scale + 0.3, 0.5);
        }
        this.debris(level, c);
        this.g.king.setStunned(true);
        this.g.king.setStunTime(KingConfig.SKY_FALL_DOWNED.get());
    }

    private void debris(ServerLevel level, Vec3 c) {
        int rocks = KingConfig.SKY_FALL_ROCKS.get();
        List<LivingEntity> foes = this.g.foes();
        for (int i = 0; i < rocks; i++) {
            FallingRockEntity rock = new FallingRockEntity(level, this.g.king);
            double a = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
            Vec3 from = c.add(Math.cos(a) * 1.5, 2.5, Math.sin(a) * 1.5);
            rock.setPos(from.x, from.y, from.z);
            Vec3 vel;
            if (i < foes.size()) {
                Vec3 to = foes.get(i).position().subtract(from);
                vel = new Vec3(to.x / 30.0, 0.45, to.z / 30.0);
            } else {
                double speed = 0.2 + this.g.king.getRandom().nextDouble() * 0.35;
                vel = new Vec3(Math.cos(a) * speed, 0.35 + this.g.king.getRandom().nextDouble() * 0.2, Math.sin(a) * speed);
            }
            rock.setDeltaMovement(vel);
            level.addFreshEntity(rock);
        }
        int winds = 2 + this.g.king.getRandom().nextInt(2);
        for (int w = 0; w < winds; w++) {
            double a = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
            double d = 7.0 + this.g.king.getRandom().nextDouble() * 2.0;
            PassiveWhirlwind whirly = new PassiveWhirlwind(AetherEntityTypes.WHIRLWIND.get(), level);
            whirly.setPos(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d);
            whirly.setLifeLeft(100 + this.g.king.getRandom().nextInt(2) * 20);
            ((AbstractWhirlwindAccessor) whirly).setDropsTimer(-Integer.MAX_VALUE);
            level.addFreshEntity(whirly);
        }
    }
}
