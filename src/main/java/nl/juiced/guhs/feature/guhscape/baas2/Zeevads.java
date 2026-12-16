package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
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

/**
 * De Zeevads (model {@code zeevads}, the user's notitie.md + gevechtsdata.json): a purple sea serpent with guh ears at the Meeuwenrotsen.
 * Everything under y = 0 of the model is under water; you fight him from the rocks and the pier. His head is a 3 x 3 (the logical
 * tile), the body trails behind in the sea. An attack every 5 ticks (4 from 33 %).
 * <ul>
 *   <li><b>Kopstoot</b> ({@code aanval_melee}, crush, max 25): only when you are within 2 tiles of his head (at the edge); the hit
 *   lands 2 ticks after the start and only if you are still that close.</li>
 *   <li><b>Waterstraal</b> ({@code aanval_magie}, magic, max 30): from anywhere; let go at +2, lands at +3.</li>
 *   <li><b>Staartgolf</b> ({@code aanval_golf}, typeless, 15-35), from 66 % every third attack: the tail rises (the wind-up), the
 *   row of tiles you stand in turns light blue at once and the wave washes over it 3 ticks after the start (1,8 s). Step out of the row.</li>
 *   <li><b>Onderduiken</b> at 66 % and 33 %: {@code onderduiken} (3 ticks), 3 ticks under, then {@code opduiken} at another spot
 *   ({@link Baas2Arena#ZEE_PLEKKEN}); from 33 % he attacks faster. Some spots are next to the pier or the rocks (melee can reach his
 *   head there), some far out (only bow and magic).</li>
 * </ul>
 * He waits under water until a guh steps onto the rocks, then surfaces.
 */
public class Zeevads extends Baas2Baas {
    public static final GsMonsterStats STATS = new GsMonsterStats("entity.guhs.gs_zeevads", 150, 400, 120, 120, 100, 1, 130, 60, 60, 60, 90, 40);
    public static final int MAX_KOP = 25, MAX_STRAAL = 30, GOLF_MIN = 15, GOLF_MAX = 35, KOP_BEREIK = 2;
    /** How far the body sits under its tile (the water line is model y = 0). */
    public static final double DIEPTE = 0.6;

    public enum Doen {
        WACHT, OP, VECHT, DUIK, ONDER
    }

    public enum Aanval {
        KOPSTOOT, STRAAL, GOLF
    }

    public Doen doen = Doen.WACHT;
    public long doenTot, volgende;
    @Nullable
    public Aanval aanloop;
    public long aanloopStart;
    @Nullable
    private UUID aanloopDoel;
    public int plek, telling;
    public boolean duik66, duik33;
    /** The row the next wave washes over. */
    public final List<BlockPos> golfRij = new ArrayList<>();

    public Zeevads(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return Baas2.ZEEVADS;
    }

