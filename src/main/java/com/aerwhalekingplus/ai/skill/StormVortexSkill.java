package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingCombat;
import com.aerwhalekingplus.ai.KingHazards;
import com.aerwhalekingplus.ai.KingSkillGoal;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.fx.FxType;
import com.aerwhalekingplus.fx.KingFx;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import com.legacy.lost_aether.registry.LCSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class StormVortexSkill extends KingSkill {
    private static final int FORM = 20;
    private static final double ORBIT = 11.0;
    private static final double ORBIT_HEIGHT = 8.0;
    private static final int LOB_TICKS = 22;

    private Vec3 center = Vec3.ZERO;
    private double angle;
    private int duration;
    private int shotGap;
    private int orbitSign = 1;

    public StormVortexSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        if (this.g.target() == null) {
            this.finish();
            return;
        }
        this.duration = KingConfig.STORM_VORTEX_DURATION.get();
        this.shotGap = KingConfig.STORM_VORTEX_SHOT_GAP.get();
        if (this.g.stage() >= 2) {
            this.duration = this.duration * 5 / 4;
            this.shotGap = Math.max(2, this.shotGap * 7 / 10);
        }
        if (this.g.king.getRandom().nextBoolean()) {
            this.orbitSign = -1;
        }
        Vec3 o = this.g.origin();
        this.center = this.g.groundAt(o.add(0, 2.0, 0));
        Vec3 rel = this.g.pos().subtract(this.center);
        this.angle = Math.atan2(rel.z, rel.x);
        float radius = (float) (double) KingConfig.STORM_VORTEX_RADIUS.get();
        float damage = (float) this.g.damage(KingConfig.STORM_VORTEX);
        ServerLevel level = this.g.level();
        KingHazards.add(level, new Vortex(this.g.king, this.center, radius, KingConfig.STORM_VORTEX_PULL.get(), damage, FORM, this.duration));
        KingFx.circle(level, this.center.add(0, 0.05, 0), radius * 0.2F, FORM + this.duration, FxType.DANGER);
        KingFx.circle(level, this.center.add(0, 0.04, 0), radius, FORM + this.duration, FxType.MIST);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 4.0F, 0.6F);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 4.0F, 0.7F);
    }

    @Override
    protected void tick() {
        this.angle += 0.045 * this.orbitSign;
        Vec3 spot = new Vec3(this.center.x + Math.cos(this.angle) * ORBIT, this.center.y + ORBIT_HEIGHT, this.center.z + Math.sin(this.angle) * ORBIT);
        this.g.hold(spot, 1.3);
        LivingEntity t = this.g.target();
        if (t != null) {
            this.g.face(t.position(), 12.0F);
        }
        if (this.t < FORM) {
            this.g.event(8);
            return;
        }
        if (t != null && (this.t - FORM) % this.shotGap == 0 && this.t < FORM + this.duration - LOB_TICKS) {
            this.lob(t);
        }
        if (this.t >= FORM + this.duration + 4) {
            this.finish();
        }
    }

    private void lob(LivingEntity t) {
        ServerLevel level = this.g.level();
        Vec3 aim = t.position().add(t.getDeltaMovement().multiply(LOB_TICKS * 0.6, 0.0, LOB_TICKS * 0.6));
        aim = this.g.clampToArena(aim, 1.0);
        Vec3 land = this.g.groundAt(aim.add(0, 2.0, 0));
        KingFx.circle(level, land.add(0, 0.05, 0), 2.2F, LOB_TICKS, FxType.DANGER);
        float damage = (float) (KingCombat.attack(this.g.king) * KingConfig.STORM_VORTEX_SHOT_MULTIPLIER.get());
        KingHazards.add(level, new Lob(this.g.king, this.g.mouth(), land, damage));
        this.g.event(6);
        this.g.event(9);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SHOOT, 3.0F, 1.0F + this.g.king.getRandom().nextFloat() * 0.2F);
    }

    private static final class Vortex implements KingHazards.Hazard {
        private final AerwhaleKingEntity owner;
        private final Vec3 center;
        private final float radius;
        private final double pull;
        private final float damage;
        private final int form;
        private final int duration;
        private final Map<Integer, Integer> lastHit = new HashMap<>();
        private int age;

        Vortex(AerwhaleKingEntity owner, Vec3 center, float radius, double pull, float damage, int form, int duration) {
            this.owner = owner;
            this.center = center;
            this.radius = radius;
            this.pull = pull;
            this.damage = damage;
            this.form = form;
            this.duration = duration;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (this.owner.isRemoved() || !this.owner.isAlive()) {
                return true;
            }
            float core = this.radius * 0.2F;
            if (this.age % 20 == 0) {
                KingFx.column(level, this.center, core, 12.0F, 22, FxType.SKY);
                KingFx.column(level, this.center, core * 1.8F, 5.0F, 22, FxType.MIST);
            }
            if (this.age % 2 == 0) {
                for (int k = 0; k < 4; k++) {
                    double phase = (this.age * 0.02 + k / 4.0) % 1.0;
                    double rr = this.radius * (1.0 - phase);
                    double a = this.age * 0.22 + k * Math.PI * 0.5 + rr * 0.35;
                    double x = this.center.x + Math.cos(a) * rr;
                    double z = this.center.z + Math.sin(a) * rr;
                    double tx = -Math.sin(a) * 0.35 - Math.cos(a) * 0.25;
                    double tz = Math.cos(a) * 0.35 - Math.sin(a) * 0.25;
                    level.sendParticles(ParticleTypes.CLOUD, x, this.center.y + 0.4 + phase * 2.0, z, 0, tx, 0.04, tz, 1.0);
                }
            }
            double strength = this.pull * Math.min(1.0, this.age / (double) this.form);
            for (LivingEntity e : KingCombat.enemies(level, this.center.add(0, 2.0, 0), this.radius + 2.0)) {
                double dx = this.center.x - e.getX();
                double dz = this.center.z - e.getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > this.radius || e.getY() > this.center.y + 10.0) {
                    continue;
                }
                double factor = KingCombat.resistFactor(e);
                if (d > 0.4 && factor > 0.0) {
                    double s = strength * factor * (0.5 + 0.5 * (1.0 - d / this.radius));
                    Vec3 vel = e.getDeltaMovement().add(dx / d * s, 0, dz / d * s);
                    double flat = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
                    if (flat > 0.45) {
                        vel = new Vec3(vel.x / flat * 0.45, vel.y, vel.z / flat * 0.45);
                    }
                    e.setDeltaMovement(vel);
                    e.hasImpulse = true;
                    if (e instanceof ServerPlayer) {
                        e.hurtMarked = true;
                    }
                }
                if (this.age < this.form || d > core) {
                    continue;
                }
                Integer last = this.lastHit.get(e.getId());
                if (last != null && this.age - last < 10) {
                    continue;
                }
                this.lastHit.put(e.getId(), this.age);
                KingCombat.strike(this.owner, e, this.damage);
                level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
            }
            if (this.age % 30 == 0) {
                level.playSound(null, this.center.x, this.center.y, this.center.z, SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 1.5F, 0.6F);
            }
            this.age++;
            if (this.age >= this.form + this.duration) {
                this.burst(level, core);
                return true;
            }
            return false;
        }

        private void burst(ServerLevel level, float core) {
            KingFx.shockwave(level, this.center.add(0, 0.1, 0), this.radius, 18, FxType.CLOUD);
            KingFx.ripple(level, this.center.add(0, 0.08, 0), this.radius + 2.0F, 1.4F, 20, FxType.SKY);
            KingFx.shake(level, this.center, 0.7F, this.radius + 12.0F, 14);
            level.sendParticles(ParticleTypes.CLOUD, this.center.x, this.center.y + 1.0, this.center.z, 80, 2.0, 1.5, 2.0, 0.35);
            level.sendParticles(ParticleTypes.POOF, this.center.x, this.center.y + 0.5, this.center.z, 30, 1.5, 0.5, 1.5, 0.2);
            level.playSound(null, this.center.x, this.center.y, this.center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.5F, 1.3F);
            for (LivingEntity e : KingCombat.enemies(level, this.center.add(0, 1.0, 0), this.radius * 0.5)) {
                Vec3 away = e.position().subtract(this.center);
                if (away.horizontalDistance() <= core * 2.0) {
                    KingCombat.strike(this.owner, e, this.damage);
                }
                KingCombat.push(e, away, 0.9, 0.35);
            }
        }
    }

    private static final class Lob implements KingHazards.Hazard {
        private static final double ARC = 6.0;
        private static final float BLAST = 2.4F;
        private final AerwhaleKingEntity owner;
        private final Vec3 from;
        private final Vec3 land;
        private final float damage;
        private Vec3 prev;
        private int age;

        Lob(AerwhaleKingEntity owner, Vec3 from, Vec3 land, float damage) {
            this.owner = owner;
            this.from = from;
            this.land = land;
            this.damage = damage;
            this.prev = from;
        }

        @Override
        public boolean tick(ServerLevel level) {
            this.age++;
            double s = Math.min(1.0, this.age / (double) LOB_TICKS);
            Vec3 p = this.from.add(this.land.subtract(this.from).scale(s)).add(0, ARC * 4.0 * s * (1.0 - s), 0);
            KingFx.beam(level, this.prev, p, 0.35F, 0.0F, 6, FxType.CLOUD);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 3, 0.2, 0.2, 0.2, 0.01);
            this.prev = p;
            if (s < 1.0) {
                return false;
            }
            KingFx.shockwave(level, this.land.add(0, 0.08, 0), BLAST + 1.0F, 12, FxType.CLOUD);
            level.sendParticles(ParticleTypes.CLOUD, this.land.x, this.land.y + 0.5, this.land.z, 20, 1.0, 0.3, 1.0, 0.1);
            level.sendParticles(ParticleTypes.POOF, this.land.x, this.land.y + 0.4, this.land.z, 10, 0.8, 0.2, 0.8, 0.06);
            level.playSound(null, this.land.x, this.land.y, this.land.z, LCSounds.ENTITY_CLOUD_SHOT_PUFF, SoundSource.HOSTILE, 1.8F, 0.9F + level.random.nextFloat() * 0.3F);
            if (this.owner.isRemoved()) {
                return true;
            }
            for (LivingEntity e : KingCombat.enemies(level, this.land.add(0, 0.8, 0), BLAST + 0.4)) {
                KingCombat.strike(this.owner, e, this.damage);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0), this.owner);
            }
            return true;
        }
    }
}
