package com.questbook.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/**
 * Background theme played while the beam is active.
 *
 * <p>The instance is looping, so when the track finishes it starts again from
 * the beginning. The asset is {@code assets/questbook/sounds/laser_theme.ogg},
 * which already starts at the desired part of the song.</p>
 *
 * <p>The volume follows the slider of the book: 0 - 100, with 50 as the base
 * value.</p>
 */
public class LaserMusic extends AbstractSoundInstance {

    public LaserMusic() {
        super(
                Identifier.fromNamespaceAndPath("questbook", "laser_theme"),
                SoundSource.MUSIC,
                SoundInstance.createUnseededRandom()
        );

        this.looping = true;
        this.relative = true;
        this.volume = 1.0F;
        this.pitch = 1.0F;
    }

    @Override
    public float getVolume() {
        float factor = ClientSettings.getMusicFactor();

        if (factor <= 0.0F) {
            return 0.0F;
        }

        return Math.min(2.0F, factor);
    }

    public static void play(Minecraft client) {
        client.getSoundManager().play(new LaserMusic());
    }
}
