package nl.juiced.guhs.feature.guhscape.muziek.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.neoforged.fml.loading.FMLPaths;

/**
 * Guhscape music (client): the player's own choices, kept between sessions in {@code config/guhs-guhscape-muziek.properties}:
 * the mode (Automatisch = the area's track, Handmatig = the clicked track loops, Willekeurig = shuffle the unlocked tracks)
 * and the volume (0..100 %, 0 = uit). The volume stacks on top of Minecraft's own "Muziek" slider (the tracks play as MUSIC).
 */
final class GsMuziekInstellingen {
    enum Modus {
        AUTOMATISCH, HANDMATIG, WILLEKEURIG;

        String sleutel() {
            return "guhscape.muziek.modus." + name().toLowerCase(java.util.Locale.ROOT);
        }

        Modus volgende() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    static Modus modus = Modus.AUTOMATISCH;
    /** 0..100; 0 = uit. */
    static int volume = 100;
    private static boolean geladen;

    private GsMuziekInstellingen() {
    }

    private static Path bestand() {
        return FMLPaths.CONFIGDIR.get().resolve("guhs-guhscape-muziek.properties");
    }

    static void laad() {
        if (geladen) {
            return;
        }
        geladen = true;
        Path f = bestand();
        if (!Files.isRegularFile(f)) {
            return;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            p.load(r);
            try {
                modus = Modus.valueOf(p.getProperty("modus", "AUTOMATISCH"));
            } catch (IllegalArgumentException e) {
                modus = Modus.AUTOMATISCH;
            }
            volume = Math.max(0, Math.min(100, Integer.parseInt(p.getProperty("volume", "100").trim())));
        } catch (Exception e) {
            // (a broken file: keep the defaults)
        }
    }

    static void bewaar() {
        Properties p = new Properties();
        p.setProperty("modus", modus.name());
        p.setProperty("volume", Integer.toString(volume));
        try {
            Files.createDirectories(bestand().getParent());
            try (Writer w = Files.newBufferedWriter(bestand(), StandardCharsets.UTF_8)) {
                p.store(w, "Guhscape-muziek (Guhs 1.14): modus AUTOMATISCH | HANDMATIG | WILLEKEURIG, volume 0-100 (0 = uit)");
            }
        } catch (Exception e) {
            // (read-only config folder: the choice holds for this session)
        }
    }

    static float factor() {
        return volume / 100f;
    }
}
