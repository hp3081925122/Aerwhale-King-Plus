package com.aerwhalekingplus;

import com.aerwhalekingplus.ai.KingBrain;
import com.aerwhalekingplus.ai.KingCombat;
import com.aerwhalekingplus.ai.KingGate;
import com.aerwhalekingplus.ai.KingHazards;
import com.aerwhalekingplus.ai.KingSkillGoal;
import com.aerwhalekingplus.config.KingClientConfig;
import com.aerwhalekingplus.config.KingConfig;
import com.aerwhalekingplus.fx.FxType;
import com.aerwhalekingplus.fx.KingFx;
import com.aerwhalekingplus.mixin.ChargeGoalAccessor;
import com.aerwhalekingplus.network.KingNetwork;
import com.aetherteam.nitrogen.entity.BossRoomTracker;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import com.legacy.lost_aether.entity.CloudShotEntity;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

@Mod(AerwhaleKingPlus.MOD_ID)
public class AerwhaleKingPlus {
    public static final String MOD_ID = "aerwhalekingplus";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String VIRTUAL_TAG = "aerwhalekingplus_virtual";
    private static final String GOAL_PREFIX = AerwhaleKingEntity.class.getName() + "$";

    public AerwhaleKingPlus() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, KingConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, KingClientConfig.SPEC);
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.addListener(this::onJoin);
        MinecraftForge.EVENT_BUS.addListener(this::onLivingTick);
        MinecraftForge.EVENT_BUS.addListener(this::onLevelTick);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(KingNetwork::register);
    }

    public static boolean isVirtual(AerwhaleKingEntity king) {
        return king.getPersistentData().getBoolean(VIRTUAL_TAG);
    }

    private void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !KingConfig.ENABLED.get()) {
            return;
        }
        if (event.getEntity() instanceof AerwhaleKingEntity king) {
            this.setupKing(level, king);
            return;
        }
        if (!KingConfig.ORIGINAL_FX.get()) {
            return;
        }
        if (event.getEntity() instanceof CloudShotEntity shot && shot.getOwner() instanceof AerwhaleKingEntity) {
            KingFx.shockwave(level, shot.position(), 2.2F, 8, FxType.CLOUD);
            level.sendParticles(ParticleTypes.CLOUD, shot.getX(), shot.getY(), shot.getZ(), 8, 0.4, 0.4, 0.4, 0.08);
        } else if (event.getEntity() instanceof AreaEffectCloud cloud && cloud.getOwner() instanceof AerwhaleKingEntity) {
            Vec3 c = cloud.position();
            KingFx.shockwave(level, c.add(0, 0.1, 0), cloud.getRadius() + 1.0F, 12, FxType.SKY);
            KingFx.circle(level, c.add(0, 0.05, 0), cloud.getRadius(), 40, FxType.DANGER);
            level.sendParticles(ParticleTypes.POOF, c.x, c.y + 0.3, c.z, 16, 1.2, 0.2, 1.2, 0.06);
        }
    }

    private void setupKing(ServerLevel level, AerwhaleKingEntity king) {
        if (king.getDungeon() == null && KingConfig.VIRTUAL_ARENA.get()) {
            Vec3 p = king.position();
            double ground = KingCombat.groundY(level, p.x, p.y + 1.0, p.z);
            if (p.y - ground > 40.0) {
                ground = p.y - 12.0;
            }
            BlockPos base = BlockPos.containing(p.x, ground, p.z);
            double r = KingConfig.ARENA_RADIUS.get();
            AABB bounds = new AABB(base).inflate(r, 18.0, r).move(0.0, 17.0, 0.0);
            king.setDungeon(new BossRoomTracker<>(king, Vec3.atBottomCenterOf(base), bounds, new ArrayList<>()));
            king.getPersistentData().putBoolean(VIRTUAL_TAG, true);
            if (KingConfig.DEBUG_LOGGING.get()) {
                LOGGER.info("[AerwhaleKingPlus] king {} created virtual arena at {} radius {}", king.getId(), base, r);
            }
        }
        boolean present = king.goalSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof KingSkillGoal);
        if (!present) {
            List<WrappedGoal> originals = new ArrayList<>(king.goalSelector.getAvailableGoals());
            for (WrappedGoal w : originals) {
                String name = w.getGoal().getClass().getName();
                if (!name.startsWith(GOAL_PREFIX) || name.endsWith("DoNothingGoal")) {
                    continue;
                }
                king.goalSelector.removeGoal(w.getGoal());
                KingGate gate = new KingGate(king, w.getGoal());
                king.goalSelector.addGoal(w.getPriority(), gate);
                if (gate.inner instanceof ChargeGoalAccessor) {
                    KingBrain.of(king).chargeGate = gate;
                }
            }
            king.goalSelector.addGoal(1, new KingSkillGoal(king));
        }
        AttributeInstance health = king.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            float oldMax = king.getMaxHealth();
            health.setBaseValue(KingConfig.MAX_HEALTH.get());
            if (!king.isBossFight() && king.getHealth() >= oldMax - 0.01F) {
                king.setHealth(king.getMaxHealth());
            }
        }
        AttributeInstance attack = king.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(KingConfig.ATTACK_DAMAGE.get());
        }
    }

    private void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof AerwhaleKingEntity king) || !(king.level() instanceof ServerLevel level) || !KingConfig.ENABLED.get()) {
            return;
        }
        KingBrain brain = KingBrain.of(king);
        brain.update(king);
        if (isVirtual(king) && !king.isBossFight() && king.getDungeon() != null && king.tickCount % 10 == 0 && level.getDifficulty() != Difficulty.PEACEFUL) {
            this.wakeVirtual(level, king);
        }
        if (king.isBossFight() && king.getDungeon() != null && !king.isStunned()) {
            Vec3 o = king.getDungeon().originCoordinates();
            double dx = o.x - king.getX();
            double dz = o.z - king.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > KingSkillGoal.arenaRadius(king) + 0.5) {
                Vec3 vel = king.getDeltaMovement();
                king.setDeltaMovement(dx / d * 0.35, Math.max(vel.y, 0.25), dz / d * 0.35);
                if (KingConfig.DEBUG_LOGGING.get() && king.tickCount % 20 == 0) {
                    LOGGER.info("[AerwhaleKingPlus] king {} outside arena ({} > {}), pulling back", king.getId(), String.format("%.1f", d), String.format("%.1f", KingSkillGoal.arenaRadius(king)));
                }
            }
        }
        if (king.isBossFight() && king.getDungeon() != null && !king.isStunned() && !brain.busy) {
            double floor = KingSkillGoal.floorCenter(king).y;
            if (king.getY() < floor - 0.2) {
                brain.phaseTicks = Math.max(brain.phaseTicks, 40);
                Vec3 vel = king.getDeltaMovement();
                king.setDeltaMovement(vel.x, Math.max(vel.y, 0.4), vel.z);
                if (KingConfig.DEBUG_LOGGING.get() && king.tickCount % 10 == 0) {
                    LOGGER.info("[AerwhaleKingPlus] king {} below floor (y {} < {}), shooting {}, dashing {}, fog {}, lifting", king.getId(), String.format("%.2f", king.getY()), String.format("%.2f", floor), king.isShooting(), king.hasTargetPos(), king.getFogTime());
                }
            }
        }
        if (KingConfig.ORIGINAL_FX.get()) {
            this.originalFx(level, king, brain);
        }
    }

    private void wakeVirtual(ServerLevel level, AerwhaleKingEntity king) {
        List<Player> players = level.getEntitiesOfClass(Player.class, king.getDungeon().roomBounds(), p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        if (players.isEmpty()) {
            return;
        }
        king.setTarget(players.get(king.getRandom().nextInt(players.size())));
        king.setBossFight(true);
        level.playSound(null, king.getX(), king.getY(), king.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.7F, 2.0F);
        Vec3 o = KingSkillGoal.floorCenter(king);
        KingFx.ripple(level, o.add(0, 0.1, 0), (float) (double) KingConfig.ARENA_RADIUS.get(), 2.0F, 30, FxType.GOLD);
        if (KingConfig.DEBUG_LOGGING.get()) {
            LOGGER.info("[AerwhaleKingPlus] king {} woke up in virtual arena, target {}", king.getId(), king.getTarget());
        }
    }

    private void originalFx(ServerLevel level, AerwhaleKingEntity king, KingBrain brain) {
        Vec3 p = king.position();
        float yaw = king.yBodyRot * ((float) Math.PI / 180.0F);
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        if (brain.chargeGate != null && !brain.busy) {
            ChargeGoalAccessor charge = (ChargeGoalAccessor) brain.chargeGate.inner;
            Vec3 aim = charge.aerwhalekingplus$getFinalTargetPos();
            if (aim == null) {
                brain.chargeWarned = false;
            } else if (!brain.chargeWarned) {
                brain.chargeWarned = true;
                Vec3 from = KingCombat.onGround(level, p);
                Vec3 to = KingCombat.onGround(level, aim);
                KingFx.line(level, from.add(0, 0.06, 0), to.add(0, 0.06, 0), 4.0F, 16, FxType.DANGER);
                KingFx.circle(level, to.add(0, 0.05, 0), 2.5F, 16, FxType.DANGER);
                KingFx.ripple(level, to.add(0, 0.06, 0), 5.0F, 0.8F, 14, FxType.DANGER);
                KingFx.beam(level, p.add(0, 2.0, 0), aim.add(0, 1.0, 0), 0.35F, 0.0F, 16, FxType.DANGER);
                level.playSound(null, to.x, to.y, to.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 2.0F, 0.6F);
            }
        }
        boolean dashing = king.hasTargetPos() && !brain.busy;
        if (dashing && !brain.wasDashing) {
            KingFx.shockwave(level, p.add(0, 2.0, 0), 6.0F, 12, FxType.CLOUD);
            KingFx.shake(level, p, 0.4F, 24.0F, 10);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 2.0, p.z, 40, 1.8, 1.2, 1.8, 0.3);
        }
        if (!dashing && brain.wasDashing && !king.isStunned()) {
            Vec3 c = KingCombat.onGround(level, p.add(0, 2.0, 0));
            KingFx.shockwave(level, c.add(0, 0.1, 0), 6.0F, 14, FxType.SKY);
            KingFx.ripple(level, c.add(0, 0.08, 0), 7.0F, 1.0F, 16, FxType.CLOUD);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.0, p.z, 30, 2.0, 0.8, 2.0, 0.25);
        }
        brain.wasDashing = dashing;
        if (dashing) {
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 1.5, p.z, 6, 1.6, 0.8, 1.6, 0.05);
            KingFx.beam(level, p.subtract(fwd.scale(6.0)).add(0, 2.0, 0), p.add(0, 2.0, 0), 1.2F, 0.0F, 6, FxType.CLOUD);
            if (king.tickCount % 3 == 0) {
                KingFx.shockwave(level, KingCombat.onGround(level, p).add(0, 0.06, 0), 3.2F, 10, FxType.SKY);
            }
        }
        boolean stunned = king.isStunned();
        if (stunned && !brain.wasStunned) {
            Vec3 c = KingCombat.onGround(level, p.add(0, 2.0, 0));
            KingFx.shockwave(level, c.add(0, 0.1, 0), 9.0F, 16, FxType.CLOUD);
            KingFx.ripple(level, c.add(0, 0.08, 0), 12.0F, 1.2F, 20, FxType.SKY);
            KingFx.column(level, c, 2.5F, 6.0F, 20, FxType.CLOUD);
            KingFx.shake(level, c, 0.8F, 28.0F, 18);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.5, c.z, 50, 2.5, 0.4, 2.5, 0.2);
            brain.stunTicks = 0;
        }
        if (stunned) {
            if (brain.stunTicks % 12 == 0) {
                KingFx.circle(level, KingCombat.onGround(level, p.add(0, 2.0, 0)).add(0, 0.05, 0), 3.5F, 12, FxType.GOLD);
            }
            brain.stunTicks++;
        }
        brain.wasStunned = stunned;
        boolean shooting = king.isShooting();
        if (shooting && !brain.wasShooting && !brain.busy && king.getFogTime() >= 400 && king.getDungeon() != null) {
            Vec3 c = KingSkillGoal.floorCenter(king);
            KingFx.shockwave(level, c.add(0, 0.1, 0), (float) KingSkillGoal.arenaRadius(king), 34, FxType.MIST);
            KingFx.column(level, c, 3.0F, 10.0F, 34, FxType.MIST);
            KingFx.shake(level, c, 0.3F, 30.0F, 16);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 3.0, p.z, 60, 2.5, 1.0, 2.5, 0.2);
        }
        brain.wasShooting = shooting;
    }

    private void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        KingHazards.tick(level);
    }

    private void onServerStopped(ServerStoppedEvent event) {
        KingHazards.clear();
        KingBrain.clear();
    }
}
