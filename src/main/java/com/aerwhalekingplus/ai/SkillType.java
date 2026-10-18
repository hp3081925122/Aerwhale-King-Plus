package com.aerwhalekingplus.ai;

import com.aerwhalekingplus.ai.skill.CloudTorrentSkill;
import com.aerwhalekingplus.ai.skill.CumulusPillarsSkill;
import com.aerwhalekingplus.ai.skill.FogAmbushSkill;
import com.aerwhalekingplus.ai.skill.GeyserSkill;
import com.aerwhalekingplus.ai.skill.KingSkill;
import com.aerwhalekingplus.ai.skill.SkyFallSkill;
import com.aerwhalekingplus.ai.skill.StormVortexSkill;
import com.aerwhalekingplus.ai.skill.TidalReboundSkill;
import com.aerwhalekingplus.ai.skill.WhaleDiveSkill;
import com.aerwhalekingplus.ai.skill.WhaleSongSkill;
import com.aerwhalekingplus.config.KingConfig;

import java.util.function.Function;

public enum SkillType {
    WHALE_SONG(KingConfig.WHALE_SONG, WhaleSongSkill::new),
    CLOUD_TORRENT(KingConfig.CLOUD_TORRENT, CloudTorrentSkill::new),
    GEYSER(KingConfig.GEYSER, GeyserSkill::new),
    STORM_VORTEX(KingConfig.STORM_VORTEX, StormVortexSkill::new),
    WHALE_DIVE(KingConfig.WHALE_DIVE, WhaleDiveSkill::new),
    CUMULUS_PILLARS(KingConfig.CUMULUS_PILLARS, CumulusPillarsSkill::new),
    TIDAL_REBOUND(KingConfig.TIDAL_REBOUND, TidalReboundSkill::new),
    FOG_AMBUSH(KingConfig.FOG_AMBUSH, FogAmbushSkill::new),
    SKY_FALL(KingConfig.SKY_FALL, SkyFallSkill::new);

    public final KingConfig.SkillConfig config;
    private final Function<KingSkillGoal, KingSkill> factory;

    SkillType(KingConfig.SkillConfig config, Function<KingSkillGoal, KingSkill> factory) {
        this.config = config;
        this.factory = factory;
    }

    public KingSkill create(KingSkillGoal goal) {
        return this.factory.apply(goal);
    }
}
