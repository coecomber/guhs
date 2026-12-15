package nl.juiced.guhs.feature.guhscape.baas;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.geckolib.animation.RawAnimation;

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
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Spierbal (the user's model and notitie.md, gevechtsdata.json): a gym bull with a champion's belt in De Stierenwei. 3 x 3, cb 35,
 * 80 Levenspunten.
 * <ul>
 *   <li><b>Kopstoot</b> ({@code aanval_melee}, crush, max 3, every 5 ticks, hits at +2): Scherm tegen Klappen = 0.</li>
 *   <li>After 4-5 of those a <b>special</b> that goes through every prayer (typeless; its max grows with your max Levenspunten, 19 at
 *   99):
 *   <ul>
 *     <li><b>Charge</b> ({@code charge_windup} 3 ticks of growling and scraping, then {@code charge}): the lane he will storm along (4
 *     tiles, his width) is marked on the grass; at +3 he storms. Step out of the lane. A trough stops him (dazed for 2 ticks).</li>
 *     <li><b>Hoefslag</b> ({@code slam}, 4 ticks of snorting and rearing): a line or an L of 3 tiles around you is marked, at +4 he
 *     lands on it; 1-3 times, each time on your new tile. Only within 3 tiles of him.</li>
 *   </ul>
 *   After a special that hit somebody: {@code flex}.</li>
 *   <li>Between the troughs (a nook 4 deep) neither his head nor his specials reach you.</li>
 * </ul>
 */
public class Spierbal extends GsBaas {
    public static final int LEVEL = 35, HP = 80, SNELHEID = 5, MAX_KOP = 3, MAX_SPECIAL = 19, CHARGE_LENGTE = 4, SLAM_BEREIK = 3;
    public static final int RENT = 1, VERDWAASD = 2;
    private static final BlockState MARKERING = Blocks.RED_CONCRETE.defaultBlockState();
    /** Game tests: the next special is this one ("charge" / "slam"), null = the dice. */
    public static String specialTest = null;

    private int kopstoten, tot;
    private int slamsOver;
    private boolean raakte;
    private long verdwaasdTot = -1, chargeTot = -1;
    /** The charge: its direction and how far it gets. */
    private int cx, cz, cn;

    public Spierbal(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "spierbal";
    }

    @Override
    public int maat() {
        return 3;
    }

    @Override
    public int basisHp() {
        return HP;
    }

    @Override
    protected GsMonsterStats stats(int maxHp) {
        return new GsMonsterStats("entity.guhs.gs_spierbal", LEVEL, maxHp, 30, 30, 15, 1, 1, 10, 10, 10, 10, 10);
    }

    @Override
    protected String introAnim() {
        return "flex";
    }

    @Override
    protected int introTicks() {
        return 4;
    }

    @Override
    protected void wordtWakker(ServerLevel level, long nu) {
        geluid(level, SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC).ambientSound().value(), 1.4f, 0.5f);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "charge_windup", "slam", "flex"};
    }

    private static final RawAnimation CHARGE = RawAnimation.begin().thenLoop("charge");

    @Override
    protected RawAnimation basisAnim(int h) {
        return h == RENT ? CHARGE : null;
    }

    @Override
    protected void opReset(ServerLevel level) {
        kopstoten = 0;
        tot = 4 + getRandom().nextInt(2);
        slamsOver = 0;
        verdwaasdTot = chargeTot = -1;
    }

    /** The max of a special against this guh (scales with your Levenspunten: 19 at 99). */
    public static int specialMax(ServerPlayer p) {
        return Math.max(5, Math.round(MAX_SPECIAL * GsGevecht.maxHp(p) / 99f));
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        if (chargeTot >= 0) {
            if (nu >= chargeTot) {
                chargeTot = -1;
                zetHouding(cn < CHARGE_LENGTE ? VERDWAASD : NORMAAL);
                if (cn < CHARGE_LENGTE) {
                    verdwaasdTot = nu + 2;
                    geluid(level, SoundEvents.WOOD_BREAK, 1.2f, 0.6f);
                    level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.4, getZ(), 12, 0.5, 0.2, 0.5, 0.05);
                    zeg(inKamer, "gui.guhs.guhscape.baas.spierbal.bots");
                }
                naSpecial();
            }
            return;
        }
        if (nu < verdwaasdTot) {
            return;
        }
        zetHouding(NORMAAL);
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if ("charge".equals(aanloop) && sinds == 3) {
                storm(level, nu);
                return;
            }
            if (nu >= aanloopRaak) {
                String was = aanloop;
                aanloop = null;
                if ("slam".equals(was)) {
                    if (--slamsOver > 0) {
                        volgende = nu;   // (again, on your new tile)
                    } else {
                        naSpecial();
                    }
                }
            }
            if (aanloop != null || slamsOver <= 0) {
                return;
            }
        }
        BlockPos pt = GsTick.loper(doel).tile;
        if (slamsOver <= 0 && (onder(pt) || !naast(pt))) {
            jaag(1, pt);
        }
        if (nu < volgende) {
            return;
        }
        String s = dwing;
        dwing = null;
        if (s == null) {
            if (slamsOver > 0) {
                s = "slam";
            } else if (kopstoten >= tot) {
                s = specialTest != null ? specialTest : getRandom().nextBoolean() ? "charge" : "slam";
            } else {
                s = "kop";
            }
        }
        if ("slam".equals(s) && afstand(pt) > SLAM_BEREIK) {
            s = "charge";   // (out of reach of his hooves: he charges instead)
        }
        switch (s) {
            case "charge" -> begin(level, doel, nu, true);
            case "slam" -> begin(level, doel, nu, false);
            default -> {
                if (!naast(pt)) {
                    return;
                }
                begin("kop", "aanval_melee", doel, nu, 2, SNELHEID);
                plan(doel, nu + 2, MAX_KOP, GsAanvalType.PLET);
                kopstoten++;
                geluid(level, SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC).ambientSound().value(), 1.0f, 0.7f);
            }
        }
    }

    /** A special starts: its wind-up and the marked tiles. */
    private void begin(ServerLevel level, ServerPlayer doel, long nu, boolean charge) {
        kopstoten = 0;
        tot = 4 + getRandom().nextInt(2);
        raakte = false;
        BlockPos pt = GsTick.loper(doel).tile;
        int max = specialMax(doel);
        if (charge) {
            begin("charge", "charge_windup", doel, nu, 3, 3 + 1 + SNELHEID);
            double dx = pt.getX() - tile.getX(), dz = pt.getZ() - tile.getZ();
            cx = Math.abs(dx) >= Math.abs(dz) ? (int) Math.signum(dx) : 0;
            cz = cx == 0 ? (int) Math.signum(dz) : 0;
            if (cx == 0 && cz == 0) {
                cz = 1;
            }
            setYRot((float) (cx != 0 ? (cx > 0 ? -90 : 90) : (cz > 0 ? 0 : 180)));
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            Set<BlockPos> baan = new LinkedHashSet<>();
            BlockPos m = tile;
            cn = 0;
            for (int i = 0; i < CHARGE_LENGTE && arena != null && arena.past(m.offset(cx, 0, cz), maat()); i++) {
                m = m.offset(cx, 0, cz);
                cn++;
                for (int x = laag(m.getX()); x <= hoog(m.getX()); x++) {
                    for (int z = laag(m.getZ()); z <= hoog(m.getZ()); z++) {
                        BlockPos q = new BlockPos(x, tile.getY(), z);
                        if (!onder(q)) {
                            baan.add(q);
                        }
                    }
                }
            }
            for (BlockPos q : baan) {
                markeer(level, q, nu + 3, 1, max, MARKERING);
            }
            geluid(level, SoundEvents.RAVAGER_AMBIENT, 1.4f, 0.6f);
            stof(level, Blocks.DIRT.defaultBlockState(), 16);
        } else {
            if (slamsOver <= 0) {
                slamsOver = 1 + getRandom().nextInt(3);
            }
            begin("slam", "slam", doel, nu, 4, 5);
            for (BlockPos q : slamVorm(pt, getRandom().nextBoolean())) {
                if (arena != null && arena.vloer(q) && !onder(q)) {
                    markeer(level, q, nu + 4, 1, max, MARKERING);
                }
            }
            geluid(level, SoundEvents.HORSE_BREATHE, 1.4f, 0.5f);
        }
    }

    /** A line (along the way from him to you) or an L of 3 tiles, always on your tile. */
    List<BlockPos> slamVorm(BlockPos pt, boolean l) {
        double dx = pt.getX() + 0.5 - getX(), dz = pt.getZ() + 0.5 - getZ();
        int ax = Math.abs(dx) >= Math.abs(dz) ? (int) Math.signum(dx) : 0, az = ax == 0 ? (int) Math.signum(dz) : 0;
        if (ax == 0 && az == 0) {
            az = 1;
        }
        List<BlockPos> uit = new ArrayList<>();
        uit.add(pt);
        if (l) {
            uit.add(pt.offset(-ax, 0, -az));
            uit.add(pt.offset(az, 0, ax));   // (the foot of the L, sideways)
        } else {
            uit.add(pt.offset(-ax, 0, -az));
            uit.add(pt.offset(ax, 0, az));
        }
        return uit;
    }

    /** The charge: he storms along his lane within this game tick (the marked tiles fall now too). */
    private void storm(ServerLevel level, long nu) {
        aanloop = null;
        if (cn > 0) {
            loopNaar(tile.offset(cx * cn, 0, cz * cn), GsTick.SERVER_TICKS);
        }
        zetHouding(RENT);
        chargeTot = nu + 1;
        geluid(level, SoundEvents.RAVAGER_ROAR, 1.2f, 1.2f);
        stof(level, Blocks.DIRT.defaultBlockState(), 24);
    }

    private void naSpecial() {
        slamsOver = 0;
        volgende = Math.max(volgende, nuTick + 2);
        if (raakte) {
            triggerAnim("actie", "flex");
        }
    }

    @Override
    protected void vlakWacht(ServerLevel level, Vlak v) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), v.tile().getX() + 0.5, v.tile().getY() + 0.1,
                v.tile().getZ() + 0.5, 2, 0.3, 0.02, 0.3, 0);
    }

    @Override
    protected void vlakRaak(ServerLevel level, ServerPlayer p, Vlak v) {
        raakte = true;
    }

    @Override
    protected void vlakkenKlaar(ServerLevel level) {
        geluid(level, SoundEvents.ANVIL_LAND, 0.5f, 0.6f);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        level.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 0.8, p.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (chargeTot >= 0 || nu < verdwaasdTot) {
            return new Voorspel((int) Math.max(0, Math.max(chargeTot, verdwaasdTot) - nu), "verdwaasd", GRIJS);
        }
        if (aanloop != null) {
            int kleur = "kop".equals(aanloop) ? ROOD : GRIJS;
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, kleur);
        }
        return new Voorspel((int) Math.max(0, volgende - nu), kopstoten >= tot ? "special" : "rust", kopstoten >= tot ? ORANJE : GRIJS);
    }

    @Override
    protected void sterf() {
        super.sterf();
        chargeTot = -1;
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC).deathSound().value(), 1.4f, 0.5f);
        }
    }
}
