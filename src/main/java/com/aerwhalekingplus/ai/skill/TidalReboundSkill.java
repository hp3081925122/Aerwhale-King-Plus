package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingCombat;
import com.aerwhalekingplus.ai.KingSkillGoal;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.fx.FxType;
import com.aerwhalekingplus.fx.KingFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import com.legacy.lost_aether.registry.LCSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class TidalReboundSkill extends KingSkill {
    private static final int SETUP = 0;
    private static final int WARN = 1;
    private static final int DASH = 2;
    private static final double START_DISTANCE = 12.0;
    private static final float WALL_BLAST = 4.5F;

    private final Set<Integer> hit = new HashSet<>();
    private Vec3 spot = Vec3.ZERO;
    private Vec3 dir = new Vec3(1, 0, 0);
    private double height;
    private double speed;
    private double length;
    private double travelled;
    private int bounces;
    private int done;
    private int warn;
    private int curWarn;

    public TidalReboundSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        LivingEntity t = this.g.target();
        if (t == null) {
            this.finish();
            return;
        }
        this.bounces = KingConfig.TIDAL_REBOUND_BOUNCES.get();
        if (this.g.stage() >= 2) {
            this.bounces++;
        }
        this.speed = KingConfig.TIDAL_REBOUND_SPEED.get();
        this.warn = KingConfig.TIDAL_REBOUND_WARN.get();
        this.height = this.g.floorCenter().y + 0.5;
        Vec3 away = new Vec3(this.g.pos().x - t.getX(), 0, this.g.pos().z - t.getZ());
        if (away.lengthSqr() < 1.0E-3) {
            away = this.g.forward();
        }
        Vec3 p = this.g.clampToArena(t.position().add(away.normalize().scale(START_DISTANCE)), 6.0);
        this.spot = new Vec3(p.x, this.height, p.z);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 3.0F, 0.8F);
        this.setState(SETUP);
    }

    @Override
    protected void tick() {
        LivingEntity t = this.g.target();
        if (this.state == SETUP) {
            this.g.hold(this.spot, 1.6);
            if (t != null) {
                this.g.face(t.position(), 10.0F);
            }
            if (this.st >= 36 || this.g.pos().distanceTo(this.spot) < 2.5) {
                if (t == null) {
                    this.finish();
                    return;
                }
                Vec3 aim = t.position().add(t.getDeltaMovement().multiply(5.0, 0.0, 5.0));
                this.aim(new Vec3(aim.x - this.g.pos().x, 0, aim.z - this.g.pos().z), this.warn);
            }
            return;
        }
        if (this.state == WARN) {
            this.g.hold(this.spot, 0.4);
            this.g.faceDir(this.dir, 0.0F, 14.0F);
            if (this.st % 2 == 0) {
                Vec3 back = this.g.pos().subtract(this.dir.scale(3.0));
                this.g.burst(ParticleTypes.SPLASH, back.add(0, 1.0, 0), 8, 1.2, 0.2);
                this.g.burst(ParticleTypes.CLOUD, back.add(0, 1.5, 0), 3, 1.0, 0.06);
            }
            if (this.st >= this.curWarn) {
                this.travelled = 0.0;
                this.hit.clear();
                this.g.king.setPosTargetted(true);
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 3.0F, 1.0F + this.done * 0.1F);
                this.g.event(7);
                KingFx.shockwave(this.g.level(), this.g.pos().add(0, 2.0, 0), 5.0F, 10, FxType.WATER);
                this.setState(DASH);
            }
            return;
        }
        this.dash();
    }

    private void aim(Vec3 flat, int warnTicks) {
        if (flat.lengthSqr() < 1.0E-3) {
            flat = this.g.forward();
        }
        this.dir = flat.normalize();
        Vec3 start = new Vec3(this.g.pos().x, this.height, this.g.pos().z);
        this.length = this.g.reach(start, this.dir, 64.0, 3.0);
        if (this.length < 6.0) {
            Vec3 o = this.g.origin();
            Vec3 in = new Vec3(o.x - start.x, 0, o.z - start.z);
            if (in.lengthSqr() > 1.0E-3) {
                this.dir = in.normalize();
                this.length = this.g.reach(start, this.dir, 64.0, 3.0);
            }
        }
        this.spot = start;
        this.curWarn = warnTicks;
        Vec3 end = start.add(this.dir.scale(this.length));
        Vec3 groundStart = this.g.groundAt(start.add(0, 2.0, 0));
        Vec3 groundEnd = this.g.groundAt(new Vec3(end.x, this.height + 2.0, end.z));
        KingFx.line(this.g.level(), groundStart.add(0, 0.06, 0), groundEnd.add(0, 0.06, 0), 4.6F, warnTicks + 6, FxType.DANGER);
        KingFx.circle(this.g.level(), groundEnd.add(0, 0.05, 0), WALL_BLAST, warnTicks + (int) (this.length / this.speed) + 6, FxType.WATER);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 3.0F, 1.3F);
        this.setState(WARN);
    }

    private void dash() {
        ServerLevel level = this.g.level();
        this.g.king.setDeltaMovement(this.dir.scale(this.speed).add(0, (this.height - this.g.pos().y) * 0.2, 0));
        this.g.faceDir(this.dir, 0.0F, 30.0F);
        this.travelled += this.speed;
        Vec3 p = this.g.pos();
        KingFx.beam(level, p.subtract(this.dir.scale(7.0)).add(0, 2.0, 0), p.add(0, 2.0, 0), 1.3F, 0.0F, 7, FxType.WATER);
        level.sendParticles(ParticleTypes.SPLASH, p.x, p.y + 0.5, p.z, 10, 1.5, 0.3, 1.5, 0.2);
        if (this.st % 3 == 0) {
            KingFx.shockwave(level, this.g.groundAt(p.add(0, 2.0, 0)).add(0, 0.06, 0), 3.5F, 10, FxType.SKY);
        }
        float damage = (float) this.g.damage(KingConfig.TIDAL_REBOUND);
        Vec3 side = new Vec3(-this.dir.z, 0, this.dir.x);
        for (LivingEntity e : KingCombat.enemiesIn(level, this.g.king.getBoundingBox().inflate(1.2))) {
            if (!this.hit.add(e.getId())) {
                continue;
            }
            if (KingCombat.ramShielded(this.g.king, e)) {
                this.g.king.setPosTargetted(false);
                return;
            }
            KingCombat.strike(this.g.king, e, damage);
            double sideSign = Math.signum(e.position().subtract(p).dot(side));
            if (sideSign == 0.0) {
                sideSign = 1.0;
            }
            KingCombat.push(e, this.dir.add(side.scale(sideSign * 0.8)), 1.0, 0.45);
            this.g.sound(AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get(), 2.5F, 1.0F);
            KingFx.shake(level, e.position(), 0.5F, 10.0F, 8);
        }
        if (this.travelled >= this.length || this.st >= (int) (this.length / this.speed) + 4) {
            this.wall();
        }
    }

    private void wall() {
        ServerLevel level = this.g.level();
        this.g.king.setPosTargetted(false);
        this.g.king.setDeltaMovement(Vec3.ZERO);
        Vec3 p = this.g.pos();
        Vec3 c = this.g.groundAt(p.add(this.dir.scale(2.0)).add(0, 2.0, 0));
        KingFx.shockwave(level, c.add(0, 0.1, 0), WALL_BLAST + 1.5F, 14, FxType.WATER);
        KingFx.ripple(level, c.add(0, 0.08, 0), WALL_BLAST + 4.0F, 1.4F, 16, FxType.SKY);
        KingFx.column(level, c, 2.0F, 7.0F, 14, FxType.WATER);
        KingFx.shake(level, c, 0.7F, 26.0F, 12);
        level.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1.0, c.z, 60, 2.0, 1.2, 2.0, 0.4);
        level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1.0, c.z, 30, 2.0, 1.0, 2.0, 0.2);
        this.g.soundAt(c, SoundEvents.GENERIC_EXPLODE, 2.0F, 1.1F);
        this.g.soundAt(c, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.7F);
        float damage = (float) (this.g.damage(KingConfig.TIDAL_REBOUND) * 0.7);
        for (LivingEntity e : KingCombat.enemies(level, c.add(0, 0.8, 0), WALL_BLAST)) {
            if (this.hit.contains(e.getId())) {
                continue;
            }
            KingCombat.strike(this.g.king, e, damage);
            KingCombat.push(e, e.position().subtract(c), 0.9, 0.4);
        }
        this.done++;
        if (this.done >= this.bounces) {
            this.g.soundAt(c, LCSounds.ENTITY_AERWHALE_KING_HURT, 3.0F, 0.7F);
            this.g.king.setStunned(true);
            this.g.king.setStunTime(KingConfig.TIDAL_REBOUND_DOWNED.get());
            this.finish();
            return;
        }
        Vec3 o = this.g.origin();
        Vec3 n = new Vec3(p.x - o.x, 0, p.z - o.z);
        Vec3 reflect = this.dir;
        if (n.lengthSqr() > 1.0E-3) {
            n = n.normalize();
            reflect = this.dir.subtract(n.scale(2.0 * this.dir.dot(n)));
        }
        Vec3 next = reflect;
        LivingEntity t = this.g.target();
        if (t != null) {
            Vec3 toT = new Vec3(t.getX() - p.x, 0, t.getZ() - p.z);
            if (toT.lengthSqr() > 1.0E-3) {
                next = reflect.scale(0.5).add(toT.normalize().scale(0.5));
            }
        }
        this.aim(next, Math.max(5, this.warn / 2));
    }
}
