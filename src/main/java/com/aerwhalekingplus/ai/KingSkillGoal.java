package com.aerwhalekingplus.ai;

import com.aerwhalekingplus.AerwhaleKingPlus;
import com.aerwhalekingplus.ai.skill.KingSkill;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.mixin.ChargeGoalAccessor;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class KingSkillGoal extends Goal {
    public final AerwhaleKingEntity king;
    private KingSkill skill;
    private SkillType skillType;
    private LivingEntity lockedTarget;
    public boolean roarCast;

    public KingSkillGoal(AerwhaleKingEntity king) {
        this.king = king;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    @Override
    public boolean canUse() {
        if (!KingConfig.ENABLED.get() || !this.king.isAlive() || !this.king.isBossFight() || this.king.getDungeon() == null) {
            return false;
        }
        if (this.king.isStunned() || this.king.isShooting() || this.king.hasTargetPos()) {
            return false;
        }
        LivingEntity target = this.king.getTarget();
        if (target == null || !KingCombat.isValidTarget(target) || target.distanceTo(this.king) > KingConfig.COMBAT_RANGE.get()) {
            return false;
        }
        KingBrain brain = this.brain();
        if (brain.chargeGate != null && ((ChargeGoalAccessor) brain.chargeGate.inner).aerwhalekingplus$getFinalTargetPos() != null) {
            return false;
        }
        if (brain.pendingRoar && KingConfig.WHALE_SONG.enabled.get()) {
            this.skillType = SkillType.WHALE_SONG;
            this.roarCast = true;
            return true;
        }
        long now = this.level().getGameTime();
        if (now < brain.nextAction) {
            return false;
        }
        SkillType picked = this.pick(now, brain);
        if (picked == null) {
            return false;
        }
        this.skillType = picked;
        this.roarCast = false;
        return true;
    }

    private SkillType pick(long now, KingBrain brain) {
        List<SkillType> pool = new ArrayList<>();
        int total = 0;
        for (SkillType type : SkillType.values()) {
            if (!type.config.enabled.get()) {
                continue;
            }
            int weight = type.config.weight.get();
            if (weight <= 0 || brain.stage < type.config.minStage.get() || !brain.isReady(type, now)) {
                continue;
            }
            pool.add(type);
            total += weight;
        }
        if (total <= 0) {
            return null;
        }
        int roll = this.king.getRandom().nextInt(total);
        for (SkillType type : pool) {
            roll -= type.config.weight.get();
            if (roll < 0) {
                return type;
            }
        }
        return null;
    }

    @Override
    public void start() {
        KingBrain brain = this.brain();
        long now = this.level().getGameTime();
        brain.busy = true;
        if (this.roarCast) {
            brain.pendingRoar = false;
        } else {
            brain.ready.put(this.skillType, now + (long) (this.skillType.config.cooldown.get() * brain.cooldownMultiplier()));
        }
        this.lockedTarget = this.king.getTarget();
        this.king.setPosTargetted(false);
        this.skill = this.skillType.create(this);
        if (KingConfig.ANNOUNCE_SKILLS.get() && this.king.getDungeon() != null) {
            Component msg = Component.literal("§b帝王云鲸 §f释放 §e" + this.skillType.displayName);
            for (Player p : this.level().getEntitiesOfClass(Player.class, this.king.getDungeon().roomBounds())) {
                p.displayClientMessage(msg, true);
            }
        }
        if (KingConfig.DEBUG_LOGGING.get()) {
            AerwhaleKingPlus.LOGGER.info("[AerwhaleKingPlus] king {} starts {} (stage {}, roar {})", this.king.getId(), this.skillType, brain.stage, this.roarCast);
        }
        this.skill.start();
    }

    @Override
    public boolean canContinueToUse() {
        return this.skill != null && !this.skill.isFinished() && this.king.isAlive() && !this.king.isStunned() && this.king.isBossFight();
    }

    @Override
    public void tick() {
        if (this.skill != null && !this.skill.isFinished()) {
            this.skill.tickSkill();
        }
    }

    @Override
    public void stop() {
        if (this.skill != null) {
            this.skill.stop();
        }
        if (KingConfig.DEBUG_LOGGING.get() && this.skillType != null) {
            AerwhaleKingPlus.LOGGER.info("[AerwhaleKingPlus] king {} ends {} (stunned {})", this.king.getId(), this.skillType, this.king.isStunned());
        }
        KingBrain brain = this.brain();
        brain.busy = false;
        if (!this.king.isStunned() && this.king.getDungeon() != null && this.king.getY() <= this.origin().y + 2.0) {
            brain.phaseTicks = 60;
            Vec3 vel = this.king.getDeltaMovement();
            this.king.setDeltaMovement(vel.x * 0.3, Math.max(vel.y, 0.6), vel.z * 0.3);
        }
        brain.nextAction = this.level().getGameTime() + (long) (KingConfig.ACTION_INTERVAL.get() * brain.cooldownMultiplier());
        this.king.setXRot(0.0F);
        this.skill = null;
        this.roarCast = false;
    }

    public KingBrain brain() {
        return KingBrain.of(this.king);
    }

    public ServerLevel level() {
        return (ServerLevel) this.king.level();
    }

    public int stage() {
        return this.brain().stage;
    }

    public LivingEntity target() {
        LivingEntity t = this.king.getTarget();
        if (t != null && KingCombat.isValidTarget(t)) {
            this.lockedTarget = t;
            return t;
        }
        if (this.lockedTarget != null && KingCombat.isValidTarget(this.lockedTarget)) {
            return this.lockedTarget;
        }
        return null;
    }

    public List<LivingEntity> foes() {
        Vec3 o = this.origin();
        double r = this.arenaRadius() + 6.0;
        return this.level().getEntitiesOfClass(LivingEntity.class, new AABB(o, o).inflate(r, 40.0, r), KingCombat::isValidTarget);
    }

    public Vec3 origin() {
        if (this.king.getDungeon() == null) {
            return this.king.position();
        }
        return this.king.getDungeon().originCoordinates();
    }

    public Vec3 floorCenter() {
        return floorCenter(this.king);
    }

    public static Vec3 floorCenter(AerwhaleKingEntity king) {
        if (king.getDungeon() == null) {
            return KingCombat.onGround(king.level(), king.position());
        }
        Vec3 o = king.getDungeon().originCoordinates();
        if (AerwhaleKingPlus.isVirtual(king)) {
            return KingCombat.onGround(king.level(), o.add(0, 1.0, 0));
        }
        return o;
    }

    public double arenaRadius() {
        return arenaRadius(this.king);
    }

    public static double arenaRadius(AerwhaleKingEntity king) {
        if (king.getDungeon() == null) {
            return KingConfig.ARENA_RADIUS.get();
        }
        AABB box = king.getDungeon().roomBounds();
        return Math.max(6.0, (box.maxX - box.minX) * 0.5);
    }

    public Vec3 clampToArena(Vec3 p, double margin) {
        Vec3 o = this.origin();
        double dx = p.x - o.x;
        double dz = p.z - o.z;
        double max = Math.max(2.0, this.arenaRadius() - margin);
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d <= max) {
            return p;
        }
        return new Vec3(o.x + dx / d * max, p.y, o.z + dz / d * max);
    }

    public double reach(Vec3 from, Vec3 dir, double length, double margin) {
        Vec3 o = this.origin();
        double r = Math.max(2.0, this.arenaRadius() - margin);
        double fx = from.x - o.x;
        double fz = from.z - o.z;
        double b = fx * dir.x + fz * dir.z;
        double c = fx * fx + fz * fz - r * r;
        double disc = b * b - c;
        if (disc < 0.0) {
            return 0.0;
        }
        double exit = -b + Math.sqrt(disc);
        double clipped = Math.max(0.0, Math.min(length, exit));
        if (clipped < length && KingConfig.DEBUG_LOGGING.get()) {
            AerwhaleKingPlus.LOGGER.info("[AerwhaleKingPlus] king {} dash clipped {} -> {} (arena radius {})", this.king.getId(), String.format("%.1f", length), String.format("%.1f", clipped), String.format("%.1f", r));
        }
        return clipped;
    }

    public Vec3 pos() {
        return this.king.position();
    }

    public Vec3 forward() {
        float yaw = this.king.yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    public Vec3 mouth() {
        float yp = -Mth.sin(this.king.getXRot() * Mth.DEG_TO_RAD);
        Vec3 f = this.forward();
        float dist = 1.0F - yp;
        return this.pos().add(f.x * dist, yp + 3.0, f.z * dist);
    }

    public double ground(Vec3 p) {
        return KingCombat.groundY(this.level(), p.x, p.y + 1.0, p.z);
    }

    public Vec3 groundAt(Vec3 p) {
        return new Vec3(p.x, this.ground(p), p.z);
    }

    public void face(Vec3 point, float maxTurn) {
        Vec3 d = point.subtract(this.mouth());
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        if (flat < 1.0E-4 && Math.abs(d.y) < 1.0E-4) {
            return;
        }
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) (-(Mth.atan2(d.y, flat) * Mth.RAD_TO_DEG));
        this.rotate(yaw, Mth.clamp(pitch, -80.0F, 80.0F), maxTurn);
    }

    public void faceDir(Vec3 dir, float pitch, float maxTurn) {
        if (dir.x * dir.x + dir.z * dir.z < 1.0E-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.rotate(yaw, pitch, maxTurn);
    }

    private void rotate(float yaw, float pitch, float maxTurn) {
        float cur = this.king.getYRot();
        float next = cur + Mth.clamp(Mth.wrapDegrees(yaw - cur), -maxTurn, maxTurn);
        float curPitch = this.king.getXRot();
        float nextPitch = curPitch + Mth.clamp(pitch - curPitch, -maxTurn, maxTurn);
        this.king.setYRot(next);
        this.king.yBodyRot = next;
        this.king.yHeadRot = next;
        this.king.setXRot(nextPitch);
    }

    public void hold(Vec3 spot, double maxSpeed) {
        Vec3 d = spot.subtract(this.pos());
        double len = d.length();
        Vec3 want = Vec3.ZERO;
        if (len > 1.0E-3) {
            want = d.scale(Math.min(maxSpeed, len * 0.18) / len);
        }
        Vec3 vel = this.king.getDeltaMovement();
        this.king.setDeltaMovement(vel.add(want.subtract(vel).scale(0.3)));
    }

    public void brake() {
        this.king.setDeltaMovement(this.king.getDeltaMovement().scale(0.6));
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.king.getX(), this.king.getY(), this.king.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    public void soundAt(Vec3 p, SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, p.x, p.y, p.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    public void event(int id) {
        this.level().broadcastEntityEvent(this.king, (byte) id);
    }

    public void burst(ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        this.level().sendParticles(type, p.x, p.y, p.z, count, spread, spread, spread, speed);
    }

    public double damage(KingConfig.SkillConfig config) {
        return KingCombat.attack(this.king) * config.damageMultiplier.get();
    }
}
