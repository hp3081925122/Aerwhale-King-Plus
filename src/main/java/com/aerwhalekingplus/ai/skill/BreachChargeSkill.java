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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class BreachChargeSkill extends KingSkill {
    private static final int SETUP = 0;
    private static final int WARN = 1;
    private static final int DASH = 2;
    private static final int RECOVER = 3;
    private static final double START_DISTANCE = 14.0;

    private final Set<Integer> hit = new HashSet<>();
    private Vec3 start = Vec3.ZERO;
    private Vec3 dir = new Vec3(1, 0, 0);
    private double height;
    private double travelled;
    private int count;
    private int done;
    private int warn;
    private double speed;
    private double length;

    public BreachChargeSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        if (this.g.target() == null) {
            this.finish();
            return;
        }
        this.count = KingConfig.BREACH_CHARGE_COUNT.get();
        this.warn = KingConfig.BREACH_CHARGE_WARN.get();
        if (this.g.stage() >= 2) {
            this.count++;
            this.warn = Math.max(5, this.warn * 3 / 4);
        }
        this.speed = KingConfig.BREACH_CHARGE_SPEED.get();
        this.length = KingConfig.BREACH_CHARGE_LENGTH.get();
        this.plan();
    }

    private void plan() {
        LivingEntity t = this.g.target();
        if (t == null) {
            this.finish();
            return;
        }
        Vec3 flat = new Vec3(this.g.pos().x - t.getX(), 0, this.g.pos().z - t.getZ());
        if (flat.lengthSqr() < 1.0E-3) {
            flat = new Vec3(1, 0, 0);
        }
        double a = Math.atan2(flat.z, flat.x) + (this.g.king.getRandom().nextDouble() - 0.5) * 1.2;
        Vec3 p = t.position().add(Math.cos(a) * START_DISTANCE, 0, Math.sin(a) * START_DISTANCE);
        p = this.g.clampToArena(p, 5.0);
        this.height = this.g.ground(t.position()) + 0.4;
        this.start = new Vec3(p.x, this.height, p.z);
        this.setState(SETUP);
    }

    @Override
    protected void tick() {
        LivingEntity t = this.g.target();
        if (this.state == SETUP) {
            this.g.hold(this.start, 1.6);
            if (t != null) {
                this.g.face(t.position(), 10.0F);
            }
            if (this.st >= 36 || this.g.pos().distanceTo(this.start) < 2.5) {
                this.lock(t);
            }
            return;
        }
        if (this.state == WARN) {
            this.g.hold(this.start, 0.4);
            this.g.faceDir(this.dir, 0.0F, 12.0F);
            if (this.st % 2 == 0) {
                Vec3 back = this.g.pos().subtract(this.dir.scale(3.0));
                this.g.burst(ParticleTypes.CLOUD, back.add(0, 1.5, 0), 4, 1.2, 0.08);
            }
            if (this.st >= this.warn) {
                this.travelled = 0.0;
                this.hit.clear();
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 3.0F, 1.1F);
                this.g.event(7);
                KingFx.shockwave(this.g.level(), this.g.pos().add(0, 2.0, 0), 5.0F, 10, FxType.CLOUD);
                this.setState(DASH);
            }
            return;
        }
        if (this.state == DASH) {
            this.dash();
            return;
        }
        this.g.brake();
        if (this.st >= 10) {
            this.done++;
            if (this.done >= this.count) {
                this.finish();
                return;
            }
            this.plan();
        }
    }

    private void lock(LivingEntity t) {
        if (t == null) {
            this.finish();
            return;
        }
        Vec3 aim = t.position().add(t.getDeltaMovement().multiply(6.0, 0.0, 6.0));
        Vec3 flat = new Vec3(aim.x - this.g.pos().x, 0, aim.z - this.g.pos().z);
        if (flat.lengthSqr() < 1.0E-3) {
            flat = this.g.forward();
        }
        this.dir = flat.normalize();
        this.start = new Vec3(this.g.pos().x, this.height, this.g.pos().z);
        this.length = this.g.reach(this.start, this.dir, KingConfig.BREACH_CHARGE_LENGTH.get(), 3.0);
        Vec3 groundStart = this.g.groundAt(this.start.add(0, 2.0, 0));
        Vec3 end = this.start.add(this.dir.scale(this.length));
        Vec3 groundEnd = this.g.groundAt(new Vec3(end.x, this.height + 2.0, end.z));
        KingFx.line(this.g.level(), groundStart.add(0, 0.06, 0), groundEnd.add(0, 0.06, 0), 4.6F, this.warn + 6, FxType.DANGER);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 3.0F, 1.4F);
        this.setState(WARN);
    }

    private void dash() {
        ServerLevel level = this.g.level();
        this.g.king.setDeltaMovement(this.dir.scale(this.speed).add(0, (this.height - this.g.pos().y) * 0.2, 0));
        this.g.faceDir(this.dir, 0.0F, 30.0F);
        this.travelled += this.speed;
        Vec3 p = this.g.pos();
        Vec3 tail = p.subtract(this.dir.scale(7.0)).add(0, 2.0, 0);
        KingFx.beam(level, tail, p.add(0, 2.0, 0), 1.3F, 0.0F, 7, FxType.CLOUD);
        level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.0, p.z, 6, 1.5, 0.8, 1.5, 0.05);
        if (this.st % 3 == 0) {
            KingFx.shockwave(level, this.g.groundAt(p).add(0, 0.06, 0), 3.5F, 10, FxType.SKY);
        }
        float damage = (float) this.g.damage(KingConfig.BREACH_CHARGE);
        Vec3 side = new Vec3(-this.dir.z, 0, this.dir.x);
        for (LivingEntity e : KingCombat.enemiesIn(level, this.g.king.getBoundingBox().inflate(1.2))) {
            if (!this.hit.add(e.getId())) {
                continue;
            }
            if (KingCombat.ramShielded(this.g.king, e)) {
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
        if (this.travelled >= this.length || this.g.king.horizontalCollision || this.st >= (int) (this.length / this.speed) + 4) {
            this.setState(RECOVER);
        }
    }
}
