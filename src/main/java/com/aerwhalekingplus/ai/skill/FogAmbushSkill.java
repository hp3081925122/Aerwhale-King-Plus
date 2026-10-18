package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingCombat;
import com.aerwhalekingplus.ai.KingSkillGoal;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.fx.FxType;
import com.aerwhalekingplus.fx.KingFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import com.legacy.lost_aether.capability.player.LCPlayer;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import com.legacy.lost_aether.registry.LCSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class FogAmbushSkill extends KingSkill {
    private static final int SPOUT = 0;
    private static final int VANISH = 1;
    private static final int WARN = 2;
    private static final int STRIKE = 3;
    private static final int RECOVER = 4;
    private static final int SPOUT_TICKS = 20;
    private static final int VANISH_TICKS = 36;
    private static final double SPEED = 2.0;
    private static final double BEHIND = 13.0;

    private final Set<Integer> hit = new HashSet<>();
    private Vec3 spot = Vec3.ZERO;
    private Vec3 dir = new Vec3(1, 0, 0);
    private double height;
    private double length;
    private double travelled;
    private int strikes;
    private int done;
    private int warn;

    public FogAmbushSkill(KingSkillGoal g) {
        super(g);
    }

    @Override
    public void start() {
        if (this.g.target() == null) {
            this.finish();
            return;
        }
        this.strikes = KingConfig.FOG_AMBUSH_STRIKES.get();
        this.warn = KingConfig.FOG_AMBUSH_WARN.get();
        this.g.sound(LCSounds.ENTITY_AERWHALE_KING_SPOUT_FOG, 3.5F, 0.9F);
        this.setState(SPOUT);
    }

    @Override
    protected void tick() {
        LivingEntity t = this.g.target();
        if (t == null) {
            this.finish();
            return;
        }
        if (this.state == SPOUT) {
            this.g.brake();
            this.g.face(t.position(), 8.0F);
            this.g.event(8);
            if (this.st == 10) {
                this.spreadFog();
            }
            if (this.st >= SPOUT_TICKS) {
                this.setState(VANISH);
            }
            return;
        }
        if (this.state == VANISH) {
            this.keepFog();
            if (this.st == 0) {
                Vec3 look = t.getLookAngle();
                Vec3 back = new Vec3(-look.x, 0, -look.z);
                if (back.lengthSqr() < 1.0E-3) {
                    back = new Vec3(1, 0, 0);
                }
                double a = Math.atan2(back.z, back.x) + (this.g.king.getRandom().nextDouble() - 0.5) * 1.0;
                Vec3 p = this.g.clampToArena(t.position().add(Math.cos(a) * BEHIND, 0, Math.sin(a) * BEHIND), 5.0);
                this.height = this.g.ground(t.position()) + 0.4;
                this.spot = new Vec3(p.x, this.height, p.z);
            }
            this.g.hold(this.spot, 1.8);
            if (this.st % 3 == 0) {
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 2.0, 0), 3, 1.5, 0.02);
            }
            if (this.st >= VANISH_TICKS || (this.st >= 12 && this.g.pos().distanceTo(this.spot) < 2.0)) {
                this.lock(t);
            }
            return;
        }
        if (this.state == WARN) {
            this.keepFog();
            this.g.hold(this.spot, 0.3);
            this.g.faceDir(this.dir, 0.0F, 15.0F);
            if (this.st % 4 == 0) {
                this.g.burst(ParticleTypes.CLOUD, this.g.pos().add(0, 2.0, 0), 6, 1.2, 0.05);
            }
            if (this.st >= this.warn) {
                this.travelled = 0.0;
                this.hit.clear();
                this.g.king.setPosTargetted(true);
                this.g.sound(LCSounds.ENTITY_AERWHALE_KING_CHARGE, 3.5F, 1.2F);
                this.g.event(7);
                KingFx.shockwave(this.g.level(), this.g.pos().add(0, 2.0, 0), 6.0F, 12, FxType.MIST);
                this.setState(STRIKE);
            }
            return;
        }
        if (this.state == STRIKE) {
            this.keepFog();
            this.strike();
            return;
        }
        this.g.brake();
        if (this.st >= 8) {
            this.done++;
            if (this.done >= this.strikes) {
                this.finish();
                return;
            }
            this.setState(VANISH);
        }
    }

    private void spreadFog() {
        ServerLevel level = this.g.level();
        int time = VANISH_TICKS * this.strikes + (this.warn + 30) * this.strikes + 40;
        this.g.king.setFogTime(time);
        this.playerFog(time);
        Vec3 c = this.g.groundAt(this.g.pos());
        KingFx.shockwave(level, c.add(0, 0.1, 0), (float) this.g.arenaRadius(), 30, FxType.MIST);
        KingFx.column(level, c, 3.0F, 10.0F, 30, FxType.MIST);
        KingFx.shake(level, c, 0.3F, 30.0F, 16);
        this.g.burst(ParticleTypes.CLOUD, this.g.mouth(), 80, 3.0, 0.25);
    }

    private void keepFog() {
        if (this.g.king.getFogTime() < 30) {
            this.g.king.setFogTime(30);
        }
    }

    private void playerFog(int time) {
        AerwhaleKingEntity king = this.g.king;
        if (king.getDungeon() == null) {
            return;
        }
        for (UUID id : king.getDungeon().dungeonPlayers()) {
            Player p = king.level().getPlayerByUUID(id);
            if (p == null || p.isRemoved()) {
                continue;
            }
            LCPlayer.ifPresent(p, lcp -> {
                if (time <= 0) {
                    lcp.setFogTime(Math.min(lcp.getFogTime(), 40));
                } else {
                    lcp.setFogTime(Math.max(lcp.getFogTime(), time));
                }
            });
        }
    }

    private void lock(LivingEntity t) {
        Vec3 aim = t.position().add(t.getDeltaMovement().multiply(5.0, 0.0, 5.0));
        Vec3 flat = new Vec3(aim.x - this.g.pos().x, 0, aim.z - this.g.pos().z);
        if (flat.lengthSqr() < 1.0E-3) {
            flat = this.g.forward();
        }
        double dist = flat.length();
        this.dir = flat.scale(1.0 / dist);
        this.spot = new Vec3(this.g.pos().x, this.height, this.g.pos().z);
        this.length = this.g.reach(this.spot, this.dir, dist + 8.0, 3.0);
        ServerLevel level = this.g.level();
        Vec3 groundAim = this.g.groundAt(aim.add(0, 1.0, 0));
        KingFx.circle(level, groundAim.add(0, 0.05, 0), 2.4F, this.warn + 4, FxType.DANGER);
        KingFx.ripple(level, groundAim.add(0, 0.06, 0), 4.0F, 0.6F, this.warn, FxType.MIST);
        Vec3 groundStart = this.g.groundAt(this.spot.add(0, 1.0, 0));
        Vec3 end = this.spot.add(this.dir.scale(this.length));
        Vec3 groundEnd = this.g.groundAt(new Vec3(end.x, this.height + 2.0, end.z));
        KingFx.line(level, groundStart.add(0, 0.06, 0), groundEnd.add(0, 0.06, 0), 3.6F, this.warn + 6, FxType.DANGER);
        this.g.soundAt(groundAim, LCSounds.ENTITY_AERWHALE_KING_IDLE_DISTANT, 3.0F, 1.1F);
        this.setState(WARN);
    }

    private void strike() {
        ServerLevel level = this.g.level();
        this.g.king.setDeltaMovement(this.dir.scale(SPEED).add(0, (this.height - this.g.pos().y) * 0.2, 0));
        this.g.faceDir(this.dir, 0.0F, 30.0F);
        this.travelled += SPEED;
        Vec3 p = this.g.pos();
        KingFx.beam(level, p.subtract(this.dir.scale(8.0)).add(0, 2.0, 0), p.add(0, 2.0, 0), 1.5F, 0.3F, 8, FxType.MIST);
        level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.5, p.z, 10, 1.8, 1.0, 1.8, 0.06);
        float damage = (float) this.g.damage(KingConfig.FOG_AMBUSH);
        for (LivingEntity e : KingCombat.enemiesIn(level, this.g.king.getBoundingBox().inflate(1.2))) {
            if (!this.hit.add(e.getId())) {
                continue;
            }
            if (KingCombat.ramShielded(this.g.king, e)) {
                return;
            }
            KingCombat.strike(this.g.king, e, damage);
            KingCombat.push(e, this.dir, 1.1, 0.5);
            this.g.sound(AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get(), 2.5F, 0.8F);
            KingFx.shake(level, e.position(), 0.6F, 10.0F, 8);
        }
        if (this.travelled >= this.length || this.g.king.horizontalCollision || this.st >= (int) (this.length / SPEED) + 4) {
            this.g.king.setPosTargetted(false);
            this.setState(RECOVER);
        }
    }

    @Override
    public void stop() {
        this.g.king.setPosTargetted(false);
        this.g.king.setFogTime(0);
        this.playerFog(0);
    }
}
