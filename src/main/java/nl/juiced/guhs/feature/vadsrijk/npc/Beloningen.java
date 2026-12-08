package nl.juiced.guhs.feature.vadsrijk.npc;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;

/** Quest rewards: xp (current class), Vadsmunten, items, and gear rolled by kern (the first class weapon, a piece of loot). */
public final class Beloningen {
    private Beloningen() {
    }

    static void geef(ServerPlayer p, Quest q) {
        geef(p, q, 0, 0, false);
    }

    /**
     * 1.11 revamp: minus what was already paid ({@code alXp} json xp, {@code alMunten} coins, {@code alLoot} the loot roll) by the gone
     * first part of a merged main step (HoofdlijnMigratie), so a player who finished that part before the update is not paid twice.
     */
    static void geef(ServerPlayer p, Quest q, long alXp, long alMunten, boolean alLoot) {
        Quest.Beloning b = q.beloning();
        long xp = Math.max(0, b.xp() - alXp), munten = Math.max(0, b.munten() - alMunten);
        if (xp > 0) {
            Spelers.geefXpDoel(p, Math.max(1, Math.round(xp * xpFactor(q))), q.hoofd() ? "hoofdquest" : "quest", remLevel(q));
        }
        List<ItemStack> buit = new ArrayList<>();
        if (b.wapen()) {
            BasisType t = wapenVoor(p);
            if (t != null) {
                buit.add(Rollen.stack(Rollen.rol(t, Math.max(1, Spelers.level(p)), Zeldzaamheid.ONGEWOON, p.getRandom())));
            }
        }
        if (!b.loot().isEmpty() && !alLoot) {
            BasisType t = stukVoor(p, nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.zoneVan(q.id()));
            if (t != null) {
                buit.add(Rollen.stack(Rollen.rol(t, Math.max(1, Spelers.level(p)), Zeldzaamheid.van(b.loot()), p.getRandom())));
            }
        }
        if (!buit.isEmpty() || munten > 0) {
            // (kern's loot drop: the rarity beam, personal pick-up; the coins go straight into the purse)
            LootBundel.laatVallen(p, p.position().add(p.getLookAngle().multiply(1.5, 0, 1.5)).add(0, 1, 0), new LootTabel.Resultaat(buit, munten), 1);
            if (!buit.isEmpty()) {
                Tips.toon(p, "vadsrijk.npc.tip.loot");
            }
        }
        for (Quest.Beloning.Ding d : b.items()) {
            Questlog.geef(p, new ItemStack(Questlog.item(d.item()), d.n()));
        }
    }

    /**
     * 1.10.3 (user decision): main-story xp per zone, so the story alone keeps you a little below the zone and you grind / do caves
     * to keep up: zone 1 x1, zone 2 x0.75, zones 3 and 5 x0.5; zone 6 x0.5 until 1.11, now x1 (user 2026-11-28: the free continent); zone 4 stays x1 (its story is the short sea crossing, as in 1.10.1).
     * Side quests are unchanged.
     */
    public static final double HOOFD_XP_ZONE2 = 0.75, HOOFD_XP_LAAT = 0.5;
    /** 1.11.1 (balansronde): with the steeper curve zone 4 x1.10, zone 5 x0.65, zone 7 x1.35; zone 6 back to half (user 2026-11-29). */
    public static final double HOOFD_XP_ZONE4 = 1.10, HOOFD_XP_ZONE5 = 0.65, HOOFD_XP_ZONE7 = 1.35, HOOFD_XP_ZONE8 = 1.35, HOOFD_XP_ZONE10 = 1.35, HOOFD_XP_ZONE11 = 1.35;   // z10: SPELEN10 11.2; z11: SPELEN11 11.2

    public static double xpFactor(Quest q) {
        if (!q.hoofd()) {
            return 1.0;
        }
        int z = nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.zoneVan(q.id());
        return switch (z) {
            case 2 -> HOOFD_XP_ZONE2;
            case 3, 6 -> HOOFD_XP_LAAT;
            case 4 -> HOOFD_XP_ZONE4;
            case 5 -> HOOFD_XP_ZONE5;
            case 7 -> HOOFD_XP_ZONE7;
            case 8 -> HOOFD_XP_ZONE8;
            case 10 -> HOOFD_XP_ZONE10;
            case 11 -> HOOFD_XP_ZONE11;
            default -> 1.0;
        };
    }

    /**
     * 1.10.4 (xp brake): a quest counts as a target of its zone's top level (a zone-2 quest for a class-39 player gives 10 %); a
     * job advancement (KLASSE) never brakes (it is gated on the class level itself). 0 = no brake.
     */
    public static int remLevel(Quest q) {
        if (q.soort() == Quest.Soort.KLASSE) {
            return 0;
        }
        return nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.zoneTop(nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.zoneVan(q.id()));
    }

    /** A weapon base type of the player's class (the first one registered: the class's starter weapon). */
    @Nullable
    static BasisType wapenVoor(ServerPlayer p) {
        String k = Spelers.data(p).klasse;
        for (BasisType t : BasisTypes.alle()) {
            if (t.slot() == Slot.WAPEN && k.equals(t.klasse())) {
                return t;
            }
        }
        for (BasisType t : BasisTypes.alle()) {
            if (t.slot() == Slot.WAPEN) {
                return t;
            }
        }
        return null;
    }

    /** A random piece the player can use: a weapon of their class or any armour. */
    @Nullable
    static BasisType stukVoor(ServerPlayer p, int zone) {
        return nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools.stuk(zone, Spelers.data(p).klasse, p.getRandom());   // 1101-balans: only this zone's pool
    }
}
