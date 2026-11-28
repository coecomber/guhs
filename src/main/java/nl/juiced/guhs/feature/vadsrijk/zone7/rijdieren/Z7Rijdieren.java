package nl.juiced.guhs.feature.vadsrijk.zone7.rijdieren;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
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
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Bron;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Variant;
import nl.juiced.guhs.feature.vadsrijk.vint.RijdierBuit;

/**
 * Z7-RIJDIEREN (1.11 Vadswatt, VASTELAND_REVAMP.md "Ronde 18"): the four zone-7 mounts on the shared mount system (one enum line each
 * in {@link RijdierSoort}; entity, saddle item, mount screen, levels, patterns and tack come from there). Each has a niche:
 * <ul>
 *   <li><b>Vadsfiets</b> ({@link RijdierSoort#VADSFIETS}): +35 % on roads, paths and steps; low hop. Main step 3 (Raderstation).</li>
 *   <li><b>Stoomstapper</b> ({@link RijdierSoort#STOOMSTAPPER}): slow, steps up 3 blocks, shrugs off the first hit. The monteurs'
 *       mount quest.</li>
 *   <li><b>Stoompony</b> ({@link RijdierSoort#STOOMPONY}): winds up while you keep riding (279 % to ~378 %), jumps ~4 blocks. Boer
 *       Bougie.</li>
 *   <li><b>Tandwielspin</b> ({@link RijdierSoort#TANDWIELSPIN}): climbs walls up to 6 blocks. Rare from the raid De Wijstoren: the
 *       user's mount-drop rule (10 % per player per clear, sure after 15 misses; {@link RijdierBuit} source {@link #RAID_BRON}).</li>
 * </ul>
 * <b>String contract</b> (Z7_CONTRACT.md / Z7_IDS.md "rijdieren"): the quest action {@code z7_rijdier:<id>} gives a mount;
 * {@code z7_rijdier:rol_tandwielspin} is one raid roll (the raid slice calls it per group member at the clear). Also the NPC role
 * {@code z7_rijdier} (argument = the id). Dev: {@code /guhs vadsrijk z7rijdier ...} ({@link Z7RijdierCommando}).
 * <p>Live safety: the mounts exist on live too (enum), but nothing hands them out outside zone 7, which stays closed there.
 */
public final class Z7Rijdieren {
    /** The quest action (QuestMotor.ACTIES) and NPC role. */
    public static final String ACTIE = "z7_rijdier";
    /** The argument of {@link #ACTIE} that rolls the raid drop instead of giving it. */
    public static final String ROL = "rol_tandwielspin";
    /** The RijdierBuit source of the raid drop. */
    public static final String RAID_BRON = "z7raid_tandwielspin";
    /** The zone-7 mounts, in the order of the mount screen. */
    public static final List<RijdierSoort> SOORTEN = List.of(RijdierSoort.VADSFIETS, RijdierSoort.STOOMSTAPPER, RijdierSoort.STOOMPONY,
            RijdierSoort.TANDWIELSPIN);
    /**
     * The coats per mount (vacht id -> swatch ARGB, source); "naturel" first. Textures vr_eco_<id>_<vacht>.png from
     * tools/features/vadsrijk_z7rijdieren.py (VACHTEN there, same ids).
     */
    static final Map<RijdierSoort, Object[][]> VACHTEN = new LinkedHashMap<>();
    /** The first-ride tip per mount (its niche in one line). */
    static final Map<RijdierSoort, String> TIP = Map.of(RijdierSoort.VADSFIETS, "vadsrijk.z7rijdier.tip.weg",
            RijdierSoort.STOOMSTAPPER, "vadsrijk.z7rijdier.tip.stap", RijdierSoort.STOOMPONY, "vadsrijk.z7rijdier.tip.opwind",
            RijdierSoort.TANDWIELSPIN, "vadsrijk.z7rijdier.tip.klim");
    private static boolean klaar;

