package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Every level requirement of skills-bos as public data, for the tooltip at the mouse ("Vereist: 20 Vissen", red/green; wereldbeeld)
 * and anything else that wants to show them. Keys:
 * <ul>
 *   <li>{@code vissen.<methode>} (netten, aasvissen, vliegvissen, snoekvissen, kooien, palingvissen) and {@code vis.<vis>};</li>
 *   <li>{@code visplek.<soort>} (net_aas, vlieg, kooi): the requirement of the spot's default (left-click) method;</li>
 *   <li>{@code koken.<gerecht>} (garnalen, kip, brood, vispasteitje...);</li>
 *   <li>{@code vuurmaken.<hout>} (gewoon, eiken, wilgen);</li>
 *   <li>{@code pijlmaken.<snij>} (schachten_gewoon, kortboog_eiken...), {@code pijlmaken.veren}, {@code pijlmaken.pijl_<metaal>};</li>
 *   <li>{@code jagen.<beest>} (kwetterpieper, patrijs, wolpluisje).</li>
 * </ul>
 */
public final class GsBosEisen {
    private static Map<String, GsEis> alle;

    private GsBosEisen() {
    }

    /** All of them (read only). */
    public static synchronized Map<String, GsEis> alle() {
        if (alle == null) {
            Map<String, GsEis> m = new LinkedHashMap<>();
            for (GsVissen.Methode x : GsVissen.Methode.values()) {
                m.put("vissen." + x.name().toLowerCase(), x.eis());
            }
            for (GsVissen.Vis x : GsVissen.Vis.values()) {
                m.put("vis." + x.id, x.eis());
            }
            for (GsVissen.PlekSoort x : GsVissen.PlekSoort.values()) {
                m.put("visplek." + x.id, x.methodes.get(0).eis());
            }
            for (GsKoken.Gerecht x : GsKoken.Gerecht.values()) {
                m.put("koken." + x.id, x.eis());
            }
            for (GsVuurmaken.Blok x : GsVuurmaken.Blok.values()) {
                m.put("vuurmaken." + x.hout.id, x.eis());
            }
            for (GsPijlmaken.Snij x : GsPijlmaken.Snij.values()) {
                m.put("pijlmaken." + x.name().toLowerCase(), x.eis());
            }
            m.put("pijlmaken.veren", new GsEis(GsSkill.PIJLMAKEN, GsPijlmaken.VEER_LEVEL));
            for (GsPijlmaken.Pijl x : GsPijlmaken.Pijl.values()) {
                m.put("pijlmaken.pijl_" + x.metaal, x.eis());
            }
            for (GsJagen.Beest x : GsJagen.Beest.values()) {
                m.put("jagen." + x.id, x.eis());
            }
            alle = Collections.unmodifiableMap(m);
        }
        return alle;
    }

    /** One requirement by key, or null. */
    @Nullable
    public static GsEis eis(String sleutel) {
        return alle().get(sleutel);
    }

    /** The requirement of a fishing spot's left-click method. */
    public static GsEis visplek(GsVissen.PlekSoort s) {
        return s.methodes.get(0).eis();
    }
}
