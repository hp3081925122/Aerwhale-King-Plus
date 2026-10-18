package com.aerwhalekingplus.ai.skill;

import com.aerwhalekingplus.ai.KingSkillGoal;

public abstract class KingSkill {
    protected final KingSkillGoal g;
    protected int t;
    protected int state;
    protected int st;
    private boolean finished;

    protected KingSkill(KingSkillGoal g) {
        this.g = g;
    }

    public abstract void start();

    protected abstract void tick();

    public void stop() {
    }

    public final void tickSkill() {
        this.tick();
        this.t++;
        this.st++;
    }

    protected void setState(int state) {
        this.state = state;
        this.st = -1;
    }

    protected void finish() {
        this.finished = true;
    }

    public boolean isFinished() {
        return this.finished;
    }
}
