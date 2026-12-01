package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import nl.juiced.guhs.feature.vadsrijk.karakter.Karakter;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;

/**
 * The giant chess board of Guhland (squares of 4 x 4 blocks, a1 = south-west). Click the little table: today's puzzle, the next new one, or an old
 * one; then click a piece and click where it goes (white moves, mate in one or two, nobody is ever taken: "wie op je vakje komt, krijgt een hand").
 * Only the pieces of the puzzle stand on the board and only for you and the party members you play with; everything else is free ground, so other
 * players can do another puzzle on the same board. Three wrong moves: Remise shows the piece; six: where it goes.
 */
public final class Schaak {
    public static final int VAK = 4;
    /** Further than this from the middle of the board: the pieces go to sleep. */
    public static final double BIJ = 56;
    private static final int GEEL = 0xFFE27A, ROZE = 0xFF8AC8, GROEN = 0x8CE070;
    private static final List<Sessie> SESSIES = new ArrayList<>();
    private static final Map<UUID, Sessie> VAN = new ConcurrentHashMap<>();
    /** (tests) the south-west block of square a1, y = feet. */
    @Nullable
    public static BlockPos testHoek;

    private Schaak() {
    }

    /** One board with its players. */
    static final class Sessie {
        final ServerLevel level;
        final Puzzel puzzel;
        final Set<UUID> spelers = new LinkedHashSet<>();
        final List<Z9Ding> stukken = new ArrayList<>();
        final List<Z9Ding> vlakken = new ArrayList<>();
        char[] bord;
        /** 0 = white's first move, 1 = black thinks, 2 = white's second move, 3 = solved. */
        int fase, fouten, kies = -1;
        private int tik, totaal;
        @Nullable
        private Schaakregels.Zet loopt;
        @Nullable
        private Z9Ding loper;

        Sessie(ServerLevel level, Puzzel p) {
            this.level = level;
            this.puzzel = p;
            this.bord = p.bord();
        }

        List<ServerPlayer> wie() {
            List<ServerPlayer> l = new ArrayList<>();
            for (UUID u : spelers) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
                if (p != null) {
                    l.add(p);
                }
            }
            return l;
        }

        /** Puts the pieces down (again: a new player must see them too). */
        void teken() {
            ruim();
            for (int v = 0; v < 64; v++) {
                if (bord[v] != 0) {
                    stuk(v, bord[v]);
                }
            }
            merk();
        }

        private void stuk(int v, char c) {
            Z9Ding d = Z9Ding.maak(level, Z9Ding.Soort.STUK, c, midden(v), Schaakregels.wit(c) ? 180 : 0, p -> spelers.contains(p.getUUID()));
            if (d != null) {
                d.leven = Integer.MAX_VALUE;
                d.opKlik = (p, x) -> klik(p, vakVan(x.position()));
                stukken.add(d);
            }
        }

        @Nullable
        private Z9Ding stukOp(int v) {
            Vec3 m = midden(v);
            for (Z9Ding d : stukken) {
                if (!d.isRemoved() && d.position().distanceToSqr(m) < 1) {
                    return d;
                }
            }
            return null;
        }

        /** The marks on the squares: the chosen piece, the hints. */
        void merk() {
            vlakken.forEach(net.minecraft.world.entity.Entity::discard);
            vlakken.clear();
            if (fase == 1 || fase == 3 || loopt != null) {
                return;
            }
            Schaakregels.Zet goed = Schaakregels.Zet.van(fase == 2 ? puzzel.mat() : puzzel.zet());
            if (kies >= 0) {
                vlak(kies, ROZE);
            }
            if (fouten >= 3 && kies != goed.van()) {
                vlak(goed.van(), GEEL);
            }
            if (fouten >= 6) {
                vlak(goed.naar(), GROEN);
            }
        }

        private void vlak(int v, int kleur) {
            Z9Ding d = Z9Ding.maak(level, Z9Ding.Soort.VLAK, kleur, midden(v).add(0, 0.03, 0), 0, p -> spelers.contains(p.getUUID()));
            if (d != null) {
                d.leven = Integer.MAX_VALUE;
                vlakken.add(d);
            }
        }

        void ruim() {
            stukken.forEach(net.minecraft.world.entity.Entity::discard);
            vlakken.forEach(net.minecraft.world.entity.Entity::discard);
            stukken.clear();
            vlakken.clear();
            loper = null;
        }

        private void zetNu(Schaakregels.Zet z) {
            loper = stukOp(z.van());
            Z9Ding ander = stukOp(z.naar());
            if (ander != null) {                    // (shakes hands and goes to lie down beside the board)
                ander.discard();
                stukken.remove(ander);
            }
            bord = Schaakregels.doe(bord, z);
            kies = -1;
            fouten = 0;
            loopt = z;
            tik = 0;
            merk();
        }

