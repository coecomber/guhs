package nl.juiced.guhs.feature.vadsrijk.zone10.rijdieren;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Bron;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Variant;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10 "De Holle Berg", slice rijden: the three mounts on the shared mount system (one enum line each in {@link RijdierSoort}), each with an
 * A model and a B model (ZONE10_11 ronde 10: all as variants, like zone 8). B is a coat with its own model ({@link Uiterlijk#eigenModel}):
 * <ul>
 *   <li><b>Mijnlorre</b> (Remmeloos, {@code zone10_rq_mijnlorre}): WEGRIJDER with rails as its road; on a rail it drives itself ({@link Spoor}).
 *       B "stoomlorre" for three stars in the Lorrierace;</li>
 *   <li><b>Rotsbok</b> (Steil, {@code zone10_rq_rotsbok}): HOOGSTAP, steps up 3 blocks. B "kristalbok" for all seven lookouts of the zone;</li>
 *   <li><b>Glimrups</b> (Zoemtoon, {@code zone10_rq_glimrups}): KLIMT (not around De Grote Pers: {@link #klimVerbod}) and it glows. B
 *       "lila_glimrups" for three stars in Kristalstemmen.</li>
 * </ul>
 * <p><b>String contract</b> (Z10_IDS 8): the quest action / NPC role {@code zone10_rijdier:<id>}: {@code mijnlorre|rotsbok|glimrups} = the mount,
 * {@code stoomlorre|kristalbok|lila_glimrups} = its B look, {@code verzetslorrie|knarretje} = a lent Mijnlorre (the free one of the lorrie line;
 * Knarretje for the quest ride before he is yours). Meld {@code zone10spel:lorrierace:ster3} / {@code kristalstemmen:ster3} also gives B. Riding a
 * Mijnlorre (any) from hall 1 through hall 2 to hall 3 with enough rail under it melds {@code zone10:lorrielijn}. Dev command:
 * {@code /guhs vadsrijk zone10rijdieren}.
 */
public final class Z10Rijdieren {
    public static final List<RijdierSoort> SOORTEN = List.of(RijdierSoort.MIJNLORRE, RijdierSoort.ROTSBOK, RijdierSoort.GLIMRUPS);
    /** The B model (a coat id) per mount (Z10Ids.RIJDIEREN_B). */
    public static final Map<RijdierSoort, String> B = Map.of(RijdierSoort.MIJNLORRE, "stoomlorre", RijdierSoort.ROTSBOK, "kristalbok",
            RijdierSoort.GLIMRUPS, "lila_glimrups");
    /** Coats (id, swatch ARGB, source): "naturel" first, then B. Textures + texts: tools/features/vadsrijk_zone10_rijden.py (same ids). */
    static final Map<RijdierSoort, Object[][]> VACHTEN = new LinkedHashMap<>();
    /** The lent lorries (action arguments). */
    public static final String VERZETSLORRIE = "verzetslorrie", KNARRETJE = "knarretje";
    /** The meld values of slice spelen for three stars (the book only needs {@code :ster}, one star). */
    public static final String LORRIE_STER3 = "lorrierace:ster3", STEMMEN_STER3 = "kristalstemmen:ster3";
    /** The lorrie line: so many blocks on rails at least between hall 1 and hall 3 (the line is ~570 long; walking it does not count). */
    public static final double LIJN_RAIL = 150;
    /** Gone around De Grote Pers (SPELEN10 7: not onto the roof of the Pers or into the rock over the raid entrance): {anchor, radius}. */
    static final Object[][] KLIM_NIET = {{"zone10_pers", 44}, {"zone10_raid_ingang", 24}, {"zone10_duimtuintje", 24}, {"zone10_pers_kade", 20}};
    static final List<String> KLIM_NIET_GEBIED = List.of("zone10_duimtuintje", "zone10_pers_kade", "zone10_meterzaal");
    private static boolean klaar;

    static {
        VACHTEN.put(RijdierSoort.MIJNLORRE, new Object[][] {{Uiterlijk.NATUREL, 0xFFB07A4A, Bron.START}, {"stoomlorre", 0xFFC6784E, Bron.api("zone10_lorrierace")}});
        VACHTEN.put(RijdierSoort.ROTSBOK, new Object[][] {{Uiterlijk.NATUREL, 0xFFF0ECE4, Bron.START}, {"kristalbok", 0xFF8092AC, Bron.api("zone10_uitkijk")}});
        VACHTEN.put(RijdierSoort.GLIMRUPS, new Object[][] {{Uiterlijk.NATUREL, 0xFF7EC460, Bron.START}, {"lila_glimrups", 0xFFB290E2, Bron.api("zone10_kristalstemmen")}});
    }

    private Z10Rijdieren() {
    }

    /** From Z10RijdierenRegistry (common). */
    static void register() {
        registreer();
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_RIJDIER, Z10Rijdieren::actie);
        NpcRollen.koppelMet(Z10Ids.ACTIE_RIJDIER, Z10Rijdieren::actie);
        NpcApi.MELD.add((p, soort, waarde) -> {
            if (Z10Ids.MELD_SPEL.equals(soort)) {
                if (LORRIE_STER3.equals(waarde)) {
                    geefB(p, RijdierSoort.MIJNLORRE);
                } else if (STEMMEN_STER3.equals(waarde)) {
                    geefB(p, RijdierSoort.GLIMRUPS);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                tik(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> LIJN.remove(e.getEntity().getUUID()));
    }

    /** The coats, models, seats, the climbing ban and the "where from" of the three mounts (idempotent; also from the tests). */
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
            Aankleden.SOORT_BRON.put(s, Bron.api("zone10_" + s.id()));   // text: vadsrijk.rijdier.bron.api.zone10_<id>
        }
        // seats {height, z} from g_rij10.py (the second value of every model function): y / 16 + 0.04, z = -z / 16 (the caterpillar 8 back)
        Uiterlijk.eigenModel(RijdierSoort.MIJNLORRE, "", RijdierSoort.MIJNLORRE.zit, -0.26);
        Uiterlijk.eigenModel(RijdierSoort.MIJNLORRE, "stoomlorre", 1.00, -0.33);
        Uiterlijk.eigenModel(RijdierSoort.ROTSBOK, "", RijdierSoort.ROTSBOK.zit, -0.16);
        Uiterlijk.eigenModel(RijdierSoort.ROTSBOK, "kristalbok", RijdierSoort.ROTSBOK.zit, -0.16);
        Uiterlijk.eigenModel(RijdierSoort.GLIMRUPS, "", RijdierSoort.GLIMRUPS.zit, -0.725);
        Uiterlijk.eigenModel(RijdierSoort.GLIMRUPS, "lila_glimrups", RijdierSoort.GLIMRUPS.zit, -0.725);
        RijdierEntity.KLIM_VERBOD.add(r -> klimVerbod(r.getX(), r.getY(), r.getZ()));
    }

    /** A zone-10 mount by id ("mijnlorre", ...), null for anything else. */
    @Nullable
    public static RijdierSoort soort(String id) {
        RijdierSoort s = RijdierSoort.van(id);
        return s != null && SOORTEN.contains(s) ? s : null;
    }

    /** The zone-10 mount whose B look this is ("stoomlorre" -> MIJNLORRE), null for anything else. */
    @Nullable
    public static RijdierSoort vanB(String b) {
        for (Map.Entry<RijdierSoort, String> e : B.entrySet()) {
            if (e.getValue().equals(b)) {
                return e.getKey();
            }
        }
        return null;
    }

    /** The quest action / NPC role {@code zone10_rijdier:<id>} (see the class javadoc). Unknown: a warning, nothing else. */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(Locale.ROOT);
        RijdierSoort s = soort(a), b = vanB(a);
        if (s != null) {
            geef(p, s);
        } else if (b != null) {
            geefB(p, b);
        } else if (a.equals(VERZETSLORRIE) || a.equals(KNARRETJE)) {
            leen(p, a);
        } else {
            com.mojang.logging.LogUtils.getLogger().warn("zone10_rijdier: unknown mount '{}'", arg);
        }
    }

    /** Gives a zone-10 mount (owned, chosen when you had no active mount). True when it was new. */
    public static boolean geef(ServerPlayer p, RijdierSoort s) {
        boolean nieuw = Rijdieren.geef(p, s);
        if (!nieuw) {
            EcoUtil.zeg(p, "vadsrijk.zone10rijdieren.al");
        }
        return nieuw;
    }

    /** Gives the B look (it waits in the wardrobe when you don't own the mount yet). True when it was new. */
    public static boolean geefB(ServerPlayer p, RijdierSoort s) {
        return Aankleden.geef(p, "vacht:" + s.id() + ":" + B.get(s));
    }

    public static boolean heeftB(ServerPlayer p, RijdierSoort s) {
        Variant v = Uiterlijk.van(s, As.VACHT, B.get(s));
        return v != null && Aankleden.heeft(p, v);
    }

    /**
     * Lends a Mijnlorre (level 1, the A look, no riding xp) and seats the player on it: the free verzetslorrie of the lorrie line, or Knarretje
     * for the quest ride. Only in the Vadsrijk (a mount lives nowhere else); a mount you sit on hops home first. Null = not here.
     */
    @Nullable
    public static RijdierEntity leen(ServerPlayer p, String wie) {
        if (!Vadsrijk.in(p) && !TEST_OVERAL) {
            EcoUtil.zeg(p, "vadsrijk.zone10rijdieren.leen.niet");
            return null;
        }
        if (p.getVehicle() instanceof RijdierEntity oud) {
            Rijdieren.poef(oud);
        }
        p.stopRiding();
        ServerLevel sl = p.level();
        RijdierEntity r = EcoSpul.type(RijdierSoort.MIJNLORRE).create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (r == null) {
            return null;
        }
        r.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        r.zetLeen(p.getUUID());
        r.zetUiterlijk("");
        sl.addFreshEntity(r);
        p.startRiding(r);
        sl.sendParticles(ParticleTypes.CLOUD, r.getX(), r.getY() + 0.5, r.getZ(), 12, 0.6, 0.3, 0.6, 0.03);
        EcoUtil.geluid(p, SoundEvents.MINECART_INSIDE, 0.5f, 1.4f);
        EcoUtil.zeg(p, "vadsrijk.zone10rijdieren.leen." + (KNARRETJE.equals(wie) ? KNARRETJE : VERZETSLORRIE));
        return r;
    }

    /** (tests) lend outside the Vadsrijk too. */
    static boolean TEST_OVERAL;

    /** No climbing here (KLIMT): around De Grote Pers, its raid entrance, the Duimtuintje and the quay (anchors from Z10WereldPlekken). */
    public static boolean klimVerbod(double x, double y, double z) {
        if (!nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone10(x, z)) {
            return false;
        }
        for (Object[] k : KLIM_NIET) {
            BlockPos b = Z10WereldPlekken.plek((String) k[0]);
            double r = ((Number) k[1]).doubleValue();
            if (b != null && (b.getX() + 0.5 - x) * (b.getX() + 0.5 - x) + (b.getZ() + 0.5 - z) * (b.getZ() + 0.5 - z) <= r * r) {
                return true;
            }
        }
        Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x, y, z);
        return g != null && KLIM_NIET_GEBIED.contains(g.id());
    }

    // ---- per player, every second ---------------------------------------------------------------------------------------------------

    /** The lorrie line ride in progress: furthest hall reached in order (1, 2, 3) and the blocks driven on rails. */
    static final class Rit {
        int fase;
        double rail;
        double x = Double.NaN, z;
    }

    static final Map<UUID, Rit> LIJN = new ConcurrentHashMap<>();

    private static void tik(ServerPlayer p) {
        if (p.tickCount % 20 != 11) {
            return;
        }
        RijdierEntity r = p.getVehicle() instanceof RijdierEntity x && SOORTEN.contains(x.soort()) && x.eigenaar() != null ? x : null;
        if (r != null && !r.geleend()) {
            Tips.toon(p, "vadsrijk.zone10rijdieren.tip." + r.soort().id());   // (once per player: what this mount is good at)
        }
        if (r != null && r.soort() == RijdierSoort.MIJNLORRE) {
            lijn(p, r);
        } else {
            LIJN.remove(p.getUUID());
        }
        if (p.tickCount % 100 == 11) {
            uitkijk(p);
        }
    }

    /** B of the Rotsbok: every lookout of the zone (SPELEN10 7). True when it was given now. */
    static boolean uitkijk(ServerPlayer p) {
        return !heeftB(p, RijdierSoort.ROTSBOK) && alleUitkijk(p) && geefB(p, RijdierSoort.ROTSBOK);
    }

    /** Seen every lookout of zone 10 ({@code SpelerData.gezien "vr_w_uitkijk_<id>"}, as zone 9 does)? */
    public static boolean alleUitkijk(ServerPlayer p) {
        var gezien = Spelers.data(p).gezien;
        for (String u : Z10Ids.UITKIJK) {
            if (!gezien.contains("vr_w_uitkijk_" + u)) {
                return false;
            }
        }
        return true;
    }

    /** The lorrie line (BOUWPLAN10 B6): hall 1 (Onderdak, the poortmond), then hall 2 (De Glimgrot), then hall 3 (Dieptal), on rails. */
    static void lijn(ServerPlayer p, RijdierEntity r) {
        Rit rit = LIJN.computeIfAbsent(p.getUUID(), k -> new Rit());
        if (stap(rit, Z10WereldPlekken.hal(r.getX(), r.getY(), r.getZ()), r.opRail(), r.getX(), r.getZ())) {
            EcoUtil.zeg(p, "vadsrijk.zone10rijdieren.lorrielijn");
            NpcApi.meld(p, Z10Ids.MELD, "lorrielijn");
        }
    }

    /** One second of a lorrie ride (pure: the tests): the hall it is in, on a rail or not, where. True = the line is done (once per ride). */
    static boolean stap(Rit rit, int hal, boolean opRail, double x, double z) {
        if (!Double.isNaN(rit.x) && opRail) {
            rit.rail += Math.min(30, Math.hypot(x - rit.x, z - rit.z));   // (a teleport is no ride)
        }
        rit.x = x;
        rit.z = z;
        if (hal == 1 && rit.fase <= 1) {
            rit.fase = 1;
            rit.rail = 0;   // (the ride starts when you leave hall 1)
        } else if (hal == 2 && rit.fase == 1) {
            rit.fase = 2;
        } else if (hal == 3 && rit.fase == 2) {
            rit.fase = 3;
            return rit.rail >= LIJN_RAIL;
        }
        return false;
    }
}
