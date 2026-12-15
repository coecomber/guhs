package nl.juiced.guhs.feature.guhscape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsKippen;
import nl.juiced.guhs.feature.guhscape.ui.GsOrbs;

/**
 * 1.14 Guhscape POC, integration (kern + ui): the hooks between the two slices, server side, in one place. Called once from
 * {@link GuhscapeFeature#register}. The client half is {@code client.GsKoppelingClient}.
 * <ul>
 *   <li>the run orb and the R key are one switch: {@link GsOrbs#rennenHaak} -> {@link GsKern#zetRennen}, which shows the state on the
 *   orb again ({@link GsOrbs#toonRennen}); kern's game tick pushes HP into the orbs ({@code GsTick.verstuur});</li>
 *   <li>"Laat vallen" puts the item on your tile as a ground item you can pick up again ("Pakken");</li>
 *   <li>"Eet" heals (half the food's nutrition, at least 1; a cooked chicken = 3), never above your max;</li>
 *   <li>"Gebruik" item on item: nothing combines yet (POC), so a dry message.</li>
 * </ul>
 * XP: kern always passes BASE XP to {@code GsSkills.geefXp}; the RATE (x10) is applied there.
 */
public final class GsKoppeling {
    private GsKoppeling() {
    }

    public static void server() {
        GsOrbs.rennenHaak = GsKern::zetRennen;
        var standaardVallen = GsInventaris.vallenHaak;
        GsInventaris.vallenHaak = (p, st) -> {
            if (!GsKern.isInGuhscape(p) || !(p.level() instanceof ServerLevel level)) {
                standaardVallen.accept(p, st);   // (the ui test mode outside the dimension)
                return;
            }
            laatVallen(level, p, st);
        };
        GsInventaris.eetHaak = GsKoppeling::eet;
        GsInventaris.gebruikOpHaak = (p, a, b) -> false;   // (POC: nothing combines yet; the ui says "Daar gebeurt niks.")
        golf3();
    }

    /**
     * Golf 3 (afronding): Mijnbouw/Smeden look at what you wear (gevecht's equipment: a wielded pickaxe, later the Smeltring), and
     * every pickaxe can be wielded like a small crushing weapon (Aanvallen = its Mijnbouw level - 1, as in the genre).
     */
    static void golf3() {
        nl.juiced.guhs.feature.guhscape.skill.berg.GsBerg.gedragen =
                p -> new java.util.ArrayList<>(nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData.van(p).uitrusting);
        int i = 0;
        for (nl.juiced.guhs.feature.guhscape.skill.berg.GsRots.Houweel h : nl.juiced.guhs.feature.guhscape.skill.berg.GsRots.Houweel.values()) {
            int steek = 2 + 2 * i, plet = 1 + 2 * i, kracht = 3 + 2 * i;
            int[] b = {steek, -2, plet, 0, 0, 0, 1, 0, 0, 0, kracht, 0, 0, 0};
            nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting.registreer("guhs:" + h.item,
                    nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats.wapen(nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort.KNOTS, b,
                            h.level <= 2 ? java.util.Map.of() : java.util.Map.of(nl.juiced.guhs.feature.guhscape.skill.GsSkill.AANVALLEN, h.level - 1),
                            false, null));
            i++;
        }
    }

    /** On the player's own tile, lying still; clickable with "Pakken" like a drop of a chicken. */
    static void laatVallen(ServerLevel level, ServerPlayer p, ItemStack st) {
        BlockPos tile = GsTick.loper(p).tile;
        if (tile == null) {
            tile = p.blockPosition();
        }
        if (GsInventaris.stapelbaar(st) || st.getCount() <= 1) {
            GsKippen.leg(level, GsBeweging.stand(level, tile), st);
        } else {
            for (int i = 0; i < st.getCount(); i++) {
                GsKippen.leg(level, GsBeweging.stand(level, tile), st.copyWithCount(1));
            }
        }
    }

    /** How many Levenspunten this food heals. */
    public static int heelt(ItemStack st) {
        FoodProperties f = st.get(DataComponents.FOOD);
        return f == null ? 0 : Math.max(1, f.nutrition() / 2);
    }

    static void eet(ServerPlayer p, ItemStack st) {
        int max = GsGevecht.maxHp(p), voor = GsGevecht.hp(p);
        int na = Math.min(max, voor + heelt(st));
        GsSpelerData.van(p).hp = na;
        if (na > voor) {
            GsBericht.stuur(p, "gui.guhs.guhscape.eet_heelt");
        }
    }
}
