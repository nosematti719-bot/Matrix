package com.matrix;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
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

public class MatrixEvents {

    /** Com o tempo parado, todo ser vivo (menos jogadores) fica congelado. */
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent e) {
        LivingEntity le = e.getEntity();
        if (le instanceof Player) return;
        boolean active = le.level().isClientSide ? MatrixFlags.clientActive : MatrixFlags.serverActive;
        if (active && !le.isDeadOrDying()) e.setCanceled(true);
    }

    /** Flechas, itens, TNT e outras entidades também param. */
    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.START || e.side != LogicalSide.SERVER) return;
        if (!MatrixFlags.serverActive) return;
        if (e.level instanceof ServerLevel sl) TimeStop.freezeEntities(sl);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            MatrixNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new MatrixNet.StatePacket(MatrixFlags.serverActive));
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
        TimeStop.release(e.getServer());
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
                    c.getSource().sendSuccess(() -> Component.literal("ZA WARUDO!"), true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(c -> {
                    MatrixNet.setActive(false);
                    c.getSource().sendSuccess(() -> Component.literal("O tempo voltou a correr."), true);
                    return 1;
                }))
                .then(Commands.literal("toggle").executes(c -> {
                    MatrixNet.setActive(!MatrixFlags.serverActive);
                    c.getSource().sendSuccess(() -> Component.literal("Tempo alternado."), true);
                    return 1;
                })));
    }
}
