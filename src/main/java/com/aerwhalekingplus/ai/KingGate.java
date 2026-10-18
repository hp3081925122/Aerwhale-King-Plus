package com.aerwhalekingplus.ai;

import com.legacy.lost_aether.entity.AerwhaleKingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public final class KingGate extends Goal {
    public final Goal inner;
    private final AerwhaleKingEntity king;

    public KingGate(AerwhaleKingEntity king, Goal inner) {
        this.king = king;
        this.inner = inner;
        this.setFlags(inner.getFlags());
    }

    private boolean blocked() {
        return KingBrain.of(this.king).busy;
    }

    @Override
    public boolean canUse() {
        return !this.blocked() && this.inner.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !this.blocked() && this.inner.canContinueToUse();
    }

    @Override
    public boolean isInterruptable() {
        return this.inner.isInterruptable();
    }

    @Override
    public void start() {
        this.inner.start();
    }

    @Override
    public void stop() {
        this.inner.stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return this.inner.requiresUpdateEveryTick();
    }

    @Override
    public void tick() {
        this.inner.tick();
    }
}
