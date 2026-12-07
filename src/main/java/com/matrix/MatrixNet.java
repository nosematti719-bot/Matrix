package com.matrix;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class MatrixNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("matrix", "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private MatrixNet() {}

    public static void register() {
        CHANNEL.registerMessage(0, StatePacket.class,
                StatePacket::encode, StatePacket::decode, StatePacket::handle);
    }

    /** Liga ou desliga a Matrix (e a parada de tempo) no servidor e avisa todos os jogadores. */
    public static void setActive(boolean on) {
        MatrixFlags.serverActive = on;
        TimeStop.apply(on);
        CHANNEL.send(PacketDistributor.ALL.noArg(), new StatePacket(on));
    }

    public static class StatePacket {
        public final boolean active;

        public StatePacket(boolean active) {
            this.active = active;
        }

        public static void encode(StatePacket p, FriendlyByteBuf buf) {
            buf.writeBoolean(p.active);
        }

        public static StatePacket decode(FriendlyByteBuf buf) {
            return new StatePacket(buf.readBoolean());
        }

        public static void handle(StatePacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                MatrixFlags.clientActive = p.active;
                MatrixFlags.changedAt = System.currentTimeMillis();
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
