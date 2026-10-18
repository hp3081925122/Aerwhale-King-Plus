package com.aerwhalekingplus.client;

import com.aerwhalekingplus.AerwhaleKingPlus;
import com.aerwhalekingplus.client.fx.CameraShake;
import com.aerwhalekingplus.client.fx.FxManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AerwhaleKingPlus.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KingClient {
    private KingClient() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        FxManager.tick();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        FxManager.render(event.getPoseStack(), event.getCamera().getPosition(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        float s = CameraShake.strength(cam, partial);
        if (s <= 0.0F) {
            return;
        }
        float t = CameraShake.time(partial);
        float amp = s * 1.6F;
        event.setYaw(event.getYaw() + Mth.sin(t * 1.9F) * amp);
        event.setPitch(event.getPitch() + Mth.sin(t * 2.7F + 1.3F) * amp);
        event.setRoll(event.getRoll() + Mth.sin(t * 2.3F + 2.1F) * amp * 0.6F);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FxManager.clear();
    }
}
