package nl.juiced.guhs.feature.guhscape.baas2;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMagie;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Opa Dutkrab (model {@code reuzendutkrab}, the user's notitie.md + gevechtsdata.json): the biggest "rock" on the Dutkrabbenstrand, a
 * giant crab with barnacles, seaweed and a striped sleeping cap, 3 x 3, an attack every 5 ticks. Not aggressive.
 * <ul>
 *   <li>He sleeps ({@code slaap}: a rock) until a guh pokes him ("Aanporren"): {@code ontwaken} (3 ticks), then the fight.</li>
 *   <li><b>Scharen</b> ({@code aanval_melee}, slash, max 18): next to him; lands 2 ticks after the start, only if you are still
 *   there. <b>Bubbels</b> ({@code aanval_magie}, magic, max 12) otherwise: let go at +2, land at +3.</li>
 *   <li><b>Schuilen</b> at 75 / 50 / 25 %: he pulls into his shell ({@code schuilen}) for 6 ticks and heals 2 % a tick. Only a blunt
 *   weapon (a melee weapon in a crush style) can hit him then: one hit knocks him out of his shell (stunned for 2 ticks). Everything
 *   else glances off.</li>
 *   <li>He walks sideways (a crab) to stay next to his target.</li>
 * </ul>
 */
public class Reuzendutkrab extends Baas2Baas {
    public static final GsMonsterStats STATS = new GsMonsterStats("entity.guhs.gs_reuzendutkrab", 75, 250, 60, 60, 140, 1, 60, 120, 120, 10, 150, 60);
    public static final int SNELHEID = 5, MAX_SCHAAR = 18, MAX_BUBBEL = 12, SCHUIL_TICKS = 6, HEEL_PROCENT = 2;

    public enum Doen {
        SLAAP, ONTWAAK, VECHT, SCHUIL
    }

    public enum Aanval {
        SCHAAR, BUBBEL
    }

    public Doen doen = Doen.SLAAP;
    public long doenTot, volgende;
    @Nullable
    public Aanval aanloop;
    public long aanloopStart;
    @Nullable
    private UUID aanloopDoel;
    public boolean schuil75, schuil50, schuil25;
    /** A hit held back while he hides: it counts only when it came from a blunt weapon. */
    private int uitgesteld;
    private final Map<UUID, Long> hint = new HashMap<>();

    public Reuzendutkrab(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String baasId() {
        return Baas2.DUTKRAB;
    }

    @Override
    public GsMonsterStats basisStats() {
        return STATS;
    }

    @Override
    protected String[] acties() {
        return new String[] {"ontwaken", "aanval_melee", "aanval_magie", "geraakt"};
    }

    @Override
    public boolean slaapt() {
        return doen == Doen.SLAAP;
    }

    @Override
    protected void resetEigen(ServerLevel level) {
        doen = Doen.SLAAP;
        aanloop = null;
        schuil75 = schuil50 = schuil25 = false;
        uitgesteld = 0;
        zetHouding(SLAAP);
        setYRot(0f);
        setYBodyRot(0f);
        setYHeadRot(0f);
    }

    @Override
    public boolean inGevecht() {
        return doen != Doen.SLAAP;
    }

    /** "Aanporren": he wakes up (3 ticks), then fights whoever poked him. */
    @Override
    public void por(ServerLevel level, ServerPlayer p, long nu) {
        if (doen != Doen.SLAAP || dood) {
            return;
        }
        doen = Doen.ONTWAAK;
        doenTot = nu + 3;
        volgende = nu + 4;
        doelwit = p.getUUID();
        zetHouding(NORMAAL);
        triggerAnim("actie", "ontwaken");
        geluid(level, SoundEvents.TURTLE_EGG_CRACK, 1.4f, 0.5f);
        GsBericht.stuur(p, net.minecraft.network.chat.Component.translatable("gui.guhs.guhscape.baas2.dutkrab.wakker"), GsBericht.LET_OP);
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        if (doen == Doen.SLAAP) {
            if (nu % 4 == 0) {   // (he snores)
                level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 1.6, getZ(), 2, 0.3, 0.1, 0.3, 0.01);
            }
            return;
        }
        ServerPlayer doel = kiesDoel(inArena);
        if (doel == null) {
            return;
        }
        if (doen == Doen.ONTWAAK) {
            if (nu >= doenTot) {
                doen = Doen.VECHT;
            }
            return;
        }
        if (doen == Doen.SCHUIL) {
            int heel = Math.max(1, max * HEEL_PROCENT / 100);
            if (hp < max) {
                hp = Math.min(max, hp + heel);
                GsGevecht.splat(this, heel, GsPayloads.SPLAT_HEEL, hp, max);
            }
            if (nu >= doenTot) {
                uitSchild(level, nu, false);
            }
            return;
        }
        if (aanloop != null) {
            long sinds = nu - aanloopStart;
            if (aanloop == Aanval.BUBBEL && sinds == 2) {
                los(level, nu);
            }
            if (sinds >= 2) {
                aanloop = null;
            }
            return;
        }
        if (faseWissel(level, inArena, nu)) {
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        if (nu < volgende) {
            if (!naast(pt) || onder(pt)) {
                BlockPos voor = tile;
                jaag(1, pt);
                if (!tile.equals(voor)) {   // (sideways, like a crab: he looks across his step)
                    draai(-(tile.getZ() - voor.getZ()), tile.getX() - voor.getX());
                }
            }
            return;
        }
        Aanval a = dwing != null ? Aanval.valueOf(dwing.toUpperCase(java.util.Locale.ROOT)) : naast(pt) ? Aanval.SCHAAR : Aanval.BUBBEL;
        dwing = null;
        begin(level, a, doel, nu);
    }

    private boolean faseWissel(ServerLevel level, List<ServerPlayer> inArena, long nu) {
        int pct = procent();
        boolean nu75 = !schuil75 && pct <= 75, nu50 = !schuil50 && pct <= 50, nu25 = !schuil25 && pct <= 25;
        if (!nu75 && !nu50 && !nu25) {
            return false;
        }
        schuil75 |= nu75;
        schuil50 |= nu50;
        schuil25 |= nu25;
        fase = schuil25 ? 4 : schuil50 ? 3 : 2;
        doen = Doen.SCHUIL;
        doenTot = nu + SCHUIL_TICKS;
        aanloop = null;
        treffers.clear();
        uitgesteld = 0;
        zetHouding(SCHUIL);
        geluid(level, SoundEvents.SHULKER_CLOSE, 1.4f, 0.5f);
        zeg(inArena, "gui.guhs.guhscape.baas2.dutkrab.schuil");
        return true;
    }

    /** Out of his shell: by time, or knocked out by a blunt hit (then stunned for 2 ticks). */
    void uitSchild(ServerLevel level, long nu, boolean getikt) {
        doen = Doen.VECHT;
        zetHouding(NORMAAL);
        volgende = Math.max(volgende, nu + (getikt ? 3 : 1));
        if (getikt) {
            triggerAnim("actie", "geraakt");
            geluid(level, SoundEvents.SHULKER_HURT_CLOSED, 1.4f, 0.6f);
            deeltjes(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), getX(), getY() + 1.0, getZ(), 30, 1.0);
        } else {
            geluid(level, SoundEvents.SHULKER_OPEN, 1.4f, 0.5f);
        }
    }

    private void begin(ServerLevel level, Aanval a, ServerPlayer doel, long nu) {
        aanloop = a;
        aanloopStart = nu;
        aanloopDoel = doel.getUUID();
        volgende = nu + SNELHEID;
        kijkNaar(doel.position());
        if (a == Aanval.SCHAAR) {
            triggerAnim("actie", "aanval_melee");
            geluid(level, SoundEvents.ARMADILLO_HURT, 1.2f, 0.6f);
            int d = GsSchade.rol(STATS, doel, GsAanvalType.HAK, MAX_SCHAAR);
            plan(doel, nu + 2, d, GsAanvalType.HAK, Baas2Payloads.Teller.KLAP);
        } else {
            triggerAnim("actie", "aanval_magie");
            geluid(level, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.4f, 1.2f);
            deeltjes(level, ParticleTypes.BUBBLE, getX(), getY() + 1.4, getZ(), 16, 0.6);
        }
    }

    private void los(ServerLevel level, long nu) {
        ServerPlayer p = aanloopDoel == null ? null : level.getServer().getPlayerList().getPlayer(aanloopDoel);
        if (p == null || p.level() != level || arena == null || !arena.binnen(GsTick.loper(p).tile)) {
            return;
        }
        int d = GsSchade.rol(STATS, p, GsAanvalType.MAGIE, MAX_BUBBEL);
        plan(p, nu + 1, d, GsAanvalType.MAGIE, Baas2Payloads.Teller.MAGIE);
        spoor(level, position().add(0, 1.4, 0), p.position().add(0, 0.8, 0), ParticleTypes.BUBBLE_POP, 1.0);
        spoor(level, position().add(0, 1.4, 0), p.position().add(0, 0.8, 0), ParticleTypes.SPLASH, 1.0);
        geluid(level, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.4f, 0.8f);
    }

    @Override
    protected void geland(ServerLevel level, ServerPlayer p, Treffer t, int echt) {
        if (t.type() == GsAanvalType.MAGIE) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, p.getX(), p.getY() + 0.8, p.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
        }
    }

    /** A blunt melee hit (a weapon in a crush style, no spell)? */
    public static boolean stomp(ServerPlayer p) {
        GsWapenSoort.Stijl s = GsUitrusting.stijl(p);
        return s.type() == GsAanvalType.PLET && !GsUitrusting.wapen(p).afstand() && GsMagie.autocast(p) == null;
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        if (!super.gsAanvalbaar(p) || doen == Doen.ONTWAAK) {
            return false;
        }
        if (doen == Doen.SCHUIL && !stomp(p)) {
            Long t = hint.get(p.getUUID());
            if (t == null || nuTick - t >= 4) {
                hint.put(p.getUUID(), nuTick);
                GsBericht.stuur(p, "gui.guhs.guhscape.baas2.dutkrab.te_hard");
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean gsEvenWachten(ServerPlayer p) {
        return !dood && (doen == Doen.ONTWAAK || doen == Doen.SCHUIL);
    }

    @Override
    protected int pasSchadeAan(int verlies) {
        if (doen == Doen.SCHUIL) {
            uitgesteld += verlies;   // (decided in gsGeraakt, when we know whose hit it was)
            return 0;
        }
        return verlies;
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int s, GsWapenSoort.StijlSoort stijl) {
        if (doen == Doen.SCHUIL) {
            int d = uitgesteld;
            uitgesteld = 0;
            if (stomp(door) && level() instanceof ServerLevel sl) {
                hp = Math.max(0, hp - d);
                GsBericht.stuur(door, "gui.guhs.guhscape.baas2.dutkrab.getikt");
                uitSchild(sl, nuTick, true);
                super.gsGeraakt(door, d);
                if (hp <= 0) {
                    gsDood(door);
                }
            } else {
                GsBericht.stuur(door, "gui.guhs.guhscape.baas2.dutkrab.ketst");
            }
            return;
        }
        super.gsGeraakt(door, s);
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int s) {
        gsGeraakt(door, s, null);
    }

    @Override
    public int[] teller(long nu) {
        if (dood || doen == Doen.SLAAP) {
            return new int[] {-1, -1};
        }
        if (doen == Doen.ONTWAAK) {
            return new int[] {(int) Math.max(0, doenTot - nu), Baas2Payloads.Teller.WAKKER};
        }
        if (doen == Doen.SCHUIL) {
            return new int[] {(int) Math.max(0, doenTot - nu), Baas2Payloads.Teller.SCHUIL};
        }
        if (aanloop != null) {
            long raak = aanloopStart + (aanloop == Aanval.SCHAAR ? 2 : 3);
            return new int[] {(int) Math.max(0, raak - nu), aanloop == Aanval.SCHAAR ? Baas2Payloads.Teller.KLAP : Baas2Payloads.Teller.MAGIE};
        }
        return new int[] {(int) Math.max(0, volgende - nu) + 2, Baas2Payloads.Teller.KLAP};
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
        geluid(level, SoundEvents.TURTLE_DEATH, 1.5f, 0.5f);
    }
}
