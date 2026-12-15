package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * Guhscape settings: the separate volumes inside Guhscape (on top of Minecraft's own sliders). Muziek is the music slice's own
 * volume ({@code GsMuziekClient.volume}); Effecten = blocks, creatures, players (chopping, hits, steps); Omgeving = ambient and
 * weather. A sound is turned down by wrapping it ({@link Zachter}); at 0 it does not play at all. Outside Guhscape: untouched.
 */
final class GsGeluid {
    private GsGeluid() {
    }

    static void speel(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        Minecraft mc = Minecraft.getInstance();
        if (s == null || s instanceof TickableSoundInstance || mc.player == null || !GsKern.isInGuhscape(mc.player)) {
            return;
        }
        String sleutel = switch (s.getSource()) {
            case AMBIENT, WEATHER -> GsInstellingLijst.VOL_OMGEVING;
            case BLOCKS, HOSTILE, NEUTRAL, PLAYERS -> GsInstellingLijst.VOL_EFFECTEN;
            default -> null;
        };
        if (sleutel == null) {
            return;
        }
        int v = GsInstellingLijst.getal(sleutel);
        if (v >= 100) {
            return;
        }
        e.setSound(v <= 0 ? null : new Zachter(s, v / 100f));
    }

    /** A sound with its volume times a factor (everything else passed on). */
    private record Zachter(SoundInstance s, float factor) implements SoundInstance {
        @Override
        public Identifier getIdentifier() {
            return s.getIdentifier();
        }

        @Override
        @Nullable
        public WeighedSoundEvents resolve(SoundManager m) {
            return s.resolve(m);
        }

        @Override
        @Nullable
        public Sound getSound() {
            return s.getSound();
        }

        @Override
        public SoundSource getSource() {
            return s.getSource();
        }

        @Override
        public boolean isLooping() {
            return s.isLooping();
        }

        @Override
        public boolean isRelative() {
            return s.isRelative();
        }

        @Override
        public int getDelay() {
            return s.getDelay();
        }

        @Override
        public float getVolume() {
            return s.getVolume() * factor;
        }

        @Override
        public float getPitch() {
            return s.getPitch();
        }

        @Override
        public double getX() {
            return s.getX();
        }

        @Override
        public double getY() {
            return s.getY();
        }

        @Override
        public double getZ() {
            return s.getZ();
        }

        @Override
        public SoundInstance.Attenuation getAttenuation() {
            return s.getAttenuation();
        }

        @Override
        public boolean canStartSilent() {
            return s.canStartSilent();
        }

        @Override
        public boolean canPlaySound() {
            return s.canPlaySound();
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary b, Sound sound, boolean looping) {
            return s.getStream(b, sound, looping);
        }
    }
}
