package nl.juiced.guhs.feature.guhscape.baas;

import java.util.List;

import com.geckolib.animation.RawAnimation;

import net.minecraft.core.BlockPos;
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
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Baron Bloedworst (the user's model and notitie.md, gevechtsdata.json): a posh vampire baron who really only eats blood sausage,
 * asleep in his coffin in the crypt. 1 x 1, cb 35, 40 Levenspunten, a bite every 4 ticks (stab, max 3, hits at +1).
 * <ul>
 *   <li><b>Opstaan</b>: asleep you only see his closed coffin (bone {@code doodskist}); when you come in the lid flips open and he rises
 *   (5 ticks), then the coffin is hidden.</li>
 *   <li><b>He heals about 20 x faster than normal</b>: +1 Levenspunt every 5 ticks.</li>
 *   <li><b>Knoflook</b> ("Knoflook voorhouden", a knoflookteen from your bag): once, 10 damage and he is weakened for the rest of the
 *   fight: no more fast healing, his attack, strength and defence halved, and he gets up slower.</li>
 *   <li><b>At 0</b> he does not die: he sinks down ({@code herstel}) and heals back to full (4 a tick, weakened 2), then fights again.
 *   Only <b>"Staken"</b> while he lies there (a houten staak + a hamer) finishes him: {@code dood}, he crumbles.</li>
 * </ul>
 */
public class BaronBloedworst extends GsBaas {
    public static final int LEVEL = 35, HP = 40, SNELHEID = 4, MAX_BEET = 3, REGEN_ELKE = 5, KNOFLOOK_SCHADE = 10;
    public static final int SLAAP = 1, HERSTEL = 2;
    public static final int BOT_KIST = 0;

    public boolean verzwakt, herstelt;
    private long kistTot = -1;

    public BaronBloedworst(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public String id() {
        return "baron_bloedworst";
    }

    @Override
    public int maat() {
        return 1;
    }

    @Override
    public int basisHp() {
        return HP;
    }

    @Override
    protected GsMonsterStats stats(int maxHp) {
        int d = verzwakt ? 2 : 1;
        return new GsMonsterStats("entity.guhs.gs_baron_bloedworst", LEVEL, maxHp, 30 / d, 25 / d, 30 / d, 1, 1, 10, 10, 0, 10, 10);
    }

    @Override
    protected String introAnim() {
        return "opstaan";
    }

    @Override
    protected int introTicks() {
        return 5;
    }

    @Override
    protected void wordtWakker(ServerLevel level, long nu) {
        zetHouding(NORMAAL);
        toonBot(BOT_KIST, true);
        kistTot = nu + 5;
        geluid(level, SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.2f, 0.5f);
        geluid(level, SoundEvents.BAT_AMBIENT, 1.0f, 0.6f);
    }

    @Override
    protected String[] acties() {
        return new String[] {"aanval_melee", "knoflook"};
    }

    private static final RawAnimation HERSTEL_LOOP = RawAnimation.begin().thenLoop("herstel");

    @Override
    protected RawAnimation basisAnim(int h) {
        return h == HERSTEL ? HERSTEL_LOOP : null;
    }

    @Override
    protected void opReset(ServerLevel level) {
        verzwakt = false;
        herstelt = false;
        kistTot = -1;
        statsVeranderd();
        zetHouding(SLAAP);   // (asleep: only his closed coffin)
        toonBot(BOT_KIST, true);
    }

    @Override
    public String status() {
        return herstelt ? "herstelt" : verzwakt ? "verzwakt" : "";
    }

    @Override
    protected void vecht(ServerLevel level, List<ServerPlayer> inKamer, ServerPlayer doel, long nu) {
        if (kistTot >= 0 && nu >= kistTot) {
            kistTot = -1;
            toonBot(BOT_KIST, false);
        }
        if (herstelt) {
            int plus = Math.max(1, max / (verzwakt ? 20 : 10));
            hp = Math.min(max, hp + plus);
            GsGevecht.splat(this, plus, GsPayloads.SPLAT_HEEL, hp, max);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + 1.0, getZ(), 2, 0.3, 0.3, 0.3, 0.02);
            if (hp >= max) {
                herstelt = false;
                zetHouding(NORMAAL);
                volgende = nu + 2;
                zeg(inKamer, "gui.guhs.guhscape.baas.baron_bloedworst.weer_op");
                geluid(level, SoundEvents.BAT_TAKEOFF, 1.0f, 0.6f);
            }
            return;
        }
        if (!verzwakt && hp < max && nu % REGEN_ELKE == 0) {
            hp++;   // (a vampire: 20 x faster than normal)
            GsGevecht.splat(this, 1, GsPayloads.SPLAT_HEEL, hp, max);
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
        begin("beet", "aanval_melee", doel, nu, 1, SNELHEID);
        plan(doel, nu + 1, MAX_BEET, GsAanvalType.STEEK);
        geluid(level, SoundEvents.BAT_HURT, 0.8f, 0.6f);
    }

    /** "Knoflook voorhouden" (next to him, the action took one knoflookteen): once 10 damage and weakened. False: no effect. */
    public boolean knoflook(ServerPlayer p) {
        if (dood || !wakker || herstelt) {
            return false;
        }
        if (verzwakt) {
            GsBericht.stuur(p, "gui.guhs.guhscape.baas.baron_bloedworst.al_verzwakt");
            return false;
        }
        verzwakt = true;
        statsVeranderd();
        aanloop = null;
        volgende = Math.max(volgende, nuTick + 3);
        triggerAnim("actie", "knoflook");
        int s = Math.min(hp, KNOFLOOK_SCHADE);
        hp -= s;
        GsGevecht.splat(this, s, GsPayloads.SPLAT_RAAK, hp, max);
        schade.merge(p.getUUID(), s, Integer::sum);
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.BAT_DEATH, 1.0f, 1.4f);
            sl.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1.4, getZ(), 20, 0.3, 0.3, 0.3, 0.02);
        }
        GsBericht.stuur(p, "gui.guhs.guhscape.baas.baron_bloedworst.knoflook");
        if (hp <= 0) {
            zak();
        }
        return true;
    }

    /** "Staken" (next to him, with a stake and a hammer): only while he lies down; then he is really gone. */
    public boolean staak(ServerPlayer p) {
        if (dood || !herstelt) {
            GsBericht.stuur(p, "gui.guhs.guhscape.baas.baron_bloedworst.te_kwiek");
            return false;
        }
        schade.merge(p.getUUID(), 1, Integer::sum);
        herstelt = false;
        GsBericht.stuur(p, "gui.guhs.guhscape.baas.baron_bloedworst.gestaakt");
        sterf();
        return true;
    }

    /** 0 Levenspunten: he sinks down to heal (no death without a stake). */
    private void zak() {
        hp = 0;
        herstelt = true;
        aanloop = null;
        treffers.clear();
        zetHouding(HERSTEL);
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.BAT_AMBIENT, 1.2f, 0.4f);
            List<ServerPlayer> in = sl.getPlayers(q -> arena != null && arena.binnen(GsTick.loper(q).tile));
            zeg(in, verzwakt ? "gui.guhs.guhscape.baas.baron_bloedworst.zakt_verzwakt" : "gui.guhs.guhscape.baas.baron_bloedworst.zakt");
        }
    }

    @Override
    public boolean gsAanvalbaar(ServerPlayer p) {
        return !herstelt && super.gsAanvalbaar(p);
    }

    @Override
    public void gsDood(ServerPlayer doder) {
        if (dood) {
            return;
        }
        schade.merge(doder.getUUID(), 0, Integer::sum);
        zak();
    }

    @Override
    protected int doodTicks() {
        return 5;
    }

    @Override
    protected void sterf() {
        super.sterf();
        if (level() instanceof ServerLevel sl) {
            geluid(sl, SoundEvents.BAT_DEATH, 1.4f, 0.5f);
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.SOUL_SAND.defaultBlockState()), getX(), getY() + 0.6,
                    getZ(), 30, 0.3, 0.4, 0.3, 0.05);
        }
    }

    @Override
    protected Voorspel voorspel(long nu) {
        if (herstelt) {
            int plus = Math.max(1, max / (verzwakt ? 20 : 10));
            return new Voorspel((max - hp + plus - 1) / plus, "herstel", PAARS);
        }
        if (aanloop != null) {
            return new Voorspel((int) Math.max(0, aanloopRaak - nu), aanloop, ROOD);
        }
        return new Voorspel((int) Math.max(0, volgende - nu) + 1, "beet", ROOD);
    }
}