        /** True = over. */
        boolean stap() {
            tik++;
            totaal++;
            for (ServerPlayer p : wie()) {
                if (p.level() != level || p.position().distanceToSqr(midden()) > BIJ * BIJ) {
                    verlaat(p, true);
                }
            }
            if (spelers.isEmpty() || totaal > 20 * 60 * 30) {
                return true;
            }
            if (loopt != null) {
                if (loper != null && !loper.isRemoved()) {
                    double f = Math.min(1, tik / 14.0);
                    loper.zet(midden(loopt.van()).lerp(midden(loopt.naar()), f).add(0, Math.sin(f * Math.PI) * 0.9, 0));
                }
                if (tik >= 14) {
                    aangekomen();
                }
                return false;
            }
            if (fase == 1 && tik >= 24) {
                for (ServerPlayer p : wie()) {
                    Z9Taak.balk(p, "schaak.zwart", puzzel.antwoord().substring(2));
                }
                zetNu(Schaakregels.Zet.van(puzzel.antwoord()));
            }
            return fase == 3 && tik > 20 * 8;
        }

        private void aangekomen() {
            Schaakregels.Zet z = loopt;
            char c = bord[z.naar()];
            loopt = null;
            if (loper != null && loper.kleur() != c) {       // (Pietje is on the other side)
                loper.kleur(c);
                for (ServerPlayer p : wie()) {
                    Z9Taak.vonk(p, ParticleTypes.HAPPY_VILLAGER, midden(z.naar()).add(0, 2, 0), 20, 0.8, 0.1);
                }
            }
            loper = null;
            tik = 0;
            for (ServerPlayer p : wie()) {
                Z9Taak.geluid(p, SoundEvents.WOOD_PLACE, 0.8f, 0.7f);
            }
            if (fase == 0 && puzzel.n() == 2) {
                fase = 1;
            } else if (fase == 1) {
                fase = 2;
                for (ServerPlayer p : wie()) {
                    Z9Taak.balk(p, "schaak.nog_een");
                }
            } else {
                fase = 3;
                opgelost();
            }
        }

