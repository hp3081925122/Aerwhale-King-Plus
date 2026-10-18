package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingBrain;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class CumulusPillarsSkill extends KingSkill {
    private static final int GAP = 10;
    private static final float RADIUS = 1.4F;
    private static final float HEIGHT = 11.0F;

    private final List<Vec3> bases = new ArrayList<>();
    private Vec3 spot = Vec3.ZERO;
    private int spawned;

    public CumulusPillarsSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        if (this.g.target() == null) {
            this.finish();
            return;
        }
        Vec3 o = this.g.origin();
        double floor = this.g.floorCenter().y;
        Vec3 here = this.g.clampToArena(this.g.pos(), 6.0);
        this.spot = new Vec3(here.x, floor + 13.0, here.z);
        int count = KingConfig.CUMULUS_PILLARS_COUNT.get();
        double base = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
        double r = this.g.arenaRadius() * 0.55;
        for (int i = 0; i < count; i++) {
            double a = base + Math.PI * 2.0 * i / count;
            this.bases.add(this.g.groundAt(new Vec3(o.x + Math.cos(a) * r, floor + 2.0, o.z + Math.sin(a) * r)));
        }
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 4.0F, 0.7F);
    }

    @Override
    protected void tick() {
        this.g.hold(this.spot, 0.8);
        LivingEntity t = this.g.target();
        if (t != null) {
            this.g.face(t.position(), 8.0F);
        }
        this.g.event(8);
        if (this.t >= GAP && this.t % GAP == 0 && this.spawned < this.bases.size()) {
            this.raise(this.bases.get(this.spawned));
            this.spawned++;
        }
        if (this.spawned >= this.bases.size() && this.t >= GAP * (this.spawned + 1) + 10) {
            this.finish();
        }
    }

    private void raise(Vec3 base) {
        ServerLevel level = this.g.level();
        int gap = KingConfig.CUMULUS_PILLARS_SHOT_GAP.get();
        if (this.g.stage() >= 2) {
            gap = Math.max(10, gap * 3 / 4);
        }
        float damage = (float) this.g.damage(KingConfig.CUMULUS_PILLARS);
        KingFx.beam(level, this.g.mouth(), base.add(0, HEIGHT, 0), 0.6F, 0.2F, 12, FxType.SKY);
        KingFx.shockwave(level, base.add(0, 0.1, 0), 4.0F, 14, FxType.CLOUD);
        KingFx.ripple(level, base.add(0, 0.08, 0), 5.0F, 1.0F, 14, FxType.SKY);
        level.sendParticles(ParticleTypes.CLOUD, base.x, base.y + HEIGHT * 0.5, base.z, 60, RADIUS * 0.6, HEIGHT * 0.3, RADIUS * 0.6, 0.08);
        this.g.event(9);
        this.g.soundAt(base, LCSounds.ENTITY_AERWHALE_KING_SHOOT, 3.0F, 0.6F);
        this.g.soundAt(base, SoundEvents.BEACON_ACTIVATE, 1.5F, 1.4F);
        KingHazards.add(level, new Pillar(this.g.king, base, KingConfig.CUMULUS_PILLARS_LIFETIME.get(), gap, damage, KingConfig.CUMULUS_PILLARS_STUN.get(), this.spawned * 13));
    }

    private static final class Pillar implements KingHazards.Hazard {
        private static final double RANGE = 18.0;
        private final AerwhaleKingEntity owner;
        private final Vec3 base;
        private final AABB box;
        private final int life;
        private final int gap;
        private final float damage;
        private final int stun;
        private final int phase;
        private int age;

        Pillar(AerwhaleKingEntity owner, Vec3 base, int life, int gap, float damage, int stun, int phase) {
            this.owner = owner;
            this.base = base;
            this.box = new AABB(base.x - RADIUS, base.y, base.z - RADIUS, base.x + RADIUS, base.y + HEIGHT, base.z + RADIUS);
            this.life = life;
            this.gap = gap;
            this.damage = damage;
            this.stun = stun;
            this.phase = phase;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (this.owner.isRemoved() || !this.owner.isAlive() || !this.owner.isBossFight()) {
                this.fade(level);
                return true;
            }
            if (this.age % 10 == 0) {
                KingFx.column(level, this.base, RADIUS, HEIGHT, 12, FxType.CLOUD);
            }
            if (this.age % 20 == 0) {
                KingFx.circle(level, this.base.add(0, 0.05, 0), RADIUS + 0.6F, 20, FxType.SKY);
            }
            if (this.age % 3 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, this.base.x, this.base.y + HEIGHT * 0.5, this.base.z, 3, RADIUS * 0.5, HEIGHT * 0.4, RADIUS * 0.5, 0.01);
            }
            if (this.age >= 20 && (this.age + this.phase) % this.gap == 0) {
                this.shoot(level);
            }
            KingBrain brain = KingBrain.of(this.owner);
            if (this.owner.hasTargetPos() && !brain.busy && !this.owner.isStunned() && this.owner.getBoundingBox().inflate(0.3).intersects(this.box)) {
                this.shatter(level);
                return true;
            }
            this.age++;
            if (this.age >= this.life) {
                this.fade(level);
                return true;
            }
            return false;
        }

        private void shoot(ServerLevel level) {
            LivingEntity best = null;
            double bestDist = RANGE * RANGE;
            for (LivingEntity e : KingCombat.enemies(level, this.base.add(0, 2.0, 0), RANGE)) {
                double d = e.distanceToSqr(this.base);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
            if (best == null) {
                return;
            }
            Vec3 top = this.base.add(0, HEIGHT, 0);
            Vec3 land = KingCombat.onGround(level, best.position().add(0, 1.0, 0));
            KingFx.circle(level, land.add(0, 0.05, 0), 2.2F, StormVortexSkill.LOB_TICKS, FxType.DANGER);
            KingHazards.add(level, new StormVortexSkill.Lob(this.owner, top, land, this.damage));
            level.sendParticles(ParticleTypes.CLOUD, top.x, top.y, top.z, 12, 0.6, 0.4, 0.6, 0.08);
            level.playSound(null, top.x, top.y, top.z, LCSounds.ENTITY_AERWHALE_KING_SHOOT, SoundSource.HOSTILE, 2.0F, 1.3F);
        }

        private void shatter(ServerLevel level) {
            KingFx.shockwave(level, this.base.add(0, 0.1, 0), 7.0F, 16, FxType.GOLD);
            KingFx.ripple(level, this.base.add(0, 0.08, 0), 9.0F, 1.6F, 20, FxType.CLOUD);
            KingFx.column(level, this.base, RADIUS * 2.0F, HEIGHT + 3.0F, 16, FxType.GOLD);
            KingFx.shake(level, this.base, 0.9F, 30.0F, 16);
            level.sendParticles(ParticleTypes.CLOUD, this.base.x, this.base.y + HEIGHT * 0.5, this.base.z, 120, RADIUS * 1.5, HEIGHT * 0.4, RADIUS * 1.5, 0.3);
            level.sendParticles(ParticleTypes.EXPLOSION, this.base.x, this.base.y + HEIGHT * 0.5, this.base.z, 6, RADIUS, HEIGHT * 0.3, RADIUS, 0.0);
            level.playSound(null, this.base.x, this.base.y, this.base.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3.0F, 0.6F);
            level.playSound(null, this.base.x, this.base.y, this.base.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.5F, 0.9F);
            level.playSound(null, this.owner.getX(), this.owner.getY(), this.owner.getZ(), LCSounds.ENTITY_AERWHALE_KING_HURT, SoundSource.HOSTILE, 3.0F, 0.7F);
            this.owner.setStunned(true);
            this.owner.setStunTime(this.stun);
        }

        private void fade(ServerLevel level) {
            KingFx.shockwave(level, this.base.add(0, 0.1, 0), 3.0F, 12, FxType.MIST);
            level.sendParticles(ParticleTypes.POOF, this.base.x, this.base.y + HEIGHT * 0.5, this.base.z, 40, RADIUS, HEIGHT * 0.4, RADIUS, 0.05);
        }
    }
}
