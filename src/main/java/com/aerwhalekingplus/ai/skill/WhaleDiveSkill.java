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
import java.util.List;
import java.util.Set;

public class WhaleDiveSkill extends KingSkill {
    private static final int RISE = 0;
    private static final int MARK = 1;
    private static final int DIVE = 2;
    private static final int BOUNCE = 3;
    private static final int DAZE = 4;
    private static final double HEIGHT = 16.0;
    private static final double SPEED = 2.2;
    private static final float BLAST = 3.5F;

    private final Set<Integer> hit = new HashSet<>();
    private Vec3 spot = Vec3.ZERO;
    private Vec3 mark = Vec3.ZERO;
    private double floor;
    private int dives;
    private int done;
    private int warn;

    public WhaleDiveSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        LivingEntity t = this.g.target();
        if (t == null) {
            this.finish();
            return;
        }
        this.dives = KingConfig.WHALE_DIVE_COUNT.get();
        this.warn = KingConfig.WHALE_DIVE_WARN.get();
        if (this.g.stage() >= 2) {
            this.dives++;
            this.warn = Math.max(5, this.warn * 3 / 4);
        }
        this.floor = this.g.floorCenter().y;
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 4.0F, 0.8F);
        this.rise(t);
    }

    private void rise(LivingEntity t) {
        Vec3 p = this.g.clampToArena(t.position(), 3.0);
        this.spot = new Vec3(p.x, this.floor + HEIGHT, p.z);
        this.setState(RISE);
    }

    private LivingEntity nextTarget() {
        List<LivingEntity> foes = this.g.foes();
        if (foes.isEmpty()) {
            return this.g.target();
        }
        return foes.get(this.done % foes.size());
    }

    @Override
    protected void tick() {
        LivingEntity t = this.g.target();
        if (this.state == RISE) {
            this.g.hold(this.spot, 1.6);
            if (t != null) {
                this.g.face(t.position(), 10.0F);
            }
            if (this.st % 3 == 0) {
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 1.0, 0), 5, 1.8, 0.04);
            }
            if (this.st >= 30 || this.g.pos().distanceTo(this.spot) < 3.0) {
                this.lock(this.nextTarget());
            }
            return;
        }
        if (this.state == MARK) {
            this.g.hold(this.spot, 0.3);
            this.g.face(this.mark, 8.0F);
            if (this.st % 3 == 0) {
                ServerLevel level = this.g.level();
                for (int i = 0; i < 4; i++) {
                    double a = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
                    double d = this.g.king.getRandom().nextDouble() * BLAST;
                    level.sendParticles(ParticleTypes.END_ROD, this.mark.x + Math.cos(a) * d, this.mark.y + 0.2, this.mark.z + Math.sin(a) * d, 1, 0.0, 0.5, 0.0, 0.04);
                }
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 2.0, 0), 4, 1.5, 0.05);
            }
            if (this.st >= this.warn) {
                this.hit.clear();
                this.g.king.setPosTargetted(true);
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 3.5F, 0.9F);
                this.g.event(7);
                KingFx.shockwave(this.g.level(), this.g.pos().add(0, 2.0, 0), 6.0F, 12, FxType.CLOUD);
                this.setState(DIVE);
            }
            return;
        }
        if (this.state == DIVE) {
            this.dive();
            return;
        }
        if (this.state == BOUNCE) {
            this.g.hold(new Vec3(this.g.pos().x, this.floor + HEIGHT, this.g.pos().z), 1.4);
            if (this.st >= 12) {
                this.next();
            }
            return;
        }
        this.g.brake();
        if (this.st % 4 == 0) {
            this.g.burst(ParticleTypes.CRIT, this.g.pos().add(0, 4.5, 0), 6, 1.2, 0.1);
        }
        if (this.st >= KingConfig.WHALE_DIVE_DAZE.get()) {
            this.next();
        }
    }

    private void next() {
        this.done++;
        if (this.done >= this.dives) {
            this.finish();
            return;
        }
        LivingEntity t = this.nextTarget();
        if (t == null) {
            this.finish();
            return;
        }
        this.rise(t);
    }

    private void lock(LivingEntity t) {
        if (t == null) {
            this.finish();
            return;
        }
        ServerLevel level = this.g.level();
        Vec3 p = this.g.clampToArena(t.position(), 2.0);
        this.mark = this.g.groundAt(new Vec3(p.x, Math.max(t.getY(), this.floor) + 1.0, p.z));
        KingFx.circle(level, this.mark.add(0, 0.05, 0), BLAST, this.warn + 4, FxType.DANGER);
        KingFx.ripple(level, this.mark.add(0, 0.06, 0), BLAST + 1.5F, 0.8F, this.warn, FxType.DANGER);
        KingFx.beam(level, this.g.pos().add(0, 2.0, 0), this.mark.add(0, 0.5, 0), 0.4F, 0.0F, this.warn, FxType.DANGER);
        this.g.soundAt(this.mark, LCSounds.ENTITY_AERWHALE_KING_IDLE_DISTANT, 3.0F, 1.2F);
        this.setState(MARK);
    }

    private void dive() {
        ServerLevel level = this.g.level();
        Vec3 d = this.mark.subtract(this.g.pos());
        double len = d.length();
        if (len < 0.6) {
            this.crash();
            return;
        }
        double step = Math.min(SPEED, len);
        this.g.king.setDeltaMovement(d.scale(step / len));
        this.g.face(this.mark, 30.0F);
        Vec3 p = this.g.pos();
        KingFx.beam(level, p.subtract(d.scale(6.0 / len)).add(0, 2.0, 0), p.add(0, 2.0, 0), 1.4F, 0.0F, 7, FxType.CLOUD);
        level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.5, p.z, 6, 1.5, 1.0, 1.5, 0.05);
        float damage = (float) this.g.damage(KingConfig.WHALE_DIVE);
        boolean landed = false;
        for (LivingEntity e : KingCombat.enemiesIn(level, this.g.king.getBoundingBox().inflate(1.0))) {
            if (!this.hit.add(e.getId())) {
                continue;
            }
            if (KingCombat.ramShielded(this.g.king, e)) {
                this.g.king.setPosTargetted(false);
                return;
            }
            KingCombat.strike(this.g.king, e, damage);
            KingCombat.push(e, e.position().subtract(p), 0.8, 0.5);
            this.g.sound(AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get(), 2.5F, 0.9F);
            KingFx.shake(level, e.position(), 0.5F, 10.0F, 8);
            landed = true;
        }
        if (landed) {
            this.g.king.setPosTargetted(false);
            KingFx.shockwave(level, p.add(0, 1.0, 0), 4.0F, 10, FxType.SKY);
            this.g.king.setDeltaMovement(0, 1.2, 0);
            this.setState(BOUNCE);
        }
    }

    private void crash() {
        ServerLevel level = this.g.level();
        this.g.king.setPosTargetted(false);
        this.g.king.setDeltaMovement(Vec3.ZERO);
        KingFx.shockwave(level, this.mark.add(0, 0.1, 0), BLAST + 2.0F, 16, FxType.DANGER);
        KingFx.ripple(level, this.mark.add(0, 0.08, 0), BLAST + 5.0F, 1.2F, 18, FxType.CLOUD);
        KingFx.column(level, this.mark, 2.5F, 6.0F, 16, FxType.CLOUD);
        KingFx.shake(level, this.mark, 0.8F, 28.0F, 14);
        level.sendParticles(ParticleTypes.CLOUD, this.mark.x, this.mark.y + 0.5, this.mark.z, 50, 2.5, 0.4, 2.5, 0.25);
        level.sendParticles(ParticleTypes.POOF, this.mark.x, this.mark.y + 0.5, this.mark.z, 20, 2.0, 0.3, 2.0, 0.15);
        this.g.soundAt(this.mark, SoundEvents.GENERIC_EXPLODE, 2.5F, 0.8F);
        this.g.soundAt(this.mark, LCSounds.ENTITY_AERWHALE_KING_HURT, 3.0F, 0.8F);
        float damage = (float) (this.g.damage(KingConfig.WHALE_DIVE) * 0.6);
        for (LivingEntity e : KingCombat.enemies(level, this.mark.add(0, 0.8, 0), BLAST)) {
            if (!this.hit.add(e.getId())) {
                continue;
            }
            KingCombat.strike(this.g.king, e, damage);
            KingCombat.push(e, e.position().subtract(this.mark), 0.7, 0.4);
        }
        if (this.done + 1 >= this.dives) {
            this.g.king.setStunned(true);
            this.g.king.setStunTime(KingConfig.WHALE_DIVE_DOWNED.get());
            this.finish();
            return;
        }
        KingFx.circle(level, this.mark.add(0, 0.05, 0), 3.5F, KingConfig.WHALE_DIVE_DAZE.get(), FxType.GOLD);
        this.setState(DAZE);
    }
}
