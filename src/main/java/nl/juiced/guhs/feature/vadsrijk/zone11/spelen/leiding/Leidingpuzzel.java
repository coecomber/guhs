package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.leiding;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Potje;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Spelen;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;

/**
 * Zone 11, De Leidingpuzzel (SPELEN11 8.2; hq06 at Pompstation Zuid, r2_4 at all three stations, always to play): a panel of 5 x 5 to 7 x 7
 * pipe pieces on the wall of a pump station. Right-click a piece (or look at it and click) to turn it a quarter clockwise, left-click the
 * other way, until the water from the tap on the left comes out of the spout on the right; the water you already led shows in the pipes.
 * Every day other puzzles, the same for everyone. The fewer turns, the more stars; no time pressure for one star (ten minutes). In hq06 the
 * first time: a small panel where three pieces stand wrong. Together: one big panel, everyone turns his own strip; the water only runs when
 * all strips fit. Solved: the garden of that station gets water (per player: {@code Z11Stand} switch {@code zone11_moestuin_<n>}).
 */
public final class Leidingpuzzel extends Z11Potje {
    public static final int MAX = 4, DUUR = 20 * 600, NA = 60;
    /** Piece spacing and size on the wall (blocks), the bottom row's height above the floor. */
    public static final double T = 0.62, BODEM = 0.85, MUUR = 0.42;
    /** Degrees of roll per quarter turn clockwise as the player sees it (SpelProp: ZP after the yaw turns clockwise seen from the front). */
    public static final float ROL = 90f;
    /** The garden per station (Z11Stand switch). */
    public static final Map<String, Integer> MOESTUIN = Map.of("zuid", 1, "oost", 2, "noord", 3);
    public static final String HQ06 = "zone11_hq06_pluismolen", R2_4 = "zone11_r2_4_leidingen";

    private Leidingnet net;
    private SpelProp[] stukken = new SpelProp[0];
    private boolean[] natNu = new boolean[0];
    private SpelProp bron, tuit;
    private Vec3 o = Vec3.ZERO, f = new Vec3(0, 0, 1), rechts = new Vec3(1, 0, 0);
    private float yaw;
    private int draaien, opgelostOp = -1, klok;
    private final Map<UUID, Integer> laatsteKlik = new HashMap<>();

    Leidingpuzzel(SpelSoort soort, ServerLevel level, long seed, String station) {
        super(soort, level, seed, station);
    }

    public static SpelSoort soort(String station) {
        String s = Z11SpelPlek.STATIONS.contains(station) ? station : "zuid";
        return new SpelSoort(VOOR + "leidingpuzzel", (so, l, seed) -> new Leidingpuzzel(so, l, seed, s), MAX, () -> sta(s), 20, () -> sta(s),
                new int[] {1, 2, 3}, false, 20, 3, 0);
    }

    /** Where you stand: three blocks in front of the panel. */
    static Vec3 sta(String station) {
        return Z11Spelen.waar("leidingpuzzel", station);
    }

    /** The panel size: 5, 6, 7 by station, 7 together. */
    public static int maat(String station, int spelers) {
        return spelers > 1 ? 7 : switch (station) {
            case "oost" -> 6;
            case "noord" -> 7;
            default -> 5;
        };
    }

    public static long dagSeed(String station, int n) {
        return Z11SpelData.dag() * 1009L + station.hashCode() * 31L + n;
    }

    @Override
    protected void klaarzetten() {
        o = Z11Spelen.waar("leidingpuzzel", plek);
        Direction d = Z11SpelPlek.richting(level, o, "zone11_leidingpaneel_" + plek, Direction.SOUTH);
        f = new Vec3(d.getStepX(), 0, d.getStepZ());
        rechts = new Vec3(f.z, 0, -f.x);
        yaw = Z11Potje.yaw(Vec3.ZERO, f);
        int spelers = deelnemers().size();
        boolean eerste = plek.equals("zuid") && spelers == 1 && deelnemers().stream().anyMatch(x -> {
            ServerPlayer p = speler(x);
            return p != null && Questlog.actief(p, HQ06);
        });
        int n = eerste ? 5 : maat(plek, spelers);
        net = Leidingnet.maak(n, dagSeed(plek, n) + (eerste ? 7 : 0), eerste ? 3 : 0);
        stukken = new SpelProp[n * n];
        natNu = net.nat();
        for (int i = 0; i < n * n; i++) {
            stukken[i] = prop(plekVan(i / n, i % n), yaw, "vr_zone11_spel_buis_" + net.stuk[i].id(), tex(i, natNu[i]), (float) T);
            if (stukken[i] != null) {
                stukken[i].naam = "t" + i;
                stukken[i].rol(net.draai[i] * ROL);
            }
        }
        bron = prop(plekVan(net.bron, -1), yaw, "vr_zone11_spel_buis_eind", "buis_eind_nat_0", (float) T);
        tuit = prop(plekVan(net.doel, n), yaw, "vr_zone11_spel_buis_eind", "buis_eind_droog_0", (float) T);
        if (bron != null) {
            bron.rol(ROL);       // (open to the right, into the panel)
            bron.naam = "bron";
        }
        if (tuit != null) {
            tuit.rol(3 * ROL);   // (open to the left)
            tuit.naam = "tuit";
        }
    }

