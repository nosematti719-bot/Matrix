package com.matrix;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Visual do Kamehameha: esfera de energia nas mãos e raio verde com espiral. */
@Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class KameFx {
    private KameFx() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (!Kamehameha.clientOn) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long age = System.currentTimeMillis() - Kamehameha.clientStart;
        long chargeMs = Kamehameha.CHARGE * 50L, fireMs = Kamehameha.FIRE * 50L;
        if (age > chargeMs + fireMs + 400L) {
            Kamehameha.clientOn = false;
            return;
        }
        Entity owner = mc.level.getEntity(Kamehameha.clientOwner);
        if (!(owner instanceof Player pl)) return;

        float pt = e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        Matrix4f m = e.getPoseStack().last().pose();
        Vec3 eye = pl.getEyePosition(pt);
        Vec3 look = pl.getViewVector(pt);
        Vec3 hand = eye.add(look.scale(1.6)).add(0.0, -0.4, 0.0);
        float hx = (float) (hand.x - cam.x), hy = (float) (hand.y - cam.y), hz = (float) (hand.z - cam.z);

        boolean firing = age >= chargeMs && age <= chargeMs + fireMs;
        float chargeP = Mth.clamp(age / (float) chargeMs, 0f, 1f);
        float after = age > chargeMs + fireMs ? (age - chargeMs - fireMs) / 400f : 0f;
        float ballR = age < chargeMs ? 0.15f + 0.95f * chargeP : 1.1f * (1f - after);
        float pulse = 1f + 0.08f * Mth.sin(age * 0.05f);

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        sphere(bb, m, hx, hy, hz, ballR * 1.6f * pulse, 0f, 1f, 0.4f, 0.22f);
        sphere(bb, m, hx, hy, hz, ballR * pulse, 0.75f, 1f, 0.85f, 0.85f);

        if (firing) {
            float ramp = Mth.clamp((age - chargeMs) / 150f, 0f, 1f);
            float tail = Mth.clamp((chargeMs + fireMs - age) / 300f, 0f, 1f);
            float br = 1.4f * ramp * tail;
            HitResult hr = pl.pick(Kamehameha.RANGE, pt, false);
            Vec3 end = hr.getType() == HitResult.Type.MISS ? hand.add(look.scale(Kamehameha.RANGE)) : hr.getLocation();
            float ex = (float) (end.x - cam.x), ey = (float) (end.y - cam.y), ez = (float) (end.z - cam.z);

            cyl(bb, m, hx, hy, hz, ex, ey, ez, br * 0.45f, 0.85f, 1f, 0.9f, 0.95f);
            cyl(bb, m, hx, hy, hz, ex, ey, ez, br * 0.75f, 0.2f, 1f, 0.5f, 0.50f);
            cyl(bb, m, hx, hy, hz, ex, ey, ez, br * 1.2f, 0f, 0.9f, 0.3f, 0.22f);
            for (int h = 0; h < 3; h++) {
                helix(bb, m, hx, hy, hz, ex, ey, ez, br * 1.3f, h * Mth.TWO_PI / 3f + age * 0.012f);
            }
            sphere(bb, m, ex, ey, ez, br * 2.2f, 0.4f, 1f, 0.6f, 0.45f);
        }

        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** Cilindro de a até b. */
    private static void cyl(BufferBuilder bb, Matrix4f m, float ax, float ay, float az,
                            float bx, float by, float bz, float rad,
                            float r, float g, float b, float al) {
        if (rad < 0.02f) return;
        float[][] f = frame(bx - ax, by - ay, bz - az);
        if (f == null) return;
        int n = 12;
        for (int i = 0; i < n; i++) {
            float a0 = i * Mth.TWO_PI / n, a1 = (i + 1) * Mth.TWO_PI / n;
            float c0 = Mth.cos(a0) * rad, s0 = Mth.sin(a0) * rad, c1 = Mth.cos(a1) * rad, s1 = Mth.sin(a1) * rad;
            float ox0 = f[0][0] * c0 + f[1][0] * s0, oy0 = f[0][1] * c0 + f[1][1] * s0, oz0 = f[0][2] * c0 + f[1][2] * s0;
            float ox1 = f[0][0] * c1 + f[1][0] * s1, oy1 = f[0][1] * c1 + f[1][1] * s1, oz1 = f[0][2] * c1 + f[1][2] * s1;
            bb.vertex(m, ax + ox0, ay + oy0, az + oz0).color(r, g, b, al).endVertex();
            bb.vertex(m, ax + ox1, ay + oy1, az + oz1).color(r, g, b, al).endVertex();
            bb.vertex(m, bx + ox1, by + oy1, bz + oz1).color(r, g, b, al).endVertex();
            bb.vertex(m, bx + ox0, by + oy0, bz + oz0).color(r, g, b, al).endVertex();
        }
    }

    /** Espiral de código girando em volta do raio. */
    private static void helix(BufferBuilder bb, Matrix4f m, float ax, float ay, float az,
                              float bx, float by, float bz, float rad, float phase) {
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        float[][] f = frame(dx, dy, dz);
        if (f == null || len < 1f || rad < 0.05f) return;
        float ux = dx / len, uy = dy / len, uz = dz / len;
        int steps = (int) Math.min(len, 80f);
        float[] prev = null;
        for (int i = 0; i <= steps; i++) {
            float s = len * i / steps;
            float ang = s * 0.7f + phase;
            float c = Mth.cos(ang) * rad, sn = Mth.sin(ang) * rad;
            float[] p = {ax + ux * s + f[0][0] * c + f[1][0] * sn,
                    ay + uy * s + f[0][1] * c + f[1][1] * sn,
                    az + uz * s + f[0][2] * c + f[1][2] * sn};
            if (prev != null) ribbon(bb, m, prev, p, 0.14f, 0.3f, 1f, 0.5f, 0.9f);
            prev = p;
        }
    }

    /** Fita fina entre dois pontos, virada para a câmera (que está na origem). */
    private static void ribbon(BufferBuilder bb, Matrix4f m, float[] p, float[] q, float w,
                               float r, float g, float b, float a) {
        float dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2];
        float mx = (p[0] + q[0]) * 0.5f, my = (p[1] + q[1]) * 0.5f, mz = (p[2] + q[2]) * 0.5f;
        float px = dy * mz - dz * my, py = dz * mx - dx * mz, pz = dx * my - dy * mx;
        float l = Mth.sqrt(px * px + py * py + pz * pz);
        if (l < 1e-4f) return;
        px = px / l * w;
        py = py / l * w;
        pz = pz / l * w;
        bb.vertex(m, p[0] + px, p[1] + py, p[2] + pz).color(r, g, b, a).endVertex();
        bb.vertex(m, p[0] - px, p[1] - py, p[2] - pz).color(r, g, b, a).endVertex();
        bb.vertex(m, q[0] - px, q[1] - py, q[2] - pz).color(r, g, b, a).endVertex();
        bb.vertex(m, q[0] + px, q[1] + py, q[2] + pz).color(r, g, b, a).endVertex();
    }

    private static float[][] frame(float dx, float dy, float dz) {
        float l = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-4f) return null;
        dx /= l;
        dy /= l;
        dz /= l;
        float rx = Math.abs(dy) > 0.9f ? 1f : 0f, ry = Math.abs(dy) > 0.9f ? 0f : 1f;
        float ux = -dz * ry, uy = dz * rx, uz = dx * ry - dy * rx;
        float ul = Mth.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1e-6f) return null;
        float[] u = {ux / ul, uy / ul, uz / ul};
        float[] v = {dy * u[2] - dz * u[1], dz * u[0] - dx * u[2], dx * u[1] - dy * u[0]};
        return new float[][]{u, v};
    }

    private static void sphere(BufferBuilder bb, Matrix4f m, float cx, float cy, float cz, float rad,
                               float r, float g, float b, float a) {
        if (rad < 0.05f) return;
        int lat = 8, lon = 14;
        for (int i = 0; i < lat; i++) {
            float t0 = Mth.PI * i / lat, t1 = Mth.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                float p0 = Mth.TWO_PI * j / lon, p1 = Mth.TWO_PI * (j + 1) / lon;
                sv(bb, m, cx, cy, cz, rad, t0, p0, r, g, b, a);
                sv(bb, m, cx, cy, cz, rad, t0, p1, r, g, b, a);
                sv(bb, m, cx, cy, cz, rad, t1, p1, r, g, b, a);
                sv(bb, m, cx, cy, cz, rad, t1, p0, r, g, b, a);
            }
        }
    }

    private static void sv(BufferBuilder bb, Matrix4f m, float cx, float cy, float cz, float rad,
                           float th, float ph, float r, float g, float b, float a) {
        bb.vertex(m, cx + rad * Mth.sin(th) * Mth.cos(ph), cy + rad * Mth.cos(th),
                cz + rad * Mth.sin(th) * Mth.sin(ph)).color(r, g, b, a).endVertex();
    }
          }
