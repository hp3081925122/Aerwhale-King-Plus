package com.aerwhalekingplus.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class KingConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue VIRTUAL_ARENA;
    public static final ForgeConfigSpec.DoubleValue ARENA_RADIUS;
    public static final ForgeConfigSpec.DoubleValue MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue KNOCKBACK_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue MAX_LAUNCH_VELOCITY;
    public static final ForgeConfigSpec.DoubleValue STAGE_TWO_HEALTH;
    public static final ForgeConfigSpec.IntValue ACTION_INTERVAL;
    public static final ForgeConfigSpec.IntValue CHARGES_PER_SKILL;
    public static final ForgeConfigSpec.IntValue CHARGES_PER_SKILL_STAGE_TWO;
    public static final ForgeConfigSpec.DoubleValue STAGE_TWO_COOLDOWN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue COMBAT_RANGE;
    public static final ForgeConfigSpec.BooleanValue STAGE_ROAR;
    public static final ForgeConfigSpec.BooleanValue ORIGINAL_FX;
    public static final ForgeConfigSpec.BooleanValue PROJECTILE_IMMUNE;
    public static final ForgeConfigSpec.BooleanValue DAMAGE_CAP;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_SKILLS;

    public static final SkillConfig WHALE_SONG;
    public static final ForgeConfigSpec.IntValue WHALE_SONG_RINGS;
    public static final ForgeConfigSpec.DoubleValue WHALE_SONG_RADIUS;
    public static final ForgeConfigSpec.DoubleValue WHALE_SONG_SPEED;

    public static final SkillConfig CLOUD_TORRENT;
    public static final ForgeConfigSpec.IntValue CLOUD_TORRENT_WAVES;
    public static final ForgeConfigSpec.IntValue CLOUD_TORRENT_MARKS;
    public static final ForgeConfigSpec.DoubleValue CLOUD_TORRENT_RADIUS;
    public static final ForgeConfigSpec.IntValue CLOUD_TORRENT_WARN;


    public static final SkillConfig GEYSER;
    public static final ForgeConfigSpec.IntValue GEYSER_MARKS;
    public static final ForgeConfigSpec.DoubleValue GEYSER_RADIUS;
    public static final ForgeConfigSpec.IntValue GEYSER_WARN;

    public static final SkillConfig STORM_VORTEX;
    public static final ForgeConfigSpec.IntValue STORM_VORTEX_DURATION;
    public static final ForgeConfigSpec.DoubleValue STORM_VORTEX_RADIUS;
    public static final ForgeConfigSpec.DoubleValue STORM_VORTEX_PULL;
    public static final ForgeConfigSpec.DoubleValue STORM_VORTEX_SHOT_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue STORM_VORTEX_SHOT_GAP;

    public static final SkillConfig WHALE_DIVE;
    public static final ForgeConfigSpec.IntValue WHALE_DIVE_COUNT;
    public static final ForgeConfigSpec.IntValue WHALE_DIVE_WARN;
    public static final ForgeConfigSpec.IntValue WHALE_DIVE_DAZE;
    public static final ForgeConfigSpec.IntValue WHALE_DIVE_DOWNED;

    public static final SkillConfig CUMULUS_PILLARS;
    public static final ForgeConfigSpec.IntValue CUMULUS_PILLARS_COUNT;
    public static final ForgeConfigSpec.IntValue CUMULUS_PILLARS_LIFETIME;
    public static final ForgeConfigSpec.IntValue CUMULUS_PILLARS_SHOT_GAP;
    public static final ForgeConfigSpec.IntValue CUMULUS_PILLARS_STUN;

    public static final SkillConfig TIDAL_REBOUND;
    public static final ForgeConfigSpec.IntValue TIDAL_REBOUND_BOUNCES;
    public static final ForgeConfigSpec.DoubleValue TIDAL_REBOUND_SPEED;
    public static final ForgeConfigSpec.IntValue TIDAL_REBOUND_WARN;
    public static final ForgeConfigSpec.IntValue TIDAL_REBOUND_DOWNED;

    public static final SkillConfig FOG_AMBUSH;
    public static final ForgeConfigSpec.IntValue FOG_AMBUSH_STRIKES;
    public static final ForgeConfigSpec.IntValue FOG_AMBUSH_WARN;

    public static final SkillConfig SKY_FALL;
    public static final ForgeConfigSpec.DoubleValue SKY_FALL_RADIUS;
    public static final ForgeConfigSpec.IntValue SKY_FALL_ROCKS;
    public static final ForgeConfigSpec.IntValue SKY_FALL_DOWNED;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("帝王云鲸基础设置").push("king");
        ENABLED = b.comment("总开关，false 时完全保留天境遗失之物原版行为").define("enabled", true);
        VIRTUAL_ARENA = b.comment("用指令或刷怪蛋召唤（没有白金地牢 Boss 房）时，以召唤点建立虚拟竞技场，使原版 AI 与本模组技能都能工作").define("virtualArena", true);
        ARENA_RADIUS = b.comment("虚拟竞技场水平半径（原版 Boss 房为 20），玩家进入范围自动开战，全部离开后 Boss 重置").defineInRange("arenaRadius", 20.0, 8.0, 64.0);
        MAX_HEALTH = b.comment("最大生命值（原版 500）").defineInRange("maxHealth", 500.0, 1.0, 100000.0);
        ATTACK_DAMAGE = b.comment("基础攻击力（原版 15），所有技能伤害 = 基础攻击力 × 技能倍率").defineInRange("attackDamage", 15.0, 0.0, 10000.0);
        KNOCKBACK_MULTIPLIER = b.comment("本模组击退整体倍率，实际击退还会乘以 (1 - 击退抗性)").defineInRange("knockbackMultiplier", 0.7, 0.0, 10.0);
        MAX_LAUNCH_VELOCITY = b.comment("本模组击退产生的最大向上速度").defineInRange("maxLaunchVelocity", 0.9, 0.0, 10.0);
        STAGE_TWO_HEALTH = b.comment("进入第二阶段的血量百分比").defineInRange("stageTwoHealth", 0.5, 0.0, 1.0);
        ACTION_INTERVAL = b.comment("两次强化技能之间的最短间隔（tick），间隔期间执行原版冲撞、云弹、喷雾").defineInRange("actionInterval", 90, 0, 10000);
        CHARGES_PER_SKILL = b.comment("第一阶段每释放一次强化技能前，需要先完成的原版冲撞次数（冲撞撞中或扑空砸地都算完成），保证冲撞→引导扑空→眩晕输出的节奏").defineInRange("chargesPerSkill", 2, 0, 20);
        CHARGES_PER_SKILL_STAGE_TWO = b.comment("第二阶段每释放一次强化技能前需要完成的原版冲撞次数").defineInRange("chargesPerSkillStageTwo", 1, 0, 20);
        STAGE_TWO_COOLDOWN_MULTIPLIER = b.comment("第二阶段冷却与间隔倍率").defineInRange("stageTwoCooldownMultiplier", 0.75, 0.05, 10.0);
        COMBAT_RANGE = b.comment("技能索敌范围").defineInRange("combatRange", 40.0, 8.0, 256.0);
        STAGE_ROAR = b.comment("进入第二阶段时是否立刻释放三重鲸歌震波").define("stageRoar", true);
        ORIGINAL_FX = b.comment("为原版冲撞、云弹、喷雾、撞地眩晕追加预警与特效").define("originalFx", true);
        DAMAGE_CAP = b.comment("是否保留原版限伤：未眩晕时伤害 ×0.3 且单次最多 5 点，眩晕时单次最多 18 点；关闭后受到完整伤害").define("damageCap", false);
        PROJECTILE_IMMUNE = b.comment("是否保留原版的弹射物免疫；关闭后弹射物可以伤害帝王云鲸（仍受原版伤害上限限制）").define("projectileImmune", false);
        ANNOUNCE_SKILLS = b.comment("释放强化技能时在 Boss 房内玩家的动作栏显示技能名").define("announceSkills", false);
        b.pop();

        b.comment("鲸歌震波：仰头长鸣，以身下为中心扩散数道贴地冲击环，跳起可躲避").push("whaleSong");
        WHALE_SONG = new SkillConfig(b, 260, 0.8, 10, 1);
        WHALE_SONG_RINGS = b.comment("冲击环数量，第二阶段 +1").defineInRange("rings", 2, 1, 8);
        WHALE_SONG_RADIUS = b.comment("冲击环最大半径").defineInRange("radius", 22.0, 4.0, 64.0);
        WHALE_SONG_SPEED = b.comment("冲击环扩散速度（格/tick）").defineInRange("speed", 0.55, 0.1, 3.0);
        b.pop();

        b.comment("云潮倾泻：升上高空，在目标周围分波落下云弹，落点先出预警圈，炸开后短暂减速").push("cloudTorrent");
        CLOUD_TORRENT = new SkillConfig(b, 320, 0.8, 9, 1);
        CLOUD_TORRENT_WAVES = b.comment("波数").defineInRange("waves", 3, 1, 10);
        CLOUD_TORRENT_MARKS = b.comment("每名目标每波落点数，第二阶段 +2").defineInRange("marks", 4, 1, 16);
        CLOUD_TORRENT_RADIUS = b.comment("落点半径").defineInRange("radius", 2.6, 0.5, 8.0);
        CLOUD_TORRENT_WARN = b.comment("预警时间（tick）").defineInRange("warnTicks", 24, 6, 200);
        b.pop();

        b.comment("喷潮间歇泉：在目标脚下与周围依次喷出水汽柱，把敌人冲上半空").push("geyser");
        GEYSER = new SkillConfig(b, 280, 0.9, 9, 1);
        GEYSER_MARKS = b.comment("每名目标的泉眼数量，第二阶段 +2").defineInRange("marks", 3, 1, 12);
        GEYSER_RADIUS = b.comment("水汽柱半径").defineInRange("radius", 1.8, 0.5, 6.0);
        GEYSER_WARN = b.comment("预警时间（tick）").defineInRange("warnTicks", 26, 6, 200);
        b.pop();

        b.comment("风暴漩涡：在竞技场中心生成持续吸引的风涡，风眼内持续受伤；云鲸绕风涡盘旋并向目标抛射云弹，结束时风涡向外爆开。damageMultiplier 为风眼与爆开伤害倍率").push("stormVortex");
        STORM_VORTEX = new SkillConfig(b, 340, 0.5, 8, 1);
        STORM_VORTEX_DURATION = b.comment("风涡持续时间（tick），第二阶段 ×1.25").defineInRange("duration", 120, 20, 1200);
        STORM_VORTEX_RADIUS = b.comment("吸引半径（风眼半径为其 0.2 倍）").defineInRange("radius", 14.0, 4.0, 48.0);
        STORM_VORTEX_PULL = b.comment("吸引强度（每 tick 速度增量，受击退抗性影响）").defineInRange("pull", 0.03, 0.0, 1.0);
        STORM_VORTEX_SHOT_MULTIPLIER = b.comment("抛射云弹的伤害倍率").defineInRange("shotDamageMultiplier", 0.6, 0.0, 1000.0);
        STORM_VORTEX_SHOT_GAP = b.comment("抛射云弹间隔（tick），第二阶段 ×0.7").defineInRange("shotGap", 14, 2, 200);
        b.pop();

        b.comment("鲸落俯冲：升上高空后，依次在目标脚下画预警圈并俯冲砸下；撞中玩家会弹回高空继续下一次，扑空砸地会短暂发晕，最后一次扑空直接力竭眩晕。举盾格挡同样能撞晕").push("whaleDive");
        WHALE_DIVE = new SkillConfig(b, 320, 1.0, 10, 1);
        WHALE_DIVE_COUNT = b.comment("俯冲次数，第二阶段 +1").defineInRange("dives", 3, 1, 8);
        WHALE_DIVE_WARN = b.comment("每次俯冲前的预警时间（tick），第二阶段 ×0.75").defineInRange("warnTicks", 22, 5, 200);
        WHALE_DIVE_DAZE = b.comment("中途扑空砸地后的发晕时间（tick），期间停在地面").defineInRange("dazeTicks", 30, 0, 200);
        WHALE_DIVE_DOWNED = b.comment("最后一次扑空后的眩晕时间（tick，原版撞地眩晕为 60）").defineInRange("downedTicks", 60, 0, 600);
        b.pop();

        b.comment("积云石柱：在场地中召唤云柱，云柱定时向附近玩家抛射云弹；原版冲撞的冲刺穿过云柱时云柱碎裂，云鲸被撞晕。damageMultiplier 为云弹伤害倍率").push("cumulusPillars");
        CUMULUS_PILLARS = new SkillConfig(b, 640, 0.5, 7, 1);
        CUMULUS_PILLARS_COUNT = b.comment("云柱数量").defineInRange("count", 3, 1, 8);
        CUMULUS_PILLARS_LIFETIME = b.comment("云柱持续时间（tick）").defineInRange("lifetime", 320, 40, 6000);
        CUMULUS_PILLARS_SHOT_GAP = b.comment("每根云柱的射击间隔（tick），第二阶段 ×0.75").defineInRange("shotGap", 60, 10, 1200);
        CUMULUS_PILLARS_STUN = b.comment("冲撞撞上云柱后的眩晕时间（tick）").defineInRange("stunTicks", 80, 0, 600);
        b.pop();

        b.comment("狂澜回旋：贴地横冲到竞技场边缘撞墙反弹，反弹方向偏向目标；每次撞墙产生冲击波，最后一次撞墙后自己撞晕。举盾格挡同样能撞晕").push("tidalRebound");
        TIDAL_REBOUND = new SkillConfig(b, 360, 1.0, 9, 1);
        TIDAL_REBOUND_BOUNCES = b.comment("撞墙次数（最后一次撞墙后眩晕），第二阶段 +1").defineInRange("bounces", 3, 1, 8);
        TIDAL_REBOUND_SPEED = b.comment("横冲速度（格/tick）").defineInRange("speed", 1.5, 0.3, 5.0);
        TIDAL_REBOUND_WARN = b.comment("首次横冲前的预警时间（tick），之后每次反弹预警减半").defineInRange("warnTicks", 24, 5, 200);
        TIDAL_REBOUND_DOWNED = b.comment("最后一次撞墙后的眩晕时间（tick）").defineInRange("downedTicks", 70, 0, 600);
        b.pop();

        b.comment("雾隐突袭：喷出浓雾隐去身形，绕到目标身后，从雾中冲出突袭，冲出前目标脚下出现预警").push("fogAmbush");
        FOG_AMBUSH = new SkillConfig(b, 420, 1.3, 8, 2);
        FOG_AMBUSH_STRIKES = b.comment("突袭次数").defineInRange("strikes", 2, 1, 6);
        FOG_AMBUSH_WARN = b.comment("每次突袭前的预警时间（tick）").defineInRange("warnTicks", 20, 5, 200);
        b.pop();

        b.comment("天穹坠落（第二阶段大招）：升到竞技场正上方高空后砸向中心，越靠近中心伤害越高，并引发落石与旋风，砸地后力竭眩晕").push("skyFall");
        SKY_FALL = new SkillConfig(b, 800, 1.6, 8, 2);
        SKY_FALL_RADIUS = b.comment("冲击波半径").defineInRange("radius", 16.0, 4.0, 64.0);
        SKY_FALL_ROCKS = b.comment("落石数量").defineInRange("rocks", 14, 0, 64);
        SKY_FALL_DOWNED = b.comment("砸地后眩晕时间（tick，原版撞地眩晕为 60）").defineInRange("downedTicks", 70, 0, 600);
        b.pop();

        SPEC = b.build();
    }

    private KingConfig() {
    }

    public static final class SkillConfig {
        public final ForgeConfigSpec.BooleanValue enabled;
        public final ForgeConfigSpec.IntValue cooldown;
        public final ForgeConfigSpec.DoubleValue damageMultiplier;
        public final ForgeConfigSpec.IntValue weight;
        public final ForgeConfigSpec.IntValue minStage;

        SkillConfig(ForgeConfigSpec.Builder b, int cooldown, double damage, int weight, int minStage) {
            this.enabled = b.comment("是否启用").define("enabled", true);
            this.cooldown = b.comment("冷却（tick）").defineInRange("cooldown", cooldown, 0, 100000);
            this.damageMultiplier = b.comment("伤害倍率（伤害 = 基础攻击力 × 该值）").defineInRange("damageMultiplier", damage, 0.0, 1000.0);
            this.weight = b.comment("选择权重").defineInRange("weight", weight, 0, 1000);
            this.minStage = b.comment("最早可用阶段（1~2）").defineInRange("minStage", minStage, 1, 2);
        }
    }
}
