package com.matrix;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Efeito na tela ao parar e retomar o tempo: clarão branco e texto grande. */
@Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class MatrixHud {
    private MatrixHud() {}

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.VIGNETTE.id())) return;
        if (MatrixFlags.changedAt == 0L) return;
        long age = System.currentTimeMillis() - MatrixFlags.changedAt;
        if (age > 3000L) return;

        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        boolean on = MatrixFlags.clientActive;

        float flash = Math.max(0f, 1f - age / 700f);
        if (flash > 0f) g.fill(0, 0, w, h, ((int) (flash * 200) << 24) | 0xFFFFFF);

        float fade = age < 2200L ? 1f : Math.max(0f, 1f - (age - 2200L) / 800f);
        int alpha = (int) (255 * fade);
        if (alpha < 16) return;
        String text = on ? "ZA WARUDO!" : "TOKI WA UGOKIDASU";
        int color = (alpha << 24) | (on ? 0xE8B923 : 0xB0C4FF);
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(w / 2f, h / 3f, 0f);
        float s = on ? 4f : 3f;
        ps.scale(s, s, 1f);
        g.drawCenteredString(mc.font, text, 0, 0, color);
        ps.popPose();
    }
}
