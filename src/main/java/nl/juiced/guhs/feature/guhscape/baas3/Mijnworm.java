package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * De Mijnworm (the user's model and notitie.md, gevechtsdata.json): a giant pink earthworm in a stolen miner's helmet who calls
 * everything "MIJN!". 4 x 4, cb 170, 380 Levenspunten, an attack every 5 ticks. He never walks: he stays on his hole and turns.
 * <ul>
 *   <li><b>Kopslag</b> ({@code aanval_melee}, crush, max 32, hits at +2) when you stand next to him; otherwise <b>spuug</b>
 *   ({@code aanval_spuug}, ranged, max 24): grit shows in his mouth (bone {@code gruis}), it leaves at +2 and hits at +3. Fallen ore
 *   blocks on the line between him and you stop it.</li>
 *   <li><b>Ertsregen</b> (from 66 %, {@code aanval_ertsregen}): at +1 shadows on 6-8 tiles (one on yours), at +3 stones fall
 *   (typeless 8-28). Real ore blocks then lie on the empty ones for 10 ticks (they block his grit, and your way).</li>
 *   <li><b>Onderduiken</b> after 4 attacks (below 33 %, "ALLES IS MIJN!", after 2): 3 ticks into the hole, then the ground trembles
 *   for 2 ticks on a 4 x 4 spot (dust, the floor shown as churned-up earth) with your tile on its rim: one step is enough. Then he shoots up
 *   there ({@code opduiken}, its 1.2 s on the blow): 40 typeless and flung 3 tiles. Below 33 % two spots tremble; he comes out of one.</li>
 * </ul>
 */
public class Mijnworm extends GsBaas3 {
    public static final int LEVEL = 170, HP = 380, SNELHEID = 5, MAX_KOP = 32, MAX_SPUUG = 24, MAX_ERTS = 28, MIN_ERTS = 8, OPDUIK = 40;
    public static final int DUIK_TICKS = 3, TRIL_TICKS = 2, ERTS_LIGT = 10, SLINGER = 3;
    /** Houding: under the ground (onderduiken done, trembling): the whole model hidden. */
    public static final int ONDER = 1;
    public static final int BOT_GRUIS = 0;
    /** The trembling ground (shown only, the floor stays): churned-up brown earth stands out on the grey floor. */
    static final BlockState NEP_GROND = Blocks.COARSE_DIRT.defaultBlockState();
    static final BlockState[] ERTSEN = {Blocks.GOLD_ORE.defaultBlockState(), Blocks.IRON_ORE.defaultBlockState(), Blocks.COAL_ORE.defaultBlockState(),
            Blocks.COPPER_ORE.defaultBlockState()};
    /** Game tests: the real spot (0 / 1) of two; -1 = the dice. */
    public static int echtTest = -1;

    /** Attacks since he last dived. */
    public int aanvallen;
    /** The dive: 0 none, 1 going down, 2 trembling. */
    public int duik;
    public long duikTot, klapTick;
    /** The trembling spots (anchors) and the real one. */
    public final List<BlockPos> trilPlekken = new ArrayList<>();
    @Nullable
    public BlockPos echtePlek;
    private final Set<BlockPos> opduikTegels = new HashSet<>();
    /** Ore blocks lying in the room: tile -> until. */
    public final Map<BlockPos, Long> ertsblokken = new LinkedHashMap<>();
    /** The last grit stopped by ore (game tests). */
    public boolean laatsteGeblokt;

    public Mijnworm(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "mijnworm";
    }

    @Override
    public int maat() {
        return 4;
    }

    @Override
    public int basisHp() {
        return HP;
    }

    @Override
    protected GsMonsterStats stats(int maxHp) {
        return new GsMonsterStats("entity.guhs.gs_mijnworm", LEVEL, maxHp, 140, 160, 150, 130, 1, 90, 50, 130, 70, 80);
    }

    @Override
    protected String introAnim() {
        return null;
    }

    @Override
    protected int introTicks() {
        return 2;
    }

    @Override
    protected boolean kanLopen() {
        return false;
    }

    @Override
    protected void wordtWakker(ServerLevel level, long nu) {
        geluid(level, SoundEvents.RAVAGER_ROAR, 1.2f, 1.4f);
        stof(level, Blocks.STONE.defaultBlockState(), 30);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "aanval_spuug", "aanval_ertsregen", "onderduiken", "opduiken"};
    }

    @Override
    protected void opReset(ServerLevel level) {
        aanvallen = 0;
        duik = 0;
        trilPlekken.clear();
        echtePlek = null;
        opduikTegels.clear();
        ruimErts(level);
    }

    @Override
    protected void ruimOp(ServerLevel level) {
        for (BlockPos m : trilPlekken) {
            toonPlek(level, m, null);
        }
        super.ruimOp(level);
        ruimErts(level);
    }

    /** Every ore block in the room gone (also the ones of an earlier run: the arena is scanned). */
    private void ruimErts(ServerLevel level) {
        ertsblokken.clear();
        if (arena == null) {
            return;
        }
        for (BlockPos t : arena.vloerTegels()) {
            if (isErts(level.getBlockState(t))) {
                level.setBlock(t, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    static boolean isErts(BlockState st) {
        for (BlockState e : ERTSEN) {
            if (st.is(e.getBlock())) {
                return true;
            }
        }
        return false;
    }

    public boolean verborgen() {
        return duik != 0;
    }

    /** After this many attacks he dives (4; below 33 %: 2). */
    public int duikNa() {
        return procent() < 33 ? 2 : 4;
    }

    @Override
    public String status() {
        return verborgen() ? "mijnworm_onder" : procent() < 33 ? "mijnworm_alles" : "";
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        ertsTick(level, nu);
        if (duik == 1) {
            if (nu >= duikTot) {
                tril(level, inKamer, doel, nu);
            }
            return;
        }
        if (duik == 2) {
            for (BlockPos m : trilPlekken) {
                trilStof(level, m);
            }
            if (nu >= klapTick) {
                klap(level, nu);
            }
            return;
        }
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if ("spuug".equals(aanloop) && sinds == 2) {
                los(level);
            }
            if ("erts".equals(aanloop) && sinds == 1) {
                schaduwen(level, nu);
            }
            if (nu >= aanloopRaak) {
                aanloop = null;
            }
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        kijkNaar(doel.position());
        if (nu < volgende) {
            return;
        }
        String s = dwing;
        dwing = null;
        if (s == null) {
            if (aanvallen >= duikNa()) {
                s = "duik";
            } else if (procent() < 66 && aanvallen % 3 == 2) {
                s = "erts";
            } else {
                s = naast(pt) ? "kop" : "spuug";
            }
        }
        if ("kop".equals(s) && !naast(pt)) {
            s = "spuug";
        }
        switch (s) {
            case "duik" -> onderduiken(level, inKamer, nu);
            case "kop" -> {
                aanvallen++;
                begin("kop", "aanval_melee", doel, nu, 2, SNELHEID);
                plan(doel, nu + 2, MAX_KOP, GsAanvalType.PLET);
                geluid(level, SoundEvents.RAVAGER_STEP, 1.2f, 1.2f);
            }
            case "erts" -> {
                aanvallen++;
                begin("erts", "aanval_ertsregen", doel, nu, 3, SNELHEID);
                geluid(level, SoundEvents.RAVAGER_ROAR, 1.0f, 1.6f);
            }
            default -> {
                aanvallen++;
                begin("spuug", "aanval_spuug", doel, nu, 3, SNELHEID);
                toonBot(BOT_GRUIS, true);
                geluid(level, SoundEvents.GRAVEL_BREAK, 1.2f, 0.6f);
            }
        }
    }

    // ---- spuug ------------------------------------------------------------------------------------------------------------------

    /** The grit leaves his mouth: stopped by ore on the line, else rolled now and landing next tick. */
    private void los(ServerLevel level) {
        toonBot(BOT_GRUIS, false);
        ServerPlayer p = speler(level, aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile)) {
            return;
        }
        Vec3 mond = position().add(0, 4.5, 0);
        BlockPos geblokt = ertsOpLijn(GsTick.loper(p).tile);
        laatsteGeblokt = geblokt != null;
        BlockParticleOption gruis = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState());
        if (geblokt != null) {
            boog(level, gruis, mond, Vec3.atCenterOf(geblokt), 1.2, 10);
            level.sendParticles(gruis, geblokt.getX() + 0.5, geblokt.getY() + 0.7, geblokt.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.1);
            GsBericht.stuur(p, "gui.guhs.guhscape.baas3.mijnworm.geblokt");
            return;
        }
        plan(p, aanloopRaak, MAX_SPUUG, GsAanvalType.BOOG);
        boog(level, gruis, mond, p.position().add(0, 0.6, 0), 1.2, 14);
        geluid(level, SoundEvents.LLAMA_SPIT, 1.2f, 0.5f);
    }

    /** The first ore block on the straight line from his middle to tile {@code t}, or null. */
    @Nullable
    public BlockPos ertsOpLijn(BlockPos t) {
        double ax = getX(), az = getZ(), bx = t.getX() + 0.5, bz = t.getZ() + 0.5;
        int n = (int) Math.ceil(Math.max(Math.abs(bx - ax), Math.abs(bz - az)) * 3);
        for (int i = 1; i < n; i++) {
            double f = i / (double) n;
            BlockPos q = BlockPos.containing(ax + (bx - ax) * f, t.getY(), az + (bz - az) * f);
            if (q.getX() == t.getX() && q.getZ() == t.getZ()) {
                break;
            }
            if (ertsblokken.containsKey(q)) {
                return q;
            }
        }
        return null;
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        BlockState st = t.type() == GsAanvalType.BOOG ? Blocks.GRAVEL.defaultBlockState() : Blocks.STONE.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), p.getX(), p.getY() + 0.5, p.getZ(), 16, 0.3, 0.3, 0.3, 0.1);
        if (t.type() == GsAanvalType.PLET) {
            geluid(level, SoundEvents.ANVIL_LAND, 0.5f, 0.6f);
        }
    }

    // ---- ertsregen --------------------------------------------------------------------------------------------------------------

    /** +1 of the ore rain: 6-8 shadows (one on the target's tile); the stones fall at +3. */
    private void schaduwen(ServerLevel level, long nu) {
        if (arena == null) {
            return;
        }
        ServerPlayer p = speler(level, aanloopDoel);
        List<BlockPos> vrij = new ArrayList<>();
        for (BlockPos t : arena.vloerTegels()) {
            if (!onder(t) && !ertsblokken.containsKey(t)) {
                vrij.add(t);
            }
        }
        int n = 6 + getRandom().nextInt(3);
        List<BlockPos> gekozen = new ArrayList<>();
        if (p != null) {
            BlockPos pt = GsTick.loper(p).tile;
            vrij.removeIf(t -> t.getX() == pt.getX() && t.getZ() == pt.getZ());
            if (arena.vloer(pt) && !onder(pt)) {
                gekozen.add(new BlockPos(pt.getX(), arena.voetY(), pt.getZ()));
            }
        }
        while (gekozen.size() < n && !vrij.isEmpty()) {
            gekozen.add(vrij.remove(getRandom().nextInt(vrij.size())));
        }
        for (BlockPos t : gekozen) {
            markeer(level, t, aanloopStart + 3, MIN_ERTS, MAX_ERTS, SCHADUW);
        }
        zeg(level.getPlayers(q -> arena.binnen(GsTick.loper(q).tile)), "gui.guhs.guhscape.baas3.mijnworm.mijn");
    }

    @Override
    protected void vlakWacht(ServerLevel level, Vlak v) {
        if (opduikTegels.contains(v.tile())) {
            return;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.STONE.defaultBlockState()), v.tile().getX() + 0.5, v.tile().getY() + 4.0,
                v.tile().getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0);
    }

    @Override
    protected void vlakGevallen(ServerLevel level, Vlak v) {
        if (opduikTegels.contains(v.tile())) {
            return;
        }
        BlockPos t = v.tile();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), t.getX() + 0.5, t.getY() + 0.3, t.getZ() + 0.5, 12, 0.3,
                0.2, 0.3, 0.1);
        boolean bezet = false;
        for (ServerPlayer p : level.players()) {
            BlockPos q = GsTick.loper(p).tile;
            bezet |= q.getX() == t.getX() && q.getZ() == t.getZ() && Math.abs(q.getY() - t.getY()) <= 1;
        }
        if (!bezet && !onder(t) && level.getBlockState(t).isAir()) {
            level.setBlock(t, ERTSEN[getRandom().nextInt(ERTSEN.length)], Block.UPDATE_CLIENTS);
            ertsblokken.put(t.immutable(), nuTick + ERTS_LIGT);
        }
    }

    @Override
    protected void vlakkenKlaar(ServerLevel level) {
        geluid(level, SoundEvents.STONE_BREAK, 1.4f, 0.5f);
    }

    /** The ore blocks whose time is up crumble. */
    private void ertsTick(ServerLevel level, long nu) {
        for (Iterator<Map.Entry<BlockPos, Long>> it = ertsblokken.entrySet().iterator(); it.hasNext();) {
            Map.Entry<BlockPos, Long> e = it.next();
            if (nu >= e.getValue()) {
                BlockPos t = e.getKey();
                if (isErts(level.getBlockState(t))) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(t)), t.getX() + 0.5, t.getY() + 0.5, t.getZ() + 0.5, 10,
                            0.3, 0.3, 0.3, 0.05);
                    level.setBlock(t, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                it.remove();
            }
        }
    }

    // ---- onderduiken / opduiken ---------------------------------------------------------------------------------------------------

    private void onderduiken(ServerLevel level, List<ServerPlayer> inKamer, long nu) {
        aanvallen = 0;
        aanloop = null;
        duik = 1;
        duikTot = nu + DUIK_TICKS;
        triggerAnim("actie", "onderduiken");
        geluid(level, SoundEvents.ROOTED_DIRT_BREAK, 1.4f, 0.5f);
        stof(level, Blocks.DIRT.defaultBlockState(), 30);
        zeg(inKamer, procent() < 33 ? "gui.guhs.guhscape.baas3.mijnworm.alles" : "gui.guhs.guhscape.baas3.mijnworm.duikt");
    }

    /** Down: the ground trembles on one spot around the target (two below 33 %); he moves under the real one. */
    private void tril(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        zetHouding(ONDER);
        duik = 2;
        klapTick = nu + TRIL_TICKS;
        trilPlekken.clear();
        opduikTegels.clear();
        BlockPos pt = GsTick.loper(doel).tile;
        BlockPos eerste = plekRond(pt);
        if (eerste == null) {
            eerste = tile;
        }
        trilPlekken.add(eerste);
        if (procent() < 33) {
            BlockPos tweede = plekWeg(eerste);
            if (tweede != null) {
                trilPlekken.add(tweede);
            }
        }
        int echt = trilPlekken.size() < 2 ? 0 : echtTest >= 0 ? Math.min(echtTest, 1) : getRandom().nextInt(2);
        echtePlek = trilPlekken.get(echt);
        for (BlockPos m : trilPlekken) {
            for (int dx = 0; dx < 4; dx++) {
                for (int dz = 0; dz < 4; dz++) {
                    BlockPos t = new BlockPos(laag(m.getX()) + dx, m.getY(), laag(m.getZ()) + dz);
                    if (ertsblokken.remove(t) != null && isErts(level.getBlockState(t))) {
                        level.setBlock(t, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    if (m == echtePlek) {
                        opduikTegels.add(t);
                        vlakken.add(new Vlak(t, klapTick, OPDUIK, OPDUIK));
                    }
                }
            }
            toonPlek(level, m, NEP_GROND);
        }
        zetOp(echtePlek);
        triggerAnim("actie", "opduiken");   // (hidden now; its 1.2 s fall on the blow)
        geluid(level, SoundEvents.GRAVEL_HIT, 1.4f, 0.5f);
        for (ServerPlayer p : inKamer) {
            GsBericht.stuur(p, "gui.guhs.guhscape.baas3.mijnworm.tril");
        }
    }

    /** A 4 x 4 spot that fits, with tile {@code pt} on its rim and a free floor tile just outside it next to {@code pt}. */
    @Nullable
    public BlockPos plekRond(BlockPos pt) {
        if (arena == null) {
            return null;
        }
        List<BlockPos> goed = new ArrayList<>();
        for (int ax = pt.getX() - 1; ax <= pt.getX() + 2; ax++) {
            for (int az = pt.getZ() - 1; az <= pt.getZ() + 2; az++) {
                BlockPos m = new BlockPos(ax, arena.voetY(), az);
                if (!arena.past(m, 4)) {
                    continue;
                }
                boolean rand = pt.getX() == laag(ax) || pt.getX() == hoog(ax) || pt.getZ() == laag(az) || pt.getZ() == hoog(az);
                if (rand && uitstap(pt, m) != null) {
                    goed.add(m);
                }
            }
        }
        return goed.isEmpty() ? null : goed.get(getRandom().nextInt(goed.size()));
    }

    /** The free floor tile next to {@code pt} outside the spot with anchor {@code m} (one step out), or null. */
    @Nullable
    public BlockPos uitstap(BlockPos pt, BlockPos m) {
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            BlockPos q = new BlockPos(pt.getX() + d[0], arena.voetY(), pt.getZ() + d[1]);
            boolean binnen = q.getX() >= laag(m.getX()) && q.getX() <= hoog(m.getX()) && q.getZ() >= laag(m.getZ()) && q.getZ() <= hoog(m.getZ());
            if (!binnen && arena.vloer(q) && !ertsblokken.containsKey(q)) {
                return q;
            }
        }
        return null;
    }

    /** A second spot that fits and does not overlap {@code eerste}. */
    @Nullable
    private BlockPos plekWeg(BlockPos eerste) {
        List<BlockPos> goed = new ArrayList<>();
        for (BlockPos t : arena.vloerTegels()) {
            if (arena.past(t, 4) && (Math.abs(t.getX() - eerste.getX()) >= 5 || Math.abs(t.getZ() - eerste.getZ()) >= 5)) {
                goed.add(t);
            }
        }
        return goed.isEmpty() ? null : goed.get(getRandom().nextInt(goed.size()));
    }

    /** Show the 16 floor blocks of a spot as {@code st} (null: real). */
    private void toonPlek(ServerLevel level, BlockPos m, @Nullable BlockState st) {
        for (int dx = 0; dx < 4; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                toonVloer(level, new BlockPos(laag(m.getX()) + dx, m.getY(), laag(m.getZ()) + dz), st);
            }
        }
    }

    private void trilStof(ServerLevel level, BlockPos m) {
        double x = laag(m.getX()) + 2.0, z = laag(m.getZ()) + 2.0;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), x, m.getY() + 0.1, z, 24, 1.2, 0.05, 1.2, 0.1);
        level.sendParticles(ParticleTypes.POOF, x, m.getY() + 0.3, z, 6, 1.2, 0.1, 1.2, 0.01);
    }

    /** Up he comes (the stones on his spot have already hit, see {@link #vlakRaak}). */
    private void klap(ServerLevel level, long nu) {
        for (BlockPos m : trilPlekken) {
            toonPlek(level, m, null);
        }
        trilPlekken.clear();
        opduikTegels.clear();
        duik = 0;
        zetHouding(NORMAAL);
        volgende = nu + 2;
        geluid(level, SoundEvents.RAVAGER_ROAR, 1.4f, 1.2f);
        stof(level, Blocks.STONE.defaultBlockState(), 40);
    }

    @Override
    protected void vlakRaak(ServerLevel level, ServerPlayer p, Vlak v) {
        if (opduikTegels.contains(v.tile())) {
            slinger(level, p);
            GsBericht.stuur(p, "gui.guhs.guhscape.baas3.mijnworm.geslingerd");
        }
    }

    /** Flung {@link #SLINGER} tiles straight away from his middle (only over free floor). */
    void slinger(ServerLevel level, ServerPlayer p) {
        BlockPos van = GsTick.loper(p).tile;
        double dx = van.getX() + 0.5 - getX(), dz = van.getZ() + 0.5 - getZ();
        int sx = Math.abs(dx) >= Math.abs(dz) ? (int) Math.signum(dx) : 0, sz = sx == 0 ? (int) Math.signum(dz) : 0;
        if (sx == 0 && sz == 0) {
            sz = 1;
        }
        GsTick.stop(p);
        List<Vec3> punten = new ArrayList<>();
        BlockPos t = van;
        for (int i = 0; i < SLINGER; i++) {
            BlockPos v = t.offset(sx, 0, sz);
            if (arena == null || !arena.vloer(v) || ertsblokken.containsKey(v)) {
                break;
            }
            t = v;
            punten.add(GsBeweging.stand(level, t).add(0, i == 0 ? 0.8 : i == 1 ? 1.0 : 0.4, 0));
        }
        if (!punten.isEmpty()) {
            punten.add(GsBeweging.stand(level, t));
            GsBeweging.beweegLangs(p, t, punten);
        }
    }

    // ---- GsVechter while under the ground -----------------------------------------------------------------------------------------

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return !verborgen() && super.gsAanvalbaar(p);
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (duik == 1) {
            return new Voorspel((int) Math.max(0, duikTot + TRIL_TICKS - nu), "onder", PAARS);
        }
        if (duik == 2) {
            return new Voorspel((int) Math.max(0, klapTick - nu), "opduiken", PAARS);
        }
        if (aanloop != null) {
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, "spuug".equals(aanloop) ? GEEL : "erts".equals(aanloop) ? ORANJE : ROOD);
        }
        return new Voorspel((int) Math.max(0, volgende - nu), aanvallen >= duikNa() ? "duik" : "rust", aanvallen >= duikNa() ? PAARS : GRIJS);
    }

    @Override
    protected int doodTicks() {
        return 5;
    }

    @Override
    protected void sterf() {
        super.sterf();
        toonBot(BOT_GRUIS, false);
        duik = 0;
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.RAVAGER_DEATH, 1.2f, 1.3f);
            stof(sl, Blocks.DIRT.defaultBlockState(), 40);
        }
    }
}
