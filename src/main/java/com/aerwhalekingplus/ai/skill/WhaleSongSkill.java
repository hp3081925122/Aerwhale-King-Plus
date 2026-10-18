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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class WhaleSongSkill extends KingSkill {
    private static final int RISE = 0;
    private static final int SING = 1;
    private static final int RECOVER = 2;
    private static final int RISE_TICKS = 22;
    private static final int RING_GAP = 14;

    private Vec3 spot = Vec3.ZERO;
    private Vec3 center = Vec3.ZERO;
    private int rings;
    private int sent;

    public WhaleSongSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        this.rings = KingConfig.WHALE_SONG_RINGS.get();
        if (this.g.stage() >= 2) {
            this.rings++;
        }
        if (this.g.roarCast) {
            this.rings++;
        }
        Vec3 here = this.g.clampToArena(this.g.pos(), 6.0);
        this.spot = new Vec3(here.x, this.g.ground(here) + 9.0, here.z);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 3.0F, 0.6F);
        this.setState(RISE);
    }

    @Override
    protected void tick() {
        if (this.state == RISE) {
            this.g.hold(this.spot, 0.6);
            LivingEntity t = this.g.target();
            if (t != null) {
                this.g.face(t.position(), 6.0F);
            }
            if (this.st % 3 == 0) {
                this.g.burst(ParticleTypes.NOTE, this.g.mouth().add(0, 1.0, 0), 3, 1.2, 1.0);
                this.g.burst(ParticleTypes.CLOUD, this.g.mouth(), 4, 0.8, 0.02);
            }
            if (this.st >= RISE_TICKS) {
                this.center = this.g.groundAt(this.g.pos());
                KingFx.circle(this.g.level(), this.center.add(0, 0.05, 0), 3.0F, RING_GAP * this.rings + 10, FxType.GOLD);
                this.setState(SING);
            }
            return;
        }
        this.g.hold(this.spot, 0.3);
        if (this.state == SING) {
            float lift = -35.0F;
            if (this.st % RING_GAP > 6) {
                lift = -15.0F;
            }
            this.g.faceDir(this.g.forward(), lift, 6.0F);
            if (this.st % RING_GAP == 0 && this.sent < this.rings) {
                this.sing();
            }
            if (this.st % 2 == 0) {
                this.g.burst(ParticleTypes.NOTE, this.g.mouth().add(0, 1.5, 0), 2, 1.5, 1.0);
            }
            if (this.sent >= this.rings && this.st % RING_GAP >= 6) {
                this.setState(RECOVER);
            }
            return;
        }
        if (this.st >= 16) {
            this.finish();
        }
    }

    private void sing() {
        ServerLevel level = this.g.level();
        double radius = KingConfig.WHALE_SONG_RADIUS.get();
        double speed = KingConfig.WHALE_SONG_SPEED.get();
        int duration = (int) Math.ceil(radius / speed);
        float damage = (float) this.g.damage(KingConfig.WHALE_SONG);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_IDLE, 5.0F, 0.55F + this.sent * 0.08F);
        this.g.sound(SoundEvents.WARDEN_SONIC_BOOM, 1.6F, 1.8F);
        this.g.event(9);
        KingFx.ripple(level, this.center.add(0, 0.06, 0), (float) radius, 1.3F, duration, FxType.SKY);
        KingFx.shockwave(level, this.g.mouth(), 5.0F, 12, FxType.CLOUD);
        KingFx.shake(level, this.center, 0.35F, (float) radius + 6.0F, 10);
        this.g.burst(ParticleTypes.NOTE, this.g.mouth().add(0, 1.0, 0), 12, 2.0, 1.0);
        KingHazards.add(level, new Ring(this.g.king, this.center, radius, speed, damage));
        this.sent++;
    }

    @Override
    public void stop() {
        this.g.king.setXRot(0.0F);
    }

    private static final class Ring implements KingHazards.Hazard {
        private final AerwhaleKingEntity owner;
        private final Vec3 center;
        private final double max;
        private final double speed;
        private final float damage;
        private final Set<Integer> hit = new HashSet<>();
        private double r;

        Ring(AerwhaleKingEntity owner, Vec3 center, double max, double speed, float damage) {
            this.owner = owner;
            this.center = center;
            this.max = max;
            this.speed = speed;
            this.damage = damage;
        }

        @Override
        public boolean tick(ServerLevel level) {
            this.r += this.speed;
            if (this.owner.isRemoved() || this.r > this.max) {
                return true;
            }
            int count = Math.max(10, (int) (this.r * 1.6));
            if (level.getGameTime() % 2 == 0) {
                double offset = level.random.nextDouble() * Math.PI * 2.0;
                for (int i = 0; i < count; i++) {
                    double a = offset + Math.PI * 2.0 * i / count;
                    double x = this.center.x + Math.cos(a) * this.r;
                    double z = this.center.z + Math.sin(a) * this.r;
                    double y = KingCombat.groundY(level, x, this.center.y + 3.0, z);
                    level.sendParticles(ParticleTypes.CLOUD, x, y + 0.2, z, 1, 0.1, 0.05, 0.1, 0.02);
                }
            }
            for (LivingEntity e : KingCombat.enemies(level, this.center, this.r + 2.0)) {
                double dx = e.getX() - this.center.x;
                double dz = e.getZ() - this.center.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < this.r - 1.0 || d > this.r + 0.5) {
                    continue;
                }
                double floor = KingCombat.groundY(level, e.getX(), e.getY() + 0.5, e.getZ());
                if (e.getY() - floor > 0.9 || this.hit.contains(e.getId())) {
                    continue;
                }
                this.hit.add(e.getId());
                KingCombat.strike(this.owner, e, this.damage);
                KingCombat.push(e, new Vec3(dx, 0, dz), 0.7, 0.35);
                level.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + 1.8, e.getZ(), 3, 0.3, 0.2, 0.3, 1.0);
            }
            return false;
        }
    }
}
