package com.aerwhalekingplus.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class KingClientConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLE_FX;
    public static final ForgeConfigSpec.DoubleValue CAMERA_SHAKE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("客户端特效").push("vfx");
        ENABLE_FX = b.comment("启用地面预警、冲击环、水汽柱、吐息等自定义渲染特效").define("enableFx", true);
        CAMERA_SHAKE = b.comment("镜头震动强度倍率").defineInRange("cameraShake", 1.0, 0.0, 5.0);
        b.pop();
        SPEC = b.build();
    }

    private KingClientConfig() {
    }
}
