package com.questbook.mod.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Small client side settings file, currently only the music volume of the
 * book (0 - 100, 50 being the default).
 */
public final class ClientSettings {

    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("questbook-client.txt");

    private static int musicVolume = 50;
    private static boolean loaded = false;

    private ClientSettings() {
    }

    public static int getMusicVolume() {
        if (!loaded) {
            load();
        }

        return musicVolume;
    }

    public static void setMusicVolume(int value) {
        musicVolume = Math.max(0, Math.min(100, value));
    }

    /** Volume multiplier where 50 means 100%. */
    public static float getMusicFactor() {
        return getMusicVolume() / 50.0F;
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(
                    FILE,
                    "music_volume=" + musicVolume + "\n",
                    StandardCharsets.UTF_8
            );
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private static void load() {
        loaded = true;

        if (!Files.exists(FILE)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();

                if (trimmed.startsWith("music_volume=")) {
                    musicVolume = Integer.parseInt(trimmed.substring("music_volume=".length()).trim());
                    musicVolume = Math.max(0, Math.min(100, musicVolume));
                }
            }
        } catch (Exception ignored) {
            // Keep the default value if the file is malformed.
        }
    }
}