    /** The middle of piece (r, c) on the wall (c may be -1 / n: the tap and the spout). */
    Vec3 plekVan(int r, int c) {
        int n = net.n;
        double x = (c - (n - 1) / 2.0) * T, y = BODEM + (n - 1 - r) * T + T / 2;
        return o.add(rechts.scale(x)).add(0, y, 0).subtract(f.scale(MUUR));
    }

    String tex(int i, boolean nat) {
        return "buis_" + net.stuk[i].id() + "_" + (nat ? "nat" : "droog") + "_" + (eigenaar(i) + 1);
    }

    /** Who turns piece i together (-1 alone): vertical strips. */
    public int eigenaar(int i) {
        int spelers = deelnemers().size();
        return spelers <= 1 ? -1 : (i % net.n) * spelers / net.n;
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        int n = deelnemers().size();
        Vec3 v = o.add(f.scale(3.2)).add(rechts.scale((d.baan - (n - 1) / 2.0) * 1.3));
        naar(d, p, v, Z11Potje.yaw(Vec3.ZERO, f.scale(-1)), 12);
        p.sendSystemMessage(tekst(n > 1 ? "leiding.uitleg.samen" : "leiding.uitleg").withStyle(ChatFormatting.YELLOW));
        return true;
    }

    @Override
    protected int duur() {
        return DUUR;
    }

    @Override
    protected void tik(int t) {
        klok++;
        if (opgelostOp >= 0) {
            if (t % 4 == 0) {
                stroom();
            }
            if (klok - opgelostOp >= NA) {
                allesAf();
            }
            return;
        }
        if (t % 30 == 0) {
            stroom();
        }
    }

    /** A few drops along the wet pipes (only for the players). */
    private void stroom() {
        boolean[] nat = net.nat();
        for (int i = 0; i < nat.length; i++) {
            if (nat[i] && (i * 7 + klok) % 5 == 0) {
                Vec3 v = plekVan(i / net.n, i % net.n).add(f.scale(0.1));
                elk((d, p) -> vonk(p, ParticleTypes.SPLASH, v, 2, 0.12, 0.02));
            }
        }
        if (opgelostOp >= 0) {
            Vec3 v = plekVan(net.doel, net.n).add(rechts.scale(0.3));
            elk((d, p) -> vonk(p, ParticleTypes.FALLING_WATER, v, 4, 0.1, 0));
        }
    }

