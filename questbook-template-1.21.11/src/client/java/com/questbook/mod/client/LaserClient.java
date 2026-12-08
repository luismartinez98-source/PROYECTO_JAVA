package com.questbook.mod.client;

import com.questbook.mod.event.LaserBeam;

import net.minecraft.client.Minecraft;

import java.util.UUID;

/**
 * Client side state of the beam: whether the player is firing, the music that
 * is playing and the time since the ability started (used by the cinematic
 * camera).
 */
public final class LaserClient {

    private static boolean firing = false;
    private static long startedAt = 0L;
    private static LaserMusic music;
    private static net.minecraft.client.CameraType previousCameraType;

    private LaserClient() {
    }

    public static boolean isFiring() {
        return firing;
    }

    public static float elapsedSeconds() {
        if (!firing) {
            return 0.0F;
        }

        return (System.currentTimeMillis() - startedAt) / 1000.0F;
    }

    public static void setFiring(Minecraft client, boolean value) {
        if (value == firing) {
            return;
        }

        firing = value;

        if (value) {
            startedAt = System.currentTimeMillis();

            if (client.options.getCameraType().isFirstPerson()) {
                previousCameraType = client.options.getCameraType();
                client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            }

            stopMusic(client);
            music = new LaserMusic();
            client.getSoundManager().play(music);
            send(client, true);
        } else {
            restoreCamera(client);
            stopMusic(client);
            send(client, false);
        }
    }

    private static void stopMusic(Minecraft client) {
        if (music != null) {
            client.getSoundManager().stop(music);
            music = null;
        }
    }

    private static void restoreCamera(Minecraft client) {
        if (previousCameraType != null) {
            client.options.setCameraType(previousCameraType);
            previousCameraType = null;
        }
    }

    public static void stopSilently(Minecraft client) {
        if (!firing) {
            return;
        }

        firing = false;
        restoreCamera(client);
        stopMusic(client);
        send(client, false);
    }

    private static void send(Minecraft client, boolean active) {
        var server = client.getSingleplayerServer();

        if (server == null || client.player == null) {
            return;
        }

        UUID playerId = client.player.getUUID();

        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(playerId);

            if (player != null) {
                LaserBeam.toggle(player, active);
            }
        });
    }
}
