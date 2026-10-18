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
    WHALE_SONG("鲸歌震波", KingConfig.WHALE_SONG, WhaleSongSkill::new),
    CLOUD_TORRENT("云潮倾泻", KingConfig.CLOUD_TORRENT, CloudTorrentSkill::new),
    GEYSER("喷潮间歇泉", KingConfig.GEYSER, GeyserSkill::new),
    STORM_VORTEX("风暴漩涡", KingConfig.STORM_VORTEX, StormVortexSkill::new),
    WHALE_DIVE("鲸落俯冲", KingConfig.WHALE_DIVE, WhaleDiveSkill::new),
    CUMULUS_PILLARS("积云石柱", KingConfig.CUMULUS_PILLARS, CumulusPillarsSkill::new),
    TIDAL_REBOUND("狂澜回旋", KingConfig.TIDAL_REBOUND, TidalReboundSkill::new),
    FOG_AMBUSH("雾隐突袭", KingConfig.FOG_AMBUSH, FogAmbushSkill::new),
    SKY_FALL("天穹坠落", KingConfig.SKY_FALL, SkyFallSkill::new);

    public final String displayName;
    public final KingConfig.SkillConfig config;
    private final Function<KingSkillGoal, KingSkill> factory;

    SkillType(String displayName, KingConfig.SkillConfig config, Function<KingSkillGoal, KingSkill> factory) {
        this.displayName = displayName;
        this.config = config;
        this.factory = factory;
    }

    public KingSkill create(KingSkillGoal goal) {
        return this.factory.apply(goal);
    }
}