    // ---- clicking ----------------------------------------------------------------------------------------------------------------------

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        int i = gekeken(p);
        if (i >= 0 && eenKlik(d)) {
            draai(d, i, knop == 0 ? -1 : 1);
        }
    }

    /** One turn, not two from one click: the click and the entity hit come in the same tick. */
    private boolean eenKlik(Deelnemer d) {
        Integer vorige = laatsteKlik.put(d.id, klok);
        return vorige == null || vorige != klok;
    }

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        int i = gekeken(p);
        if (i < 0 && ding.naam.startsWith("t")) {
            i = Integer.parseInt(ding.naam.substring(1));
        }
        if (i >= 0 && eenKlik(d)) {
            draai(d, i, 1);
        }
    }

    /** The piece this player looks at (the ray on the wall), or -1. */
    public int gekeken(ServerPlayer p) {
        if (net == null) {
            return -1;
        }
        Vec3 oog = p.getEyePosition(), kijk = p.getLookAngle();
        Vec3 vlak = o.subtract(f.scale(MUUR));
        double noem = kijk.dot(f);
        if (noem > -1e-3) {
            return -1;
        }
        double s = vlak.subtract(oog).dot(f) / noem;
        if (s < 0 || s > 9) {
            return -1;
        }
        Vec3 raak = oog.add(kijk.scale(s));
        int n = net.n;
        double x = raak.subtract(o).dot(rechts) / T + (n - 1) / 2.0, y = (raak.y - o.y - BODEM) / T;
        int c = (int) Math.round(x), r = n - 1 - (int) Math.floor(y);
        if (c < 0 || c >= n || r < 0 || r >= n || Math.abs(x - c) > 0.5) {
            return -1;
        }
        return net.index(r, c);
    }

    /** Turns piece i (1 clockwise, -1 the other way) for this player (tests call it too). */
    public void draai(Deelnemer d, int i, int richting) {
        if (net == null || opgelostOp >= 0 || i < 0 || i >= net.stuk.length) {
            return;
        }
        int eig = eigenaar(i);
        if (eig >= 0 && eig != d.baan) {
            balk(d, tekst("leiding.nietjouw").withStyle(ChatFormatting.GRAY));
            return;
        }
        d.invoer = true;
        net.draaiStuk(i, richting);
        draaien++;
        if (stukken[i] != null) {
            stukken[i].rol(net.draai[i] * ROL);
        }
        elk((x, p) -> geluid(p, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5f, 1.4f + 0.1f * richting));
        hulp();
        verf();
        if (net.opgelost()) {
            opgelost();
        }
    }

    /** Somebody of the gordel helps when a quest waits and it takes very long: every 8 turns past 3x the needed, one piece set right. */
    private void hulp() {
        int grens = 3 * net.minimaal + 12;
        if (draaien < grens || (draaien - grens) % 8 != 0) {
            return;
        }
        boolean vraagt = verhaal || actief().stream().anyMatch(x -> {
            ServerPlayer p = speler(x);
            return p != null && vraagtSter(p, spel());
        });
        if (!vraagt) {
            return;
        }
        List<int[]> l = net.oplossing();
        if (l.isEmpty()) {
            return;
        }
        int i = l.get(0)[0];
        while (!l.isEmpty() && l.get(0)[0] == i) {
            net.draaiStuk(i, l.remove(0)[1]);
        }
        if (stukken[i] != null) {
            stukken[i].rol(net.draai[i] * ROL);
        }
        elk((x, p) -> balk(x, tekst("leiding.hulp").withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    /** The wet pieces blue, the dry ones dry. */
    private void verf() {
        boolean[] nat = net.nat();
        for (int i = 0; i < nat.length; i++) {
            if (nat[i] != natNu[i]) {
                textuur(stukken[i], tex(i, nat[i]));
            }
        }
        natNu = nat;
    }

    private void opgelost() {
        opgelostOp = klok;
        int st = draaien <= net.minimaal + 2 ? 3 : draaien <= 2 * net.minimaal + 4 ? 2 : 1;
        for (Deelnemer x : deelnemers()) {
            x.score = st;
        }
        textuur(tuit, "buis_eind_nat_0");
        elk((x, p) -> {
            balk(x, tekst("leiding.klotst").withStyle(ChatFormatting.AQUA));
            geluid(p, SoundEvents.BUCKET_EMPTY, 1f, 0.9f);
            geluid(p, SoundEvents.PLAYER_SPLASH, 0.6f, 1.2f);
        });
    }

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        if (net == null) {
            return;
        }
        regel(tag, tekst("leiding.hud", draaien, net.minimaal).withStyle(ChatFormatting.WHITE));
        int e = deelnemers().size() > 1 ? d.baan : -1;
        if (e >= 0) {
            regel(tag, tekst("leiding.hud.jouw", e + 1).withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    protected Component uitslag(Deelnemer d) {
        return tekst("leiding.uitslag", draaien, net == null ? 0 : net.minimaal);
    }

    @Override
    protected void verhaal(Deelnemer d, ServerPlayer p, int sterren) {
        if (sterren <= 0) {
            return;
        }
        Integer tuin = MOESTUIN.get(plek);
        if (tuin != null) {
            Z11Stand.zetSchakelaar(p, "zone11_moestuin_" + tuin, true);
        }
        // hq06 wants one, r2_4 three different stations: while r2_4 runs a station counts once for it
        if (!Questlog.actief(p, R2_4) || Z11SpelData.telVoorQuest(p, R2_4, plek)) {
            NpcApi.meld(p, Z11Ids.MELD, "leidingpuzzel");
        }
        p.sendSystemMessage(tekst("leiding.tuin." + plek).withStyle(ChatFormatting.GREEN));
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    public Leidingnet net() {
        return net;
    }

    public int draaien() {
        return draaien;
    }

    public boolean opgelostNu() {
        return opgelostOp >= 0;
    }

    public Vec3 stuk(int i) {
        return plekVan(i / net.n, i % net.n);
    }

    public Vec3 voorkant() {
        return f;
    }
}
