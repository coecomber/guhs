package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;

/**
 * Z7-RAID: the music ids per boss and phase (sounds.json belongs to the ambacht slice; until a sound exists the client plays
 * nothing, which fits a raid of silence). The boss bar loops {@link #id} while it shows.
 * <pre>
 *   guhs:vr.z7raid.muziek.posterwand     fase 1 (a dry ticking clock, paper rustle, a muffled tuba)
 *   guhs:vr.z7raid.muziek.posterwand_2   fase 2 (50 %: the posters come loose, faster)
 *   guhs:vr.z7raid.muziek.omroep         fase 1 (a crackling radio march with whole bars of silence)
 *   guhs:vr.z7raid.muziek.omroep_2       fase 2+ (full broadcast: the march too loud, then cut off)
 *   guhs:vr.z7raid.muziek.wijsneus       fase 1 "Stil is snel" (pompous, bars that just stop)
 *   guhs:vr.z7raid.muziek.wijsneus_2     fase 2 "Het Stiltebevel"
 *   guhs:vr.z7raid.muziek.wijsneus_3     fase 3 "Lawaai!" (the city's instruments come back one by one)
 *   guhs:vr.z7raid.muziek.mo             after the clear: Muzikant Mo's song from the horns (also played as notes, Z7RaidMo)
 *   guhs:vr.z7raid.muziek.wachtzaal      (ambience) a low hum, no melody
 * </pre>
 */
public final class Z7RaidMuziek {
    public static final String[] MET_FASES = {"posterwand", "omroep", "wijsneus"};
    public static final Identifier MO = Guhs.id("vr.z7raid.muziek.mo");
    public static final Identifier WACHTZAAL = Guhs.id("vr.z7raid.muziek.wachtzaal");

    private Z7RaidMuziek() {
    }

    public static Identifier id(String baas, int fase) {
        int max = "wijsneus".equals(baas) ? 3 : 2;
        int f = Math.max(1, Math.min(max, fase));
        return Guhs.id("vr.z7raid.muziek." + baas + (f > 1 ? "_" + f : ""));
    }
}
