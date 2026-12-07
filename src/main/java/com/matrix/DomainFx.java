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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Visual da expansão de domínio: esfera verde e cortes de código em cada mob. */
@Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class DomainFx {
    private DomainFx() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (!MatrixFlags.domainOn) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long age = System.currentTimeMillis() - MatrixFlags.domainStart;
        long total = MatrixFlags.domainMs;
        if (age > total + 600L) {
            MatrixFlags.domainOn = false;
            return;
        }
        float fade = age > total ? Mth.clamp(1f - (age - total) / 600f, 0f, 1f) : 1f;
        float r = (float) MatrixFlags.DOMAIN_RADIUS * Mth.clamp(age / 500f, 0f, 1f);

        Vec3 cam = e.getCamera().getPosition();
        Matrix4f m = e.getPoseStack().last().pose();
        float cx = (float) (MatrixFlags.domainX - cam.x);
        float cy = (float) (MatrixFlags.domainY - cam.y);
        float cz = (float) (MatrixFlags.domainZ - cam.z);

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        sphere(bb, m, cx, cy, cz, r, 0.10f * fade);

        double rad = MatrixFlags.DOMAIN_RADIUS;
        AABB box = new AABB(MatrixFlags.domainX - rad, MatrixFlags.domainY - rad, MatrixFlags.domainZ - rad,
                MatrixFlags.domainX + rad, MatrixFlags.domainY + rad, MatrixFlags.domainZ + rad);
        int cycle = (int) (age / 150L);
        float u = (age % 150L) / 150f;
        for (LivingEntity le : mc.level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (le instanceof Player) continue;
            Vec3 p = le.getPosition(e.getPartialTick());
            double ddx = p.x - MatrixFlags.domainX, ddz = p.z - MatrixFlags.domainZ;
            if (ddx * ddx + ddz * ddz > r * r) continue;
            float px = (float) (p.x - cam.x);
            float py = (float) (p.y + le.getBbHeight() * 0.5 - cam.y);
            float pz = (float) (p.z - cam.z);
            float half = (le.getBbHeight() * 1.6f + 1.5f) * Mth.clamp(u * 5f, 0f, 1f) * 0.5f;
            for (int k = 0; k < 3; k++) {
                int h = hash(le.getId() * 31 + cycle * 7 + k * 101);
                float ax = ((h & 255) / 255f - 0.5f) * 2f;
                float ay = (((h >> 8) & 255) / 255f - 0.5f) * 2f;
                float az = (((h >> 16) & 255) / 255f - 0.5f) * 2f;
                float l = Mth.sqrt(ax * ax + ay * ay + az * az);
                if (l < 0.05f) {
                    ax = 1f;
                    ay = 1f;
                    az = 0f;
                    l = 1.4142f;
                }
                ax /= l;
                ay /= l;
                az /= l;
                float a = (float) Math.pow(1f - u, 1.5) * fade;
                slash(bb, m, px, py, pz, ax, ay, az, half, 0.35f, 0f, 1f, 0.35f, 0.5f * a);
                slash(bb, m, px, py, pz, ax, ay, az, half, 0.08f, 0.8f, 1f, 0.85f, a);
            }
        }

        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** Corte em forma de losango fino, virado para a câmera. */
    private static void slash(BufferBuilder bb, Matrix4f m, float px, float py, float pz,
                              float dx, float dy, float dz, float half, float width,
                              float r, float g, float b, float a) {
        float vl = Mth.sqrt(px * px + py * py + pz * pz);
        if (vl < 1e-3f) return;
        float vx = px / vl, vy = py / vl, vz = pz / vl;
        float qx = dy * vz - dz * vy, qy = dz * vx - dx * vz, qz = dx * vy - dy * vx;
        float ql = Mth.sqrt(qx * qx + qy * qy + qz * qz);
        if (ql < 1e-4f) return;
        qx = qx / ql * width;
        qy = qy / ql * width;
        qz = qz / ql * width;
        bb.vertex(m, px - dx * half, py - dy * half, pz - dz * half).color(r, g, b, a).endVertex();
        bb.vertex(m, px + qx, py + qy, pz + qz).color(r, g, b, a).endVertex();
        bb.vertex(m, px + dx * half, py + dy * half, pz + dz * half).color(r, g, b, a).endVertex();
        bb.vertex(m, px - qx, py - qy, pz - qz).color(r, g, b, a).endVertex();
    }

    private static void sphere(BufferBuilder bb, Matrix4f m, float cx, float cy, float cz, float rad, float a) {
        if (rad < 0.5f) return;
        int lat = 12, lon = 24;
        for (int i = 0; i < lat; i++) {
            float t0 = Mth.PI * i / lat, t1 = Mth.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                float p0 = Mth.TWO_PI * j / lon, p1 = Mth.TWO_PI * (j + 1) / lon;
                sv(bb, m, cx, cy, cz, rad, t0, p0, a);
                sv(bb, m, cx, cy, cz, rad, t0, p1, a);
                sv(bb, m, cx, cy, cz, rad, t1, p1, a);
                sv(bb, m, cx, cy, cz, rad, t1, p0, a);
            }
        }
    }

    private static void sv(BufferBuilder bb, Matrix4f m, float cx, float cy, float cz, float rad,
                           float th, float ph, float a) {
        bb.vertex(m, cx + rad * Mth.sin(th) * Mth.cos(ph), cy + rad * Mth.cos(th),
                cz + rad * Mth.sin(th) * Mth.sin(ph)).color(0f, 0.9f, 0.3f, a).endVertex();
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
