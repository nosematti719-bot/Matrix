package com.matrix;

import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

@Mod(MatrixMod.MODID)
public class MatrixMod {
    public static final String MODID = "matrix";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final RegistryObject<Item> RED_PILL = ITEMS.register("red_pill",
            () -> new RedPillItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private static final String PROTOCOL = "1";
    public static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    /** Matrix ligada no servidor. */
    public static volatile boolean serverActive = false;

    public MatrixMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> NET.registerMessage(0, StatePacket.class,
                StatePacket::encode, StatePacket::decode, StatePacket::handle));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(RED_PILL);
    }

    public static void setActive(boolean on) {
        serverActive = on;
        NET.send(PacketDistributor.ALL.noArg(), new StatePacket(on));
    }

    // ---------------- mobs congelados durante a Matrix ----------------
    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent e) {
        LivingEntity le = e.getEntity();
        if (le instanceof Player) return;
        boolean active = le.level().isClientSide ? MatrixFlags.clientActive : serverActive;
        if (active && !le.isDeadOrDying()) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            NET.send(PacketDistributor.PLAYER.with(() -> sp), new StatePacket(serverActive));
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        serverActive = false;
        MatrixFlags.clientActive = false;
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("matrix")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("on").executes(c -> {
                    setActive(true);
                    c.getSource().sendSuccess(() -> Component.literal("Bem-vindo a Matrix."), true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(c -> {
                    setActive(false);
                    c.getSource().sendSuccess(() -> Component.literal("Voce acordou."), true);
                    return 1;
                }))
                .then(Commands.literal("toggle").executes(c -> {
                    setActive(!serverActive);
                    c.getSource().sendSuccess(() -> Component.literal(serverActive ? "Matrix ligada." : "Matrix desligada."), true);
                    return 1;
                })));
    }

    // ---------------- item: Pilula Vermelha ----------------
    public static class RedPillItem extends Item {
        public RedPillItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                setActive(!serverActive);
                player.displayClientMessage(Component.literal(serverActive ? "Bem-vindo a Matrix." : "Voce acordou."), true);
                level.playSound(null, player.blockPosition(),
                        serverActive ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                        SoundSource.PLAYERS, 1f, 1f);
                player.getCooldowns().addCooldown(this, 20);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    // ---------------- pacote de rede: liga/desliga no cliente ----------------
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
            ctx.get().enqueueWork(() -> MatrixFlags.clientActive = p.active);
            ctx.get().setPacketHandled(true);
        }
    }
  }
