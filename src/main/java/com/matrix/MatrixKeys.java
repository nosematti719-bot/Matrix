package com.matrix;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Tecla R: abre a roda de habilidades. */
public class MatrixKeys {
    public static final KeyMapping WHEEL = new KeyMapping("key.matrix.wheel",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.matrix");

    private MatrixKeys() {}

    @Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void onRegister(RegisterKeyMappingsEvent e) {
            e.register(WHEEL);
        }
    }

    @Mod.EventBusSubscriber(modid = MatrixMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) {
                while (WHEEL.consumeClick()) { }
                return;
            }
            if (WHEEL.consumeClick()) mc.setScreen(new WheelScreen(WHEEL.getKey().getValue()));
        }
    }
}
