package com.matrix;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public class MatrixEvents {

    /** Durante a Matrix, todo mob (menos jogadores) fica parado. */
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent e) {
        LivingEntity le = e.getEntity();
        if (le instanceof Player) return;
        boolean active = le.level().isClientSide ? MatrixFlags.clientActive : MatrixFlags.serverActive;
        if (active && !le.isDeadOrDying()) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            MatrixNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new MatrixNet.StatePacket(MatrixFlags.serverActive));
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        MatrixFlags.serverActive = false;
        MatrixFlags.clientActive = false;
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
                }))
                .then(Commands.literal("toggle").executes(c -> {
                    MatrixNet.setActive(!MatrixFlags.serverActive);
                    c.getSource().sendSuccess(() -> Component.literal("Matrix alternada."), true);
                    return 1;
                })));
    }
}
