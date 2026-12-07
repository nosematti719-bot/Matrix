package com.matrix;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

/** Roda de habilidades: segure a tecla, aponte o mouse e solte (ou clique). */
public class WheelScreen extends Screen {
    private static final int N = Abilities.NAMES.length;
    private final int openKey;
    private int hover = -1;

    public WheelScreen(int openKey) {
        super(Component.literal("Roda de habilidades"));
        this.openKey = openKey;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        int cx = width / 2, cy = height / 2;
        float inner = 45f, outer = 120f;
        double dx = mouseX - cx, dy = mouseY - cy;
        hover = -1;
        if (Math.sqrt(dx * dx + dy * dy) > 25.0) {
            double ang = Math.atan2(dx, -dy);
            if (ang < 0) ang += Math.PI * 2;
            hover = (int) ((ang + Math.PI / N) / (Math.PI * 2 / N)) % N;
        }

        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = 10;
        for (int i = 0; i < N; i++) {
            double c = i * Math.PI * 2 / N;
            double half = Math.PI / N - 0.03;
            boolean on = i == hover;
            float r = on ? 0.10f : 0.0f, gr = on ? 0.85f : 0.12f, b = on ? 0.30f : 0.05f, a = on ? 0.80f : 0.60f;
            for (int s = 0; s < steps; s++) {
                double a0 = c - half + 2 * half * s / steps;
                double a1 = c - half + 2 * half * (s + 1) / steps;
                vtx(bb, m, cx, cy, a0, inner, r, gr, b, a);
                vtx(bb, m, cx, cy, a0, outer, r, gr, b, a);
                vtx(bb, m, cx, cy, a1, outer, r, gr, b, a);
                vtx(bb, m, cx, cy, a1, inner, r, gr, b, a);
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        for (int i = 0; i < N; i++) {
            double c = i * Math.PI * 2 / N;
            float mid = (inner + outer) / 2f;
            int tx = cx + (int) (Math.sin(c) * mid);
            int ty = cy - (int) (Math.cos(c) * mid);
            g.drawCenteredString(font, Abilities.NAMES[i], tx, ty - 4, i == hover ? 0xFFFFFF55 : 0xFFFFFFFF);
        }
        String center = hover >= 0 ? Abilities.NAMES[hover] : "Escolha";
        g.drawCenteredString(font, center, cx, cy - 4, 0xFF55FF77);
    }

    private static void vtx(BufferBuilder bb, Matrix4f m, int cx, int cy, double ang, float rad,
                            float r, float g, float b, float a) {
        bb.vertex(m, cx + (float) (Math.sin(ang) * rad), cy - (float) (Math.cos(ang) * rad), 0f)
                .color(r, g, b, a).endVertex();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        choose();
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == openKey) {
            choose();
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    private void choose() {
        if (hover >= 0) MatrixNet.CHANNEL.sendToServer(new MatrixNet.AbilityPacket(hover));
        onClose();
    }
              }
