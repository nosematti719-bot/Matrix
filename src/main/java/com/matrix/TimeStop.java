package com.matrix;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Parada de tempo: congela entidades, relógio, clima e crescimento de plantas. */
public class TimeStop {
    private static final Map<UUID, double[]> SAVED = new HashMap<>();
    private static boolean rulesSaved = false;
    private static boolean prevDaylight = true;
    private static boolean prevWeather = true;
    private static int prevRandom = 3;

    private TimeStop() {}

    public static void apply(boolean on) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        if (on) {
            GameRules rules = server.getGameRules();
            if (!rulesSaved) {
                prevDaylight = rules.getBoolean(GameRules.RULE_DAYLIGHT);
                prevWeather = rules.getBoolean(GameRules.RULE_WEATHER_CYCLE);
                prevRandom = rules.getInt(GameRules.RULE_RANDOMTICKING);
                rulesSaved = true;
            }
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
            rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
        } else {
            release(server);
        }
        SoundEvent snd = on ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.BELL_BLOCK;
        float pitch = on ? 0.6f : 0.5f;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.level().playSound(null, p.blockPosition(), snd, SoundSource.PLAYERS, 1f, pitch);
        }
    }

    /** Devolve as regras do jogo e libera tudo que estava parado. */
    public static void release(MinecraftServer server) {
        if (rulesSaved) {
            GameRules rules = server.getGameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(prevDaylight, server);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(prevWeather, server);
            rules.getRule(GameRules.RULE_RANDOMTICKING).set(prevRandom, server);
            rulesSaved = false;
        }
        for (Map.Entry<UUID, double[]> en : SAVED.entrySet()) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity e = level.getEntity(en.getKey());
                if (e != null) {
                    double[] s = en.getValue();
                    e.setDeltaMovement(s[0], s[1], s[2]);
                    e.setNoGravity(s[3] > 0.5);
                    e.hasImpulse = true;
                    break;
                }
            }
        }
        SAVED.clear();
    }

    /** Chamado no começo de cada tick do mundo enquanto o tempo está parado. */
    public static void freezeEntities(ServerLevel level) {
        for (Entity en : level.getAllEntities()) {
            if (en instanceof Player || en instanceof LivingEntity) continue;
            if (hasPlayerPassenger(en)) continue;
            UUID id = en.getUUID();
            if (!SAVED.containsKey(id)) {
                Vec3 d = en.getDeltaMovement();
                SAVED.put(id, new double[]{d.x, d.y, d.z, en.isNoGravity() ? 1.0 : 0.0});
            }
            en.setDeltaMovement(Vec3.ZERO);
            en.setNoGravity(true);
            if (en instanceof PrimedTnt tnt) tnt.setFuse(tnt.getFuse() + 1);
        }
    }

    private static boolean hasPlayerPassenger(Entity en) {
        for (Entity p : en.getPassengers()) {
            if (p instanceof Player) return true;
        }
        return false;
    }
}
