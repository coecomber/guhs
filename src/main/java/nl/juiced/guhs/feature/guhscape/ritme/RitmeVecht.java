package nl.juiced.guhs.feature.guhscape.ritme;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * "Aanvallen" on the ritme-Mika, the simple melee of this branch (agent gevecht brings the real one: weapons, styles, bow, magic;
 * the lead swaps this for it): walk to a melee spot next to the body ({@link RitmeKegel#melee}: along a side, not a corner), then a
 * hit every {@link GsGevecht#SPELER_AANVAL_TICKS} game ticks while the fight runs. Unarmed, the kern's formulas (MECHANIEK 5.3 / 5.4,
 * like the chicken): accuracy from Aanvallen + 3 against the Mika's crush defence, max hit from Kracht. No XP: it is practice.
 * Walking away (a new click) stops it; being slammed does not.
 */
public record RitmeVecht(RitmeMika mika) implements GsActie {
    @Override
    public Stand tick(ServerPlayer p, long tick) {
        RitmeArena.Sessie s = RitmeArena.sessie(p);
        if (s == null || s.mika != mika || !mika.levend() || mika.level() != p.level()) {
            GsTick.loper(p).kijkNaar(null);
            return Stand.KLAAR;
        }
        BlockPos a = RitmeArena.anker(s.slot);
        GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> RitmeKegel.melee(t.getX() - a.getX(), t.getZ() - a.getZ()), mika.blockPosition(), mika);
        if (u == GsBeweging.Uitkomst.VAST) {
            GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
            return Stand.KLAAR;
        }
        if (u == GsBeweging.Uitkomst.ONDERWEG) {
            return Stand.BEZIG;
        }
        GsLoper l = GsTick.loper(p);
        BlockPos t = l.tile;
        // face the body tile right next to us
        int bx = Math.max(-RitmeKegel.LIJF_X, Math.min(RitmeKegel.LIJF_X, t.getX() - a.getX()));
        int bz = Math.max(RitmeKegel.LIJF_Z0, Math.min(RitmeKegel.LIJF_Z1, t.getZ() - a.getZ()));
        l.kijkNaar(new Vec3(a.getX() + bx + 0.5, t.getY() + 1.0, a.getZ() + bz + 0.5));
        if (!mika.gsAanvalbaar(p)) {
            return Stand.BEZIG;   // (still counting down: stand ready, hit as soon as it starts)
        }
        if (tick >= l.aanvalKlaar) {
            l.aanvalKlaar = tick + GsGevecht.SPELER_AANVAL_TICKS;
            raak(p, mika);
        }
        return mika.levend() ? Stand.BEZIG : Stand.KLAAR;
    }

    @Override
    public void gestopt(ServerPlayer p) {
        GsTick.loper(p).kijkNaar(null);
    }

    /** One unarmed hit on the Mika (a miss is the blue 0). */
    static void raak(ServerPlayer p, RitmeMika m) {
        ServerLevel level = (ServerLevel) m.level();
        RandomSource r = p.getRandom();
        GsMonsterStats st = m.gsStats();
        int aanval = GsSkills.level(p, GsSkill.AANVALLEN), kracht = GsSkills.level(p, GsSkill.KRACHT);
        double ar = (aanval + 3 + 8) * 64.0, dr = (st.verdediging() + 9) * (64.0 + st.verdPlet());
        int max = (int) Math.floor(0.5 + (kracht + 8) * 64.0 / 640.0);
        boolean raak = r.nextDouble() < GsGevecht.raakKans(ar, dr);
        int schade = raak ? Math.max(1, r.nextInt(max + 1)) : 0;
        schade = Math.min(schade, m.gsHp());
        m.gsZetHp(m.gsHp() - schade);
        p.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), schade > 0 ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK,
                SoundSource.PLAYERS, 0.7f, 1.0f);
        GsGevecht.splat(m, schade, schade > 0 ? GsPayloads.SPLAT_RAAK : GsPayloads.SPLAT_MIS, m.gsHp(), st.maxHp());
        m.gsGeraakt(p, schade);
        if (m.gsHp() <= 0) {
            m.gsDood(p);
        }
    }
}