        private void opgelost() {
            merk();
            for (ServerPlayer p : wie()) {
                boolean eerste = !Schaak.opgelost(p, puzzel.nr());
                zetOpgelost(p, puzzel.nr());
                Z9Taak.zeg(p, "schaak.opgelost." + Math.floorMod(puzzel.nr() + Z9Dag.dag(), 5));
                Z9Taak.zeg(p, eerste ? "schaak.nieuw" : "schaak.alweer", aantalOpgelost(p), Puzzel.aantal());
                Z9Taak.geluid(p, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
                for (Z9Ding d : stukken) {
                    Z9Taak.vonk(p, ParticleTypes.HEART, d.position().add(0, 3.2, 0), 2, 0.4, 0);
                }
                if (puzzel.nr() == vandaag()) {
                    Z9Dag.zetGedaan(p, "schaak");
                }
                Z9Dag.gespeeld(p, "schaak");
                NpcApi.meld(p, Z9Ids.MELD_SPEL, "schaak:opgelost");
            }
        }

        void verlaat(ServerPlayer p, boolean zeg) {
            spelers.remove(p.getUUID());
            VAN.remove(p.getUUID(), this);
            if (zeg) {
                Z9Taak.balk(p, "schaak.weg");
            }
        }

        /** A click on a square. */
        void klik(ServerPlayer p, int v) {
            if (v < 0 || fase == 1 || fase == 3 || loopt != null || !spelers.contains(p.getUUID())) {
                return;
            }
            char c = bord[v];
            if (c != 0 && Schaakregels.wit(c)) {
                kies = kies == v ? -1 : v;
                merk();
                Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.6f, 1.4f);
                if (kies >= 0) {
                    Z9Taak.balk(p, "schaak.kies", naam(c));
                }
                return;
            }
            if (kies < 0) {
                Z9Taak.balk(p, c == 0 ? "schaak.eerst" : "schaak.zwart_slaapt");
                return;
            }
            Schaakregels.Zet z = new Schaakregels.Zet(kies, v);
            if (!Schaakregels.zetten(bord, true).contains(z)) {
                Z9Taak.balk(p, "schaak.zo_niet", naam(bord[kies]));
                Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_BASS, 0.6f, 0.8f);
                return;
            }
            boolean goed = fase == 0 ? z.equals(Schaakregels.Zet.van(puzzel.zet())) : Schaakregels.mat(Schaakregels.doe(bord, z), false);
            if (!goed) {
                fouten++;
                merk();
                for (ServerPlayer x : wie()) {
                    Z9Taak.geluid(x, SoundEvents.VILLAGER_NO, 0.6f, 1.1f);
                    Z9Taak.balk(x, fouten == 3 ? "schaak.hint" : fouten == 6 ? "schaak.hint2" : c != 0 ? "schaak.hand" : "schaak.mis." + fouten % 4);
                }
                return;
            }
            zetNu(z);
        }
    }

    // ---- the board -----------------------------------------------------------------------------------------------------------------------------

    /** The south-west block of square a1 (x smallest, z LARGEST), y = feet. */
    static BlockPos hoek() {
        if (testHoek != null) {
            return testHoek;
        }
        BlockPos a1 = BlockPos.containing(Z9Plek.nodig("z9_11_a1"));   // (cells x-1..x+2, z-2..z+1)
        return a1.offset(-1, 0, 1);
    }

    /** The middle of a square, at the feet. */
    static Vec3 midden(int v) {
        BlockPos h = hoek();
        return new Vec3(h.getX() + v % 8 * VAK + VAK / 2.0, h.getY(), h.getZ() + 1 - v / 8 * VAK - VAK / 2.0);
    }

    static Vec3 midden() {
        BlockPos h = hoek();
        return new Vec3(h.getX() + 4 * VAK, h.getY(), h.getZ() + 1 - 4 * VAK);
    }

    /** The square at this place, or -1. */
    static int vakVan(Vec3 v) {
        BlockPos h = hoek();
        int x = Math.floorDiv((int) Math.floor(v.x) - h.getX(), VAK), y = Math.floorDiv(h.getZ() - (int) Math.floor(v.z), VAK);
        return x < 0 || x > 7 || y < 0 || y > 7 || v.y < h.getY() - 2 || v.y > h.getY() + 4 ? -1 : x + 8 * y;
    }

    static Component naam(char c) {
        return Component.translatable(Z9Taak.K + "stuk." + Character.toLowerCase(c));
    }

    // ---- who plays -------------------------------------------------------------------------------------------------------------------------------

    /** May this player play (Pietje is back)? */
    public static boolean open(ServerPlayer p) {
        return Z9Dag.na(p, "z9_sc1_pion");
    }

    /** Today's puzzle (1..60). */
    public static int vandaag() {
        return 1 + Z9Dag.vandaag("schaak", Puzzel.aantal());
    }

    public static boolean opgelost(ServerPlayer p, int nr) {
        return (Z9Dag.data(p).getLongOr("schaak_" + (nr - 1) / 60, 0) >> (nr - 1) % 60 & 1) != 0;
    }

    static void zetOpgelost(ServerPlayer p, int nr) {
        String k = "schaak_" + (nr - 1) / 60;
        Z9Dag.data(p).putLong(k, Z9Dag.data(p).getLongOr(k, 0) | 1L << (nr - 1) % 60);
    }

    public static int aantalOpgelost(ServerPlayer p) {
        int n = 0;
        for (int i = 1; i <= Puzzel.aantal(); i++) {
            n += opgelost(p, i) ? 1 : 0;
        }
        return n;
    }

    /** The first one this player has not solved (puzzle 1: Pietje), or 0. */
    static int volgende(ServerPlayer p) {
        for (int i = 1; i <= Puzzel.aantal(); i++) {
            if (!opgelost(p, i)) {
                return i;
            }
        }
        return 0;
    }

    @Nullable
    static Sessie sessie(ServerPlayer p) {
        return VAN.get(p.getUUID());
    }

    public static boolean bezig(ServerPlayer p) {
        return VAN.containsKey(p.getUUID());
    }

    /** The puzzle this player is at (0 = none). */
    public static int puzzel(ServerPlayer p) {
        Sessie s = sessie(p);
        return s == null ? 0 : s.puzzel.nr();
    }

    /** The table: what would you like? */
    public static void menu(ServerPlayer p) {
        if (!open(p)) {
            Z9Taak.balk(p, "schaak.nog");
            return;
        }
        int nieuw = volgende(p), dag = vandaag();
        boolean eerst = aantalOpgelost(p) == 0;      // (the story: first Pietje's own puzzle)
        List<String> opties = new ArrayList<>();
        List<Runnable> doe = new ArrayList<>();
        Sessie maat = vanMaat(p);
        if (maat != null) {
            opties.add("schaak.optie.mee");
            doe.add(() -> doeMee(p, maat));
        }
        if (!eerst) {
            opties.add(Z9Dag.vandaagGedaan(p, "schaak") ? "schaak.optie.vandaag_weer" : "schaak.optie.vandaag");
            doe.add(() -> begin(p, dag));
        }
        if (nieuw > 0) {
            opties.add(eerst ? "schaak.optie.eerste" : "schaak.optie.nieuw");
            doe.add(() -> begin(p, nieuw));
        }
        if (!eerst) {
            opties.add("schaak.optie.oud");
            doe.add(() -> blader(p, 1));
        }
        if (bezig(p)) {
            opties.add("schaak.optie.opruimen");
            doe.add(() -> stop(p));
        }
        Z9Vraag.stel(p, Z9Vraag.npc("z9_remise"), Z9Taak.K + "schaak.menu", new Object[] {aantalOpgelost(p), Puzzel.aantal(), dag, nieuw > 0 ? nieuw : dag},
                opties.stream().map(o -> Z9Taak.K + o).toList(), k -> {
                    if (k < doe.size()) {
                        doe.get(k).run();
                    }
                });
    }

    /** Leafing through all puzzles. */
    private static void blader(ServerPlayer p, int nr) {
        int n = Puzzel.aantal();
        Z9Vraag.stel(p, Z9Vraag.npc("z9_remise"), Z9Taak.K + (opgelost(p, nr) ? "schaak.blad.opgelost" : "schaak.blad"), new Object[] {nr, n, Puzzel.van(nr).n()},
                List.of(Z9Taak.K + "schaak.blad.speel", Z9Taak.K + "schaak.blad.verder", Z9Taak.K + "schaak.blad.tien", Z9Taak.K + "schaak.blad.terug"), k -> {
                    switch (k) {
                        case 0 -> begin(p, nr);
                        case 1 -> blader(p, nr % n + 1);
                        case 2 -> blader(p, (nr + 9) % n + 1);
                        default -> blader(p, (nr + n - 2) % n + 1);
                    }
                });
    }

    /** A party member's running board. */
    @Nullable
    private static Sessie vanMaat(ServerPlayer p) {
        for (Sessie s : SESSIES) {
            if (s.fase != 3 && !s.spelers.contains(p.getUUID()) && s.level == p.level()) {
                for (ServerPlayer x : s.wie()) {
                    if (Partijen.zelfdeParty(x, p)) {
                        return s;
                    }
                }
            }
        }
        return null;
    }

    static void doeMee(ServerPlayer p, Sessie s) {
        stop(p);
        if (!SESSIES.contains(s) || s.fase == 3) {
            Z9Taak.balk(p, "schaak.klaar_al");
            return;
        }
        s.spelers.add(p.getUUID());
        VAN.put(p.getUUID(), s);
        if (s.loopt == null) {
            s.teken();
        }
        uitleg(p, s.puzzel);
    }

    /** Puts a puzzle on the board for this player. */
    public static boolean begin(ServerPlayer p, int nr) {
        if (!(p.level() instanceof ServerLevel sl) || p.position().distanceToSqr(midden()) > BIJ * BIJ) {
            Z9Taak.balk(p, "schaak.ver");
            return false;
        }
        stop(p);
        Sessie s = new Sessie(sl, Puzzel.van(nr));
        s.spelers.add(p.getUUID());
        VAN.put(p.getUUID(), s);
        SESSIES.add(s);
        s.teken();
        uitleg(p, s.puzzel);
        return true;
    }

    private static void uitleg(ServerPlayer p, Puzzel z) {
        Z9Taak.zeg(p, z.nr() == 1 ? "schaak.begin.pietje" : z.n() == 1 ? "schaak.begin.een" : "schaak.begin.twee", z.nr());
        Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.7f, 1.2f);
    }

    public static void stop(ServerPlayer p) {
        Sessie s = VAN.get(p.getUUID());
        if (s != null) {
            s.verlaat(p, false);
            if (s.spelers.isEmpty()) {
                s.ruim();
                SESSIES.remove(s);
            }
        }
    }

    /** A click on the board by somebody who plays. True = it was for the game. */
    static boolean klikVak(ServerPlayer p, Vec3 waar) {
        Sessie s = sessie(p);
        int v = s == null ? -1 : vakVan(waar);
        if (v < 0) {
            return false;
        }
        s.klik(p, v);
        return true;
    }

    // ---- hooks -----------------------------------------------------------------------------------------------------------------------------------

    public static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.SCHAAKBORD, (p, pos, st) -> menu(p));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p && bezig(p)
                    && !(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof SpelBlok)
                    && klikVak(p, Vec3.atBottomCenterOf(e.getPos()).add(0, 1, 0))) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        Haken.FLAUW.add(Schaak::stop);
        Haken.BINNEN.add((p, in) -> {
            if (!in) {
                stop(p);
            }
        });
        Karakter.VOOR_WISSEL.add(Schaak::stop);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stop(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stop(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            SESSIES.forEach(Sessie::ruim);
            SESSIES.clear();
            VAN.clear();
        });
    }

    public static void tick(MinecraftServer s) {
        for (Sessie x : new ArrayList<>(SESSIES)) {
            if (x.level.getServer() == s && x.stap()) {
                x.ruim();
                x.spelers.forEach(u -> VAN.remove(u, x));
                SESSIES.remove(x);
            }
        }
    }
}
