package nl.juiced.guhs.feature.vadsrijk.zone8.rijdieren;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Bron;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Variant;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8 "Het Ridderrijk", slice rijden: the three mounts on the shared mount system (one enum line each in {@link RijdierSoort}), each
 * with an A model and a B model. B is a coat of the same mount with its own model ({@link Uiterlijk#eigenModel}); you earn B (VERHAAL 7):
 * <ul>
 *   <li><b>Ridderpaard</b> (Haverbuik): B "dikke_pony" for three stars in the joust (meld {@code z8spel:steek:ster3});</li>
 *   <li><b>Reuzenzwaan</b> (Zwanendrift): B "guhzwaan" for a second round of swan ballet (action {@code z8_rijdier:reuzenzwaan_b});</li>
 *   <li><b>Zeepkist</b> (Badkuip): B "badkuip" for three stars in the race (meld {@code z8spel:zeepkist:ster3}).</li>
 * </ul>
 * <p><b>String contract</b> (Z8_IDS 5): the quest action {@code z8_rijdier:<id>|<id>_b}; also {@code ridderpaard_zadel} (the craft quest's
 * nicer saddle). Their own cloth carries the player's coat of arms, so they wear no patterns or tack of the wardrobe. Dev command:
 * {@code /guhs vadsrijk z8rijdier}.
 */
public final class Z8Rijdieren {
    public static final List<RijdierSoort> SOORTEN = List.of(RijdierSoort.RIDDERPAARD, RijdierSoort.REUZENZWAAN, RijdierSoort.ZEEPKIST);
    /** The B model (a coat id) per mount. */
    public static final Map<RijdierSoort, String> B = Map.of(RijdierSoort.RIDDERPAARD, "dikke_pony", RijdierSoort.REUZENZWAAN, "guhzwaan",
            RijdierSoort.ZEEPKIST, "badkuip");
    /** Coats (id, swatch ARGB, source); "naturel" first, then B. Textures + texts: tools/features/vadsrijk_z8rijdieren.py (same ids). */
    static final Map<RijdierSoort, Object[][]> VACHTEN = new LinkedHashMap<>();
    /** The extra argument of the action: the horse's nicer saddle (z8_hq02e_zadelriem). */
    public static final String ZADEL = "ridderpaard_zadel";
    private static boolean klaar;

    static {
        VACHTEN.put(RijdierSoort.RIDDERPAARD, new Object[][] {{Uiterlijk.NATUREL, 0xFFECDECC, Bron.START},
                {"dikke_pony", 0xFFCE966C, Bron.api("z8_steek")}, {"moorkop", 0xFF5C545C, Bron.api("z8_lintjes")},
                {"goudvos", 0xFFDEA464, Bron.api("z8_lintjes")}, {"ridderzadel", 0xFFC43452, Bron.api("z8_zadelriem")}});
        VACHTEN.put(RijdierSoort.REUZENZWAAN, new Object[][] {{Uiterlijk.NATUREL, 0xFFFAFAFE, Bron.START},
                {"guhzwaan", 0xFF60A0DE, Bron.api("z8_ballet")}, {"zwart", 0xFF4E4C5C, Bron.prestatie("lv10_reuzenzwaan")},
                {"roze", 0xFFFFD6E6, Bron.veren(8)}});
        VACHTEN.put(RijdierSoort.ZEEPKIST, new Object[][] {{Uiterlijk.NATUREL, 0xFFD6A468, Bron.START},
                {"badkuip", 0xFFFAFAFC, Bron.api("z8_race")}, {"zuurstok", 0xFFFFB2CC, Bron.api("z8_lintjes")}});
    }

    private Z8Rijdieren() {
    }

    /** From Z8RijdierenRegistry (common). */
    static void register() {
        registreer();
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_RIJDIER, Z8Rijdieren::actie);
        NpcRollen.koppelMet(Z8Ids.ACTIE_RIJDIER, Z8Rijdieren::actie);
        NpcApi.MELD.add((p, soort, waarde) -> {
            if (Z8Ids.MELD_SPEL.equals(soort)) {
                if ("steek:ster3".equals(waarde)) {
                    geefB(p, RijdierSoort.RIDDERPAARD);
                } else if ("zeepkist:ster3".equals(waarde)) {
                    geefB(p, RijdierSoort.ZEEPKIST);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 13 && p.getVehicle() instanceof RijdierEntity r && SOORTEN.contains(r.soort())
                    && r.eigenaar() != null) {
                Tips.toon(p, "vadsrijk.z8rijdier.tip." + r.soort().id());   // (once per player: what this mount is good at)
            }
        });
    }

    /** The coats, models, seats and the "where from" of the three mounts (idempotent; also from the tests). */
    public static void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Map.Entry<RijdierSoort, Object[][]> e : VACHTEN.entrySet()) {
            RijdierSoort s = e.getKey();
            Uiterlijk.zonderGarderobe(s);
            for (Object[] v : e.getValue()) {
                Uiterlijk.registreer(new Variant(As.VACHT, (String) v[0], s, (Integer) v[1], (Bron) v[2]));
            }
            Aankleden.SOORT_BRON.put(s, Bron.api("z8_" + s.id()));   // text: vadsrijk.rijdier.bron.api.z8_<id>
        }
        // seats: {height, z} from g_rij.py (the second value of every model function), in blocks
        Uiterlijk.eigenModel(RijdierSoort.RIDDERPAARD, "", 2.05, -0.13);
        Uiterlijk.eigenModel(RijdierSoort.RIDDERPAARD, "dikke_pony", 1.76, -0.2);
        Uiterlijk.eigenModel(RijdierSoort.REUZENZWAAN, "", 1.25, -0.28);
        Uiterlijk.eigenModel(RijdierSoort.REUZENZWAAN, "guhzwaan", 1.72, -0.28);
        Uiterlijk.eigenModel(RijdierSoort.ZEEPKIST, "", 0.52, -0.34);
        Uiterlijk.eigenModel(RijdierSoort.ZEEPKIST, "badkuip", 0.82, -0.31);
    }

    /** The quest action / NPC role {@code z8_rijdier:<id>}: that mount; {@code <id>_b}: its B look; {@link #ZADEL}: the saddle. */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(java.util.Locale.ROOT);
        if (a.equals(ZADEL)) {
            Aankleden.geef(p, "vacht:ridderpaard:ridderzadel");
            return;
        }
        boolean b = a.endsWith("_b");
        RijdierSoort s = soort(b ? a.substring(0, a.length() - 2) : a);
        if (s == null) {
            com.mojang.logging.LogUtils.getLogger().warn("z8_rijdier: unknown mount '{}'", arg);
        } else if (b) {
            geefB(p, s);
        } else {
            geef(p, s);
        }
    }

    /** A zone-8 mount by id ("ridderpaard", ...), null for anything else. */
    @Nullable
    public static RijdierSoort soort(String id) {
        RijdierSoort s = RijdierSoort.van(id);
        return s != null && SOORTEN.contains(s) ? s : null;
    }

    /** Gives a zone-8 mount (owned, chosen when you had no active mount). True when it was new. */
    public static boolean geef(ServerPlayer p, RijdierSoort s) {
        boolean nieuw = Rijdieren.geef(p, s);
        if (!nieuw) {
            EcoUtil.zeg(p, "vadsrijk.z8rijdier.al");
        }
        return nieuw;
    }

    /** Gives the B look (it waits in the wardrobe when you don't own the mount yet). True when it was new. */
    public static boolean geefB(ServerPlayer p, RijdierSoort s) {
        return Aankleden.geef(p, "vacht:" + s.id() + ":" + B.get(s));
    }

    /** The look of this player's Ridderpaard for a game horse; without one: Haverbuik's stable pony. */
    public static String paardLook(ServerPlayer p) {
        return Rijdieren.heeft(p, RijdierSoort.RIDDERPAARD) ? Aankleden.uiterlijk(p, RijdierSoort.RIDDERPAARD) : Uiterlijk.maak("dikke_pony", "", "");
    }

    /** The look of this player's Zeepkist for the race; without one: a plain crate. */
    public static String kistLook(ServerPlayer p) {
        return Rijdieren.heeft(p, RijdierSoort.ZEEPKIST) ? Aankleden.uiterlijk(p, RijdierSoort.ZEEPKIST) : "";
    }
}