    @Override
    public GsMonsterStats basisStats() {
        return STATS;
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "aanval_magie", "aanval_golf", "opduiken", "geraakt"};
    }

    @Override
    protected boolean heeftLoop() {
        return false;
    }

    @Override
    protected void resetEigen(ServerLevel level) {
        doen = Doen.WACHT;
        aanloop = null;
        duik66 = duik33 = false;
        telling = 0;
        golfRij.clear();
        naarPlek(0);
        zetHoogte(DIEPTE + 3);
        zetHouding(WEG);
    }

    /** On surfacing spot {@code i} (under water until he comes up), looking at the land. */
    void naarPlek(int i) {
        plek = i;
        if (arena == null) {
            return;
        }
        Baas2Arena.ZeePlek z = arena.zeePlekken().get(Math.min(i, arena.zeePlekken().size() - 1));
        hoogte = DIEPTE + 3;
        zetOp(arena.tegel(z.dx(), z.dz()));
        draai(z.kijkX(), z.kijkZ());
    }

    @Override
    public boolean inGevecht() {
        return doen != Doen.WACHT;
    }

    public int snelheid() {
        return fase >= 3 ? 4 : 5;
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        ServerPlayer doel = kiesDoel(inArena);
        if (doel == null) {
            return;
        }
        switch (doen) {
            case WACHT -> {
                boven(level, nu);
                zeg(inArena, "gui.guhs.guhscape.baas2.zeevads.boven");
                return;
            }
            case OP -> {
                if (nu >= doenTot) {
                    doen = Doen.VECHT;
                    volgende = Math.max(volgende, nu + 1);
                }
                return;
            }
            case DUIK -> {
                if (nu >= doenTot) {
                    doen = Doen.ONDER;
                    zetHouding(WEG);
                    int n = arena == null ? Baas2Arena.ZEE_PLEKKEN.size() : arena.zeePlekken().size();
                    int nieuw = n <= 1 ? 0 : plek;
                    while (n > 1 && nieuw == plek) {
                        nieuw = getRandom().nextInt(n);
                    }
                    naarPlek(nieuw);
                    doenTot = nu + 3;
                }
                bubbels(level);
                return;
            }
            case ONDER -> {
                bubbels(level);
                if (nu >= doenTot) {
                    boven(level, nu);
                }
                return;
            }
            default -> {
            }
        }
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if (aanloop == Aanval.STRAAL && sinds == 2) {
                los(level, nu);
            } else if (aanloop == Aanval.GOLF && sinds == 3) {
                golfRij.clear();
            }
            if (sinds >= (aanloop == Aanval.GOLF ? 3 : 2)) {
                aanloop = null;
            }
            return;
        }
        if (faseWissel(level, inArena, nu)) {
            return;
        }
        if (nu < volgende) {
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        Aanval a;
        if (dwing != null) {
            a = Aanval.valueOf(dwing.toUpperCase(java.util.Locale.ROOT));
            dwing = null;
        } else if (fase >= 2 && telling % 3 == 2) {
            a = Aanval.GOLF;
        } else if (raaktNog(pt) && getRandom().nextBoolean()) {
            a = Aanval.KOPSTOOT;
        } else {
            a = Aanval.STRAAL;
        }
        telling++;
        begin(level, a, doel, nu);
    }

    /** Up he comes on his current spot. */
    void boven(ServerLevel level, long nu) {
        doen = Doen.OP;
        doenTot = nu + 3;
        volgende = nu + 3;
        zetHouding(NORMAAL);
        zetHoogte(DIEPTE);
        triggerAnim("actie", "opduiken");
        geluid(level, SoundEvents.GENERIC_SPLASH, 1.6f, 0.6f);
        deeltjes(level, ParticleTypes.SPLASH, getX(), getY() + DIEPTE + 0.4, getZ(), 60, 1.6);
    }

    private void bubbels(ServerLevel level) {
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + hoogte - 0.4, getZ(), 12, 1.0, 0.2, 1.0, 0.05);
    }

    private boolean faseWissel(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        int pct = procent();
        boolean nu66 = !duik66 && pct <= 66, nu33 = !duik33 && pct <= 33;
        if (!nu66 && !nu33) {
            return false;
        }
        duik66 |= nu66;
        duik33 |= nu33;
        fase = duik33 ? 3 : 2;
        doen = Doen.DUIK;
        doenTot = nu + 3;
        aanloop = null;
        treffers.clear();
        zetHouding(DUIKT);
        geluid(level, SoundEvents.GENERIC_SPLASH, 1.4f, 0.4f);
        zeg(inArena, fase >= 3 ? "gui.guhs.guhscape.baas2.zeevads.duik2" : "gui.guhs.guhscape.baas2.zeevads.duik");
        return true;
    }

    private void begin(ServerLevel level, Aanval a, ServerPlayer doel, long nu) {
        aanloop = a;
        aanloopStart = nu;
        aanloopDoel = doel.getUUID();
        volgende = nu + snelheid();
        kijkNaar(doel.position());
        switch (a) {
            case KOPSTOOT -> {
                triggerAnim("actie", "aanval_melee");
                geluid(level, SoundEvents.DOLPHIN_ATTACK, 1.2f, 0.5f);
                int d = GsSchade.rol(STATS, doel, GsAanvalType.PLET, MAX_KOP);
                plan(doel, nu + 2, d, GsAanvalType.PLET, Baas2Payloads.Teller.KLAP);
            }
            case STRAAL -> {
                triggerAnim("actie", "aanval_magie");
                geluid(level, SoundEvents.DOLPHIN_PLAY, 1.2f, 0.6f);
                deeltjes(level, ParticleTypes.DRIPPING_WATER, getX(), getY() + DIEPTE + 2.4, getZ(), 12, 0.6);
            }
            case GOLF -> {
                triggerAnim("actie", "aanval_golf");
                geluid(level, SoundEvents.DOLPHIN_JUMP, 1.4f, 0.5f);
                golfRij.clear();
                BlockPos pt = GsTick.loper(doel).tile;
                if (arena != null) {
                    for (BlockPos t : arena.vloerTegels()) {
                        if (t.getZ() == pt.getZ()) {
                            golfRij.add(t);
                            markeer(level, t, Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), nu + 3);
                        }
                    }
                }
                inslagen.add(new Inslag(List.copyOf(golfRij), List.of(), nu + 3, GOLF_MIN, GOLF_MAX, Baas2Payloads.Teller.GOLF));
            }
        }
    }

    /** The water jet leaves his mouth: rolled now, lands next tick. */
    private void los(ServerLevel level, long nu) {
        ServerPlayer p = aanloopDoel == null ? null : level.getServer().getPlayerList().getPlayer(aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile)) {
            return;
        }
        int d = GsSchade.rol(STATS, p, GsAanvalType.MAGIE, MAX_STRAAL);
        plan(p, nu + 1, d, GsAanvalType.MAGIE, Baas2Payloads.Teller.MAGIE);
        spoor(level, position().add(0, 2.2, 0), p.position().add(0, 0.8, 0), ParticleTypes.SPLASH, 0.8);
        spoor(level, position().add(0, 2.2, 0), p.position().add(0, 0.8, 0), ParticleTypes.BUBBLE_POP, 0.8);
        geluid(level, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0f, 1.2f);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        if (t.type() == GsAanvalType.MAGIE) {
            level.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 0.8, p.getZ(), 30, 0.3, 0.4, 0.3, 0.1);
        }
    }

    @Override
    protected void inslag(ServerLevel level, Inslag i) {
        for (BlockPos t : i.vol()) {
            level.sendParticles(ParticleTypes.SPLASH, t.getX() + 0.5, t.getY() + 0.3, t.getZ() + 0.5, 12, 0.4, 0.3, 0.4, 0.2);
            level.sendParticles(ParticleTypes.BUBBLE_POP, t.getX() + 0.5, t.getY() + 0.5, t.getZ() + 0.5, 4, 0.4, 0.3, 0.4, 0.05);
        }
        geluid(level, SoundEvents.GENERIC_SPLASH, 2.0f, 0.5f);
    }

    /** His head-butt reaches 2 tiles from the head (only at the edge of the rocks or the pier). */
    @Override
    protected boolean raaktNog(BlockPos t) {
        int af = afstand(t);
        return af >= 1 && af <= KOP_BEREIK;
    }

    @Override
    public int[] teller(long nu) {
        if (dood || doen == Doen.WACHT) {
            return new int[] {-1, -1};
        }
        if (doen == Doen.DUIK || doen == Doen.ONDER) {
            return new int[] {(int) Math.max(0, doenTot - nu) + (doen == Doen.DUIK ? 3 : 0), Baas2Payloads.Teller.ONDER};
        }
        if (aanloop != null) {
            long raak = aanloopStart + (aanloop == Aanval.KOPSTOOT ? 2 : 3);
            int s = switch (aanloop) {
                case KOPSTOOT -> Baas2Payloads.Teller.KLAP;
                case STRAAL -> Baas2Payloads.Teller.MAGIE;
                case GOLF -> Baas2Payloads.Teller.GOLF;
            };
            return new int[] {(int) Math.max(0, raak - nu), s};
        }
        boolean golf = fase >= 2 && telling % 3 == 2;
        return new int[] {(int) Math.max(0, volgende - nu) + (golf ? 3 : 2), golf ? Baas2Payloads.Teller.GOLF : Baas2Payloads.Teller.MAGIE};
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return super.gsAanvalbaar(p) && (doen == Doen.VECHT || doen == Doen.OP);
    }

    @Override
    public boolean gsEvenWachten(ServerPlayer p) {
        return !dood && (doen == Doen.WACHT || doen == Doen.DUIK || doen == Doen.ONDER);   // (wait for him to come up)
    }

    @Override
    protected void geraaktAnim() {
        if (aanloop == null && doen == Doen.VECHT) {
            triggerAnim("actie", "geraakt");
        }
    }

    @Override
    protected void sterfNu(ServerLevel level) {
        sterf(level, 5);
        aanloop = null;
        golfRij.clear();
        geluid(level, SoundEvents.DOLPHIN_DEATH, 1.5f, 0.5f);
        deeltjes(level, ParticleTypes.SPLASH, getX(), getY() + 1.0, getZ(), 50, 1.4);
    }
}
