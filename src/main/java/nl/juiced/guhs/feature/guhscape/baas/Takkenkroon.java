package nl.juiced.guhs.feature.guhscape.baas;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpBezig;

/**
 * Takkenkroon (the user's model and notitie.md, gevechtsdata.json): a giant who crowned himself with a bird's nest, asleep in Het
 * Keienhol. 2 x 2, cb 100, 140 Levenspunten, an attack every 6 ticks.
 * <ul>
 *   <li><b>Knots</b> ({@code aanval_melee}, crush, max 22): the club high above his head, hits 2 ticks after the start. 25 % of the
 *   slams push you 2 tiles back; half of those knock you down (2 ticks you cannot act).</li>
 *   <li><b>Kei</b> ({@code aanval_boog}, ranged, max 26): he picks up a rock (bone {@code kei}, hidden otherwise), lets go at +2, it hits
 *   at +3.</li>
 *   <li><b>His choice</b> (the brief: "op basis van je gebed en of je naast hem staat"): far away always a rock; next to him mostly the
 *   club (75 %), but when you pray against melee he throws a rock at point-blank range more often (60 %), when you pray against
 *   ranged he slams almost always (90 %). Not next to him for 4 ticks: he walks to you.</li>
 * </ul>
 */
public class Takkenkroon extends GsBaas {
    public static final int LEVEL = 100, HP = 140, SNELHEID = 6, MAX_KNOTS = 22, MAX_KEI = 26, BEREIK_KEI = 10;
    public static final int BOT_KEI = 0;
    /** Chances (percent) of the club next to him: normal, praying against melee, praying against ranged. */
    public static final int KNOTS_GEWOON = 75, KNOTS_MELEEGEBED = 40, KNOTS_BOOGGEBED = 90;
    /** Push back: 1 in 4 slams; knocked down: half of those. */
    public static final int DUW_KANS = 25, VAL_KANS = 50, VAL_TICKS = 2;
    /** Game tests: always (true) / never (false) push; null = the dice. */
    public static Boolean duwTest = null;

    private long nietNaastSinds = -1;

    public Takkenkroon(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "takkenkroon";
    }

    @Override
    public int maat() {
        return 2;
    }

    @Override
    public int basisHp() {
        return HP;
    }

    @Override
    protected GsMonsterStats stats(int maxHp) {
        return new GsMonsterStats("entity.guhs.gs_takkenkroon", LEVEL, maxHp, 90, 100, 60, 80, 1, 30, 30, 40, 50, 10);
    }

    @Override
    protected String introAnim() {
        return "brul";
    }

    @Override
    protected int introTicks() {
        return 4;
    }

