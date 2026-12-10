package nl.juiced.guhs.feature.guhscape.muziek.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekFeature;
import nl.juiced.guhs.feature.guhscape.muziek.GsMuziekNummer;

/**
 * One Guhscape track playing "everywhere" (relative, no attenuation) as MUSIC, so Minecraft's "Muziek" slider applies on top. A
 * streamed sound with {@code looping} goes round seamlessly (the OGGs are rendered circular). Fades in over {@code fade} ticks,
 * fades out with {@link #uit(int)}; the volume follows {@link GsMuziekInstellingen#volume} live.
 */
final class GsMuziekLus extends AbstractTickableSoundInstance {
    final GsMuziekNummer nummer;
    private final int inFade;
    private int leeftijd, uitFade = -1, uitLeeftijd;
    private float uitVan;

    GsMuziekLus(GsMuziekNummer nummer, boolean lus, int inFade) {
        super(GsMuziekFeature.geluid(nummer), SoundSource.MUSIC, RandomSource.create());
        this.nummer = nummer;
        this.inFade = Math.max(1, inFade);
        this.looping = lus;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0.0001f;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    /** Ended by itself (not looping), stopped, or never started (e.g. a missing file). */
    boolean klaar() {
        return isStopped() || leeftijd > 20 && !Minecraft.getInstance().getSoundManager().isActive(this);
    }

    boolean gaatUit() {
        return uitFade >= 0;
    }

    void uit(int ticks) {
        if (uitFade >= 0) {
            return;
        }
        uitVan = volume;
        uitFade = Math.max(1, ticks);
        uitLeeftijd = 0;
    }

    void stopNu() {
        stop();
    }

    @Override
    public void tick() {
        leeftijd++;
        if (uitFade >= 0) {
            uitLeeftijd++;
            volume = Math.max(0.0001f, uitVan * (1f - uitLeeftijd / (float) uitFade));
            if (uitLeeftijd >= uitFade) {
                stop();
            }
            return;
        }
        volume = Math.max(0.0001f, GsMuziekInstellingen.factor() * Math.min(1f, leeftijd / (float) inFade));
    }
}
