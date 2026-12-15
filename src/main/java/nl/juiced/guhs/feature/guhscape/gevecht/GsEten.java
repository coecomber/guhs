package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;

/**
 * Guhscape combat (contract golf 3): eating and drinking in game ticks (MECHANIEK 1.5 and 5.9).
 * <ul>
 *   <li>Eating: food cooldown 3 ticks; in combat the attack timer goes up by 3. The heal lands in phase 1, so it beats the hits of
 *   this tick.</li>
 *   <li>Combo food ({@code comboEten}): its own cooldown, attack timer +2, can be eaten in the same tick as normal food (karambwan
 *   style).</li>
 *   <li>Drinking: drink cooldown 3 ticks, no attack delay; eat + drink in one tick is fine. A dose leaves {@code legeFlesId} (the next
 *   dose or the empty flask; null = nothing).</li>
 * </ul>
 * Other slices register their food and drinks by item id string ({@link #registreerEten}, {@link #registreerDrank}). Food that is
 * not registered but has a vanilla FOOD component heals half its nutrition (the POC rule).
 */
public final class GsEten {
    public static final int EET_TICKS = 3, COMBO_TICKS = 3, DRINK_TICKS = 3, EET_AANVAL = 3, COMBO_AANVAL = 2;

    private record Eten(int heel, boolean combo) {
    }

    private record Drank(Consumer<ServerPlayer> effect, @Nullable String leeg) {
    }

    private static final Map<Identifier, Eten> ETEN = new HashMap<>();
    private static final Map<Identifier, Drank> DRANK = new HashMap<>();

    private GsEten() {
    }

    /** Contract: food (item id string), how many Levenspunten it heals, and whether it is combo food. */
    public static void registreerEten(String itemId, int heel, boolean comboEten) {
        Identifier id = Identifier.tryParse(itemId);
        if (id != null) {
            ETEN.put(id, new Eten(heel, comboEten));
        }
    }

    /** Contract: a drink (one dose; item id string), its effect, and what is left after it (next dose / empty flask, or null). */
    public static void registreerDrank(String itemId, Consumer<ServerPlayer> effect, @Nullable String legeFlesId) {
        Identifier id = Identifier.tryParse(itemId);
        if (id != null) {
            DRANK.put(id, new Drank(effect, legeFlesId));
        }
    }

    // ---- what an item is -----------------------------------------------------------------------------------------------------

    private static Identifier id(ItemStack st) {
        return BuiltInRegistries.ITEM.getKey(st.getItem());
    }

    public static boolean isEten(ItemStack st) {
        if (st.isEmpty()) {
            return false;
        }
        if (ETEN.containsKey(id(st))) {
            return true;
        }
        String pad = id(st).getPath();
        return st.has(DataComponents.FOOD) && !pad.startsWith("raw_") && !pad.contains("rauw") && !DRANK.containsKey(id(st));
    }

    public static boolean isDrank(ItemStack st) {
        return !st.isEmpty() && DRANK.containsKey(id(st));
    }

    /** How many Levenspunten this food heals. */
    public static int heelt(ItemStack st) {
        Eten e = ETEN.get(id(st));
        if (e != null) {
            return e.heel;
        }
        FoodProperties f = st.get(DataComponents.FOOD);
        return f == null ? 0 : Math.max(1, f.nutrition() / 2);
    }

    public static boolean combo(ItemStack st) {
        Eten e = ETEN.get(id(st));
        return e != null && e.combo;
    }

    // ---- doing it (phase 1 inputs) --------------------------------------------------------------------------------------------

    /** "Eten" the item in this inventory slot (if its cooldown allows; else nothing, like OSRS). */
    static void eet(ServerPlayer p, int vak, long nu) {
        ItemStack st = GsInventaris.vak(p, vak);
        if (!isEten(st)) {
            return;
        }
        GsGevechtData d = GsGevechtData.van(p);
        boolean combo = combo(st);
        if (combo ? nu < d.comboKlaar : nu < d.eetKlaar) {
            return;
        }
        ItemStack gegeten = GsInventaris.neemUit(p, vak, 1);
        if (gegeten.isEmpty()) {
            return;
        }
        if (combo) {
            d.comboKlaar = nu + COMBO_TICKS;
        } else {
            d.eetKlaar = nu + EET_TICKS;
        }
        if (d.gevechtTot > nu) {
            var l = GsTick.loper(p);
            l.aanvalKlaar = Math.max(l.aanvalKlaar, nu) + (combo ? COMBO_AANVAL : EET_AANVAL);
        }
        int max = GsGevecht.maxHp(p), voor = GsGevecht.hp(p);
        int na = Math.min(max, voor + heelt(gegeten));
        GsSpelerData.van(p).hp = na;
        GsBericht.stuur(p, Component.translatable(na > voor ? "gui.guhs.guhscape.gevecht.eet_heelt" : "gui.guhs.guhscape.gevecht.eet", gegeten.getHoverName()));
        nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld(p, "eten");   // (golf 3 tutorial: listening hook)
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.6f, 1.1f);
        if (na > voor) {
            GsGevecht.splat(p, na - voor, nl.juiced.guhs.feature.guhscape.kern.GsPayloads.SPLAT_HEEL, na, max);
        }
    }

    /** "Drinken" the dose in this inventory slot. */
    static void drink(ServerPlayer p, int vak, long nu) {
        ItemStack st = GsInventaris.vak(p, vak);
        Drank dr = st.isEmpty() ? null : DRANK.get(id(st));
        if (dr == null) {
            return;
        }
        GsGevechtData d = GsGevechtData.van(p);
        if (nu < d.drinkKlaar) {
            return;
        }
        ItemStack op = GsInventaris.neemUit(p, vak, 1);
        if (op.isEmpty()) {
            return;
        }
        d.drinkKlaar = nu + DRINK_TICKS;
        if (dr.leeg != null) {
            Identifier lid = Identifier.tryParse(dr.leeg);
            Item leeg = lid == null ? null : BuiltInRegistries.ITEM.getOptional(lid).orElse(null);
            if (leeg != null) {
                if (GsInventaris.vak(p, vak).isEmpty()) {
                    GsInventaris.zet(p, vak, new ItemStack(leeg));   // (the next dose stays where the potion was)
                } else {
                    GsInventaris.voegToe(p, new ItemStack(leeg));
                }
            }
        }
        dr.effect.accept(p);
        d.vuil = true;
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.drink", op.getHoverName()));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.6f, 1.0f);
    }
}
