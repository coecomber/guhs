package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;

/**
 * Zone 10 "Vindbaar" (z10-steentjes, 2026-12-04; rules: guhs1100-avontuur/VINDBAAR.md). Every find is a real object you right-click
 * (client-only, per player: vondst.VondstClient), its look is data (data/guhs/vadsrijk/vondsten/zone10.json, written by
 * tools/features/zone10_verhaal/vindbaar10.py), the tracker goes to the nearest one you still miss. This class adds what Z10Vondsten and
 * Z10Haken did not register themselves:
 * <ul>
 *   <li><b>the 21 Gelukssteentjes</b>: a carved little stone with its own face (items {@code guhs:vr_zone10_vd_steentje_<n>}, {@link #steentje});
 *   without a quest they lie there with a soft glow and a mark when you come near ({@link Vondsten#altijd}, doel {@code zone10:steentje}); while
 *   {@code zone10_ga3_gelukswand} runs they are its objective ({@code zone10:gelukswand}: "Volgende: het Keukentje", "Nog: ..."), with
 *   De Gelukswand itself as one more spot once you carry some that are not laid back yet;</li>
 *   <li><b>the grey letters</b> while ga2 wants them ({@code zone10:brief}; without ga2 they stay a secret, found by walking up as before);</li>
 *   <li><b>Flapoor</b> (on3) and <b>the glittering kiezels</b> (gl3): clicked instead of walked to.</li>
 * </ul>
 * For the decor slice (De Gelukswand draws a laid-back stone in each niche): {@link #steentje} is the item whose block-style model is the
 * stone (8x3x7 px, face on top, bottom at y 0 of the model; #17 10x2x8, #11 6x3x6 with ears).
 */
public final class Z10Vindbaar {
    /** The object models (items guhs:vr_zone10_vd_&lt;id&gt;, never given to a player): vindbaar10.MODELLEN. */
    static final List<String> MODELLEN;
    static {
        List<String> l = new java.util.ArrayList<>();
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            l.add("steentje_" + n);
        }
        l.addAll(List.of("opateken_1", "opateken_2", "opateken_3", "tablet", "brief", "boorgat", "glimzwam", "steenwortel", "glimvis", "kiezel", "wol"));
        MODELLEN = List.copyOf(l);
    }
    public static final String STEENTJE = Z10Ids.MELD + ":steentje", WAND = Z10Ids.MELD + ":gelukswand", BRIEF = Z10Ids.MELD + ":brief",
            FLAPOOR = Z10Ids.MELD + ":flapoor", KIEZELS = Z10Ids.MELD + ":kiezels";
    /** Melds at several spots that are an object you click (not a place you walk to): Z10Haken.opPlekken leaves them alone. */
    static final List<String> KLIK_MELD = List.of("kiezels");

    private Z10Vindbaar() {
    }

    /** The item (and model) of Gelukssteentje n (1..21): {@code guhs:vr_zone10_vd_steentje_<n>}. */
    public static Identifier steentje(int n) {
        return Guhs.id("vr_zone10_vd_steentje_" + n);
    }

    static void registreer() {
        Vondsten.altijd(STEENTJE, p -> Z10Haken.wil(p, WAND) ? Map.of() : steentjes(p), (p, sl, id, b) -> Z10Vondsten.vindSteentje(p, nummer(id)));
        Vondsten.vondst(WAND, Z10Vindbaar::wand, (p, sl, id, b) -> {
            if (id.equals("wand")) {
                Z10Vondsten.wandNu(p);
            } else {
                Z10Vondsten.vindSteentje(p, nummer(id));
            }
        });
        Vondsten.vondst(BRIEF, p -> Z10Haken.wil(p, BRIEF) ? brieven(p) : Map.of(), (p, sl, id, b) -> Z10Verhaal.brief(p, id));
        Vondsten.vondst(FLAPOOR, p -> {
            BlockPos b = Z10VerhaalPlekken.poi("zone10_vleermuisnest");
            return b != null && Z10Haken.wachtOp(p, FLAPOOR) ? Map.of("flapoor", b) : Map.of();
        }, (p, sl, id, b) -> {
            Z10Verhaal.zeg(p, "flapoor", ChatFormatting.LIGHT_PURPLE);
            Z10Verhaal.geluid(p, SoundEvents.WOOL_BREAK, 1f, 1.2f);
            Z10Haken.meld(p, "flapoor");
        });
        Vondsten.doelwit(Z10Ids.MELD + ":sokken", p -> {   // (on4: the nearest one still without socks; Nogsteeds once he is awake)
            Map<String, BlockPos> m = new LinkedHashMap<>();
            for (String id : Z10Haken.SOKKEN) {
                BlockPos b = Z10VerhaalPlekken.NPC.get(id);
                if (b != null && !Z10Haken.gehad(p, "sok_" + id) && Z10Zicht.ziet(p, id)) {
                    m.put(id, b);
                }
            }
            return m;
        });
        Vondsten.doelwit(Z10Ids.MELD + ":poort", p -> {   // (vr2: the gates in their order, the next one)
            int r = Z10Haken.stand(p, Z10Ids.MELD + ":poort");
            BlockPos b = r < 3 ? Z10VerhaalPlekken.NPC.get("zone10_poortbeeld_" + (r + 1)) : null;
            return b == null ? Map.of() : Map.of("zone10_poortbeeld_" + (r + 1), b);
        });
        for (String meld : KLIK_MELD) {
            Vondsten.vondst(Z10Ids.MELD + ":" + meld, p -> Z10Haken.nogTeDoen(p, meld), (p, sl, id, b) -> Z10Haken.klikPlek(p, meld, id));
        }
    }

    static int nummer(String id) {
        return Integer.parseInt(id.substring(id.lastIndexOf('_') + 1));
    }

    /** The steentjes this player has not picked up yet: "steentje_n" -> spot. */
    static Map<String, BlockPos> steentjes(ServerPlayer p) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        Z10VerhaalPlekken.STEENTJE.forEach((n, b) -> {
            if (!Z10Stand.steentje(p, n)) {
                m.put("steentje_" + n, b);
            }
        });
        return m;
    }

    /** ga3: the stones still to find, and the wall while you carry some that are not laid back yet. */
    static Map<String, BlockPos> wand(ServerPlayer p) {
        Map<String, BlockPos> m = steentjes(p);
        BlockPos w = Z10VerhaalPlekken.poi("zone10_gelukswand");
        if (w != null && Z10Vondsten.losseSteentjes(p) > 0) {
            m.put("wand", w);
        }
        return m;
    }

    /** ga2: the letters that lie there now and that you do not have yet. */
    static Map<String, BlockPos> brieven(ServerPlayer p) {
        Map<String, BlockPos> m = new LinkedHashMap<>();
        Z10VerhaalPlekken.BRIEF.forEach((id, b) -> {
            if (!Z10Verhaal.heeftBrief(p, id) && Z10Verhaal.briefOpen(p, id)) {
                m.put(id, b);
            }
        });
        return m;
    }
}
