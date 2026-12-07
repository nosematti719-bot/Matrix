package com.matrix;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** As habilidades da roda. A ordem aqui é a ordem na roda. */
public class Abilities {
    public static final String[] NAMES = {
            "ZA WARUDO", "Matrix", "Voar", "Velocidade", "Super salto", "Visao noturna"
    };

    private Abilities() {}

    public static void use(ServerPlayer p, int id) {
        switch (id) {
            case 0 -> MatrixNet.setStop(!MatrixFlags.serverStop);
            case 1 -> MatrixNet.setActive(!MatrixFlags.serverActive);
            case 2 -> toggleFly(p);
            case 3 -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 4));
                msg(p, "Velocidade por 60 segundos.");
            }
            case 4 -> {
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 1200, 5));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200, 0));
                msg(p, "Super salto por 60 segundos.");
            }
            case 5 -> {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0));
                msg(p, "Visao noturna por 5 minutos.");
            }
            default -> { }
        }
    }

    private static void toggleFly(ServerPlayer p) {
        boolean on = !p.getAbilities().mayfly;
        p.getAbilities().mayfly = on;
        if (!on) p.getAbilities().flying = false;
        p.onUpdateAbilities();
        msg(p, on ? "Voo ativado (aperte espaco duas vezes)." : "Voo desativado.");
    }

    private static void msg(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
