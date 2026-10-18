package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingCombat;
import com.aerwhalekingplus.ai.KingSkillGoal;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.fx.FxType;
import com.aerwhalekingplus.fx.KingFx;
import com.legacy.lost_aether.registry.LCSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class GaleBreathSkill extends KingSkill {
    private static final int APPROACH = 0;
    private static final int CHARGE = 1;
    private static final int BREATH = 2;
    private static final int RECOVER = 3;
    private static final int CHARGE_TICKS = 24;
    private static final int HIT_GAP = 8;
    private static final double DISTANCE = 11.0;
    private static final double WIDTH = 1.6;

    private final Map<Integer, Integer> lastHit = new HashMap<>();
    private Vec3 spot = Vec3.ZERO;
    private Vec3 origin = Vec3.ZERO;
    private double baseAngle;
    private double sweep;
    private double range;
    private int duration;
    private int sign = 1;

    public GaleBreathSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        if (this.g.target() == null) {
            this.finish();
            return;
        }
        this.range = KingConfig.GALE_BREATH_RANGE.get();
        this.sweep = Math.toRadians(KingConfig.GALE_BREATH_SWEEP.get());
        this.duration = KingConfig.GALE_BREATH_DURATION.get();
        if (this.g.stage() >= 2) {
            this.duration = this.duration * 13 / 10;
        }
        if (this.g.king.getRandom().nextBoolean()) {
            this.sign = -1;
        }
        this.setState(APPROACH);
    }

    @Override
    protected void tick() {
        LivingEntity t = this.g.target();
        if (this.state == APPROACH) {
            if (t == null) {
                this.finish();
                return;
            }
            Vec3 flat = new Vec3(this.g.pos().x - t.getX(), 0, this.g.pos().z - t.getZ());
            if (flat.lengthSqr() < 1.0E-3) {
                flat = new Vec3(1, 0, 0);
            }
            Vec3 p = this.g.clampToArena(t.position().add(flat.normalize().scale(DISTANCE)), 3.0);
            this.spot = new Vec3(p.x, this.g.ground(p) + 6.0, p.z);
            this.g.hold(this.spot, 1.2);
            this.g.face(t.position(), 10.0F);
            if (this.st >= 40 || this.g.pos().distanceTo(this.spot) < 2.5) {
                this.lock(t);
            }
            return;
        }
        this.g.hold(this.spot, 0.3);
        if (this.state == CHARGE) {
            this.g.face(this.end(this.angleAt(0.0)), 8.0F);
            Vec3 mouth = this.g.mouth();
            for (int i = 0; i < 3; i++) {
                Vec3 off = new Vec3(this.g.king.getRandom().nextGaussian(), this.g.king.getRandom().nextGaussian(), this.g.king.getRandom().nextGaussian()).normalize().scale(3.0);
                Vec3 from = mouth.add(off);
                Vec3 v = off.scale(-0.12);
                this.g.level().sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1.0);
            }
            if (this.st % 3 == 0) {
                this.g.event(9);
            }
            if (this.st % 8 == 0) {
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 2.0F, 0.8F + this.st / (float) CHARGE_TICKS);
            }
            if (this.st >= CHARGE_TICKS) {
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 3.0F, 0.8F);
                this.g.sound(SoundEvents.ELYTRA_FLYING, 2.0F, 1.6F);
                KingFx.shake(this.g.level(), this.g.pos(), 0.4F, 20.0F, this.duration);
                this.setState(BREATH);
            }
            return;
        }
        if (this.state == BREATH) {
            double progress = Math.min(1.0, (this.st + 1) / (double) this.duration);
            Vec3 end = this.end(this.angleAt(progress));
            this.g.face(end, 20.0F);
            this.g.event(9);
            this.breathe(end);
            if (this.st + 1 >= this.duration) {
                this.setState(RECOVER);
            }
            return;
        }
        if (this.st >= 14) {
            this.finish();
        }
    }

    private void lock(LivingEntity t) {
        Vec3 head = this.g.pos();
        this.origin = this.g.groundAt(head);
        this.baseAngle = Math.atan2(t.getZ() - head.z, t.getX() - head.x);
        Vec3 dir = new Vec3(Math.cos(this.baseAngle), 0, Math.sin(this.baseAngle));
        KingFx.fan(this.g.level(), this.origin.add(0, 0.08, 0), dir, (float) this.range, (float) Math.toDegrees(this.sweep) + 6.0F, CHARGE_TICKS + this.duration, FxType.DANGER);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 3.0F, 1.2F);
        this.setState(CHARGE);
    }

    private double angleAt(double progress) {
        return this.baseAngle + this.sign * this.sweep * (progress * 2.0 - 1.0);
    }

    private Vec3 end(double angle) {
        double x = this.origin.x + Math.cos(angle) * this.range;
        double z = this.origin.z + Math.sin(angle) * this.range;
        double floor = KingCombat.groundY(this.g.level(), x, this.origin.y + 4.0, z);
        return new Vec3(x, floor + 0.3, z);
    }

    private void breathe(Vec3 end) {
        ServerLevel level = this.g.level();
        Vec3 mouth = this.g.mouth();
        KingFx.beam(level, mouth, end, 0.9F, 0.0F, 3, FxType.SKY);
        KingFx.beam(level, mouth, end, 1.8F, 0.25F, 3, FxType.CLOUD);
        Vec3 axis = end.subtract(mouth);
        double len = axis.length();
        if (len < 1.0E-3) {
            return;
        }
        Vec3 dir = axis.scale(1.0 / len);
        for (double d = 1.5; d < len; d += 2.0) {
            Vec3 p = mouth.add(dir.scale(d));
            Vec3 v = dir.scale(0.6);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
        }
        if (this.st % 3 == 0) {
            KingFx.shockwave(level, end.add(0, -0.2, 0), 2.6F, 8, FxType.CLOUD);
            level.sendParticles(ParticleTypes.POOF, end.x, end.y + 0.3, end.z, 6, 0.6, 0.3, 0.6, 0.12);
        }
        float damage = (float) this.g.damage(KingConfig.GALE_BREATH);
        for (LivingEntity e : KingCombat.enemies(level, mouth.add(axis.scale(0.5)), len * 0.5 + 3.0)) {
            Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
            double along = c.subtract(mouth).dot(dir);
            if (along < 0.0 || along > len + 1.0) {
                continue;
            }
            Vec3 near = mouth.add(dir.scale(along));
            if (near.distanceTo(c) > WIDTH + e.getBbWidth() * 0.5) {
                continue;
            }
            KingCombat.push(e, dir, 0.18, 0.04);
            Integer last = this.lastHit.get(e.getId());
            if (last != null && this.t - last < HIT_GAP) {
                continue;
            }
            this.lastHit.put(e.getId(), this.t);
            KingCombat.strike(this.g.king, e, damage);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 8, 0.3, 0.3, 0.3, 0.1);
        }
    }
}
