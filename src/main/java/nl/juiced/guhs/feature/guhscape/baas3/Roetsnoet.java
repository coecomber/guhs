package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Roetsnoet (the user's draak model with texture {@code draak_roetsnoet}, notitie.md, gevechtsdata.json variant {@code roetsnoet}): a
 * soot-black dragon who set his own island on fire by accident. 4 x 4 (drawn at 1.1), cb 85, 90 Levenspunten, an attack every 4
 * ticks.
 * <ul>
 *   <li><b>Brul</b> as the intro.</li>
 *   <li><b>Klauw</b> ({@code aanval_melee}, slash, max 8, hits at +1) only when you stand next to him; otherwise <b>vuur</b>
 *   ({@code vuur}, magic, max 70, hits at +2): Scherm tegen Toverij blocks it.</li>
 *   <li><b>Vuurstraal</b> (his own mechanic, every 4th attack): a lane 3 wide from him toward you glows orange for 2 ticks, then
 *   burns (typeless 15-25, through every prayer) and keeps burning for 3 ticks (1-4 a tick on it). Step out sideways.</li>
 *   <li>At 0 {@code eindval} instead of {@code dood}: he falls dramatically onto his side.</li>
 * </ul>
 * Walks after you (breadth-first, around the stumps) when you are out of fire range.
 */
public class Roetsnoet extends GsBaas3 {
    public static final int LEVEL = 85, HP = 90, SNELHEID = 4, MAX_KLAUW = 8, MAX_VUUR = 70, BEREIK_VUUR = 8;
    public static final int STRAAL_ELKE = 4, STRAAL_MIN = 15, STRAAL_MAX = 25, BRAND_TICKS = 3, BRAND_MIN = 1, BRAND_MAX = 4;
    static final BlockState GLOED = Blocks.ORANGE_CONCRETE.defaultBlockState(), BRAND = Blocks.MAGMA_BLOCK.defaultBlockState();

    public int aanvallen;
    /** Burning tiles of the last fire lane: tile -> until. */
    public final Map<BlockPos, Long> brand = new LinkedHashMap<>();

    public Roetsnoet(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "roetsnoet";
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
        return new GsMonsterStats("entity.guhs.gs_roetsnoet", LEVEL, maxHp, 70, 70, 70, 1, 70, 40, 50, 50, 40, 30);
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
        geluid(level, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 1.3f);
        deeltjes(level, ParticleTypes.LARGE_SMOKE, getX(), getY() + 2.5, getZ(), 30, 1.2);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "vuur"};
    }

    @Override
    protected String doodAnim() {
        return "eindval";
    }

    @Override
    protected int doodTicks() {
        return 4;
    }

    @Override
    protected void opReset(ServerLevel level) {
        aanvallen = 0;
    }

    @Override
    protected void ruimOp(ServerLevel level) {
        for (BlockPos t : brand.keySet()) {
            toonVloer(level, t, null);
        }
        brand.clear();
        super.ruimOp(level);
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        brandTick(level, nu);
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if ("vuur".equals(aanloop) && sinds == 2) {
                adem(level, doel);
            }
            if ("straal".equals(aanloop) && sinds == 2) {
                geluid(level, SoundEvents.BLAZE_SHOOT, 1.4f, 0.6f);
            }
            if (nu >= aanloopRaak) {
                aanloop = null;
            }
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        if (onder(pt) || afstand(pt) > BEREIK_VUUR) {
            jaag(1, pt);
        }
        if (nu < volgende) {
            return;
        }
        boolean naast = naast(pt);
        String s = dwing;
        dwing = null;
        if (s == null) {
            s = (aanvallen + 1) % STRAAL_ELKE == 0 ? "straal" : naast ? "klauw" : "vuur";
        }
        if ("klauw".equals(s) && !naast) {
            s = "vuur";
        }
        if (afstand(pt) > BEREIK_VUUR || onder(pt) && !"klauw".equals(s)) {
            return;
        }
        aanvallen++;
        switch (s) {
            case "klauw" -> {
                begin("klauw", "aanval_melee", doel, nu, 1, SNELHEID);
                plan(doel, nu + 1, MAX_KLAUW, GsAanvalType.HAK);
                geluid(level, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.6f);
            }
            case "straal" -> {
                begin("straal", "vuur", doel, nu, 2, SNELHEID);
                for (BlockPos t : baan(pt)) {
                    markeer(level, t, nu + 2, STRAAL_MIN, STRAAL_MAX, GLOED);
                }
                geluid(level, SoundEvents.BLAZE_AMBIENT, 1.4f, 0.5f);
                zeg(inKamer, "gui.guhs.guhscape.baas3.roetsnoet.straal");
            }
            default -> {
                begin("vuur", "vuur", doel, nu, 2, SNELHEID);
                plan(doel, nu + 2, MAX_VUUR, GsAanvalType.MAGIE);
                geluid(level, SoundEvents.BLAZE_AMBIENT, 1.0f, 0.8f);
            }
        }
    }

    /** The fire lane: 3 wide around the target's line, from his body straight toward the target to the end of the room. */
    public List<BlockPos> baan(BlockPos pt) {
        List<BlockPos> l = new ArrayList<>();
        if (arena == null) {
            return l;
        }
        double dx = pt.getX() + 0.5 - getX(), dz = pt.getZ() + 0.5 - getZ();
        boolean langsX = Math.abs(dx) >= Math.abs(dz);
        int s = (int) Math.signum(langsX ? dx : dz);
        if (s == 0) {
            s = 1;
        }
        int start = langsX ? (s > 0 ? hoog(tile.getX()) + 1 : laag(tile.getX()) - 1) : (s > 0 ? hoog(tile.getZ()) + 1 : laag(tile.getZ()) - 1);
        int midden = langsX ? pt.getZ() : pt.getX();
        for (int k = 0; k < 40; k++) {
            int a = start + k * s;
            boolean iets = false;
            for (int w = -1; w <= 1; w++) {
                BlockPos t = langsX ? new BlockPos(a, arena.voetY(), midden + w) : new BlockPos(midden + w, arena.voetY(), a);
                if (arena.binnen(t)) {
                    iets = true;
                    if (arena.vloer(t)) {
                        l.add(t);
                    }
                }
            }
            if (!iets) {
                break;
            }
        }
        return l;
    }

    /** The breath of a normal fire attack (the hit was rolled at the start). */
    private void adem(ServerLevel level, ServerPlayer p) {
        Vec3 bek = position().add(0, 2.6, 0).add(getLookAngle().scale(2.2));
        Vec3 doel = p.position().add(0, 0.8, 0);
        for (int i = 0; i <= 16; i++) {
            Vec3 q = bek.lerp(doel, i / 16.0);
            level.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 3, 0.12, 0.12, 0.12, 0.01);
        }
        geluid(level, SoundEvents.FIRECHARGE_USE, 1.2f, 0.7f);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        if (t.type() == GsAanvalType.MAGIE) {
            level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 0.8, p.getZ(), 20, 0.3, 0.5, 0.3, 0.03);
            if (echt == 0 && t.schade() > 0) {
                GsBericht.stuur(p, "gui.guhs.guhscape.baas3.roetsnoet.geblust");
            }
        }
    }

    @Override
    protected void vlakWacht(ServerLevel level, Vlak v) {
        level.sendParticles(ParticleTypes.SMALL_FLAME, v.tile().getX() + 0.5, v.tile().getY() + 0.1, v.tile().getZ() + 0.5, 1, 0.3, 0, 0.3, 0.005);
    }

    @Override
    protected void vlakGevallen(ServerLevel level, Vlak v) {
        BlockPos t = v.tile();
        brand.put(t.immutable(), nuTick + BRAND_TICKS);
        toonVloer(level, t, BRAND);
        level.sendParticles(ParticleTypes.FLAME, t.getX() + 0.5, t.getY() + 0.3, t.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
    }

    @Override
    protected void vlakRaak(ServerLevel level, ServerPlayer p, Vlak v) {
        GsBericht.stuur(p, "gui.guhs.guhscape.baas3.roetsnoet.verbrand");
    }

    /** The burning lane: 1-4 typeless a tick on it, then it goes out. */
    private void brandTick(ServerLevel level, long nu) {
        for (Iterator<Map.Entry<BlockPos, Long>> it = brand.entrySet().iterator(); it.hasNext();) {
            Map.Entry<BlockPos, Long> e = it.next();
            BlockPos t = e.getKey();
            if (nu >= e.getValue()) {
                toonVloer(level, t, null);
                level.sendParticles(ParticleTypes.SMOKE, t.getX() + 0.5, t.getY() + 0.2, t.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 0.01);
                it.remove();
                continue;
            }
            level.sendParticles(ParticleTypes.FLAME, t.getX() + 0.5, t.getY() + 0.2, t.getZ() + 0.5, 2, 0.3, 0.1, 0.3, 0.01);
            for (ServerPlayer p : level.players()) {
                BlockPos q = GsTick.loper(p).tile;
                if (q.getX() == t.getX() && q.getZ() == t.getZ() && Math.abs(q.getY() - t.getY()) <= 1 && GsGevecht.hp(p) > 0 && arena != null
                        && arena.inArena(q) && e.getValue() - nu < BRAND_TICKS) {
                    GsSchade.opSpeler(p, this, BRAND_MIN + getRandom().nextInt(BRAND_MAX - BRAND_MIN + 1), GsAanvalType.ONWEERBAAR);
                }
            }
        }
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (aanloop != null) {
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, "straal".equals(aanloop) ? ORANJE : "vuur".equals(aanloop) ? PAARS : ROOD);
        }
        boolean straal = (aanvallen + 1) % STRAAL_ELKE == 0;
        return new Voorspel((int) Math.max(0, volgende - nu), straal ? "straal" : "rust", straal ? ORANJE : GRIJS);
    }

    @Override
    protected void sterf() {
        super.sterf();
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.ENDER_DRAGON_HURT, 1.0f, 0.7f);
            deeltjes(sl, ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 40, 1.5);
        }
    }
}
