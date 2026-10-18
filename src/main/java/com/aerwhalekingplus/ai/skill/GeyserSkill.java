package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.AerwhaleKingPlus;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeyserSkill extends KingSkill {
    private static final int CHARGE = 18;
    private static final int STAGGER = 6;
    private static final int MAX_TARGETS = 4;
    private static final float HEIGHT = 7.0F;

    private Vec3 spot = Vec3.ZERO;
    private int last;

    public GeyserSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        if (this.g.target() == null) {
            this.finish();
            return;
        }
        Vec3 here = this.g.clampToArena(this.g.pos(), 5.0);
        this.spot = new Vec3(here.x, Math.max(this.g.ground(here), this.g.floorCenter().y) + 10.0, here.z);
        if (KingConfig.DEBUG_LOGGING.get()) {
            AerwhaleKingPlus.LOGGER.info("[AerwhaleKingPlus] geyser hover: scanned ground {}, floor {}, spot y {}", String.format("%.1f", this.g.ground(here)), String.format("%.1f", this.g.floorCenter().y), String.format("%.1f", this.spot.y));
        }
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 3.0F, 1.4F);
    }

    @Override
    protected void tick() {
        this.g.hold(this.spot, 0.6);
        LivingEntity t = this.g.target();
        if (t != null) {
            this.g.face(t.position(), 8.0F);
        }
        if (this.t < CHARGE) {
            this.g.event(8);
            if (this.t % 3 == 0) {
                this.g.burst(ParticleTypes.SPLASH, this.g.mouth().add(0, 0.5, 0), 12, 0.6, 0.3);
            }
            return;
        }
        if (this.t == CHARGE) {
            this.cast();
        }
        if (this.t >= CHARGE + this.last + 6) {
            this.finish();
        }
    }

    private void cast() {
        ServerLevel level = this.g.level();
        int marks = KingConfig.GEYSER_MARKS.get();
        if (this.g.stage() >= 2) {
            marks += 2;
        }
        float radius = (float) (double) KingConfig.GEYSER_RADIUS.get();
        int warn = KingConfig.GEYSER_WARN.get();
        float damage = (float) this.g.damage(KingConfig.GEYSER);
        List<LivingEntity> foes = this.g.foes();
        int used = 0;
        for (LivingEntity e : foes) {
            if (used >= MAX_TARGETS) {
                break;
            }
            used++;
            for (int i = 0; i < marks; i++) {
                Vec3 p = e.position();
                if (i > 0) {
                    double a = this.g.king.getRandom().nextDouble() * Math.PI * 2.0;
                    double d = 2.5 + this.g.king.getRandom().nextDouble() * 3.5;
                    p = p.add(Math.cos(a) * d, 0, Math.sin(a) * d);
                }
                p = this.g.clampToArena(p, 1.0);
                Vec3 ground = this.g.groundAt(p.add(0, 2.0, 0));
                int delay = warn + i * STAGGER;
                this.last = Math.max(this.last, i * STAGGER);
                KingFx.circle(level, ground.add(0, 0.05, 0), radius, delay, FxType.WATER);
                KingHazards.add(level, new Spout(this.g.king, ground, radius, damage, delay));
            }
        }
        this.g.event(9);
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SHOOT, 3.0F, 0.7F);
        KingFx.shockwave(level, this.g.mouth(), 4.5F, 12, FxType.WATER);
    }

    private static final class Spout implements KingHazards.Hazard {
        private static final int LINGER = 18;
        private final AerwhaleKingEntity owner;
        private final Vec3 ground;
        private final float radius;
        private final float damage;
        private final Set<Integer> hit = new HashSet<>();
        private int delay;
        private int active;

        Spout(AerwhaleKingEntity owner, Vec3 ground, float radius, float damage, int delay) {
            this.owner = owner;
            this.ground = ground;
            this.radius = radius;
            this.damage = damage;
            this.delay = delay;
        }

        @Override
        public boolean tick(ServerLevel level) {
            if (this.delay > 0) {
                this.delay--;
                if (this.delay % 3 == 0) {
                    level.sendParticles(ParticleTypes.BUBBLE_POP, this.ground.x, this.ground.y + 0.2, this.ground.z, 6, this.radius * 0.5, 0.05, this.radius * 0.5, 0.02);
                    level.sendParticles(ParticleTypes.SPLASH, this.ground.x, this.ground.y + 0.2, this.ground.z, 6, this.radius * 0.4, 0.05, this.radius * 0.4, 0.1);
                }
                if (this.delay == 0) {
                    this.erupt(level);
                }
                return false;
            }
            if (this.owner.isRemoved()) {
                return true;
            }
            if (this.active % 2 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, this.ground.x, this.ground.y + 1.0, this.ground.z, 4, this.radius * 0.3, 1.5, this.radius * 0.3, 0.12);
                level.sendParticles(ParticleTypes.SPLASH, this.ground.x, this.ground.y + HEIGHT * 0.7, this.ground.z, 8, this.radius * 0.4, 0.5, this.radius * 0.4, 0.2);
            }
            for (LivingEntity e : KingCombat.enemiesIn(level, new AABB(this.ground, this.ground).inflate(this.radius, 0, this.radius).expandTowards(0, HEIGHT, 0))) {
                double dx = e.getX() - this.ground.x;
                double dz = e.getZ() - this.ground.z;
                if (dx * dx + dz * dz > (this.radius + 0.3) * (this.radius + 0.3)) {
                    continue;
                }
                if (this.hit.add(e.getId())) {
                    KingCombat.strike(this.owner, e, this.damage);
                    KingCombat.push(e, new Vec3(dx, 0, dz), 0.1, 1.0);
                } else {
                    KingCombat.push(e, Vec3.ZERO, 0.0, 0.08);
                }
            }
            this.active++;
            return this.active >= LINGER;
        }

        private void erupt(ServerLevel level) {
            KingFx.column(level, this.ground, this.radius, HEIGHT, LINGER + 6, FxType.WATER);
            KingFx.shockwave(level, this.ground.add(0, 0.08, 0), this.radius + 1.5F, 12, FxType.WATER);
            KingFx.beam(level, this.ground, this.ground.add(0, HEIGHT, 0), this.radius * 0.45F, 0.0F, 10, FxType.WATER);
            level.sendParticles(ParticleTypes.SPLASH, this.ground.x, this.ground.y + 1.0, this.ground.z, 50, this.radius * 0.4, 1.5, this.radius * 0.4, 0.4);
            level.sendParticles(ParticleTypes.CLOUD, this.ground.x, this.ground.y + 0.5, this.ground.z, 20, this.radius * 0.4, 0.3, this.radius * 0.4, 0.25);
            level.playSound(null, this.ground.x, this.ground.y, this.ground.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1.6F, 0.8F + level.random.nextFloat() * 0.3F);
            level.playSound(null, this.ground.x, this.ground.y, this.ground.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.HOSTILE, 1.5F, 1.0F);
        }
    }
}
