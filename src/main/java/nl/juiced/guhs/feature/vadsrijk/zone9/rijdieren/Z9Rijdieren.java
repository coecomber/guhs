package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Bron;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Zone 9 "Het Opengeslagen Boek", slice rijden: the two mounts on the shared mount system (one enum line each in {@link RijdierSoort}):
 * <ul>
 *   <li><b>Pompoenkoets</b> (Toverpeettante Poef, {@code z9_rq_koets}): an ordinary mount on four cheese wheels, two mice run along
 *       ({@link Muizen});</li>
 *   <li><b>Voorleesboek</b> (Bladzijdewachter Kantlijn, {@code z9_rq_voorlees}): moves exactly like the flying carpet (its own entity and
 *       physics: tapijt.TapijtEntity, tapijt.TapijtFysica), only after all thirteen closing lines, never at the stal.</li>
 * </ul>
 * <p><b>String contract</b> (Z9_IDS 5): the quest action {@code z9_rijdier:<pompoenkoets|voorleesboek>}. Both look like themselves: no
 * patterns, tack or coats. Dev command: {@code /guhs vadsrijk z9rijdieren}.
 */
public final class Z9Rijdieren {
    public static final List<RijdierSoort> SOORTEN = List.of(RijdierSoort.POMPOENKOETS, RijdierSoort.VOORLEESBOEK);
    private static boolean klaar;

    private Z9Rijdieren() {
    }

    /** From Z9RijdierenRegistry (common). */
    static void register() {
        registreer();
        QuestMotor.ACTIES.put(Z9Ids.ACTIE_RIJDIER, Z9Rijdieren::actie);
        NpcRollen.koppelMet(Z9Ids.ACTIE_RIJDIER, Z9Rijdieren::actie);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 17 && p.getVehicle() instanceof RijdierEntity r && SOORTEN.contains(r.soort())
                    && r.eigenaar() != null) {
                Tips.toon(p, "vadsrijk.z9rijdier.tip." + r.soort().id());   // (once per player)
            }
        });
    }

    /** The seats and the "where from" of the two mounts (idempotent; also from the tests). */
    public static void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (RijdierSoort s : SOORTEN) {
            Uiterlijk.zonderGarderobe(s);
            Aankleden.SOORT_BRON.put(s, Bron.api("z9_" + s.id()));   // text: vadsrijk.rijdier.bron.api.z9_<id>
        }
        // seats {height, z} (tools/features/z9rijdieren/maak_bron.py): the coach's cushion; the saddle at the back of the book's cover
        Uiterlijk.eigenModel(RijdierSoort.POMPOENKOETS, "", RijdierSoort.POMPOENKOETS.zit, -0.21);
        Uiterlijk.eigenModel(RijdierSoort.VOORLEESBOEK, "", RijdierSoort.VOORLEESBOEK.zit, -0.87);
    }

    /** A zone-9 mount by id, null for anything else. */
    @Nullable
    public static RijdierSoort soort(String id) {
        RijdierSoort s = RijdierSoort.van(id);
        return s != null && SOORTEN.contains(s) ? s : null;
    }

    /** The quest action / NPC role {@code z9_rijdier:<id>}. */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(java.util.Locale.ROOT);
        RijdierSoort s = soort(a);
        if (s == null) {
            com.mojang.logging.LogUtils.getLogger().warn("z9_rijdier: unknown mount '{}'", arg);
        } else {
            geef(p, s);
        }
    }

    /**
     * Gives a zone-9 mount; true when it was new (having it already is fine and silent: the coach comes before its test ride and again at
     * the end of the quest). The Voorleesboek needs all thirteen closing lines, whoever asks.
     */
    public static boolean geef(ServerPlayer p, RijdierSoort s) {
        if (s == RijdierSoort.VOORLEESBOEK && !Z9Stand.alle(p) && !Rijdieren.heeft(p, s)) {
            EcoUtil.zeg(p, "vadsrijk.z9rijdier.nog_slotregels", Z9Stand.aantal(p), Z9Ids.AANTAL);
            return false;
        }
        return Rijdieren.geef(p, s);
    }
}
