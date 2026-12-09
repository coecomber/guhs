package nl.juiced.guhs.feature.vadsrijk.beestjes;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.BlubLook;
import nl.juiced.guhs.feature.vadsrijk.zone10.leven.Z10Leven;
import nl.juiced.guhs.feature.vadsrijk.zone11.leven.Z11Leven;
import nl.juiced.guhs.feature.vadsrijk.zone9.leven.Z9Leven;

/**
 * Ronde 19 "meer leven in het niemandsland": cute peaceful little animals on the mainland OUTSIDE the zone boxes (Het Niemandsland,
 * especially between zone 6 and 7). In the rivers: a mother duck with ducklings, little fish (that jump now and then), frogs on the
 * bank and the otter guh floating on its back; on land: rabbits, butterflies, and wandering herds of wild guhs or Blubs.
 * <p><b>Cheap and bounded.</b> Groups appear only near a player who stands on the surface of the no-man's-land (never in a zone, a
 * cave, a dungeon or a raid pocket: those are zone boxes, the sea or under the ground), at most {@link #PER_SPELER} groups round one
 * player and {@link #MAX} in the whole world, each of 1..5 props ({@link NlBeest}, never saved). A group goes when no player is within
 * {@link #WEG} blocks, or after {@link #LEVEN} ticks once nobody is close (so the river changes a little). The fixed spots of the
 * land slice ({@link NlPlekken}: the fishing jetty, the flower meadow...) always get their own animals when a player comes near.
 * They reuse the mod's own models (guh_eendje, kikkerguh, guh_konijntje, knabbelvlindertje, blubguh) plus three new ones of the
 * wezens generator (visje, otterguh, wilde_guh).
 */
public final class NlBeestjes {
    public static final int MAX = 32, PER_SPELER = 4, ZIEN = 64, WEG = 96, LEVEN = 20 * 60 * 6, AFSTAND = 22;
    static final String W = "vadsrijk/beestjes/";
    /** z9-leven: the models of the book's animals (slice wezens9). */
    static final String VOUWVOGEL = "vadsrijk/zone9/wezens/vouwvogel", WURM = "vadsrijk/zone9/wezens/huisdier_boekenwurmpje";
    /** z10-leven: the models of the mountain's little animals (slice wezens10: its pets, here as wild ones that nobody can click). */
    static final String Z10 = "vadsrijk/zone10/wezens/huisdier_";

    public enum Soort {
        EENDJES(true, 3), VISJES(true, 3), OTTER(true, 1), KIKKERS(false, 2), KONIJNTJES(false, 3), VLINDERS(false, 3), GUHKUDDE(false, 2),
        BLUBKUDDE(false, 1),
        /** z9-leven (Het Opengeslagen Boek only, never picked at random elsewhere): little paper birds, cheese tits, bookworms. */
        VOUWVOGELTJES(false, 0), KAASMEESJES(false, 0), WURMPJES(false, 0),
        /**
         * z10-leven (De Holle Berg only, only at the fixed spots of {@code zone10.leven.Z10Leven}: inside the mountain the ground is found
         * near the spot's own height, not by the height map): bats, glow worms, crystal snails, canaries, salamanders, glowing fish.
         */
        VLEERMUISJES(false, 0), LICHTPITJES(false, 0), KRISTALSLAKJES(false, 0), KANARIES(false, 0), SALAMANDERTJES(false, 0), GLIMVISJES(true, 0);

        /** Lives in the water (the others on land; the frogs on the bank). */
        public final boolean water;
        final int gewicht;

        Soort(boolean water, int gewicht) {
            this.water = water;
            this.gewicht = gewicht;
        }
    }

    /** One animal of a group. */
    static final class Lid {
        final NlBeest b;
        Vec3 pos, doel;
        int pauze, sprongT = -1, actieT;
        Vec3 sprongVan = Vec3.ZERO, sprongNaar = Vec3.ZERO;
        final double fase;

        Lid(NlBeest b, double fase) {
            this.b = b;
            this.pos = b.position();
            this.doel = pos;
            this.fase = fase;
        }
    }

    /** One group: its kind, home, (water surface), members. */
    public static final class Groep {
        public final Soort soort;
        final Vec3 thuis;
        @Nullable
        public final String vast;
        final double waterY;
        final List<Lid> leden = new ArrayList<>();
        final long sinds;
        final ServerLevel level;
        Vec3 kuddeDoel;
        int t;

        Groep(ServerLevel level, Soort soort, Vec3 thuis, @Nullable String vast, double waterY, long sinds) {
            this.level = level;
            this.soort = soort;
            this.thuis = thuis;
            this.vast = vast;
            this.waterY = waterY;
            this.sinds = sinds;
            this.kuddeDoel = thuis;
        }

        public Vec3 thuis() {
            return thuis;
        }

        public int aantal() {
            return leden.size();
        }
    }

    static final List<Groep> GROEPEN = new ArrayList<>();
    /** Counters since start (dev). */
    public static int gemaakt, weg;

    private NlBeestjes() {
    }

    public static List<Groep> groepen() {
        return List.copyOf(GROEPEN);
    }

    // ---- where ----------------------------------------------------------------------------------------------------------------------

    /** Het Niemandsland: the mainland outside every zone box (VastelandVorm's biome), not the Keizerrijk or the Paradise ring. */
    public static boolean niemandsland(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == null && "vl_niemandsland".equals(VastelandVorm.biome(Mth.floor(x), Mth.floor(z)));
    }