    @Override
    protected void wordtWakker(ServerLevel level, long nu) {
        geluid(level, SoundEvents.RAVAGER_ROAR, 1.2f, 0.7f);
        stof(level, Blocks.GRAVEL.defaultBlockState(), 30);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "aanval_boog"};
    }

    @Override
    protected void opReset(ServerLevel level) {
        nietNaastSinds = -1;
    }

    /** Which attack he picks now (the brief: on your prayer and whether you stand next to him). */
    public String kies(ServerPlayer p, boolean naast) {
        if (!naast) {
            return "kei";
        }
        int kans = GsGebeden.beschermt(p, GsAanvalType.PLET) ? KNOTS_MELEEGEBED : GsGebeden.beschermt(p, GsAanvalType.BOOG) ? KNOTS_BOOGGEBED : KNOTS_GEWOON;
        return getRandom().nextInt(100) < kans ? "knots" : "kei";
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if ("kei".equals(aanloop) && sinds == 2) {
                los(level);
            }
            if (nu >= aanloopRaak) {
                aanloop = null;
            }
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        boolean naast = naast(pt);
        if (naast) {
            nietNaastSinds = -1;
        } else if (nietNaastSinds < 0) {
            nietNaastSinds = nu;
        }
        if (onder(pt) || !naast && nietNaastSinds >= 0 && nu - nietNaastSinds >= 4) {
            jaag(1, pt);   // (too long away from him: he comes to you)
            naast = naast(pt);
        }
        if (nu < volgende) {
            return;
        }
        String s = dwing != null ? dwing : kies(doel, naast);
        dwing = null;
        if ("knots".equals(s) && !naast) {
            s = "kei";
        }
        if ("kei".equals(s) && afstand(pt) > BEREIK_KEI) {
            jaag(1, pt);
            return;
        }
        if ("knots".equals(s)) {
            begin("knots", "aanval_melee", doel, nu, 2, SNELHEID);
            plan(doel, nu + 2, MAX_KNOTS, GsAanvalType.PLET);
            geluid(level, SoundEvents.RAVAGER_STEP, 1.2f, 0.6f);
            deeltjes(level, ParticleTypes.CRIT, getX(), getY() + 3.0, getZ(), 10, 0.6);
        } else {
            begin("kei", "aanval_boog", doel, nu, 3, SNELHEID);
            toonBot(BOT_KEI, true);
            geluid(level, SoundEvents.STONE_BREAK, 1.0f, 0.6f);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), getX(), getY() + 0.2, getZ(), 12, 0.6, 0.1,
                    0.6, 0.1);
        }
    }

    /** The rock leaves his hand: rolled now, lands next tick. */
    private void los(ServerLevel level) {
        toonBot(BOT_KEI, false);
        ServerPlayer p = speler(level, aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile)) {
            return;
        }
        plan(p, aanloopRaak, MAX_KEI, GsAanvalType.BOOG);
        boog(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), position().add(0, 3.0, 0), p.position().add(0, 0.6, 0), 1.5, 14);
        geluid(level, SoundEvents.SNOWBALL_THROW, 1.2f, 0.4f);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        if (t.type() == GsAanvalType.BOOG) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), p.getX(), p.getY() + 0.6, p.getZ(), 16, 0.3, 0.3,
                    0.3, 0.1);
            return;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), p.getX(), p.getY() + 0.1, p.getZ(), 20, 0.5, 0.1, 0.5,
                0.1);
        geluid(level, SoundEvents.ANVIL_LAND, 0.6f, 0.5f);
        boolean duw = duwTest != null ? duwTest : getRandom().nextInt(100) < DUW_KANS;
        if (duw && GsTick.loper(p).tile != null) {
            duw(level, p);
        }
    }

    /** Pushed 2 tiles straight away from him (only over floor), sometimes knocked down. */
    void duw(ServerLevel level, ServerPlayer p) {
        BlockPos van = GsTick.loper(p).tile;
        double dx = van.getX() + 0.5 - getX(), dz = van.getZ() + 0.5 - getZ();
        int sx = Math.abs(dx) >= Math.abs(dz) ? (int) Math.signum(dx) : 0, sz = sx == 0 ? (int) Math.signum(dz) : 0;
        if (sx == 0 && sz == 0) {
            sz = 1;
        }
        GsTick.stop(p);
        List<Vec3> punten = new ArrayList<>();
        BlockPos t = van;
        for (int i = 0; i < 2; i++) {
            BlockPos v = t.offset(sx, 0, sz);
            if (arena == null || !arena.vloer(v)) {
                break;
            }
            t = v;
            punten.add(GsBeweging.stand(level, t));
        }
        if (!punten.isEmpty()) {
            GsBeweging.beweegLangs(p, t, punten);
        }
        boolean val = duwTest != null ? duwTest : getRandom().nextInt(100) < VAL_KANS;
        if (val) {
            DorpBezig.zet(p, VAL_TICKS, true);
            GsBericht.stuur(p, "gui.guhs.guhscape.baas.takkenkroon.neer");
        } else {
            GsBericht.stuur(p, "gui.guhs.guhscape.baas.takkenkroon.duw");
        }
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (aanloop != null) {
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, "kei".equals(aanloop) ? GEEL : ROOD);
        }
        return new Voorspel((int) Math.max(0, volgende - nu), "rust", GRIJS);
    }

    @Override
    protected void sterf() {
        super.sterf();
        toonBot(BOT_KEI, false);
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.RAVAGER_DEATH, 1.2f, 0.8f);
            stof(sl, Blocks.GRAVEL.defaultBlockState(), 30);
        }
    }
}
