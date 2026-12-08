package com.matrix;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.function.Supplier;

public class MatrixNet {
    /** Duração da parada de tempo: 200 ticks = 10 segundos. */
    public static final int STOP_TICKS = 200;

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("matrix", "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private MatrixNet() {}

    public static void register() {
        CHANNEL.registerMessage(0, StatePacket.class,
                StatePacket::encode, StatePacket::decode, StatePacket::handle);
        CHANNEL.registerMessage(1, AbilityPacket.class,
                AbilityPacket::encode, AbilityPacket::decode, AbilityPacket::handle);
        CHANNEL.registerMessage(2, DomainPacket.class,
                DomainPacket::encode, DomainPacket::decode, DomainPacket::handle);
        Kamehameha.register();
    }

    /** Manda o estado atual para todos os jogadores. */
    public static void sync() {
        CHANNEL.send(PacketDistributor.ALL.noArg(),
                new StatePacket(MatrixFlags.serverActive, MatrixFlags.serverStop));
    }

    /** Liga ou desliga o visual da Matrix. */
    public static void setActive(boolean on) {
        MatrixFlags.serverActive = on;
        sync();
    }

    /** Para ou retoma o tempo (ZA WARUDO). */
    public static void setStop(boolean on) {
        MatrixFlags.serverStop = on;
        TimeStop.apply(on);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        MatrixFlags.stopEndTick = (on && server != null) ? server.getTickCount() + STOP_TICKS : -1;
        sync();
    }

    // ---- servidor -> clientes: estado ----
    public static class StatePacket {
        public final boolean matrix;
        public final boolean stop;

        public StatePacket(boolean matrix, boolean stop) {
            this.matrix = matrix;
            this.stop = stop;
        }

        public static void encode(StatePacket p, FriendlyByteBuf buf) {
            buf.writeBoolean(p.matrix);
            buf.writeBoolean(p.stop);
        }

        public static StatePacket decode(FriendlyByteBuf buf) {
            return new StatePacket(buf.readBoolean(), buf.readBoolean());
        }

        public static void handle(StatePacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                boolean stopChanged = MatrixFlags.clientStop != p.stop;
                MatrixFlags.clientActive = p.matrix;
                MatrixFlags.clientStop = p.stop;
                if (stopChanged) MatrixFlags.changedAt = System.currentTimeMillis();
            });
            ctx.get().setPacketHandled(true);
        }
    }

    // ---- cliente -> servidor: habilidade escolhida na roda ----
    public static class AbilityPacket {
        public final int id;

        public AbilityPacket(int id) {
            this.id = id;
        }

        public static void encode(AbilityPacket p, FriendlyByteBuf buf) {
            buf.writeInt(p.id);
        }

        public static AbilityPacket decode(FriendlyByteBuf buf) {
            return new AbilityPacket(buf.readInt());
        }

        public static void handle(AbilityPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) Abilities.use(sp, p.id);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    // ---- servidor -> clientes: início da expansão de domínio ----
    public static class DomainPacket {
        public final double x;
        public final double y;
        public final double z;
        public final int ticks;

        public DomainPacket(double x, double y, double z, int ticks) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.ticks = ticks;
        }

        public static void encode(DomainPacket p, FriendlyByteBuf buf) {
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
            buf.writeInt(p.ticks);
        }

        public static DomainPacket decode(FriendlyByteBuf buf) {
            return new DomainPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readInt());
        }

        public static void handle(DomainPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                MatrixFlags.domainX = p.x;
                MatrixFlags.domainY = p.y;
                MatrixFlags.domainZ = p.z;
                MatrixFlags.domainMs = p.ticks * 50L;
                MatrixFlags.domainStart = System.currentTimeMillis();
                MatrixFlags.domainOn = true;
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
