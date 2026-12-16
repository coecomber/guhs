package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.List;

import com.geckolib.animation.RawAnimation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Prutsel (the user's demon model with texture {@code demon_prutsel}, notitie.md, gevechtsdata.json variant {@code prutsel}): a small
 * purple demon a wizard summoned by accident when he misspoke, in a stone circle. 2 x 2, cb 30, 60 Levenspunten, a claw every 6 ticks
 * (crush, max 3, hits at +2).
 * <ul>
 *   <li><b>At 0</b> he does not die: he sags ({@code verzwakt}, a loop) and waits. He no longer attacks and cannot be hit.</li>
 *   <li><b>"Verbannen"</b> (the menu while he sags): walk next to him, then {@code verbannen}: he spins and sinks into the ground, and
 *   the loot (Prutsels hoorntje) appears.</li>
 *   <li><b>The silver sword</b> ({@code gs_zilveren_zwaard} in your hand): every hit on him counts twice.</li>
 * </ul>
 */
public class Prutsel extends GsBaas3 {
    public static final int LEVEL = 30, HP = 60, SNELHEID = 6, MAX_KLAUW = 3;
    public static final int VERZWAKT = 1;
    public static final String ZWAARD = "guhs:gs_zilveren_zwaard";

    public boolean verzwakt;

    public Prutsel(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "prutsel";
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
        return new GsMonsterStats("entity.guhs.gs_prutsel", LEVEL, maxHp, 25, 25, 25, 1, 1, 0, 0, 0, 0, 0);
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
    protected void wordtWakker(ServerLevel level, long nu) {
        geluid(level, SoundEvents.EVOKER_PREPARE_SUMMON, 1.0f, 1.6f);
        deeltjes(level, ParticleTypes.WITCH, getX(), getY() + 1.2, getZ(), 20, 0.6);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee"};
    }

    @Override
    protected String doodAnim() {
        return "verbannen";
    }

    @Override
    protected int doodTicks() {
        return 5;
    }

    private static final RawAnimation SLAP = RawAnimation.begin().thenLoop("verzwakt");

    @Override
    protected RawAnimation basisAnim(int h) {
        return h == VERZWAKT ? SLAP : null;
    }

    @Override
    protected void opReset(ServerLevel level) {
        verzwakt = false;
    }

    @Override
    public String status() {
        return verzwakt ? "prutsel_verzwakt" : "";
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        if (verzwakt) {
            if (nu % 3 == 0) {
                level.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1.6, getZ(), 3, 0.4, 0.2, 0.4, 0.01);
            }
            return;
        }
        if (aanloop != null) {
            if (nu >= aanloopRaak) {
                aanloop = null;
            }
            return;
        }
        BlockPos pt = GsTick.loper(doel).tile;
        if (!naast(pt)) {
            jaag(1, pt);
        }
        if (nu < volgende || !naast(pt)) {
            return;
        }
        dwing = null;
        begin("klauw", "aanval_melee", doel, nu, 2, SNELHEID);
        plan(doel, nu + 2, MAX_KLAUW, GsAanvalType.PLET);
        geluid(level, SoundEvents.VEX_CHARGE, 0.8f, 1.2f);
    }

    /** The silver sword in the hand of this guh? */
    public static boolean zilverInHand(ServerPlayer p) {
        Item it = Bazen3.item(ZWAARD);
        return it != null && GsUitrusting.wapenStapel(p).is(it);
    }

    @Override
    public void gsGeraakt(ServerPlayer door, int s) {
        super.gsGeraakt(door, s);
        if (s > 0 && hp > 0 && !verzwakt && zilverInHand(door)) {   // (silver: the hit counts twice)
            int extra = Math.min(s, hp);
            hp -= extra;
            schade.merge(door.getUUID(), extra, Integer::sum);
            GsGevecht.splat(this, extra, GsPayloads.SPLAT_RAAK, hp, max);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 6, 0.3, 0.4, 0.3, 0.02);
            }
        }
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return !verzwakt && super.gsAanvalbaar(p);
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (dood || verzwakt) {
            return;
        }
        schade.merge(doder.getUUID(), 0, Integer::sum);
        zak();
    }

    /** 0 Levenspunten: he sags and waits for "Verbannen". */
    private void zak() {
        hp = 0;
        verzwakt = true;
        aanloop = null;
        treffers.clear();
        zetHouding(VERZWAKT);
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.VEX_HURT, 1.0f, 0.6f);
            List<ServerPlayer> in = sl.getPlayers(q -> arena != null && arena.binnen(GsTick.loper(q).tile));
            zeg(in, "gui.guhs.guhscape.baas3.prutsel.verzwakt");
        }
    }

    /** "Verbannen" (next to him): only while he sags; then he spins into the ground. False: no effect. */
    public boolean verban(ServerPlayer p) {
        if (dood || !verzwakt) {
            GsBericht.stuur(p, "gui.guhs.guhscape.baas3.prutsel.te_kwiek");
            return false;
        }
        schade.merge(p.getUUID(), 1, Integer::sum);
        verzwakt = false;
        GsBericht.stuur(p, "gui.guhs.guhscape.baas3.prutsel.verbannen");
        sterf();
        return true;
    }

    @Override
    protected void sterf() {
        super.sterf();
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.EVOKER_CAST_SPELL, 1.2f, 0.8f);
            sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 0.8, getZ(), 60, 0.5, 0.6, 0.5, 0.4);
        }
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (verzwakt) {
            return new Voorspel(0, "verban", GROEN);
        }
        if (aanloop != null) {
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, ROOD);
        }
        return new Voorspel((int) Math.max(0, volgende - nu) + 1, "klauw", ROOD);
    }
}
