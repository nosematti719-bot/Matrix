package com.matrix;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Visual da Matrix: céu escuro cheio de 0 e 1 e chuva de código. */
@Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class MatrixClient {
    // ---- ajustes (se o jogo ficar pesado, diminua estes números) ----
    private static final int RAIN_RADIUS = 7;      // colunas de chuva em volta do jogador (x5 blocos)
    private static final int RAIN_LENGTH = 8;      // dígitos por coluna
    private static final int SKY_COLS = 56;        // colunas de dígitos no céu
    private static final int SKY_ROWS = 24;        // dígitos por coluna no céu

    private MatrixClient() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (!MatrixFlags.clientActive) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            drawSkyDome(e.getPoseStack());
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            drawCode(e, mc);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        if (!MatrixFlags.clientActive) return;
        e.setRed(0f);
        e.setGreen(0.05f);
        e.setBlue(0.02f);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        MatrixFlags.clientActive = false;
    }

    // ================= céu escuro =================
    private static void drawSkyDome(PoseStack ps) {
        Matrix4f m = ps.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int lat = 10, lon = 24;
        float rad = 150f, maxTh = 1.75f;
        for (int i = 0; i < lat; i++) {
            float t0 = maxTh * i / lat, t1 = maxTh * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                float p0 = Mth.TWO_PI * j / lon, p1 = Mth.TWO_PI * (j + 1) / lon;
                domeVertex(bb, m, rad, t0, p0);
                domeVertex(bb, m, rad, t0, p1);
                domeVertex(bb, m, rad, t1, p1);
                domeVertex(bb, m, rad, t1, p0);
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void domeVertex(BufferBuilder bb, Matrix4f m, float rad, float th, float ph) {
        float s = Mth.sin(th), c = Mth.cos(th);
        float f = Mth.clamp(th / 1.57f, 0f, 1f);
        float g = 0.01f + 0.20f * f * f;
        bb.vertex(m, rad * s * Mth.cos(ph), rad * c, rad * s * Mth.sin(ph)).color(0f, g, g * 0.35f, 0.96f).endVertex();
    }

    // ================= código: céu e chuva =================
    private static void drawCode(RenderLevelStageEvent e, Minecraft mc) {
        Font font = mc.font;
        Camera cam = e.getCamera();
        Vec3 cp = cam.getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource bs = mc.renderBuffers().bufferSource();
        float time = mc.level.getGameTime() + e.getPartialTick();
        int flick = (int) (time / 6f);

        // --- dígitos no céu, descendo em colunas ---
        float skyRad = 120f;
        for (int c = 0; c < SKY_COLS; c++) {
            int h = hash(c * 2654435 + 17);
            float az = c * Mth.TWO_PI / SKY_COLS + (h & 7) * 0.01f;
            float speed = 0.01f + ((h >> 3) & 7) * 0.003f;
            for (int r = 0; r < SKY_ROWS; r++) {
                float u = (r / (float) SKY_ROWS - time * speed) % 1f;
                if (u < 0f) u += 1f;
                float el = 0.08f + u * 1.4f;
                int hh = hash(c * 977 + r * 131 + flick * 7);
                if ((hh & 3) == 0) continue;
                float bright = 0.35f + 0.65f * (1f - u) * (0.5f + 0.5f * ((hh >> 4) & 7) / 7f);
                int a = (int) (255 * bright);
                if (a < 16) continue;
                float cx = Mth.cos(el) * Mth.cos(az) * skyRad;
                float cy = Mth.sin(el) * skyRad;
                float cz = Mth.cos(el) * Mth.sin(az) * skyRad;
                glyph(font, ps, cam, bs, cx, cy, cz, 0.8f, ((hh >> 8) & 1) == 0 ? "0" : "1", (a << 24) | 0x00FF44);
            }
        }

        // --- chuva de código perto do jogador ---
        int step = 5;
        int bx = Mth.floor(cp.x / step), bz = Mth.floor(cp.z / step);
        double maxD = RAIN_RADIUS * step;
        for (int ix = bx - RAIN_RADIUS; ix <= bx + RAIN_RADIUS; ix++) {
            for (int iz = bz - RAIN_RADIUS; iz <= bz + RAIN_RADIUS; iz++) {
                int h = hash(ix * 73856093 ^ iz * 19349663);
                if ((h & 3) == 0) continue;
                float x = ix * step + ((h >> 4) & 15) * 0.25f;
                float z = iz * step + ((h >> 8) & 15) * 0.25f;
                double dx = x - cp.x, dz = z - cp.z;
                if (dx * dx + dz * dz > maxD * maxD) continue;
                int surface = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                float speed = 0.5f + ((h >> 12) & 7) * 0.08f;
                float head = (float) cp.y + 35f - ((time * speed + ((h >> 16) & 63)) % 70f);
                for (int i = 0; i < RAIN_LENGTH; i++) {
                    float y = head + i * 1.2f;
                    if (y < surface) continue;
                    int color;
                    if (i == 0) {
                        color = 0xFFCCFFCC;
                    } else {
                        int a = (int) (255 * (1f - i / (float) RAIN_LENGTH) * 0.9f);
                        if (a < 16) continue;
                        color = (a << 24) | 0x00FF44;
                    }
                    int hh = hash(h + i * 31 + flick * 13);
                    glyph(font, ps, cam, bs, x - (float) cp.x, y - (float) cp.y, z - (float) cp.z,
                            0.12f, (hh & 1) == 0 ? "0" : "1", color);
                }
            }
        }
        bs.endBatch();
    }

    /** Desenha um dígito virado para a câmera. (x, y, z) já relativo à câmera. */
    private static void glyph(Font font, PoseStack ps, Camera cam, MultiBufferSource bs,
                              float x, float y, float z, float scale, String s, int color) {
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(cam.rotation());
        ps.scale(-scale, -scale, scale);
        font.drawInBatch(s, -3f, 0f, color, false, ps.last().pose(), bs,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private static int hash(int a) {
        a = (a ^ 61) ^ (a >>> 16);
        a *= 9;
        a ^= a >>> 4;
        a *= 0x27d4eb2d;
        a ^= a >>> 15;
        return a & 0x7FFFFFFF;
    }
          }
