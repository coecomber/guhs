package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
import net.minecraft.world.level.block.Blocks;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Ouwe Molshoop (model {@code reuzenmol}, the user's notitie.md + gevechtsdata.json): a short-sighted giant mole with a straw hat in the
 * Molshoopgrot under the Hooilanden, 3 x 3, an attack every 4 ticks.
 * <ul>
 *   <li><b>Klauwen</b> ({@code aanval_melee}, slash, max 21): only when you stand straight next to him; both shovel paws up (the
 *   wind-up), the hit lands 2 ticks after the start (1,2 s), and only if you are still next to him.</li>
 *   <li><b>Aardkluit</b> ({@code aanval_boog}, ranged, max 15): otherwise. He scoops a clod (bone {@code kluit}, hidden except during
 *   this throw), lets go at +2 and it lands at +3. The right protection prayer at landing = 0.</li>
 *   <li><b>Onderduiken</b> at 75 / 50 / 25 %: {@code onderduiken} (3 ticks, not attackable), 3-5 ticks under the floor (he heals a
 *   little), then {@code opduiken} somewhere else, near his target. From the dive on, the floor trembles where he will come up (dark
 *   tiles and earth spraying up): whoever still stands on his 3 x 3 when he surfaces is hit (typeless) and thrown aside.</li>
 *   <li>He walks after you (slowly: one tile every other tick, he is short-sighted).</li>
 * </ul>
 */
public class Reuzenmol extends Baas2Baas {
    public static final GsMonsterStats STATS = new GsMonsterStats("entity.guhs.gs_reuzenmol", 110, 200, 90, 90, 110, 80, 1, 60, 80, 40, 60, 50);
    public static final int SNELHEID = 4, MAX_KLAUW = 21, MAX_KLUIT = 15, OP_MIN = 10, OP_MAX = 20, HEEL_PROCENT = 2;
    /** The optional bone {@code kluit} (shown during the throw). */
    public static final int KLUIT = 1;

    public enum Doen {
        RUST, VECHT, DUIK, ONDER, OP
    }

    public enum Aanval {
        KLAUW, KLUIT
    }

    public Doen doen = Doen.RUST;
    public long doenTot, volgende, opTick;
    @Nullable
    public Aanval aanloop;
    public long aanloopStart;
    @Nullable
    private UUID aanloopDoel;
    public boolean duik75, duik50, duik25;
    @Nullable
    public BlockPos opPlek;

    public Reuzenmol(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return Baas2.MOL;
    }

    @Override
    public GsMonsterStats basisStats() {
        return STATS;
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "aanval_boog", "opduiken", "geraakt"};
    }

    @Override
    protected void resetEigen(ServerLevel level) {
        doen = Doen.RUST;
        aanloop = null;
        duik75 = duik50 = duik25 = false;
        opPlek = null;
        setYRot(0f);
        setYBodyRot(0f);
        setYHeadRot(0f);
    }

    @Override
    public boolean inGevecht() {
        return doen != Doen.RUST;
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        ServerPlayer doel = kiesDoel(inArena);
        if (doel == null) {
            return;
        }
        if (doen == Doen.RUST) {
            doen = Doen.VECHT;
            volgende = nu + 2;
            zeg(inArena, "gui.guhs.guhscape.baas2.mol.wakker");
            geluid(level, SoundEvents.RABBIT_AMBIENT, 1.4f, 0.4f);
        }
        switch (doen) {
            case DUIK -> {
                if (nu >= doenTot) {
                    doen = Doen.ONDER;
                    zetHouding(WEG);
                    zetHoogte(3);
                }
                tril(level);
                return;
            }
            case ONDER -> {
                int heel = Math.max(1, max * HEEL_PROCENT / 100);
                hp = Math.min(max, hp + heel);
                tril(level);
                if (nu >= opTick) {
                    opduiken(level, inArena, nu);
                }
                return;
            }
            case OP -> {
                if (nu >= doenTot) {
                    doen = Doen.VECHT;
                }
                return;
            }
            default -> {
            }
        }
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if (aanloop == Aanval.KLUIT && sinds == 2) {
                los(level, nu);
            }
            if (sinds >= 2) {
                aanloop = null;
                zetToon(0);
            }
            return;
        }
        if (faseWissel(level, inArena, doel, nu)) {
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        if (nu < volgende) {
            if (!naast(pt) && (nu & 1) == 0 || onder(pt)) {
                jaag(1, pt);
            }
            return;
        }
        Aanval a = dwing != null ? Aanval.valueOf(dwing.toUpperCase(java.util.Locale.ROOT)) : naast(pt) ? Aanval.KLAUW : Aanval.KLUIT;
        dwing = null;
        begin(level, a, doel, nu);
    }

    /** 75 / 50 / 25 %: he digs in (one dive, even when two marks are passed at once). */
    private boolean faseWissel(ServerLevel level, List<ServerPlayer> inArena, ServerPlayer doel, long nu) {
        int pct = procent();
        boolean nu75 = !duik75 && pct <= 75, nu50 = !duik50 && pct <= 50, nu25 = !duik25 && pct <= 25;
        if (!nu75 && !nu50 && !nu25) {
            return false;
        }
        duik75 |= nu75;
        duik50 |= nu50;
        duik25 |= nu25;
        fase = duik25 ? 4 : duik50 ? 3 : 2;
        duik(level, inArena, doel, nu);
        return true;
    }

    void duik(ServerLevel level, List<ServerPlayer> inArena, ServerPlayer doel, long nu) {
        doen = Doen.DUIK;
        doenTot = nu + 3;
        aanloop = null;
        treffers.clear();
        zetToon(0);
        zetHouding(DUIKT);
        opPlek = kiesOpPlek(GsTick.loper(doel).tile);
        opTick = nu + 3 + 3 + getRandom().nextInt(3);
        if (opPlek != null) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    markeer(level, opPlek.offset(x, 0, z), Blocks.SOUL_SOIL.defaultBlockState(), opTick);
                }
            }
        }
        geluid(level, SoundEvents.ROOTED_DIRT_BREAK, 1.5f, 0.6f);
        deeltjes(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY() + 0.3, getZ(), 40, 1.2);
        zeg(inArena, "gui.guhs.guhscape.baas2.mol.duik");
    }

    /** A middle tile 4+ away from where he is, his 3 x 3 fitting, as close as can be to his target (never under it if possible). */
    @Nullable
    BlockPos kiesOpPlek(BlockPos doel) {
        if (arena == null) {
            return null;
        }
        List<BlockPos> goed = new ArrayList<>(), rest = new ArrayList<>();
        for (BlockPos m : arena.vloerTegels()) {
            if (!arena.past(m, 1) || Math.max(Math.abs(m.getX() - tile.getX()), Math.abs(m.getZ() - tile.getZ())) < 4) {
                continue;
            }
            int af = Math.max(Math.abs(m.getX() - doel.getX()), Math.abs(m.getZ() - doel.getZ()));
            if (af >= 2 && af <= 4) {
                goed.add(m);
            } else {
                rest.add(m);
            }
        }
        List<BlockPos> uit = goed.isEmpty() ? rest : goed;
        return uit.isEmpty() ? null : uit.get(getRandom().nextInt(uit.size()));
    }

    /** The floor trembles where he will come up: earth sprays, a rumble. */
    private void tril(ServerLevel level) {
        if (opPlek == null) {
            return;
        }
        BlockParticleOption aarde = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
        level.sendParticles(aarde, opPlek.getX() + 0.5, opPlek.getY() + 0.1, opPlek.getZ() + 0.5, 14, 1.0, 0.05, 1.0, 0.15);
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.DIRT.defaultBlockState()), opPlek.getX() + 0.5,
                opPlek.getY() + 0.6, opPlek.getZ() + 0.5, 6, 1.0, 0.2, 1.0, 0);
        level.playSound(null, opPlek.getX() + 0.5, opPlek.getY(), opPlek.getZ() + 0.5, SoundEvents.ROOTED_DIRT_HIT,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.0f, 0.5f);
    }

    /** Up again on his new spot: whoever stands on it is hit and thrown aside. */
    void opduiken(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        BlockPos p = opPlek != null ? opPlek : tile;
        opPlek = null;
        hoogte = 3;
        zetOp(p);
        zetHoogte(0);
        zetHouding(NORMAAL);
        triggerAnim("actie", "opduiken");
        doen = Doen.OP;
        doenTot = nu + 3;
        volgende = nu + 3;
        for (ServerPlayer s : inArena) {
            BlockPos t = GsTick.loper(s).tile;
            if (onder(t) && GsGevecht.hp(s) > 0) {
                Baas2.raak(s, this, OP_MIN + getRandom().nextInt(OP_MAX - OP_MIN + 1), GsAanvalType.ONWEERBAAR);
                BlockPos weg = wegVan(t);
                if (weg != null && GsGevecht.hp(s) > 0 && arena != null && arena.binnen(GsTick.loper(s).tile)) {
                    zetSpeler(s, weg);
                }
            }
        }
        ServerPlayer doel = kiesDoel(inArena);
        if (doel != null) {
            kijkNaar(doel.position());
        }
        geluid(level, SoundEvents.ROOTED_DIRT_BREAK, 1.6f, 0.5f);
        deeltjes(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY() + 0.5, getZ(), 60, 1.4);
    }

    /** The nearest floor tile out of his 3 x 3 (for a guh he surfaced under). */
    @Nullable
    private BlockPos wegVan(BlockPos t) {
        if (arena == null) {
            return null;
        }
        BlockPos best = null;
        double bestAf = Double.MAX_VALUE;
        for (BlockPos q : arena.vloerTegels()) {
            if (onder(q)) {
                continue;
            }
            double af = q.distSqr(t);
            if (af < bestAf) {
                bestAf = af;
                best = q;
            }
        }
        return best;
    }

    private void begin(ServerLevel level, Aanval a, ServerPlayer doel, long nu) {
        aanloop = a;
        aanloopStart = nu;
        aanloopDoel = doel.getUUID();
        volgende = nu + SNELHEID;
        kijkNaar(doel.position());
        if (a == Aanval.KLAUW) {
            triggerAnim("actie", "aanval_melee");
            geluid(level, SoundEvents.RAVAGER_ATTACK, 0.8f, 1.6f);
            deeltjes(level, ParticleTypes.CRIT, getX(), getY() + 1.2, getZ(), 10, 0.8);
            int d = GsSchade.rol(STATS, doel, GsAanvalType.HAK, MAX_KLAUW);
            plan(doel, nu + 2, d, GsAanvalType.HAK, Baas2Payloads.Teller.KLAP);
        } else {
            triggerAnim("actie", "aanval_boog");
            zetToon(KLUIT);
            geluid(level, SoundEvents.ROOTED_DIRT_PLACE, 1.4f, 0.6f);
        }
    }

    /** The clod leaves his paw: rolled now, it lands next tick (the prayer counts then). */
    private void los(ServerLevel level, long nu) {
        ServerPlayer p = aanloopDoel == null ? null : level.getServer().getPlayerList().getPlayer(aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile)) {
            return;
        }
        int d = GsSchade.rol(STATS, p, GsAanvalType.BOOG, MAX_KLUIT);
        plan(p, nu + 1, d, GsAanvalType.BOOG, Baas2Payloads.Teller.BOOG);
        spoor(level, bek(0.8, 1.6), p.position().add(0, 0.6, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), 1.4);
        geluid(level, SoundEvents.SNOWBALL_THROW, 1.0f, 0.5f);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        if (t.type() == GsAanvalType.BOOG) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), p.getX(), p.getY() + 0.8, p.getZ(),
                    16, 0.3, 0.3, 0.3, 0.1);
        }
    }

    @Override
    public int[] teller(long nu) {
        if (dood || doen == Doen.RUST) {
            return new int[] {-1, -1};
        }
        if (doen == Doen.DUIK || doen == Doen.ONDER) {
            return new int[] {(int) Math.max(0, opTick - nu), Baas2Payloads.Teller.ONDER};
        }
        if (aanloop != null) {
            long raak = aanloopStart + (aanloop == Aanval.KLAUW ? 2 : 3);
            return new int[] {(int) Math.max(0, raak - nu), aanloop == Aanval.KLAUW ? Baas2Payloads.Teller.KLAP : Baas2Payloads.Teller.BOOG};
        }
        return new int[] {(int) Math.max(0, volgende - nu) + 2, Baas2Payloads.Teller.KLAP};
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return super.gsAanvalbaar(p) && doen != Doen.DUIK && doen != Doen.ONDER;
    }

    @Override
    public boolean gsEvenWachten(ServerPlayer p) {
        return !dood && (doen == Doen.DUIK || doen == Doen.ONDER || doen == Doen.OP);   // (wait for him to come up)
    }

    @Override
    protected void geraaktAnim() {
        if (aanloop == null && doen == Doen.VECHT) {
            triggerAnim("actie", "geraakt");
        }
    }

    @Override
    protected void sterfNu(ServerLevel level) {
        sterf(level, 4);
        aanloop = null;
        geluid(level, SoundEvents.RABBIT_DEATH, 1.5f, 0.4f);
        deeltjes(level, ParticleTypes.POOF, getX(), getY() + 1.5, getZ(), 12, 0.6);
    }
}
