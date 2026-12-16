package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Hatsjoerak (model {@code hatsjoerak} with glowmask, the user's notitie.md + gevechtsdata.json): a plump, undead ice dragon with a cold,
 * a red knitted scarf and a snot bubble, asleep on his ice island. 7 x 7, he stays where he lies; an attack every 5 ticks.
 * <ul>
 *   <li>Asleep ({@code slaap}) until a guh pokes him: {@code ontwaken} (5 ticks), then the fight.</li>
 *   <li><b>Gewone aanvallen</b>: claw ({@code aanval_melee}, slash 32) only when you stand straight next to him; magic
 *   ({@code aanval_magie}, 30); an icicle ({@code aanval_boog}, ranged 32); dragonfire ({@code vuur}, magic 70: orange = normal, pink =
 *   blows out your prayers, green = poisons you); all let go at +2 and land at +3, the protection prayer counts at landing. And the
 *   <b>vuurbal</b> ({@code vuurbal}): flung high at +2, it lands 3 ticks later on the tile you stood on (shown in orange, the tiles
 *   around it get half): walk 2 tiles away. Typeless, up to 120.</li>
 *   <li>After 6 ordinary attacks a special, taking turns:
 *     <ul>
 *       <li><b>Hoestsiroop</b> ({@code zuur_start}): 3 blobs of cough syrup make sticky red pools (a quarter of the ice, never right
 *       around a guh); then {@code zuur_salvo} for 25 ticks: every tick a quick fire ball at your tile that lands the next tick
 *       (typeless, up to 30). Keep walking, and not through the syrup (3-6 a tick). He takes half damage meanwhile.</li>
 *       <li><b>Niesbui</b> ({@code bevries}): at +2 HATSJOE: the ice breath freezes every guh on the island and sneezes out a
 *       {@link Snotje} about 10 tiles away. It hops to you and pops (up to 60) unless one spell or melee hit destroys it. He cannot be
 *       hurt until it is gone; then you thaw.</li>
 *     </ul></li>
 *   <li>At 0 he sinks back into his sleeping pose ({@code dood}) and sleeps again, full: he can be fought again at once.</li>
 * </ul>
 */
public class Hatsjoerak extends Baas2Baas {
    public static final GsMonsterStats STATS = new GsMonsterStats("entity.guhs.gs_hatsjoerak", 260, 750, 170, 170, 190, 170, 160, 30, 110, 110, 30, 260);
    public static final int SNELHEID = 5, GEWOON = 6, MAX_KLAUW = 32, MAX_MAGIE = 30, MAX_PEGEL = 32, MAX_VUUR = 70, BAL_MIN = 60, BAL_MAX = 120,
            SALVO_MAX = 30, SALVO_TICKS = 25, PLAS_MIN = 3, PLAS_MAX = 6, BEVRIES_MAX = 24, GIF_SCHADE = 4, GIF_KEER = 6, GIF_TUSSEN = 5;
    /** Internal hit kinds of the dragonfire's colours (the counter shows {@link Baas2Payloads.Teller#VUUR}). */
    static final int VUUR_ROZE = 20, VUUR_GROEN = 21;

    public enum Doen {
        SLAAP, ONTWAAK, VECHT, ZUUR, NIES
    }

    public enum Aanval {
        KLAUW, MAGIE, PEGEL, VUUR, VUURBAL
    }

    public Doen doen = Doen.SLAAP;
    public long doenTot, volgende;
    @Nullable
    public Aanval aanloop;
    public long aanloopStart;
    @Nullable
    private UUID aanloopDoel;
    /** 0 orange, 1 pink, 2 green. */
    public int vuurKleur;
    /** Ordinary attacks since the last special; which special is next. */
    public int gewoon;
    public boolean volgendeZuur = true;
    @Nullable
    public String dwingSpecial;
    // the cough syrup
    public long zuurStart, salvoTot;
    public final Set<BlockPos> plassen = new HashSet<>();
    private final List<List<BlockPos>> klodders = new ArrayList<>();
    // the sneeze
    public long niesStart;
    @Nullable
    public Snotje snotje;
    public final Set<UUID> bevroren = new HashSet<>();
    public long bevriesTot;
    /** Poisoned guhs: hits left, next hit tick. */
    public final Map<UUID, long[]> gif = new HashMap<>();

    public Hatsjoerak(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return Baas2.HATSJOERAK;
    }

    @Override
    public GsMonsterStats basisStats() {
        return STATS;
    }

    @Override
    public int gsGrootte() {
        return 7;
    }

    @Override
    protected boolean heeftLoop() {
        return false;
    }

    @Override
    protected String[] acties() {
        return new String[] {"ontwaken", "aanval_melee", "aanval_magie", "aanval_boog", "vuur", "vuurbal", "zuur_start", "bevries", "geraakt"};
    }

    @Override
    public boolean slaapt() {
        return doen == Doen.SLAAP;
    }

    @Override
    protected void resetEigen(ServerLevel level) {
        doen = Doen.SLAAP;
        aanloop = null;
        gewoon = 0;
        volgendeZuur = true;
        dwingSpecial = null;
        plassen.clear();
        klodders.clear();
        bevroren.clear();
        gif.clear();
        if (snotje != null) {
            snotje.discard();
            snotje = null;
        }
        zetHouding(SLAAP);
        setYRot(0f);
        setYBodyRot(0f);
        setYHeadRot(0f);
    }

    @Override
    public void ruimOp(ServerLevel level) {
        super.ruimOp(level);
        plassen.clear();
        klodders.clear();
        bevroren.clear();
        if (snotje != null) {
            snotje.discard();
            snotje = null;
        }
    }

    @Override
    public boolean inGevecht() {
        return doen != Doen.SLAAP;
    }

    /** "Aanporren": he wakes (5 ticks) and the snot bubble pops. */
    @Override
    public void por(ServerLevel level, ServerPlayer p, long nu) {
        if (doen != Doen.SLAAP || dood) {
            return;
        }
        doen = Doen.ONTWAAK;
        doenTot = nu + 5;
        volgende = nu + 6;
        doelwit = p.getUUID();
        zetHouding(NORMAAL);
        triggerAnim("actie", "ontwaken");
        geluid(level, SoundEvents.SLIME_SQUISH, 1.6f, 1.4f);
        geluid(level, SoundEvents.ENDER_DRAGON_GROWL, 0.6f, 1.6f);
        GsBericht.stuur(p, net.minecraft.network.chat.Component.translatable("gui.guhs.guhscape.baas2.hatsjoerak.wakker"), GsBericht.LET_OP);
    }

    // =====================================================================================================================
    // the song
    // =====================================================================================================================

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        if (doen == Doen.SLAAP) {
            if (nu % 4 == 0) {
                Vec3 neus = bek(3.2, 1.2);
                level.sendParticles(ParticleTypes.SNOWFLAKE, neus.x, neus.y, neus.z, 3, 0.2, 0.1, 0.2, 0.01);
            }
            return;
        }
        giftTick(level, nu);
        ServerPlayer doel = kiesDoel(inArena);
        if (doel == null) {
            return;
        }
        switch (doen) {
            case ONTWAAK -> {
                if (nu >= doenTot) {
                    doen = Doen.VECHT;
                    volgende = Math.max(volgende, nu + 1);
                }
                return;
            }
            case ZUUR -> {
                zuurTick(level, inArena, doel, nu);
                return;
            }
            case NIES -> {
                niesTick(level, inArena, doel, nu);
                return;
            }
            default -> {
            }
        }
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if (sinds == 2 && aanloop != Aanval.KLAUW) {
                los(level, nu);
            }
            if (sinds >= 2) {
                aanloop = null;
            }
            return;
        }
        if (nu < volgende) {
            return;
        }
        if (dwingSpecial != null || gewoon >= GEWOON) {
            boolean zuur = dwingSpecial != null ? dwingSpecial.equals("zuur") : volgendeZuur;
            dwingSpecial = null;
            gewoon = 0;
            volgendeZuur = !zuur;
            if (zuur) {
                startZuur(level, inArena, nu);
            } else {
                startNies(level, inArena, nu);
            }
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        Aanval a;
        if (dwing != null) {
            a = Aanval.valueOf(dwing.toUpperCase(java.util.Locale.ROOT));
            dwing = null;
        } else {
            a = kies(naast(pt));
        }
        gewoon++;
        begin(level, a, doel, nu);
    }

    /** An ordinary attack: claw only next to him, otherwise magic / icicle / fire / fire bomb. */
    Aanval kies(boolean naast) {
        int r = getRandom().nextInt(100);
        if (naast) {
            return r < 40 ? Aanval.KLAUW : r < 55 ? Aanval.MAGIE : r < 70 ? Aanval.PEGEL : r < 85 ? Aanval.VUUR : Aanval.VUURBAL;
        }
        return r < 28 ? Aanval.MAGIE : r < 56 ? Aanval.PEGEL : r < 80 ? Aanval.VUUR : Aanval.VUURBAL;
    }

    private void begin(ServerLevel level, Aanval a, ServerPlayer doel, long nu) {
        aanloop = a;
        aanloopStart = nu;
        aanloopDoel = doel.getUUID();
        volgende = nu + SNELHEID;
        switch (a) {
            case KLAUW -> {
                triggerAnim("actie", "aanval_melee");
                geluid(level, SoundEvents.ENDER_DRAGON_FLAP, 1.2f, 1.2f);
                deeltjes(level, ParticleTypes.CRIT, getX(), getY() + 2.0, getZ(), 14, 2.0);
                int d = GsSchade.rol(STATS, doel, GsAanvalType.HAK, MAX_KLAUW);
                plan(doel, nu + 2, d, GsAanvalType.HAK, Baas2Payloads.Teller.KLAP);
            }
            case MAGIE -> {
                triggerAnim("actie", "aanval_magie");
                geluid(level, SoundEvents.EVOKER_PREPARE_ATTACK, 1.2f, 1.2f);
                Vec3 b = bek(3.4, 3.2);
                level.sendParticles(ParticleTypes.SNOWFLAKE, b.x, b.y, b.z, 20, 0.6, 0.4, 0.6, 0.02);
            }
            case PEGEL -> {
                triggerAnim("actie", "aanval_boog");
                geluid(level, SoundEvents.GLASS_HIT, 1.4f, 0.8f);
            }
            case VUUR -> {
                triggerAnim("actie", "vuur");
                int r = getRandom().nextInt(4);
                vuurKleur = r < 2 ? 0 : r == 2 ? 1 : 2;
                geluid(level, SoundEvents.BLAZE_AMBIENT, 1.2f, 0.6f);
                Vec3 b = bek(3.0, 2.0);
                level.sendParticles(vuurDeeltje(vuurKleur), b.x, b.y, b.z, 16, 0.5, 0.3, 0.5, 0.02);
            }
            case VUURBAL -> {
                triggerAnim("actie", "vuurbal");
                geluid(level, SoundEvents.BLAZE_SHOOT, 1.0f, 0.5f);
            }
        }
    }

    static ParticleOptions vuurDeeltje(int kleur) {
        return switch (kleur) {
            case 1 -> new DustParticleOptions(0xFF6EC7, 1.6f);
            case 2 -> new DustParticleOptions(0x5CE04A, 1.6f);
            default -> ParticleTypes.FLAME;
        };
    }

    /** At +2 the projectile leaves his mouth: rolled now (the fire bomb: its tile is chosen now). */
    private void los(ServerLevel level, long nu) {
        ServerPlayer p = aanloopDoel == null ? null : level.getServer().getPlayerList().getPlayer(aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile) || aanloop == null) {
            return;
        }
        Vec3 a = bek(3.4, 2.4), b = p.position().add(0, 0.8, 0);
        switch (aanloop) {
            case MAGIE -> {
                plan(p, nu + 1, GsSchade.rol(STATS, p, GsAanvalType.MAGIE, MAX_MAGIE), GsAanvalType.MAGIE, Baas2Payloads.Teller.MAGIE);
                spoor(level, a, b, ParticleTypes.SNOWFLAKE, 0.6);
                geluid(level, SoundEvents.EVOKER_CAST_SPELL, 1.0f, 1.4f);
            }
            case PEGEL -> {
                plan(p, nu + 1, GsSchade.rol(STATS, p, GsAanvalType.BOOG, MAX_PEGEL), GsAanvalType.BOOG, Baas2Payloads.Teller.BOOG);
                spoor(level, a, b, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), 0.3);
                geluid(level, SoundEvents.GLASS_BREAK, 0.8f, 1.6f);
            }
            case VUUR -> {
                int soort = vuurKleur == 1 ? VUUR_ROZE : vuurKleur == 2 ? VUUR_GROEN : Baas2Payloads.Teller.VUUR;
                plan(p, nu + 1, GsSchade.rol(STATS, p, GsAanvalType.MAGIE, MAX_VUUR), GsAanvalType.MAGIE, soort);
                spoor(level, a, b, vuurDeeltje(vuurKleur), 0.2);
                geluid(level, SoundEvents.FIRECHARGE_USE, 1.2f, 0.7f);
            }
            case VUURBAL -> {
                BlockPos t = GsTick.loper(p).tile;
                List<BlockPos> half = new ArrayList<>();
                markeer(level, t, Blocks.ORANGE_CONCRETE.defaultBlockState(), nu + 3);
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        BlockPos q = t.offset(x, 0, z);
                        if ((x != 0 || z != 0) && arena.vloer(q)) {
                            half.add(q);
                            markeer(level, q, Blocks.ORANGE_TERRACOTTA.defaultBlockState(), nu + 3);
                        }
                    }
                }
                inslagen.add(new Inslag(List.of(t), half, nu + 3, BAL_MIN, BAL_MAX, Baas2Payloads.Teller.VUURBAL));
                spoor(level, a, Vec3.atBottomCenterOf(t), ParticleTypes.FLAME, 7.0);
                geluid(level, SoundEvents.BLAZE_SHOOT, 1.4f, 0.4f);
            }
            default -> {
            }
        }
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        switch (t.soort()) {
            case VUUR_ROZE -> {
                level.sendParticles(vuurDeeltje(1), p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.5, 0.4, 0.05);
                if (GsGebeden.punten(p) > 0 || GsGebeden.beschermt(p, GsAanvalType.MAGIE) || GsGebeden.beschermt(p, GsAanvalType.HAK)
                        || GsGebeden.beschermt(p, GsAanvalType.BOOG)) {
                    GsGebeden.allesUit(p);
                    GsBericht.stuur(p, "gui.guhs.guhscape.baas2.hatsjoerak.roze");
                }
            }
            case VUUR_GROEN -> {
                level.sendParticles(vuurDeeltje(2), p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.5, 0.4, 0.05);
                gif.put(p.getUUID(), new long[] {GIF_KEER, nuTick + GIF_TUSSEN});
                GsBericht.stuur(p, "gui.guhs.guhscape.baas2.hatsjoerak.gif");
            }
            case Baas2Payloads.Teller.VUUR -> level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.5, 0.4, 0.05);
            case Baas2Payloads.Teller.MAGIE -> level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.3, 0.5, 0.3, 0.05);
            case Baas2Payloads.Teller.BOOG -> level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                    p.getX(), p.getY() + 1.0, p.getZ(), 16, 0.3, 0.4, 0.3, 0.1);
            default -> {
            }
        }
    }

    @Override
    protected void inslag(ServerLevel level, Inslag i) {
        for (BlockPos t : i.vol()) {
            level.sendParticles(i.soort() == Baas2Payloads.Teller.ZUUR ? ParticleTypes.SMALL_FLAME : ParticleTypes.EXPLOSION, t.getX() + 0.5, t.getY() + 0.3,
                    t.getZ() + 0.5, i.soort() == Baas2Payloads.Teller.ZUUR ? 8 : 1, 0.3, 0.2, 0.3, 0.02);
        }
        for (BlockPos t : i.half()) {
            level.sendParticles(ParticleTypes.FLAME, t.getX() + 0.5, t.getY() + 0.3, t.getZ() + 0.5, 5, 0.3, 0.2, 0.3, 0.02);
        }
        if (i.soort() == Baas2Payloads.Teller.VUURBAL) {
            geluid(level, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.9f);
        }
    }

    /** Poison: {@link #GIF_SCHADE} every {@link #GIF_TUSSEN} ticks, {@link #GIF_KEER} times (only on the island). */
    private void giftTick(ServerLevel level, long nu) {
        for (Iterator<Map.Entry<UUID, long[]>> it = gif.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, long[]> e = it.next();
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
            long[] g = e.getValue();
            if (p == null || arena == null || !arena.binnen(GsTick.loper(p).tile) || GsGevecht.hp(p) <= 0 || g[0] <= 0) {
                it.remove();
                continue;
            }
            if (nu >= g[1]) {
                g[0]--;
                g[1] = nu + GIF_TUSSEN;
                Baas2.raak(p, this, GIF_SCHADE, GsAanvalType.ONWEERBAAR);
                level.sendParticles(vuurDeeltje(2), p.getX(), p.getY() + 1.2, p.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    // ---- special A: cough syrup -----------------------------------------------------------------------------------------------------

    void startZuur(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        doen = Doen.ZUUR;
        aanloop = null;
        zuurStart = nu;
        salvoTot = nu + 4 + SALVO_TICKS;
        triggerAnim("actie", "zuur_start");
        geluid(level, SoundEvents.PANDA_SNEEZE, 1.6f, 0.4f);
        zeg(inArena, "gui.guhs.guhscape.baas2.hatsjoerak.zuur");
        // a quarter of the ice in three blobs, never on or right around a guh, never under him
        List<BlockPos> kan = new ArrayList<>();
        for (BlockPos t : arena == null ? List.<BlockPos>of() : arena.vloerTegels()) {
            if (onder(t)) {
                continue;
            }
            boolean dichtbij = false;
            for (ServerPlayer p : inArena) {
                BlockPos q = GsTick.loper(p).tile;
                dichtbij |= Math.max(Math.abs(q.getX() - t.getX()), Math.abs(q.getZ() - t.getZ())) <= 1;
            }
            if (!dichtbij) {
                kan.add(t);
            }
        }
        java.util.Collections.shuffle(kan, new java.util.Random(getRandom().nextLong()));
        int n = kan.size() / 4;
        klodders.clear();
        for (int k = 0; k < 3; k++) {
            klodders.add(new ArrayList<>(kan.subList(n * k / 3, n * (k + 1) / 3)));
        }
    }

    private void zuurTick(ServerLevel level, List<ServerPlayer> inArena, ServerPlayer doel, long nu) {
        long sinds = nu - zuurStart;
        if (sinds >= 1 && sinds <= 3 && klodders.size() >= sinds) {   // (the three blobs land: 0,6 / 1,2 / 1,8 s)
            for (BlockPos t : klodders.get((int) sinds - 1)) {
                plassen.add(t);
                markeer(level, t, Blocks.RED_CONCRETE.defaultBlockState(), salvoTot + 1);
            }
            Vec3 b = bek(3.0, 3.0);
            level.sendParticles(new DustParticleOptions(0xC02040, 2.0f), b.x, b.y + 1.5, b.z, 30, 1.0, 1.0, 1.0, 0.05);
            geluid(level, SoundEvents.HONEY_BLOCK_PLACE, 1.6f, 0.6f);
        }
        if (sinds == 4) {
            zetHouding(SALVO);
        }
        if (sinds >= 4 && nu < salvoTot) {
            BlockPos t = GsTick.loper(doel).tile;
            if (!plassen.contains(t)) {   // (a pool stays red)
                markeer(level, t, Blocks.ORANGE_CONCRETE.defaultBlockState(), nu + 1);
            }
            inslagen.add(new Inslag(List.of(t), List.of(), nu + 1, 1, SALVO_MAX, Baas2Payloads.Teller.ZUUR));
            spoor(level, bek(3.2, 2.4), Vec3.atBottomCenterOf(t), ParticleTypes.SMALL_FLAME, 1.5);
            if (nu % 2 == 0) {
                geluid(level, SoundEvents.FIRECHARGE_USE, 0.8f, 1.6f);
            }
        }
        // the sticky syrup burns in your throat
        for (ServerPlayer p : inArena) {
            BlockPos q = GsTick.loper(p).tile;
            if (sinds >= 1 && op(new ArrayList<>(plassen), q) && GsGevecht.hp(p) > 0) {
                Baas2.raak(p, this, PLAS_MIN + getRandom().nextInt(PLAS_MAX - PLAS_MIN + 1), GsAanvalType.ONWEERBAAR);
            }
        }
        if (nu >= salvoTot) {
            for (BlockPos t : plassen) {
                Tegel tg = tegels.remove(t);
                if (tg != null) {
                    toonVloer(level, t, null);
                }
            }
            plassen.clear();
            klodders.clear();
            zetHouding(NORMAAL);
            doen = Doen.VECHT;
            volgende = nu + 2;
        }
    }

    // ---- special B: the sneeze ------------------------------------------------------------------------------------------------------

    void startNies(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        doen = Doen.NIES;
        aanloop = null;
        niesStart = nu;
        bevriesTot = nu + 2 + BEVRIES_MAX;
        triggerAnim("actie", "bevries");
        geluid(level, SoundEvents.PANDA_PRE_SNEEZE, 2.0f, 0.4f);
        zeg(inArena, "gui.guhs.guhscape.baas2.hatsjoerak.nies_komt");
    }

    private void niesTick(ServerLevel level, List<ServerPlayer> inArena, ServerPlayer doel, long nu) {
        long sinds = nu - niesStart;
        if (sinds == 2) {
            for (ServerPlayer p : inArena) {
                bevroren.add(p.getUUID());
                level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.6, 0.4, 0.05);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), p.getX(), p.getY() + 0.5, p.getZ(),
                        20, 0.3, 0.3, 0.3, 0.1);
            }
            Vec3 b = bek(3.6, 1.6);
            spoor(level, b, GsTick.loper(doel).tile.getCenter(), ParticleTypes.SNOWFLAKE, 0.2);
            geluid(level, SoundEvents.PANDA_SNEEZE, 2.0f, 0.3f);
            geluid(level, SoundEvents.PLAYER_HURT_FREEZE, 1.4f, 0.8f);
            zeg(inArena, "gui.guhs.guhscape.baas2.hatsjoerak.nies");
            snotje = niesSnotje(level, doel);
            return;
        }
        if (sinds < 2) {
            return;
        }
        for (UUID u : bevroren) {   // (frost on the frozen guhs)
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
            if (p != null && nu % 2 == 0) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 0.4, p.getZ(), 6, 0.3, 0.1, 0.3, 0.01);
            }
        }
        if (snotje != null && arena != null) {
            snotje.spelTick(level, arena, nu);
        }
        if (snotje == null || snotje.weg() || nu >= bevriesTot) {
            if (snotje != null && !snotje.isRemoved()) {
                snotje.discard();
            }
            snotje = null;
            bevroren.clear();
            doen = Doen.VECHT;
            volgende = nu + 2;
            zeg(inArena, "gui.guhs.guhscape.baas2.hatsjoerak.ontdooid");
        }
    }

    /** The sneezed-out Snotje, about 10 tiles from its guh (never under the dragon). */
    @Nullable
    Snotje niesSnotje(ServerLevel level, ServerPlayer doel) {
        if (arena == null) {
            return null;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        List<BlockPos> goed = new ArrayList<>(), rest = new ArrayList<>();
        for (BlockPos t : arena.vloerTegels()) {
            if (onder(t)) {
                continue;
            }
            int af = Math.max(Math.abs(t.getX() - pt.getX()), Math.abs(t.getZ() - pt.getZ()));
            if (af >= 8 && af <= 10 && vrijPad(t, pt)) {
                goed.add(t);
            } else if (af >= 5) {
                rest.add(t);
            }
        }
        List<BlockPos> uit = goed.isEmpty() ? rest : goed;
        if (uit.isEmpty()) {
            return null;
        }
        Snotje s = Baas2Feature.SNOTJE.get().create(level, EntitySpawnReason.EVENT);
        if (s == null) {
            return null;
        }
        BlockPos t = uit.get(getRandom().nextInt(uit.size()));
        s.zetOp(t);
        s.doel = doel.getUUID();
        level.addFreshEntity(s);
        s.zetOp(t);
        s.triggerAnim("actie", "landen");
        level.sendParticles(ParticleTypes.ITEM_SLIME, t.getX() + 0.5, t.getY() + 0.5, t.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.1);
        return s;
    }

    /** The Snotje's hops from {@code van} to its guh (diagonal first, like {@link Snotje}) never pass under the dragon: you can see it come. */
    boolean vrijPad(BlockPos van, BlockPos naar) {
        BlockPos q = van;
        for (int i = 0; i < 24 && !q.equals(naar); i++) {
            if (onder(q)) {
                return false;
            }
            q = q.offset(Integer.signum(naar.getX() - q.getX()), 0, Integer.signum(naar.getZ() - q.getZ()));
        }
        return true;
    }

    /** Is this guh frozen by the sneeze (no steps; attacking what is in reach still works)? */
    public boolean bevroren(ServerPlayer p) {
        return doen == Doen.NIES && bevroren.contains(p.getUUID());
    }

    // =====================================================================================================================
    // counter, damage, death
    // =====================================================================================================================

    @Override
    public int[] teller(long nu) {
        if (dood || doen == Doen.SLAAP) {
            return new int[] {-1, -1};
        }
        return switch (doen) {
            case ONTWAAK -> new int[] {(int) Math.max(0, doenTot - nu), Baas2Payloads.Teller.WAKKER};
            case ZUUR -> nu - zuurStart < 4 ? new int[] {(int) (zuurStart + 4 - nu), Baas2Payloads.Teller.ZUUR}
                    : new int[] {(int) Math.max(0, salvoTot - nu), Baas2Payloads.Teller.ZUUR};
            case NIES -> nu - niesStart < 2 ? new int[] {(int) (niesStart + 2 - nu), Baas2Payloads.Teller.NIES}
                    : new int[] {(int) Math.max(0, snotje == null ? 0 : snotje.plofOp >= 0 ? snotje.plofOp - nu : 9), Baas2Payloads.Teller.SNOT};
            default -> {
                if (aanloop != null) {
                    long raak = aanloopStart + (aanloop == Aanval.KLAUW ? 2 : aanloop == Aanval.VUURBAL ? 5 : 3);
                    int s = switch (aanloop) {
                        case KLAUW -> Baas2Payloads.Teller.KLAP;
                        case MAGIE -> Baas2Payloads.Teller.MAGIE;
                        case PEGEL -> Baas2Payloads.Teller.BOOG;
                        case VUUR -> Baas2Payloads.Teller.VUUR;
                        case VUURBAL -> Baas2Payloads.Teller.VUURBAL;
                    };
                    yield new int[] {(int) Math.max(0, raak - nu), s};
                }
                if (!inslagen.isEmpty()) {
                    yield new int[] {(int) Math.max(0, inslagen.get(0).tick() - nu), Baas2Payloads.Teller.VUURBAL};
                }
                boolean special = gewoon >= GEWOON;
                yield new int[] {(int) Math.max(0, volgende - nu) + (special ? 4 : 3),
                        special ? volgendeZuur ? Baas2Payloads.Teller.ZUUR : Baas2Payloads.Teller.NIES : Baas2Payloads.Teller.MAGIE};
            }
        };
    }

    /** Half damage during the cough syrup; nothing while the Snotje is out. */
    @Override
    protected int pasSchadeAan(int verlies) {
        if (doen == Doen.NIES) {
            return 0;
        }
        return doen == Doen.ZUUR ? (verlies + 1) / 2 : verlies;
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return super.gsAanvalbaar(p) && doen != Doen.ONTWAAK && doen != Doen.NIES;
    }

    @Override
    public boolean gsEvenWachten(ServerPlayer p) {
        return !dood && (doen == Doen.ONTWAAK || doen == Doen.NIES);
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
        doen = Doen.SLAAP;
        bevroren.clear();
        gif.clear();
        geluid(level, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 1.8f);
        geluid(level, SoundEvents.PANDA_SNEEZE, 1.4f, 0.5f);
    }

    /** He does not vanish: he sleeps again, full (can be fought again at once). */
    @Override
    protected void naDoodKlaar(ServerLevel level) {
        reset(level);
    }
}
