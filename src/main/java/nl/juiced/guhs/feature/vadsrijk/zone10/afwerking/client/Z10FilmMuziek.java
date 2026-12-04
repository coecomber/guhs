package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.knuffeldal.client.PraatScherm;
import nl.juiced.guhs.feature.vadsrijk.geluid.client.GeluidSpeler;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.client.SceneSpeler;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.Z10Films;
import nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Verhaal;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10, the finishing slice, client: the music of the five films ({@link Z10Films}) through {@link GeluidSpeler#extra} (it owns the music
 * while it plays, at the boss volume, like zone 8's films in {@code Z8LevenClient}). Which film runs:
 * <ul>
 * <li>the camera films (hartslag, poort_open, troonzaal10): {@link SceneSpeler} plays the RijkScene {@code "npc:zone10_<id>"} (Z10Verhaal.begin);</li>
 * <li>keukenkatje, the walking memory: {@code Z10Verhaal.herinneringTot} is in the future;</li>
 * <li>koningslaan is a text panel (Praat.scene) and the panel does not say which zone-10 scene it shows; so: a {@link PraatScherm} with the
 * zone-10 scene key {@code Z10Verhaal.SCENE} open while the player is within {@link #KONINGSLAAN_BIJ} blocks of {@code zone10_koningslaan} (the
 * only zone-10 text-panel scene that plays there; the others play in other halls).</li>
 * </ul>
 * Only calls {@code extra} when it wants something or wanted something last tick, so it never takes the slot from another user (zone 8 does
 * the same, and its wishes never fall in zone 10).
 */
public final class Z10FilmMuziek {
    static final String SCENE_VOOR = "npc:zone10_";
    static final double KONINGSLAAN_BIJ = 80;
    @Nullable
    private static String nu;

    private Z10FilmMuziek() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tik());
    }

    private static void tik() {
        String wil = wil();
        if (wil != null || nu != null) {
            GeluidSpeler.extra(wil, Z10Films.lus(film(wil)));
        }
        nu = wil;
    }

    /** The scene id of a sound id (for lus), or null. */
    @Nullable
    private static String film(@Nullable String sound) {
        return sound == null ? null : sound.substring(Z10Films.VOOR.length());
    }

    @Nullable
    private static String wil() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.isPaused()) {
            return nu;
        }
        if (p == null || mc.level == null || !Vadsrijk.in(mc.level)) {
            return null;
        }
        if (SceneSpeler.actief()) {
            RijkScene s = SceneSpeler.huidig();
            return s != null && s.id().startsWith(SCENE_VOOR) ? Z10Films.muziek(s.id().substring(SCENE_VOOR.length())) : null;
        }
        if (System.currentTimeMillis() < Z10Verhaal.herinneringTot) {
            return Z10Films.muziek("keukenkatje");
        }
        if (mc.screen instanceof PraatScherm ps && Z10Verhaal.SCENE.equals(ps.sleutel())) {
            BlockPos k = Z10WereldPlekken.plek("zone10_koningslaan");
            if (k != null && k.closerToCenterThan(p.position(), KONINGSLAAN_BIJ)) {
                return Z10Films.muziek("koningslaan");
            }
        }
        return null;
    }
}
