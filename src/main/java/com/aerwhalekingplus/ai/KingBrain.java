package com.aerwhalekingplus.ai;

import com.aerwhalekingplus.config.KingConfig;
import com.legacy.lost_aether.entity.AerwhaleKingEntity;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class KingBrain {
    private static final Map<AerwhaleKingEntity, KingBrain> BRAINS = new WeakHashMap<>();

    public int stage;
    public boolean busy;
    public boolean pendingRoar;
    public long nextAction;
    public final Map<SkillType, Long> ready = new EnumMap<>(SkillType.class);
    public KingGate chargeGate;
    public boolean chargeWarned;
    public boolean wasStunned;
    public boolean wasShooting;
    public boolean wasDashing;
    public int stunTicks;
    public int phaseTicks;
    public int chargesDone;
    public boolean chargeDashing;

    private KingBrain(AerwhaleKingEntity king) {
        this.stage = stageOf(king);
    }

    public static KingBrain of(AerwhaleKingEntity king) {
        return BRAINS.computeIfAbsent(king, KingBrain::new);
    }

    public static void clear() {
        BRAINS.clear();
    }

    public static int stageOf(AerwhaleKingEntity king) {
        if (king.getHealth() <= king.getMaxHealth() * KingConfig.STAGE_TWO_HEALTH.get()) {
            return 2;
        }
        return 1;
    }

    public void update(AerwhaleKingEntity king) {
        int now = stageOf(king);
        if (now > this.stage && king.isBossFight() && KingConfig.STAGE_ROAR.get()) {
            this.pendingRoar = true;
        }
        if (!king.isBossFight()) {
            this.pendingRoar = false;
            this.chargesDone = 0;
        }
        boolean dashing = king.hasTargetPos() && !this.busy;
        if (this.chargeDashing && !dashing) {
            this.chargesDone++;
        }
        this.chargeDashing = dashing;
        this.stage = now;
    }

    public int chargesNeeded() {
        if (this.stage >= 2) {
            return KingConfig.CHARGES_PER_SKILL_STAGE_TWO.get();
        }
        return KingConfig.CHARGES_PER_SKILL.get();
    }

    public double cooldownMultiplier() {
        if (this.stage >= 2) {
            return KingConfig.STAGE_TWO_COOLDOWN_MULTIPLIER.get();
        }
        return 1.0;
    }

    public boolean isReady(SkillType type, long now) {
        Long at = this.ready.get(type);
        return at == null || now >= at;
    }
}