    /** Where these animals live: the no-man's-land, (z8-leven) the hills, woods and fields of Het Ridderrijk and (z9-leven) the book. */
    public static boolean leefgebied(double x, double y, double z) {
        return niemandsland(x, y, z) || nl.juiced.guhs.feature.vadsrijk.zone8.leven.Z8Leven.beestjes(x, y, z) || Z9Leven.beestjes(x, y, z)
                || Z10Leven.beestjes(x, y, z)   // z10-leven
                || nl.juiced.guhs.feature.vadsrijk.zone11.leven.Z11Leven.beestjes(x, y, z);   // z11-leven: freed land only, per viewer
    }

    /** z10-leven: inside De Holle Berg (only the fixed spots; the ground is searched near the spot's own height)? */
    static boolean berg(double x, double y, double z) {
        return Z10Leven.binnen(x, y, z);
    }

    /** z9-leven: in the book only outside the tales' circles (the fixed spots may be inside); elsewhere everywhere animals live. */
    private static boolean boek(double x, double z) {
        return VadsrijkZones.zoneVan(x, 64, z) == VadsrijkZones.Zone.Z9;
    }

    /** z9-leven: is this kind asleep now (only in the book: day animals and night animals)? */
    private static boolean slaapt(ServerLevel sl, Soort s, double x, double z) {
        if (s == Soort.KANARIES) {
            return nl.juiced.guhs.feature.vadsrijk.ritme.Rooster.nacht(sl);   // z10-leven: the canaries sleep at night (the rest of the mountain has no night)
        }
        return boek(x, z) && !Z9Leven.wakker(s, nl.juiced.guhs.feature.vadsrijk.ritme.Rooster.nacht(sl));
    }

    /** z9-leven: a land animal of the book. */
    private static Soort boekSoort(RandomSource r, boolean nacht) {
        Soort[] keus = nacht ? new Soort[] {Soort.WURMPJES} : new Soort[] {Soort.VOUWVOGELTJES, Soort.VOUWVOGELTJES, Soort.KAASMEESJES, Soort.VLINDERS, Soort.KONIJNTJES};
        return keus[r.nextInt(keus.length)];
    }

    /** On the open surface there (not in a cave below, not flying high above)? */
    static boolean opMaaiveld(ServerLevel sl, double x, double y, double z) {
        int top = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return y > top - 6 && y < top + 24;
    }

    /** The water top (the y the floaters sit on) at x/z with at least {@code diep} water blocks, else NaN. */
    static double waterTop(ServerLevel sl, int x, int z, int diep) {
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        BlockPos p = new BlockPos(x, y, z);
        if (!sl.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) {
            return Double.NaN;
        }
        for (int i = 1; i < diep; i++) {
            if (!sl.getFluidState(p.below(i)).is(net.minecraft.tags.FluidTags.WATER)) {
                return Double.NaN;
            }
        }
        return y + 0.88;
    }

