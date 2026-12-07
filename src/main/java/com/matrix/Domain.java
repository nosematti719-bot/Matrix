package com.matrix;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/** Expansão de Domínio: Matrix Slash. Todo mob dentro do raio é cortado várias vezes. */
@Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class Domain {
    public static final int DURATION = 100;   // ticks (5 segundos)
    public static final int EVERY = 5;        // um corte a cada 5 ticks
    public static final float DAMAGE = 8f;    // dano por corte

    private static UUID owner = null;
    private static ServerLevel level = null;
    private static Vec3 center = Vec3.ZERO;
    private static int ticksLeft = 0;

    private Domain() {}

    public static void start(ServerPlayer p) {
        if (ticksLeft > 0) return;
        owner = p.getUUID();
        level = p.serverLevel();
        center = p.position();
        ticksLeft = DURATION;
        MatrixNet.CHANNEL.send(PacketDistributor.ALL.noArg(),
                new MatrixNet.DomainPacket(center.x, center.y, center.z, DURATION));
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 10));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Matrix Slash")));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Expansao de Dominio")));
        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1f, 1.6f);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ticksLeft <= 0 || level == null) return;
        ticksLeft--;
        if (ticksLeft % EVERY != 0) return;
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
        if (p == null) {
            ticksLeft = 0;
            return;
        }
        AABB box = new AABB(center, center).inflate(MatrixFlags.DOMAIN_RADIUS);
        for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (le instanceof Player) continue;
            if (le.position().distanceTo(center) > MatrixFlags.DOMAIN_RADIUS) continue;
            le.invulnerableTime = 0;
            le.hurt(level.damageSources().playerAttack(p), DAMAGE);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 0.8f);
    }
          }
