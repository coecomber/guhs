package nl.juiced.guhs.feature.vadsrijk.zone11.rijdieren;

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
import nl.juiced.guhs.feature.vadsrijk.economie.EcoSpul;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Bron;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Variant;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 "Het Keizerrijk", slice rijden: the three mounts on the shared mount system (one enum line each in {@link RijdierSoort}), each with
 * an A model and a B model (a coat with its own model, like zones 8 and 10; SPELEN11 4):
 * <ul>
 *   <li><b>De Ploegos</b> (Boer Voor, {@code zone11_rq_ploegos}): TANDEM + STEVIG, 300 %. B "bloesemos" for three stars in De Geefronde;</li>
 *   <li><b>De Pompdraisine</b> (Monteur Spaak, {@code zone11_rq_draisine}, after hq08): slow on the ground, the fastest of all on the draisine
 *       net ({@link Z11Draisines}, {@link DraisineWagen}), TANDEM (+10 % on the pipe). B "bloeidraisine" for three stars in De Leidingpuzzel;</li>
 *   <li><b>De Formulierenvlieger</b> (Knipsel, {@code zone11_rq_vlieger}, after hq10): ZWEEFT, glides far. B "kindertekeningvlieger" for
 *       three stars in Posterplakken. A jump off De Omroeptoren that glides {@link #SPRONG_VER} blocks = meld {@code zone11:vliegersprong}.</li>
 * </ul>
 * Plus Vahoegje's wing rule ({@link Vleugels}). <b>String contract</b> (Z11_IDS 7): the quest action / NPC role {@code zone11_rijdier:<id>}:
 * {@code ploegos|pompdraisine|formulierenvlieger} = the mount, {@code bloesemos|bloeidraisine|kindertekeningvlieger} = its B look,
 * {@code verzetsdraisine} = a lent Pompdraisine where you stand, {@code proefvlieger} = a lent Formulierenvlieger (the quest jump before it is
 * yours); {@code zone11_draisine:<kamp|buis|baan>} = a free draisine on the net. Meld {@code zone11spel:<spel>:ster3} also gives B.
 * Dev command: {@code /guhs vadsrijk zone11rijden}.
 */
public final class Z11Rijdieren {
    public static final String K = "vadsrijk.zone11rijden.";
    public static final List<RijdierSoort> SOORTEN = List.of(RijdierSoort.PLOEGOS, RijdierSoort.POMPDRAISINE, RijdierSoort.FORMULIERENVLIEGER);
    /** The B model (a coat id) per mount (Z11Ids.RIJDIEREN_B). */
    public static final Map<RijdierSoort, String> B = Map.of(RijdierSoort.PLOEGOS, "bloesemos", RijdierSoort.POMPDRAISINE, "bloeidraisine",
            RijdierSoort.FORMULIERENVLIEGER, "kindertekeningvlieger");
    /** The game whose three stars give B. */
    public static final Map<RijdierSoort, String> SPEL = Map.of(RijdierSoort.PLOEGOS, "geefronde", RijdierSoort.POMPDRAISINE, "leidingpuzzel",
            RijdierSoort.FORMULIERENVLIEGER, "posterplakken");
    static final Map<RijdierSoort, Object[][]> VACHTEN = new LinkedHashMap<>();
    public static final String VERZETSDRAISINE = "verzetsdraisine", PROEFVLIEGER = "proefvlieger";
    /** The kite jump: start within {@link #SPRONG_TOP} blocks (flat) of the top of De Omroeptoren, glide at least this far. */
    public static final double SPRONG_VER = 40, SPRONG_TOP = 14;
    private static boolean klaar;

    static {
        VACHTEN.put(RijdierSoort.PLOEGOS, new Object[][] {{Uiterlijk.NATUREL, 0xFF96643F, Bron.START}, {"bloesemos", 0xFFF8F6F2, Bron.api("zone11_geefronde")}});
        VACHTEN.put(RijdierSoort.POMPDRAISINE, new Object[][] {{Uiterlijk.NATUREL, 0xFFAA784C, Bron.START}, {"bloeidraisine", 0xFFC87A50, Bron.api("zone11_leidingpuzzel")}});
        VACHTEN.put(RijdierSoort.FORMULIERENVLIEGER, new Object[][] {{Uiterlijk.NATUREL, 0xFFC8C6C4, Bron.START},
                {"kindertekeningvlieger", 0xFFFFC8C8, Bron.api("zone11_posterplakken")}});
    }

    private Z11Rijdieren() {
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
            Aankleden.SOORT_BRON.put(s, Bron.api("zone11_" + s.id()));   // text: vadsrijk.rijdier.bron.api.zone11_<id>
        }
        // seats {height, z} from g_rij11.py (renders-keizerrijk/_bron/wezens): y / 16 + 0.04, z = -z / 16
        for (RijdierSoort s : SOORTEN) {
            double[] z = ZIT.get(s);
            Uiterlijk.eigenModel(s, "", z[0], z[1]);
            Uiterlijk.eigenModel(s, B.get(s), z[0], z[1]);
        }
        RijdierEntity.ZIT2.put(RijdierSoort.PLOEGOS, new double[] {2.08, -0.90});   // (the second saddle, over the hips)
        RijdierEntity.ZIT2.put(RijdierSoort.POMPDRAISINE, new double[] {0.99, -0.475});   // (the back bench)
    }

    /** The seat {height, z} per mount (the first saddle / the front bench / the kite's cross bar). */
    static final Map<RijdierSoort, double[]> ZIT = Map.of(RijdierSoort.PLOEGOS, new double[] {2.08, 0.16},
            RijdierSoort.POMPDRAISINE, new double[] {0.99, 0.475}, RijdierSoort.FORMULIERENVLIEGER, new double[] {0.915, 0.125});

    /** A zone-11 mount by id ("ploegos", ...), null for anything else. */
    @Nullable
    public static RijdierSoort soort(String id) {
        RijdierSoort s = RijdierSoort.van(id);
        return s != null && SOORTEN.contains(s) ? s : null;
    }

    /** The zone-11 mount whose B look this is ("bloesemos" -> PLOEGOS), null for anything else. */
    @Nullable
    public static RijdierSoort vanB(String b) {
        for (Map.Entry<RijdierSoort, String> e : B.entrySet()) {
            if (e.getValue().equals(b)) {
                return e.getKey();
            }
        }
        return null;
    }

    /** The quest action / NPC role {@code zone11_rijdier:<id>} (see the class javadoc). Unknown: a warning, nothing else. */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(Locale.ROOT);
        RijdierSoort s = soort(a), b = vanB(a);
        if (s != null) {
            geef(p, s);
        } else if (b != null) {
            geefB(p, b);
        } else if (a.equals(VERZETSDRAISINE)) {
            leen(p, RijdierSoort.POMPDRAISINE, VERZETSDRAISINE);
        } else if (a.equals(PROEFVLIEGER)) {
            leen(p, RijdierSoort.FORMULIERENVLIEGER, PROEFVLIEGER);
        } else {
            com.mojang.logging.LogUtils.getLogger().warn("zone11_rijdier: unknown mount '{}'", arg);
        }
    }

    /** Gives a zone-11 mount (owned, chosen when you had no active mount). True when it was new. */
    public static boolean geef(ServerPlayer p, RijdierSoort s) {
        boolean nieuw = Rijdieren.geef(p, s);
        if (!nieuw) {
            EcoUtil.zeg(p, K + "al");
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

    /** (by name, for the book) Has p the B look of mount {@code id}? */
    public static boolean heeftB(ServerPlayer p, String id) {
        RijdierSoort s = soort(id);
        return s != null && heeftB(p, s);
    }

    /** (tests) lend outside the Vadsrijk too. */
    static boolean TEST_OVERAL;

    /** Lends a mount where you stand (level 1, the A look, no riding xp, gone when you get off). Null = not here. */
    @Nullable
    public static RijdierEntity leen(ServerPlayer p, RijdierSoort s, String wie) {
        if (!Vadsrijk.in(p) && !TEST_OVERAL) {
            EcoUtil.zeg(p, K + "leen.niet");
            return null;
        }
        if (p.getVehicle() instanceof RijdierEntity oud) {
            Rijdieren.poef(oud);
        }
        p.stopRiding();
        ServerLevel sl = p.level();
        RijdierEntity r = EcoSpul.type(s).create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (r == null) {
            return null;
        }
        r.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        r.zetLeen(p.getUUID());
        r.zetUiterlijk("");
        sl.addFreshEntity(r);
        p.startRiding(r);
        sl.sendParticles(ParticleTypes.CLOUD, r.getX(), r.getY() + 0.5, r.getZ(), 12, 0.6, 0.3, 0.6, 0.03);
        EcoUtil.geluid(p, SoundEvents.WOOD_PLACE, 0.6f, 1.3f);
        EcoUtil.zeg(p, K + "leen." + wie);
        return r;
    }

    // ---- per player ------------------------------------------------------------------------------------------------------------------

    /** The kite jump in progress: where it left the tower top, and whether it landed since. */
    static final class Sprong {
        double x, z;
        boolean bezig;
    }

    static final Map<UUID, Sprong> SPRONG = new ConcurrentHashMap<>();

    /** Every tick per player in the Vadsrijk (the light checks), the heavier ones now and then. */
    static void tik(ServerPlayer p) {
        Vleugels.tik(p);
        if (p.tickCount % 4 == 1) {
            Z11Draisines.tik(p);
        }
        if (p.tickCount % 5 == 2) {
            RijdierEntity r = p.getVehicle() instanceof RijdierEntity x && SOORTEN.contains(x.soort()) && x.eigenaar() != null ? x : null;
            if (r != null && !r.geleend() && r.eigenRuiter() == p) {
                Tips.toon(p, K + "tip." + r.soort().id());   // (once per player: what this mount is good at)
            }
            if (r != null && r.soort() == RijdierSoort.FORMULIERENVLIEGER) {
                sprong(p, r);
            } else {
                SPRONG.remove(p.getUUID());
            }
        }
        if (p.tickCount % Vleugels.ELKE == 37) {
            Vleugels.bereken(p);
        }
    }

    /** The kite jump off De Omroeptoren (rq_vlieger): on the tower top, then a glide of {@link #SPRONG_VER} blocks without landing. */
    static void sprong(ServerPlayer p, RijdierEntity r) {
        Sprong s = SPRONG.computeIfAbsent(p.getUUID(), k -> new Sprong());
        if (stap(s, Z11WereldPlekken.plek("zone11_omroeptop"), r.getX(), r.getY(), r.getZ(), r.onGround())) {
            EcoUtil.zeg(p, K + "vliegersprong");
            NpcApi.meld(p, Z11Ids.MELD, "vliegersprong");
        }
    }

    /** One look at a kite ride (pure: the tests). True = the jump is done now (once per jump). */
    static boolean stap(Sprong s, @Nullable BlockPos top, double x, double y, double z, boolean opGrond) {
        if (top == null) {
            return false;
        }
        boolean opTop = Math.hypot(x - top.getX() - 0.5, z - top.getZ() - 0.5) <= SPRONG_TOP && y >= top.getY() - 6;
        if (opTop) {
            s.x = x;
            s.z = z;
            s.bezig = true;
            return false;
        }
        if (!s.bezig) {
            return false;
        }
        if (opGrond) {
            s.bezig = false;
            return false;
        }
        if (Math.hypot(x - s.x, z - s.z) >= SPRONG_VER) {
            s.bezig = false;
            return true;
        }
        return false;
    }

    /** The games' three stars (slice spelen: {@code zone11spel:<spel>:ster3}). */
    static void meld(ServerPlayer p, String soort, String waarde) {
        if (!Z11Ids.MELD_SPEL.equals(soort) || waarde == null) {
            return;
        }
        for (Map.Entry<RijdierSoort, String> e : SPEL.entrySet()) {
            if (waarde.equals(e.getValue() + ":ster3")) {
                geefB(p, e.getKey());
            }
        }
    }

    static void vergeet(UUID id) {
        SPRONG.remove(id);
        Vleugels.vergeet(id);
    }
}