    static {
        VACHTEN.put(RijdierSoort.VADSFIETS, new Object[][] {{Uiterlijk.NATUREL, 0xFFDE8A68, Bron.START},
                {"messing", 0xFFE8BE62, Bron.stal(1800)}, {"patina", 0xFF70C6AA, Bron.prestatie("lv10_vadsfiets")},
                {"zuurstok", 0xFFFFB0D2, Bron.veren(6)}});
        VACHTEN.put(RijdierSoort.STOOMSTAPPER, new Object[][] {{Uiterlijk.NATUREL, 0xFFEC9676, Bron.START},
                {"messing", 0xFFE8BE62, Bron.stal(1800)}, {"patina", 0xFF70C6AA, Bron.prestatie("lv10_stoomstapper")},
                {"nachtstaal", 0xFF5C6096, Bron.veren(8)}});
        VACHTEN.put(RijdierSoort.STOOMPONY, new Object[][] {{Uiterlijk.NATUREL, 0xFFE29274, Bron.START},
                {"messing", 0xFFE8BE62, Bron.stal(1800)}, {"patina", 0xFF70C6AA, Bron.prestatie("lv10_stoompony")},
                {"roze", 0xFFFFA4CC, Bron.veren(6)}});
        VACHTEN.put(RijdierSoort.TANDWIELSPIN, new Object[][] {{Uiterlijk.NATUREL, 0xFFDE8A68, Bron.START},
                {"messing", 0xFFE8BE62, Bron.stal(2400)}, {"patina", 0xFF70C6AA, Bron.prestatie("lv10_tandwielspin")},
                {"nachtkoper", 0xFF784E84, Bron.veren(10)}});
    }

    private Z7Rijdieren() {
    }

    /** From VadsrijkFeature (common). */
    public static void register(IEventBus modBus) {
        registreer();
        QuestMotor.ACTIES.put(ACTIE, Z7Rijdieren::actie);
        NpcRollen.koppelMet(ACTIE, Z7Rijdieren::actie);
        RijdierBuit.bron(RAID_BRON, "Tandwielspin (De Wijstoren, zone 7)", null, p -> true,
                p -> Rijdieren.heeft(p, RijdierSoort.TANDWIELSPIN), p -> Rijdieren.geef(p, RijdierSoort.TANDWIELSPIN));
        RijdierBuit.doel(RAID_BRON, new RijdierBuit.Doel(RijdierSoort.TANDWIELSPIN, null, "clear", "vadsrijk.z7rijdier.pech.waar.raid", null));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Z7RijdierCommando.register(e));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 11 && p.getVehicle() instanceof RijdierEntity r) {
                String tip = TIP.get(r.soort());
                if (tip != null) {
                    Tips.toon(p, tip);   // (once per player: what this mount is good at)
                }
            }
        });
    }

    /** The coats and the "where from" of the four mounts (idempotent; also from the tests). */
    public static void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Map.Entry<RijdierSoort, Object[][]> e : VACHTEN.entrySet()) {
            for (Object[] v : e.getValue()) {
                Uiterlijk.registreer(new Variant(As.VACHT, (String) v[0], e.getKey(), (Integer) v[1], (Bron) v[2]));
            }
        }
        for (RijdierSoort s : SOORTEN) {
            Aankleden.SOORT_BRON.put(s, Bron.api("z7_" + s.id()));   // text: vadsrijk.rijdier.bron.api.z7_<id>
        }
    }

    /** The quest action / NPC role {@code z7_rijdier:<arg>}: give that mount, or {@link #ROL} = one raid roll. */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(java.util.Locale.ROOT);
        if (a.equals(ROL)) {
            rolRaid(p);
            return;
        }
        RijdierSoort s = soort(a);
        if (s == null) {
            com.mojang.logging.LogUtils.getLogger().warn("z7_rijdier: unknown mount '{}'", arg);
            return;
        }
        geef(p, s);
    }

    /** A zone-7 mount by id ("vadsfiets", ...), null for anything else (also for the zone 1-6 mounts). */
    @Nullable
    public static RijdierSoort soort(String id) {
        RijdierSoort s = RijdierSoort.van(id);
        return s != null && SOORTEN.contains(s) ? s : null;
    }

    /** API: gives a zone-7 mount (owned, chosen when you had no active mount). True when it was new. */
    public static boolean geef(ServerPlayer p, RijdierSoort s) {
        boolean nieuw = Rijdieren.geef(p, s);
        if (!nieuw) {
            EcoUtil.zeg(p, "vadsrijk.z7rijdier.al");
        }
        return nieuw;
    }

    /** API (raid): one personal roll for the Tandwielspin (10 %, sure after 15 misses). True = given now. */
    public static boolean rolRaid(ServerPlayer p) {
        return RijdierBuit.rol(p, RAID_BRON);
    }
}
