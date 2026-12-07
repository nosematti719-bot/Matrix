package com.matrix;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public class MatrixEvents {

    /** Com o tempo parado, todo ser vivo (menos jogadores) fica congelado. */
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent e) {
        LivingEntity le = e.getEntity();
        if (le instanceof Player) return;
        boolean stop = le.level().isClientSide ? MatrixFlags.clientStop : MatrixFlags.serverStop;
        if (stop && !le.isDeadOrDying()) e.setCanceled(true);
    }

    /** Flechas, itens, TNT e outras entidades também param. */
    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.START || e.side != LogicalSide.SERVER) return;
        if (!MatrixFlags.serverStop) return;
        if (e.level instanceof ServerLevel sl) TimeStop.freezeEntities(sl);
    }

    /** O tempo volta sozinho depois de alguns segundos. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!MatrixFlags.serverStop || MatrixFlags.stopEndTick < 0) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getTickCount() >= MatrixFlags.stopEndTick) {
            MatrixNet.setStop(false);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            MatrixNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new MatrixNet.StatePacket(MatrixFlags.serverActive, MatrixFlags.serverStop));
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
        TimeStop.release(e.getServer());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        MatrixFlags.serverActive = false;
        MatrixFlags.serverStop = false;
        MatrixFlags.clientActive = false;
        MatrixFlags.clientStop = false;
        MatrixFlags.stopEndTick = -1;
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("matrix")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("on").executes(c -> {
                    MatrixNet.setActive(true);
                    c.getSource().sendSuccess(() -> Component.literal("Bem-vindo a Matrix."), true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(c -> {
                    MatrixNet.setActive(false);
                    c.getSource().sendSuccess(() -> Component.literal("Voce acordou."), true);
                    return 1;
                })));
        e.getDispatcher().register(Commands.literal("zawarudo")
                .requires(s -> s.hasPermission(2))
                .executes(c -> {
                    MatrixNet.setStop(!MatrixFlags.serverStop);
                    c.getSource().sendSuccess(() -> Component.literal("ZA WARUDO!"), true);
                    return 1;
                }));
    }
}
