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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class CloudTorrentSkill extends KingSkill {
    private static final int ASCEND = 0;
    private static final int POUR = 1;
    private static final int RECOVER = 2;
    private static final int WAVE_GAP = 16;
    private static final int MAX_TARGETS = 4;

    private Vec3 spot = Vec3.ZERO;
    private int waves;
    private int sent;
    private int warn;

    public CloudTorrentSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        LivingEntity t = this.g.target();
        if (t == null) {
            this.finish();
            return;
        }
        this.waves = KingConfig.CLOUD_TORRENT_WAVES.get();
        this.warn = KingConfig.CLOUD_TORRENT_WARN.get();
        Vec3 o = this.g.origin();
        Vec3 mid = this.g.clampToArena(t.position().add(o).scale(0.5), 4.0);
        this.spot = new Vec3(mid.x, o.y + 18.0, mid.z);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 3.0F, 1.3F);
        this.setState(ASCEND);
    }

    @Override
    protected void tick() {
        LivingEntity t = this.g.target();
        if (this.state == ASCEND) {
            this.g.hold(this.spot, 1.2);
            if (t != null) {
                this.g.face(t.position(), 8.0F);
            }
            if (this.st % 4 == 0) {
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 1.0, 0), 6, 2.0, 0.03);
            }
            if (this.st >= 40 || this.g.pos().distanceTo(this.spot) < 2.5) {
                this.setState(POUR);
            }
            return;
        }
        this.g.hold(this.spot, 0.4);
        if (t != null) {
            this.g.face(t.position(), 6.0F);
        }
        if (this.state == POUR) {
            if (this.st % WAVE_GAP == 0 && this.sent < this.waves) {
                this.wave();
            }
            if (this.st % 2 == 0) {
                this.g.event(6);
            }
            if (this.sent >= this.waves && this.st % WAVE_GAP >= 4) {
                this.setState(RECOVER);
            }
            return;
        }
        if (this.st >= this.warn) {
            this.finish();
        }
    }

    private void wave() {
        ServerLevel level = this.g.level();
        int marks = KingConfig.CLOUD_TORRENT_MARKS.get();
        if (this.g.stage() >= 2) {
            marks += 2;
        }
        float radius = (float) (double) KingConfig.CLOUD_TORRENT_RADIUS.get();
        float damage = (float) this.g.damage(KingConfig.CLOUD_TORRENT);
        List<LivingEntity> foes = this.g.foes();
        int used = 0;
        for (LivingEntity e : foes) {
            if (used >= MAX_TARGETS) {
                break;
            }
            used++;
            for (int i = 0; i < marks; i++) {
                Vec3 p;
                if (i == 0) {
                    p = e.position().add(e.getDeltaMovement().multiply(10.0, 0.0, 10.0));
                } else {
                    double a = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
                    double d = 2.5 + this.g.king.getRandom().nextDouble() * 4.5;
                    p = e.position().add(Math.cos(a) * d, 0, Math.sin(a) * d);
                }
                p = this.g.clampToArena(p, 1.0);
                Vec3 ground = this.g.groundAt(p.add(0, 2.0, 0));
                int delay = this.warn + i * 2;
                KingFx.circle(level, ground.add(0, 0.05, 0), radius, delay, FxType.DANGER);
                KingHazards.add(level, new Bomb(this.g.king, ground, radius, damage, delay));
            }
        }
        this.g.event(9);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SHOOT, 3.0F, 0.8F);
        KingFx.shockwave(level, this.g.mouth(), 4.0F, 10, FxType.CLOUD);
        this.sent++;
    }

    private static final class Bomb implements KingHazards.Hazard {
        private final AerwhaleKingEntity owner;
        private final Vec3 ground;
        private final float radius;
        private final float damage;
        private int delay;

        Bomb(AerwhaleKingEntity owner, Vec3 ground, float radius, float damage, int delay) {
            this.owner = owner;
            this.ground = ground;
            this.radius = radius;
            this.damage = damage;
            this.delay = delay;
        }

        @Override
        public boolean tick(ServerLevel level) {
            this.delay--;
            if (this.delay == 6) {
                KingFx.beam(level, this.ground.add(0, 24.0, 0), this.ground.add(0, 0.3, 0), 0.7F, 0.0F, 7, FxType.CLOUD);
            }
            if (this.delay > 0) {
                if (this.delay % 4 == 0) {
                    level.sendParticles(ParticleTypes.CLOUD, this.ground.x, this.ground.y + 0.2, this.ground.z, 2, this.radius * 0.4, 0.05, this.radius * 0.4, 0.01);
                }
                return false;
            }
            KingFx.shockwave(level, this.ground.add(0, 0.08, 0), this.radius + 1.2F, 14, FxType.CLOUD);
            KingFx.column(level, this.ground, this.radius * 0.6F, 2.6F, 14, FxType.SKY);
            level.sendParticles(ParticleTypes.CLOUD, this.ground.x, this.ground.y + 0.6, this.ground.z, 26, this.radius * 0.5, 0.4, this.radius * 0.5, 0.12);
            level.sendParticles(ParticleTypes.POOF, this.ground.x, this.ground.y + 0.4, this.ground.z, 14, this.radius * 0.4, 0.3, this.radius * 0.4, 0.08);
            level.playSound(null, this.ground.x, this.ground.y, this.ground.z, LCSounds.ENTITY_CLOUD_SHOT_PUFF, SoundSource.HOSTILE, 2.0F, 0.8F + level.random.nextFloat() * 0.3F);
            level.playSound(null, this.ground.x, this.ground.y, this.ground.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.6F, 1.6F);
            if (this.owner.isRemoved()) {
                return true;
            }
            for (LivingEntity e : KingCombat.enemies(level, this.ground.add(0, 0.8, 0), this.radius + 0.6)) {
                KingCombat.strike(this.owner, e, this.damage);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this.owner);
                KingCombat.push(e, e.position().subtract(this.ground), 0.3, 0.25);
            }
            return true;
        }
    }
}
