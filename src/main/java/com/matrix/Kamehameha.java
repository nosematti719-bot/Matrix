package com.matrix;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

/** Kamehameha de Matrix: carrega e dispara um raio verde na direção em que você olha. */
@Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class Kamehameha {
    public static final int CHARGE = 25;               // ticks carregando
    public static final int FIRE = 40;                 // ticks disparando
    public static final double RANGE = 70.0;           // alcance do raio (blocos)
    public static final double RADIUS = 2.5;           // largura do raio
    public static final float DAMAGE = 14f;            // dano a cada 2 ticks
    public static final boolean DESTROY_BLOCKS = true; // o raio explode o terreno onde bate

    private static UUID owner = null;
    private static ServerLevel level = null;
    private static int tick = -1;

    // estado no cliente (usado pelo efeito visual)
    public static volatile boolean clientOn = false;
    public static volatile int clientOwner = -1;
    public static volatile long clientStart = 0L;

    private Kamehameha() {}

    public static void register() {
        MatrixNet.CHANNEL.registerMessage(3, KamePacket.class,
                KamePacket::encode, KamePacket::decode, KamePacket::handle);
    }

    public static void start(ServerPlayer p) {
        if (tick >= 0) return;
        owner = p.getUUID();
        level = p.serverLevel();
        tick = 0;
        MatrixNet.CHANNEL.send(PacketDistributor.ALL.noArg(), new KamePacket(p.getId()));
        p.displayClientMessage(Component.literal("KA... ME... HA... ME..."), true);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 0.5f);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || tick < 0 || level == null) return;
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
        if (p == null || p.isDeadOrDying()) {
            tick = -1;
            return;
        }
        tick++;
        if (tick == CHARGE) {
            p.displayClientMessage(Component.literal("HAAAAAAA!"), true);
            level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1f, 0.8f);
        }
        if (tick >= CHARGE && tick < CHARGE + FIRE && tick % 2 == 0) hit(p);
        if (tick >= CHARGE + FIRE) tick = -1;
    }

    private static void hit(ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 start = eye.add(look.scale(1.6)).add(0.0, -0.4, 0.0);
        HitResult hr = p.pick(RANGE, 1f, false);
        boolean miss = hr.getType() == HitResult.Type.MISS;
        Vec3 end = miss ? eye.add(look.scale(RANGE)) : hr.getLocation();

        AABB box = new AABB(start, end).inflate(RADIUS + 1.0);
        for (Entity en : level.getEntities(p, box)) {
            if (!(en instanceof LivingEntity le) || le instanceof Player) continue;
            double d = distToSegment(le.getBoundingBox().getCenter(), start, end);
            if (d > RADIUS + le.getBbWidth() * 0.5) continue;
            le.invulnerableTime = 0;
            le.hurt(level.damageSources().playerAttack(p), DAMAGE);
        }
        if (DESTROY_BLOCKS && !miss && tick % 4 == 0) {
            level.explode(p, end.x, end.y, end.z, 3.5f, Level.ExplosionInteraction.BLOCK);
        }
    }

    private static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        double t = len2 < 1e-6 ? 0.0 : Mth.clamp(p.subtract(a).dot(ab) / len2, 0.0, 1.0);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /** Servidor -> clientes: um jogador começou o Kamehameha. */
    public static class KamePacket {
        public final int owner;

        public KamePacket(int owner) {
            this.owner = owner;
        }

        public static void encode(KamePacket p, FriendlyByteBuf buf) {
            buf.writeInt(p.owner);
        }

        public static KamePacket decode(FriendlyByteBuf buf) {
            return new KamePacket(buf.readInt());
        }

        public static void handle(KamePacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                Kamehameha.clientOwner = p.owner;
                Kamehameha.clientStart = System.currentTimeMillis();
                Kamehameha.clientOn = true;
            });
            ctx.get().setPacketHandled(true);
        }
    }
            }