    /** The ground y at x/z when it is dry, walkable land (grass, dirt, sand, moss...), else NaN. */
    static double land(ServerLevel sl, int x, int z) {
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos onder = new BlockPos(x, y - 1, z);
        if (!sl.getFluidState(onder).isEmpty() || !sl.getFluidState(onder.above()).isEmpty()) {
            return Double.NaN;
        }
        BlockState s = sl.getBlockState(onder);
        if (s.getBlock() instanceof nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken.Sprietplaat || s.is(nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken.PAPIERGRAS_PLAAT.get())
                && s.getCollisionShape(sl, onder).max(net.minecraft.core.Direction.Axis.Y) < 0.6) {
            return y - 0.5;   // z9-leven: the half steps of the pages
        }
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.LEAVES) == false && s.isSolidRender() ? y : Double.NaN;
    }

    /** Is there water right next to this land cell (a bank)? */
    static boolean oever(ServerLevel sl, int x, int z) {
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            if (!Double.isNaN(waterTop(sl, x + d[0], z + d[1], 1))) {
                return true;
            }
        }
        return false;
    }

    // ---- the tick -------------------------------------------------------------------------------------------------------------------

    static void tick(ServerLevel sl) {
        long nu = sl.getGameTime();
        if (nu % 40 == 11) {
            beheer(sl, nu);
        }
        for (Iterator<Groep> it = GROEPEN.iterator(); it.hasNext(); ) {
            Groep g = it.next();
            if (g.level != sl) {
                continue;   // (only the Vadsrijk's groups; gametests make theirs elsewhere)
            }
            g.leden.removeIf(l -> l.b.isRemoved());
            if (g.leden.isEmpty()) {
                it.remove();
                continue;
            }
            g.t++;
            beweeg(sl, g);
        }
    }

    /** Every 2 s: groups away, new groups near players in the no-man's-land, the fixed spots. */
    static void beheer(ServerLevel sl, long nu) {
        List<ServerPlayer> spelers = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator()) {
                spelers.add(p);
            }
        }
        for (Iterator<Groep> it = GROEPEN.iterator(); it.hasNext(); ) {
            Groep g = it.next();
            if (g.level != sl) {
                continue;
            }
            double best = afstand(spelers, g.thuis);
            if (best > WEG || g.vast == null && nu - g.sinds > LEVEN && best > 32 || best > 24 && slaapt(sl, g.soort, g.thuis.x, g.thuis.z)) {
                ruim(g);
                it.remove();
                weg++;
            }
        }
        for (ServerPlayer p : spelers) {
            boolean berg = berg(p.getX(), p.getY(), p.getZ());   // z10-leven: inside the mountain only the fixed spots, no surface check
            if (!leefgebied(p.getX(), p.getY(), p.getZ()) || !berg && !opMaaiveld(sl, p.getX(), p.getY(), p.getZ())) {
                continue;
            }
            if (Z11Leven.beestjes(p.getX(), p.getY(), p.getZ()) && !Z11Leven.vrijVoor(p, p.getX(), p.getY(), p.getZ())) {
                continue;   // z11-leven: in the Keizerrijk animals come only for who freed that land (and only they see them: the set tag)
            }
            for (NlPlekken.Plek v : NlPlekken.ALLE) {
                if (v.pos().distToCenterSqr(p.position()) < ZIEN * ZIEN && !slaapt(sl, v.soort(), v.pos().getX(), v.pos().getZ()) && GROEPEN.stream().noneMatch(g -> v.sleutel().equals(g.vast))) {
                    maak(sl, v.soort(), Vec3.atBottomCenterOf(v.pos()), v.sleutel(), sl.getRandom(), 14);
                }
            }
            long rond = GROEPEN.stream().filter(g -> g.thuis.distanceToSqr(p.position()) < ZIEN * ZIEN).count();
            if (!berg && rond < PER_SPELER && GROEPEN.size() < MAX && sl.getRandom().nextInt(3) == 0) {
                probeerNieuw(sl, p, sl.getRandom());
            }
        }
    }

    static double afstand(List<ServerPlayer> spelers, Vec3 v) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : spelers) {
            best = Math.min(best, Math.sqrt(p.distanceToSqr(v)));
        }
        return best;
    }

    /** A new group somewhere 20..48 blocks round a player: water kinds on the river, land kinds on the grass. */
    static void probeerNieuw(ServerLevel sl, ServerPlayer p, RandomSource r) {
        for (int poging = 0; poging < 8; poging++) {
            double a = r.nextDouble() * Math.PI * 2, d = 20 + r.nextDouble() * 28;
            int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
            if (!sl.isLoaded(new BlockPos(x, 64, z)) || !leefgebied(x, p.getY(), z) || bezet(x, z)) {
                continue;
            }
            if (Z11Leven.beestjes(x, p.getY(), z) && !Z11Leven.vrijVoor(p, x, p.getY(), z)) {
                continue;   // z11-leven: only in land this player freed
            }
            boolean boek = boek(x, z);
            if (boek && !Z9Leven.wild(x, p.getY(), z)) {
                continue;   // z9-leven: not inside a tale's circle
            }
            Soort s;
            if (!Double.isNaN(waterTop(sl, x, z, 2))) {
                s = kies(r, true);
            } else if (!Double.isNaN(land(sl, x, z))) {
                s = oever(sl, x, z) && r.nextInt(3) == 0 ? Soort.KIKKERS : boek ? boekSoort(r, nl.juiced.guhs.feature.vadsrijk.ritme.Rooster.nacht(sl)) : kies(r, false);
            } else {
                continue;
            }
            if ((s == Soort.GUHKUDDE || s == Soort.BLUBKUDDE) && !niemandsland(x, p.getY(), z)) {
                s = r.nextBoolean() ? Soort.KONIJNTJES : Soort.VLINDERS;   // z8-leven: no wild herds in Het Ridderrijk
            }
            if (maak(sl, s, new Vec3(x + 0.5, p.getY(), z + 0.5), null, r, 6) != null) {
                return;
            }
        }
    }

    static boolean bezet(double x, double z) {
        for (Groep g : GROEPEN) {
            double dx = g.thuis.x - x, dz = g.thuis.z - z;
            if (dx * dx + dz * dz < AFSTAND * AFSTAND) {
                return true;
            }
        }
        return false;
    }

    static Soort kies(RandomSource r, boolean water) {
        int som = 0;
        for (Soort s : Soort.values()) {
            if (s.water == water && s != Soort.KIKKERS) {
                som += s.gewicht;
            }
        }
        int x = r.nextInt(som);
        for (Soort s : Soort.values()) {
            if (s.water == water && s != Soort.KIKKERS) {
                x -= s.gewicht;
                if (x < 0) {
                    return s;
                }
            }
        }
        return water ? Soort.EENDJES : Soort.KONIJNTJES;
    }

    // ---- making a group ---------------------------------------------------------------------------------------------------------------

    /** Makes a group of this kind near {@code bij} (searching {@code zoek} blocks for its habitat). Null when nothing fits. */
    @Nullable
    public static Groep maak(ServerLevel sl, Soort s, Vec3 bij, @Nullable String vast, RandomSource r, int zoek) {
        if (berg(bij.x, bij.y, bij.z)) {
            return maakInBerg(sl, s, bij, vast, r, Math.min(zoek, 8));   // z10-leven
        }
        for (int poging = 0; poging < 16; poging++) {
            int x = Mth.floor(bij.x) + (poging == 0 ? 0 : r.nextInt(zoek * 2 + 1) - zoek), z = Mth.floor(bij.z) + (poging == 0 ? 0 : r.nextInt(zoek * 2 + 1) - zoek);
            if (!sl.isLoaded(new BlockPos(x, 64, z))) {
                continue;
            }
            double wy = waterTop(sl, x, z, s == Soort.EENDJES ? 1 : 2);
            double ly = land(sl, x, z);
            if (s.water ? Double.isNaN(wy) : Double.isNaN(ly) || s == Soort.KIKKERS && !oever(sl, x, z)) {
                continue;
            }
            Vec3 thuis = new Vec3(x + 0.5, s.water ? wy : ly, z + 0.5);
            Groep g = new Groep(sl, s, thuis, vast, s.water ? wy : Double.NaN, sl.getGameTime());
            vul(sl, g, r);
            if (g.leden.isEmpty()) {
                return null;
            }
            GROEPEN.add(g);
            gemaakt++;
            return g;
        }
        return null;
    }

    /** z10-leven: a group inside the mountain: the floor (or the water) is searched near {@code bij}'s own height. */
    @Nullable
    static Groep maakInBerg(ServerLevel sl, Soort s, Vec3 bij, @Nullable String vast, RandomSource r, int zoek) {
        for (int poging = 0; poging < 16; poging++) {
            int x = Mth.floor(bij.x) + (poging == 0 ? 0 : r.nextInt(zoek * 2 + 1) - zoek), z = Mth.floor(bij.z) + (poging == 0 ? 0 : r.nextInt(zoek * 2 + 1) - zoek);
            if (!sl.isLoaded(new BlockPos(x, Mth.floor(bij.y), z))) {
                continue;
            }
            double y = s.water ? waterBij(sl, x, Mth.floor(bij.y), z) : grondBij(sl, x, Mth.floor(bij.y), z);
            if (Double.isNaN(y)) {
                continue;
            }
            Groep g = new Groep(sl, s, new Vec3(x + 0.5, y, z + 0.5), vast, s.water ? y : Double.NaN, sl.getGameTime());
            vul(sl, g, r);
            if (g.leden.isEmpty()) {
                return null;
            }
            GROEPEN.add(g);
            gemaakt++;
            return g;
        }
        return null;
    }

    /** z10-leven: the walkable floor near height {@code y} (from 3 above to 8 below: a solid block with two free blocks on it), else NaN. */
    static double grondBij(ServerLevel sl, int x, int y, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = 3; dy >= -8; dy--) {
            m.set(x, y + dy, z);
            BlockState onder = sl.getBlockState(m.below());
            if (onder.isSolidRender() && sl.getBlockState(m).getCollisionShape(sl, m).isEmpty() && sl.getFluidState(m).isEmpty()
                    && sl.getBlockState(m.above()).getCollisionShape(sl, m.above()).isEmpty()) {
                return y + dy;
            }
        }
        return Double.NaN;
    }

    /** z10-leven: the top of still water at least 2 deep near height {@code y} (the floaters' y), else NaN. */
    static double waterBij(ServerLevel sl, int x, int y, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = 3; dy >= -6; dy--) {
            m.set(x, y + dy, z);
            if (sl.getFluidState(m).is(net.minecraft.tags.FluidTags.WATER) && sl.getBlockState(m.above()).isAir()
                    && sl.getFluidState(m.below()).is(net.minecraft.tags.FluidTags.WATER)) {
                return y + dy + 0.88;
            }
        }
        return Double.NaN;
    }

    private static void lid(Groep g, NlBeest b, RandomSource r) {
        if (b != null) {
            g.leden.add(new Lid(b, r.nextDouble() * Math.PI * 2));
        }
    }

    private static void vul(ServerLevel sl, Groep g, RandomSource r) {
        NlBeest.volgendeTag = Z11Leven.setTag(g.thuis.x, g.thuis.y, g.thuis.z);   // z11-leven: seen only by who freed that land
        try {
            vulSoort(sl, g, r);
        } finally {
            NlBeest.volgendeTag = null;
        }
    }

    private static void vulSoort(ServerLevel sl, Groep g, RandomSource r) {
        Vec3 c = g.thuis;
        float yaw = r.nextFloat() * 360;
        switch (g.soort) {
            case EENDJES -> {
                lid(g, NlBeest.maak(sl, c, yaw, "guh_eendje", "textures/entity/guh_eendje.png", "guh_eendje", "zwem", 1f), r);
                for (int i = 1; i <= 2 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(-i * 0.7, 0, 0), yaw, "guh_eendje", "textures/entity/guh_eendje_kuiken.png", "guh_eendje", "zwem", 0.55f), r);
                }
            }
            case VISJES -> {
                for (int i = 0; i < 3 + r.nextInt(2); i++) {
                    String tex = W + "visje" + (r.nextInt(3) == 0 ? "_roze" : r.nextBoolean() ? "_zilver" : "");
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() - 0.5, -0.5, r.nextDouble() - 0.5), yaw, W + "visje", "textures/" + tex + ".png", W + "visje",
                            "zwem", 0.8f + r.nextFloat() * 0.3f), r);
                }
            }
            case OTTER -> lid(g, NlBeest.maak(sl, c.add(0, -0.15, 0), yaw, W + "otterguh", "textures/" + W + "otterguh.png", W + "otterguh", "drijf", 1f), r);
            case KIKKERS -> {
                String[] tint = {"geel", "mint", "roze"};
                for (int i = 0; i < 2 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() * 2 - 1, 0, r.nextDouble() * 2 - 1), yaw, "kikkerguh", "textures/entity/kikkerguh_" + tint[r.nextInt(3)]
                            + ".png", "kikkerguh", "animation.kikkerguh.idle", 0.45f), r);
                }
            }
            case KONIJNTJES -> {
                String[] tint = {"", "_choco", "_grijs", "_roze", "_wit"};
                for (int i = 0; i < 2 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() * 2 - 1, 0, r.nextDouble() * 2 - 1), yaw, "guh_konijntje",
                            "textures/entity/guh_konijntje" + tint[r.nextInt(tint.length)] + ".png", "guh_konijntje", "idle", 0.9f), r);
                }
            }
            case VLINDERS -> {
                String[] tint = {"kaasgeel", "lila", "mint", "roze"};
                for (int i = 0; i < 3 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(0, 1.5, 0), yaw, "knabbelvlindertje", "textures/entity/knabbelvlindertje_" + tint[r.nextInt(4)] + ".png",
                            "knabbelvlindertje", "fly", 0.8f), r);
                }
            }
            case VOUWVOGELTJES -> {
                for (int i = 0; i < 2 + r.nextInt(3); i++) {   // (the happy, folded-open colours: the grey ones are the mobs)
                    lid(g, NlBeest.maak(sl, c.add(0, 2, 0), yaw, VOUWVOGEL + "_blij", "textures/" + VOUWVOGEL + "_blij.png", VOUWVOGEL, "loop", 0.3f + r.nextFloat() * 0.08f), r);
                }
            }
            case KAASMEESJES -> {
                for (int i = 0; i < 2 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() * 2 - 1, 0, r.nextDouble() * 2 - 1), yaw, "kaasmeesje", "textures/entity/kaasmeesje.png", "kaasmeesje",
                            "animation.kaasmeesje.idle", 0.8f), r);
                }
            }
            case WURMPJES -> {
                for (int i = 0; i < 1 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() * 2 - 1, 0, r.nextDouble() * 2 - 1), yaw, WURM, "textures/vadsrijk/zone9/wezens/huisdier_boekenwurmpje.png", WURM,
                            "idle", 0.6f), r);
                }
            }
            case GUHKUDDE -> {
                String[] tint = {"", "_room", "_karamel", "_lavendel"};
                for (int i = 0; i < 3 + r.nextInt(3); i++) {
                    boolean klein = i > 2;
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() * 4 - 2, 0, r.nextDouble() * 4 - 2), yaw, W + "wilde_guh",
                            "textures/" + W + "wilde_guh" + tint[r.nextInt(tint.length)] + ".png", W + "wilde_guh", "idle", klein ? 0.6f : 1f), r);
                }
            }
            case BLUBKUDDE -> {
                for (int i = 0; i < 3 + r.nextInt(2); i++) {
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() * 3 - 1.5, 0, r.nextDouble() * 3 - 1.5), yaw, BlubLook.MODEL, BlubLook.textuur(r), BlubLook.ANIM,
                            BlubLook.IDLE, BlubLook.SCHAAL), r);
                }
            }
            // z10-leven: the mountain's little animals (the pets' models of wezens10)
            case VLEERMUISJES -> bergLeden(sl, g, r, "grotvleermuisje", 2 + r.nextInt(3), 3, "idle", 0.7f);
            case LICHTPITJES -> bergLeden(sl, g, r, "lichtpitje", 3 + r.nextInt(3), 1.2, "idle", 0.6f);
            case KRISTALSLAKJES -> bergLeden(sl, g, r, "kristalslakje", 2 + r.nextInt(2), 0, "idle", 0.7f);
            case KANARIES -> bergLeden(sl, g, r, "mijnkanarie", 2 + r.nextInt(2), 0, "idle", 0.75f);
            case SALAMANDERTJES -> bergLeden(sl, g, r, "salamandertje", 1 + r.nextInt(2), 0, "idle", 0.75f);
            case GLIMVISJES -> {
                for (int i = 0; i < 3 + r.nextInt(2); i++) {
                    String tex = W + "visje" + (r.nextBoolean() ? "_zilver" : "");
                    lid(g, NlBeest.maak(sl, c.add(r.nextDouble() - 0.5, -0.5, r.nextDouble() - 0.5), yaw, W + "visje", "textures/" + tex + ".png", W + "visje",
                            "zwem", 0.7f + r.nextFloat() * 0.2f), r);
                }
            }
        }
        for (Lid l : g.leden) {
            l.pauze = 20 + r.nextInt(60);
        }
    }

    /** z10-leven: {@code n} animals of one pet model round home ({@code hoog}: flying this much above it). */
    private static void bergLeden(ServerLevel sl, Groep g, RandomSource r, String dier, int n, double hoog, String anim, float schaal) {
        for (int i = 0; i < n; i++) {
            Vec3 v = g.thuis.add(r.nextDouble() * 2 - 1, hoog, r.nextDouble() * 2 - 1);
            lid(g, NlBeest.maak(sl, v, r.nextFloat() * 360, Z10 + dier, "textures/" + Z10 + dier + ".png", Z10 + dier, anim, schaal), r);
        }
    }

    static void ruim(Groep g) {
        for (Lid l : g.leden) {
            if (!l.b.isRemoved()) {
                l.b.discard();
            }
        }
        g.leden.clear();
    }

    /** Dev / tests: every group away. */
    public static int alleWeg() {
        int n = GROEPEN.size();
        for (Groep g : GROEPEN) {
            ruim(g);
        }
        GROEPEN.clear();
        return n;
    }

    // ---- moving ---------------------------------------------------------------------------------------------------------------------

    static void beweeg(ServerLevel sl, Groep g) {
        RandomSource r = sl.getRandom();
        switch (g.soort) {
            case EENDJES -> eendjes(sl, g, r);
            case VISJES -> visjes(sl, g, r);
            case OTTER -> otter(sl, g, r);
            case KIKKERS -> kikkers(sl, g, r);
            case VLINDERS -> vlinders(sl, g);
            case VOUWVOGELTJES -> vouwvogeltjes(sl, g, r);
            case KAASMEESJES -> loop(sl, g, r, 0.07, 5, "animation.kaasmeesje.hop", new String[] {"animation.kaasmeesje.idle", "animation.kaasmeesje.peck"}, 3);
            case WURMPJES -> loop(sl, g, r, 0.03, 3, "hop", new String[] {"idle"}, 0);
            case KONIJNTJES -> loop(sl, g, r, 0.09, 6, "walk", new String[] {"idle", "eet", "zit", "binky"}, 3.5);
            case GUHKUDDE -> kudde(sl, g, r, 0.045, "walk", new String[] {"idle", "eet", "idle"});
            case BLUBKUDDE -> kudde(sl, g, r, 0.05, BlubLook.HOP, new String[] {BlubLook.IDLE, BlubLook.BLIJ, BlubLook.IDLE});
            // z10-leven: inside the mountain (cheap: the fliers on a closed curve, the crawlers every other tick)
            case VLEERMUISJES -> vleermuisjes(sl, g, r);
            case LICHTPITJES -> lichtpitjes(g);
            case GLIMVISJES -> glimvisjes(sl, g, r);
            case KRISTALSLAKJES -> {
                if ((g.t & 1) == 0) {
                    bergLoop(sl, g, r, 0.012, 3, "hop", new String[] {"idle", "idle"}, 0);
                }
            }
            case KANARIES -> {
                if ((g.t & 1) == 0) {
                    bergLoop(sl, g, r, 0.12, 4, "hop", new String[] {"idle", "zing", "idle"}, 2.5);
                }
                if (g.t % 100 == 0 && r.nextInt(3) == 0) {
                    sl.playSound(null, BlockPos.containing(g.leden.get(0).pos), SoundEvents.PARROT_AMBIENT, SoundSource.NEUTRAL, 0.2f, 1.7f);
                }
            }
            case SALAMANDERTJES -> {
                if ((g.t & 1) == 0) {
                    bergLoop(sl, g, r, 0.04, 3, "hop", new String[] {"idle", "zucht", "idle"}, 2);
                }
            }
        }
    }

    /** One step towards a target; true when there. */
    static boolean stap(Lid l, Vec3 naar, double snel) {
        Vec3 d = naar.subtract(l.pos);
        double len = d.length();
        if (len <= snel) {
            l.pos = naar;
            return true;
        }
        l.pos = l.pos.add(d.scale(snel / len));
        return false;
    }

    /** A random water point within {@code r} of home on the same water surface, or null. */
    @Nullable
    static Vec3 waterDoel(ServerLevel sl, Groep g, RandomSource r, double straal, int diep) {
        for (int i = 0; i < 6; i++) {
            double x = g.thuis.x + (r.nextDouble() * 2 - 1) * straal, z = g.thuis.z + (r.nextDouble() * 2 - 1) * straal;
            double y = waterTop(sl, Mth.floor(x), Mth.floor(z), diep);
            if (!Double.isNaN(y) && Math.abs(y - g.waterY) < 0.6) {
                return new Vec3(x, g.waterY, z);
            }
        }
        return null;
    }

    @Nullable
    static Vec3 landDoel(ServerLevel sl, Vec3 rond, RandomSource r, double straal, boolean oever) {
        for (int i = 0; i < 6; i++) {
            int x = Mth.floor(rond.x + (r.nextDouble() * 2 - 1) * straal), z = Mth.floor(rond.z + (r.nextDouble() * 2 - 1) * straal);
            double y = land(sl, x, z);
            if (!Double.isNaN(y) && (!oever || oever(sl, x, z))) {
                return new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }

    static void eendjes(ServerLevel sl, Groep g, RandomSource r) {
        Lid moeder = g.leden.get(0);
        if (moeder.pauze > 0) {
            moeder.pauze--;
        } else if (stap(moeder, moeder.doel, 0.045)) {
            Vec3 d = waterDoel(sl, g, r, 7, 1);
            moeder.doel = d != null ? d : g.thuis;
            moeder.pauze = 40 + r.nextInt(120);
            if (r.nextInt(4) == 0) {
                sl.playSound(null, BlockPos.containing(moeder.pos), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(nl.juiced.guhs.Guhs.id("waterdiertjes.kuiken_piep")), SoundSource.NEUTRAL, 0.3f, 1.2f);
            }
        }
        moeder.b.zet(moeder.pos);
        Lid voor = moeder;
        for (int i = 1; i < g.leden.size(); i++) {
            Lid l = g.leden.get(i);
            Vec3 achter = voor.pos.add(voor.pos.subtract(l.pos).normalize().scale(-0.75));
            if (l.pos.distanceToSqr(voor.pos) > 0.8 * 0.8) {
                stap(l, achter, 0.06);
            }
            l.b.zet(new Vec3(l.pos.x, g.waterY - 0.05, l.pos.z));
            voor = l;
        }
    }

    static void visjes(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            if (l.sprongT >= 0) {   // a little jump out of the water
                l.sprongT++;
                double f = l.sprongT / 14.0;
                Vec3 v = l.sprongVan.lerp(l.sprongNaar, f).add(0, Math.sin(f * Math.PI) * 1.1, 0);
                l.b.zet(v);
                if (l.sprongT >= 14) {
                    l.sprongT = -1;
                    l.pos = l.sprongNaar;
                    sl.sendParticles(ParticleTypes.SPLASH, v.x, g.waterY, v.z, 8, 0.2, 0.05, 0.2, 0.05);
                    sl.playSound(null, BlockPos.containing(v), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.25f, 1.6f);
                    l.b.anim("zwem");
                }
                continue;
            }
            if (stap(l, l.doel, 0.07)) {
                Vec3 d = waterDoel(sl, g, r, 5, 2);
                l.doel = d != null ? new Vec3(d.x, g.waterY - 0.5, d.z) : new Vec3(g.thuis.x, g.waterY - 0.5, g.thuis.z);
            }
            if (r.nextInt(500) == 0) {
                l.sprongT = 0;
                l.sprongVan = new Vec3(l.pos.x, g.waterY - 0.2, l.pos.z);
                Vec3 d = waterDoel(sl, g, r, 2, 2);
                l.sprongNaar = d != null ? new Vec3(d.x, g.waterY - 0.5, d.z) : l.pos;
                l.b.anim("spring");
                sl.sendParticles(ParticleTypes.SPLASH, l.pos.x, g.waterY, l.pos.z, 6, 0.15, 0.05, 0.15, 0.05);
                continue;
            }
            l.b.zet(l.pos);
        }
    }

    static void otter(ServerLevel sl, Groep g, RandomSource r) {
        Lid l = g.leden.get(0);
        if (l.actieT > 0 && --l.actieT == 0) {
            l.b.anim("drijf");
        }
        if (l.pauze > 0) {
            l.pauze--;
        } else if (stap(l, l.doel, 0.018)) {
            Vec3 d = waterDoel(sl, g, r, 4, 2);
            l.doel = d != null ? new Vec3(d.x, g.waterY - 0.15, d.z) : l.pos;
            l.pauze = 60 + r.nextInt(200);
            if (r.nextInt(3) == 0) {
                l.b.anim("klap");
                l.actieT = 40;
                sl.playSound(null, BlockPos.containing(l.pos), SoundEvents.TURTLE_EGG_CRACK, SoundSource.NEUTRAL, 0.4f, 1.6f);
            }
        }
        double golf = Math.sin((g.t + l.fase * 30) * 0.08) * 0.04;
        l.b.zet(new Vec3(l.pos.x, g.waterY - 0.15 + golf, l.pos.z));
        l.b.setYRot(l.b.getYRot() + 0.3f);   // slowly turning on the current
    }

    static void kikkers(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            if (l.sprongT >= 0) {
                l.sprongT++;
                double f = l.sprongT / 10.0;
                l.b.zet(l.sprongVan.lerp(l.sprongNaar, f).add(0, Math.sin(f * Math.PI) * 0.7, 0));
                if (l.sprongT >= 10) {
                    l.sprongT = -1;
                    l.pos = l.sprongNaar;
                    l.b.anim("animation.kikkerguh.idle");
                }
                continue;
            }
            if (l.actieT > 0 && --l.actieT == 0) {
                l.b.anim("animation.kikkerguh.idle");
            }
            if (--l.pauze > 0) {
                continue;
            }
            l.pauze = 60 + r.nextInt(160);
            if (r.nextInt(3) == 0) {
                l.b.anim("animation.kikkerguh.croak");
                l.actieT = 30;
                sl.playSound(null, BlockPos.containing(l.pos), SoundEvents.FROG_AMBIENT, SoundSource.NEUTRAL, 0.5f, 1.3f);
                continue;
            }
            Vec3 d = landDoel(sl, l.pos, r, 3, true);
            if (d != null && d.distanceToSqr(g.thuis) < 64) {
                l.sprongT = 0;
                l.sprongVan = l.pos;
                l.sprongNaar = d;
                l.b.anim("animation.kikkerguh.hop");
            }
        }
    }

    static void vlinders(ServerLevel sl, Groep g) {
        for (Lid l : g.leden) {
            double t = g.t * 0.03 + l.fase;
            double x = g.thuis.x + Math.cos(t) * 2.5 + Math.sin(t * 2.3) * 1.2, z = g.thuis.z + Math.sin(t * 1.3) * 2.5;
            double grond = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            l.b.zet(new Vec3(x, grond + 1.2 + Math.sin(t * 3) * 0.6, z));
        }
    }

    /** z9-leven: little paper birds: wide slow circles above the page, now and then a rustle. */
    static void vouwvogeltjes(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            double t = g.t * 0.022 + l.fase, s = 4 + Math.sin(l.fase * 3) * 1.5;
            double x = g.thuis.x + Math.cos(t) * s, z = g.thuis.z + Math.sin(t) * s * 0.8;
            l.b.zet(new Vec3(x, g.thuis.y + 3.2 + Math.sin(t * 2.1) * 0.9, z));
        }
        if (g.t % 60 == 0 && r.nextInt(6) == 0) {
            Vec3 v = g.leden.get(0).b.position();
            sl.playSound(null, BlockPos.containing(v), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(nl.juiced.guhs.Guhs.id("vr.z9leven.blad")), SoundSource.NEUTRAL, 0.25f, 1.4f);
        }
    }

    /** z10-leven: bats: quick loops high under the rock above their spot, now and then a squeak. */
    static void vleermuisjes(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            double t = g.t * 0.05 + l.fase, s = 3 + Math.sin(l.fase * 5) * 1.2;
            double x = g.thuis.x + Math.cos(t) * s + Math.sin(t * 2.7) * 0.8, z = g.thuis.z + Math.sin(t * 1.1) * s;
            l.b.zet(new Vec3(x, g.thuis.y + 4 + Math.sin(t * 3.1) * 0.8, z));
        }
        if (g.t % 80 == 0 && r.nextInt(4) == 0) {
            sl.playSound(null, BlockPos.containing(g.leden.get(0).b.position()), SoundEvents.BAT_AMBIENT, SoundSource.NEUTRAL, 0.12f, 1.5f);
        }
    }

    /** z10-leven: glow worms: a slow drifting cloud round their spot, a little above the floor. */
    static void lichtpitjes(Groep g) {
        for (Lid l : g.leden) {
            double t = g.t * 0.012 + l.fase;
            double x = g.thuis.x + Math.cos(t) * 2.2 + Math.sin(t * 2.1) * 0.9, z = g.thuis.z + Math.sin(t * 1.4) * 2.2;
            l.b.zet(new Vec3(x, g.thuis.y + 1.4 + Math.sin(t * 2.6 + l.fase) * 0.5, z));
        }
    }

    /** z10-leven: glowing fish in a cave pool: from one water cell to another near home (the floor-free height map does not help here). */
    static void glimvisjes(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            if (stap(l, l.doel, 0.06)) {
                Vec3 d = null;
                for (int i = 0; i < 4 && d == null; i++) {
                    double x = g.thuis.x + (r.nextDouble() * 2 - 1) * 4, z = g.thuis.z + (r.nextDouble() * 2 - 1) * 4;
                    BlockPos q = BlockPos.containing(x, g.waterY - 0.5, z);
                    if (sl.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)) {
                        d = new Vec3(x, g.waterY - 0.5, z);
                    }
                }
                l.doel = d != null ? d : new Vec3(g.thuis.x, g.waterY - 0.5, g.thuis.z);
            }
            l.b.zet(l.pos);
        }
    }

    /** z10-leven: a crawler / hopper inside the mountain: like {@link #loop}, with the floor searched near its own height. */
    static void bergLoop(ServerLevel sl, Groep g, RandomSource r, double snel, double straal, String loopAnim, String[] rust, double schrik) {
        for (Lid l : g.leden) {
            if (schrik > 0 && l.pauze > 0 && sl.getNearestPlayer(l.pos.x, l.pos.y, l.pos.z, schrik, false) != null) {
                l.pauze = 0;
            }
            if (l.pauze > 0) {
                l.pauze -= 2;
                l.b.zet(l.pos);
                continue;
            }
            if (stap(l, l.doel, snel)) {
                l.b.anim(rust[r.nextInt(rust.length)]);
                l.pauze = 60 + r.nextInt(160);
                Vec3 d = null;
                for (int i = 0; i < 4 && d == null; i++) {
                    int x = Mth.floor(g.thuis.x + (r.nextDouble() * 2 - 1) * straal), z = Mth.floor(g.thuis.z + (r.nextDouble() * 2 - 1) * straal);
                    double y = grondBij(sl, x, Mth.floor(g.thuis.y), z);
                    if (!Double.isNaN(y) && Math.abs(y - g.thuis.y) <= 1) {
                        d = new Vec3(x + 0.5, y, z + 0.5);
                    }
                }
                l.doel = d != null ? d : g.thuis;
            } else {
                l.b.anim(loopAnim);
            }
            l.b.zet(l.pos);
        }
    }

    /** Rabbits: hop to a nearby spot, pause with a little action, hop away from a player that comes very close. */
    static void loop(ServerLevel sl, Groep g, RandomSource r, double snel, double straal, String loopAnim, String[] rust, double schrik) {
        for (Lid l : g.leden) {
            ServerPlayer dicht = (ServerPlayer) sl.getNearestPlayer(l.pos.x, l.pos.y, l.pos.z, schrik, false);
            if (dicht != null && l.pauze > 0) {
                Vec3 weg = l.pos.subtract(dicht.position()).multiply(1, 0, 1);
                Vec3 d = weg.lengthSqr() < 0.01 ? null : landDoel(sl, l.pos.add(weg.normalize().scale(4)), r, 1.5, false);
                if (d != null) {
                    l.doel = d;
                    l.pauze = 0;
                }
            }
            if (l.pauze > 0) {
                l.pauze--;
                l.b.zet(l.pos);
                continue;
            }
            if (stap(l, l.doel, snel)) {
                l.b.anim(rust[r.nextInt(rust.length)]);
                l.pauze = 40 + r.nextInt(120);
                Vec3 d = landDoel(sl, g.thuis, r, straal, false);
                l.doel = d != null ? d : g.thuis;
            } else {
                l.b.anim(loopAnim);
            }
            double y = land(sl, Mth.floor(l.pos.x), Mth.floor(l.pos.z));
            l.b.zet(new Vec3(l.pos.x, Double.isNaN(y) ? l.pos.y : y, l.pos.z));
            if (!Double.isNaN(y)) {
                l.pos = new Vec3(l.pos.x, y, l.pos.z);
            }
        }
    }

    /** A herd: one shared goal every ~20 s within 18 blocks of home, each animal a little offset; grazing pauses. */
    static void kudde(ServerLevel sl, Groep g, RandomSource r, double snel, String loopAnim, String[] rust) {
        if (g.t % 400 == 1) {
            Vec3 d = landDoel(sl, g.thuis, r, 18, false);
            g.kuddeDoel = d != null ? d : g.thuis;
            for (Lid l : g.leden) {
                l.doel = landDoel(sl, g.kuddeDoel, r, 3, false) instanceof Vec3 v ? v : g.kuddeDoel;
                l.pauze = r.nextInt(40);
            }
        }
        for (Lid l : g.leden) {
            if (l.pauze > 0) {
                l.pauze--;
                continue;
            }
            if (stap(l, l.doel, snel)) {
                l.b.anim(rust[r.nextInt(rust.length)]);
                l.pauze = 100 + r.nextInt(200);
                Vec3 d = landDoel(sl, g.kuddeDoel, r, 3, false);
                l.doel = d != null ? d : l.pos;
            } else {
                l.b.anim(loopAnim);
            }
            double y = land(sl, Mth.floor(l.pos.x), Mth.floor(l.pos.z));
            if (!Double.isNaN(y)) {
                l.pos = new Vec3(l.pos.x, y, l.pos.z);
            }
            l.b.zet(l.pos);
        }
    }

    /** Dev: kind -> groups now. */
    public static Map<Soort, Integer> telling() {
        Map<Soort, Integer> m = new LinkedHashMap<>();
        for (Groep g : GROEPEN) {
            m.merge(g.soort, 1, Integer::sum);
        }
        return m;
    }
}
