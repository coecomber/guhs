package nl.juiced.guhs.feature.guhscape.wereldbeeld.client;

import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsBergEisen;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsEis;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsVisplek;
import nl.juiced.guhs.feature.guhscape.skill.bos.GsVissen;
import nl.juiced.guhs.feature.guhscape.skill.dorp.Dieverij;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpPlekken;
import nl.juiced.guhs.feature.guhscape.skill.dorp.client.DorpClient;

/**
 * Golf 3 afronding: the requirements and monsters of the other slices, signed up for the mouse box ({@link GsTooltip}).
 * <ul>
 *   <li>bos: every fishing spot, per method (the menu verb is the action key);</li>
 *   <li>berg: a full rock (Mijnbouw) and a rune altar (Runenmaken), from {@link GsBergEisen#voorBlok};</li>
 *   <li>dorp: stalls, chests, patches and obstacles by place ({@link DorpPlekken#op}), and the Mika's you can pickpocket;</li>
 *   <li>gevecht + ritme: every {@link GsVechter} (monsters, the ritme-Mika) with its combat level.</li>
 * </ul>
 */
final class GsVereistenG3 {
    private GsVereistenG3() {
    }

    static void koppel() {
        // bos: fishing spots
        for (GsVissen.PlekSoort soort : GsVissen.PlekSoort.values()) {
            for (GsVissen.Methode m : soort.methodes) {
                GsEis eis = m.eis();
                GsVereisten.entity(e -> e instanceof GsVisplek v && v.soort() == soort, eis.skill(), eis.level(),
                        "gui.guhs.guhscape.bos.actie." + m.werkwoord);
            }
        }
        // berg: rocks and altars (by state)
        GsVereisten.plek((pos, st) -> {
            GsBergEisen.Eis e = GsBergEisen.voorBlok(st);
            return e == null ? null : new GsVereisten.Eis(e.skill(), e.level(), null);
        });
        // dorp: everything with a box in the world
        GsVereisten.plek((pos, st) -> {
            DorpPlekken.Plek p = DorpPlekken.op(pos);
            return p == null || p.skill == null ? null : new GsVereisten.Eis(p.skill, p.level, null);
        });
        for (Dieverij.MikaSoort s : Dieverij.MikaSoort.values()) {
            GsVereisten.entity(e -> DorpClient.mikaSoort(e) == s, nl.juiced.guhs.feature.guhscape.skill.GsSkill.DIEVERIJ, s.level, null);
        }
        // gevecht + ritme: every creature you can fight
        GsVereisten.monster(e -> e instanceof GsVechter, e -> ((GsVechter) e).gsStats().gevechtsLevel());
    }
}
