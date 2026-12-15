package nl.juiced.guhs.feature.guhscape.gevecht;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsLoper;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape combat: a player attacks a {@link GsVechter} (the menu's "Aanvallen", auto retaliate, the spell book).
 * <ul>
 *   <li>Walk into reach (melee: straight next to it, never diagonal; bow / thrown / spell: within range with a clear line), arriving
 *   and swinging can happen in the same tick (MECHANIEK 1.2 phase 4e).</li>
 *   <li>The attack timer ({@link GsLoper#aanvalKlaar}) always counts down; an attack sets it to the weapon's speed (Snel: -1).</li>
 *   <li>Accuracy and damage are rolled at the attack (5.3 / 5.4), the hit lands after its delay (5.6) through {@link GsTreffers}.</li>
 *   <li>A switched-on special attack bar makes the next attack the weapon's special ({@link GsSpec}).</li>
 * </ul>
 */
public final class GsSpelerAanval {
    private GsSpelerAanval() {
    }

    /** "Aanvallen" from a click (kern's GsKlikken). */
    public static void klik(ServerPlayer p, @Nullable Entity e) {
        if (e instanceof GsVechter v && e.isAlive() && v.gsHp() > 0) {
            GsTick.vervang(p, new Vecht(e));
        }
    }

    /** What the player now does when the target died (stops; the drop is on the ground). */
    public static void doelDood(ServerPlayer p, Entity e) {
        GsTick.loper(p).kijkNaar(null);
    }

    /** The attack action: until the target is dead or something else is clicked. */
    public static class Vecht implements GsActie {
        private final Entity doel;
        /** A single spell cast (from the spell book on this target), else null (weapon or autocast). */
        @Nullable
        private final String spreuk;
        private boolean gegooid;

        public Vecht(Entity doel) {
            this(doel, null);
        }

        public Vecht(Entity doel, @Nullable String spreuk) {
            this.doel = doel;
            this.spreuk = spreuk;
        }

        public Entity doel() {
            return doel;
        }

        @Override
        public Stand tick(ServerPlayer p, long nu) {
            if (!(doel instanceof GsVechter v) || doel.isRemoved() || !doel.isAlive() || v.gsHp() <= 0 || doel.level() != p.level()) {
                GsTick.loper(p).kijkNaar(null);
                return Stand.KLAAR;
            }
            if (spreuk != null && gegooid) {
                return Stand.KLAAR;
            }
            boolean wacht = false;
            if (!v.gsAanvalbaar(p)) {
                if (!v.gsEvenWachten(p)) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.niet_aanvalbaar");
                    return Stand.KLAAR;
                }
                wacht = true;   // (a countdown: walk into reach, swing as soon as it starts)
            }
            if (doel instanceof GsMonsterEntity m && m.gsBrein().vechtMetAnder(p, nu)) {
                GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.iemand_anders");
                return Stand.KLAAR;
            }
            String sp = spreuk != null ? spreuk : GsMagie.autocast(p);
            BlockPos daar = tile(doel);
            int bereik = bereik(p, sp);
            boolean afstand = bereik > 1 || sp != null;
            ServerLevel level = (ServerLevel) p.level();
            GsBeweging.Uitkomst u = GsBeweging.naar(p, t -> inBereik(level, v, t, daar, bereik, afstand), daar, daar);   // (size/shape: GsVechter)
            if (u == GsBeweging.Uitkomst.VAST) {
                GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                return Stand.KLAAR;
            }
            if (u == GsBeweging.Uitkomst.ONDERWEG) {
                return Stand.BEZIG;
            }
            GsLoper l = GsTick.loper(p);
            l.kijkNaar(doel.position().add(0, doel.getBbHeight() * 0.5, 0));
            if (wacht || nu < l.aanvalKlaar) {
                return Stand.BEZIG;
            }
            int snelheid;
            if (sp != null) {
                snelheid = GsMagie.werp(p, doel, sp, nu);
                if (snelheid < 0) {
                    return Stand.KLAAR;   // (no runes: a message was sent)
                }
                gegooid = true;
            } else {
                snelheid = valAan(p, doel, nu);
                if (snelheid < 0) {
                    return Stand.KLAAR;
                }
            }
            l.aanvalKlaar = nu + snelheid;
            GsGevechtData.van(p).gevechtTot = nu + 8;
            return spreuk != null ? Stand.KLAAR : Stand.BEZIG;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            GsTick.loper(p).kijkNaar(null);
        }
    }

    static BlockPos tile(Entity e) {
        if (e instanceof GsMonsterEntity m) {
            return m.gsBrein().tile();
        }
        BlockPos b = e.blockPosition();
        BlockPos g = GsPad.grond(e.level(), b.getX(), b.getY(), b.getZ());
        return g != null ? g : b;
    }

    /** The reach of the weapon now (spells: 10). */
    static int bereik(ServerPlayer p, @Nullable String spreuk) {
        if (spreuk != null) {
            return 10;
        }
        GsWapenSoort w = GsUitrusting.wapen(p);
        if (!w.afstand()) {
            return w.bereik;
        }
        int extra = GsUitrusting.stijl(p).soort() == GsWapenSoort.StijlSoort.LANGEAFSTAND ? 2 : 0;
        return Math.min(10, w.bereik + extra);
    }

    /**
     * Melee: from a melee spot of the target ({@link GsVechter#gsMeleePlek}: straight next to its tile, or next to its N x N square
     * ({@link GsVechter#gsGrootte}), or an own shape like the ritme-Mika's). Afstand: within the range of its nearest tile
     * ({@link GsVechter#gsAfstand}), not on/under it, with a clear line (a block of its own body, e.g. the barriers under a big Mika,
     * does not block the line).
     */
    static boolean inBereik(ServerLevel level, GsVechter v, BlockPos t, BlockPos daar, int bereik, boolean afstand) {
        if (!afstand) {
            return v.gsMeleePlek(t, daar);
        }
        int d = v.gsAfstand(t, daar);
        if (d == 0 || d > bereik) {
            return false;
        }
        Vec3 a = Vec3.atCenterOf(t).add(0, 0.6, 0), b = Vec3.atCenterOf(daar).add(0, 0.6, 0);
        net.minecraft.world.phys.BlockHitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || v.gsAfstand(hit.getBlockPos(), daar) == 0;
    }

    // ---- the attack -----------------------------------------------------------------------------------------------------------

    /** One weapon attack (melee or ranged): rolls, plans the hit. Returns the ticks until the next attack, -1 = could not. */
    static int valAan(ServerPlayer p, Entity doel, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        GsWapenSoort w = GsUitrusting.wapen(p);
        GsWapenSoort.Stijl stijl = GsUitrusting.stijl(p);
        int snelheid = Math.max(1, w.snelheid - (stijl.soort() == GsWapenSoort.StijlSoort.SNEL ? 1 : 0));
        if (d.specAan) {
            int s = GsSpec.probeer(p, doel, nu);
            if (s >= 0) {
                return s;
            }
        }
        if (w.afstand()) {
            return GsBoog.schiet(p, doel, nu, 1.0, 1.0) ? snelheid : -1;
        }
        Rol r = melee(p, (GsVechter) doel, stijl.type(), 1.0, 1.0);
        plan(p, doel, nu, 0, r, stijl.soort(), null);
        zwaai(p, r.raak());
        return snelheid;
    }

    /** The result of an accuracy + damage roll. */
    public record Rol(boolean raak, int schade, int max, double kans) {
    }

    /** A melee roll (MECHANIEK 5.3 / 5.4); {@code acc} and {@code dmg} multiply the attack roll and the max hit (specials). */
    public static Rol melee(ServerPlayer p, GsVechter v, GsAanvalType type, double acc, double dmg) {
        GsWapenSoort.StijlSoort s = GsUitrusting.stijl(p).soort();
        int[] bonus = GsUitrusting.bonussen(p);
        int aEff = GsFormules.effectief(GsBoosts.effectief(p, GsSkill.AANVALLEN), GsGebeden.factor(p, 0), s.aanvalPlus());
        double ar = GsFormules.worp(aEff, bonus[type.bonusIndex()]) * acc;
        double dr = GsFormules.npcWorp(v.gsStats().verdediging(), v.gsStats().verdBonus(type));
        int kEff = GsFormules.effectief(GsBoosts.effectief(p, GsSkill.KRACHT), GsGebeden.factor(p, 1), s.krachtPlus());
        int max = (int) Math.floor(GsFormules.maxHit(kEff, bonus[GsItemStats.KRACHT]) * dmg);
        return rol(ar, dr, max);
    }

    /** A ranged roll: +3 for both with Precies. */
    public static Rol afstand(ServerPlayer p, GsVechter v, double acc, double dmg) {
        GsWapenSoort.StijlSoort s = GsUitrusting.stijl(p).soort();
        int plus = s == GsWapenSoort.StijlSoort.PRECIES ? 3 : 0;
        int[] bonus = GsUitrusting.bonussen(p);
        int lv = GsBoosts.effectief(p, GsSkill.BOOGSCHIETEN);
        double ar = GsFormules.worp(GsFormules.effectief(lv, GsGebeden.factor(p, 3), plus), bonus[GsItemStats.A_AFSTAND]) * acc;
        double dr = GsFormules.npcWorp(v.gsStats().verdediging(), v.gsStats().verdBoog());
        int max = (int) Math.floor(GsFormules.maxHit(GsFormules.effectief(lv, GsGebeden.factor(p, 4), plus), bonus[GsItemStats.AFSTANDSKRACHT]) * dmg);
        return rol(ar, dr, max);
    }

    /** A magic roll against the monster's Magie level and magic defence. */
    public static Rol magie(ServerPlayer p, GsVechter v, int basisMax) {
        int[] bonus = GsUitrusting.bonussen(p);
        int eff = GsFormules.effectief(GsBoosts.effectief(p, GsSkill.MAGIE), GsGebeden.factor(p, 5), 0);
        double ar = GsFormules.worp(eff, bonus[GsItemStats.A_MAGIE]);
        double dr = GsFormules.npcWorp(v.gsStats().magie(), v.gsStats().verdMagie());
        return rol(ar, dr, GsFormules.maxHitMagie(basisMax, bonus[GsItemStats.MAGIESCHADE]));
    }

    private static Rol rol(double ar, double dr, int max) {
        double kans = GsFormules.raakKans(ar, dr);
        boolean raak = GsSchade.rnd.nextDouble() < kans;
        int schade = raak ? Math.max(1, GsSchade.rnd.nextInt(Math.max(0, max) + 1)) : 0;
        return new Rol(raak, schade, max, kans);
    }

    /** Plans a hit to land {@code vertraging} ticks from now. */
    static void plan(ServerPlayer p, Entity doel, long nu, int vertraging, Rol r, GsWapenSoort.StijlSoort soort,
            @Nullable java.util.function.BiConsumer<ServerPlayer, Integer> naLanden) {
        GsTreffers.plan(new GsTreffers.SpelerTreffer(nu + vertraging, p.getUUID(), doel, r.schade(), r.raak(), soort, naLanden));
    }

    static void zwaai(ServerPlayer p, boolean raak) {
        p.swing(InteractionHand.MAIN_HAND, true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), raak ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK,
                SoundSource.PLAYERS, 0.7f, 1.0f);
    }
}
