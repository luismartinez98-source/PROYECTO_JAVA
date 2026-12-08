package com.questbook.mod.event;

import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps track of the players that are currently projecting the beam.
 *
 * <p>The beam is re-cast every server tick, so it keeps following the player
 * while walking and can be stopped at any moment.</p>
 */
public final class LaserBeam {

    /** Maximum time the beam can stay active, as a safety net. */
    private static final int MAX_TICKS = 20 * 12;

    /** How often damage is applied while the beam is active. */
    private static final int DAMAGE_INTERVAL = 6;

    private static final Map<UUID, Integer> ACTIVE = new ConcurrentHashMap<>();

    private LaserBeam() {
    }

    public static void toggle(ServerPlayer player, boolean active) {
        if (active) {
            start(player);
        } else {
            stop(player);
        }
    }

    public static void start(ServerPlayer player) {
        Integer previous = ACTIVE.put(player.getUUID(), 0);

        if (previous == null) {
            CyclopsRay.playStartSound(player);
            // Cyclops style firing stance: the player crouches while projecting.
            player.setShiftKeyDown(true);
            player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
        }
    }

    public static void stop(ServerPlayer player) {
        if (ACTIVE.remove(player.getUUID()) != null) {
            player.setShiftKeyDown(false);
            player.setPose(net.minecraft.world.entity.Pose.STANDING);
        }
    }

    public static boolean isActive(UUID uuid) {
        return ACTIVE.containsKey(uuid);
    }

    public static void tick(java.util.List<ServerPlayer> players) {
        if (ACTIVE.isEmpty()) {
            return;
        }

        for (ServerPlayer player : players) {
            Integer ticks = ACTIVE.get(player.getUUID());

            if (ticks == null) {
                continue;
            }

            int elapsed = ticks + 1;

            if (!player.isAlive()) {
                stop(player);
                continue;
            }

            ACTIVE.put(player.getUUID(), elapsed);

            CyclopsRay.drawBeam(player);

            if (elapsed % DAMAGE_INTERVAL == 0) {
                CyclopsRay.strike(player);
            }
        }
    }
}
