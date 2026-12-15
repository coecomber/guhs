package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape combat: the 11 equipment slots of a player ({@link GsGevechtData#uitrusting}) and what every wearable item does. Any
 * slice can register a wearable by its id string ({@link #registreer}); the combat items of this slice do it in
 * {@link GsGevechtItems}. Equipping takes 0 ticks and does not reset the attack timer (MECHANIEK 1.5): the item from the inventory
 * swaps with what was in the slot (a two-handed weapon also takes the shield off, and a shield takes a two-hander off).
 */
public final class GsUitrusting {
    private static final Map<Identifier, GsItemStats> STATS = new HashMap<>();

    private GsUitrusting() {
    }

    /** Registers a wearable (item id string, e.g. "guhs:gs_brons_dolk"). A second call for the same id replaces it. */
    public static void registreer(String itemId, GsItemStats stats) {
        Identifier id = Identifier.tryParse(itemId);
        if (id != null) {
            STATS.put(id, stats);
        }
    }

    @Nullable
    public static GsItemStats stats(ItemStack st) {
        return st.isEmpty() ? null : STATS.get(BuiltInRegistries.ITEM.getKey(st.getItem()));
    }

    @Nullable
    public static GsItemStats stats(Item item) {
        return STATS.get(BuiltInRegistries.ITEM.getKey(item));
    }

    public static boolean draagbaar(ItemStack st) {
        return stats(st) != null;
    }

    // ---- reading --------------------------------------------------------------------------------------------------------------

    /** The sum of one bonus over everything worn. */
    public static int bonus(ServerPlayer p, int i) {
        int som = 0;
        for (ItemStack st : GsGevechtData.van(p).uitrusting) {
            GsItemStats s = stats(st);
            if (s != null) {
                som += s.bonus()[i];
            }
        }
        return som;
    }

    /** All 14 bonuses summed. */
    public static int[] bonussen(ServerPlayer p) {
        int[] uit = new int[GsItemStats.AANTAL];
        for (ItemStack st : GsGevechtData.van(p).uitrusting) {
            GsItemStats s = stats(st);
            if (s != null) {
                for (int i = 0; i < uit.length; i++) {
                    uit[i] += s.bonus()[i];
                }
            }
        }
        return uit;
    }

    public static ItemStack wapenStapel(ServerPlayer p) {
        return GsGevechtData.van(p).vak(GsVak.WAPEN);
    }

    /** The kind of weapon in the hand (bare paws: ONBEWAPEND). */
    public static GsWapenSoort wapen(ServerPlayer p) {
        GsItemStats s = stats(wapenStapel(p));
        return s == null || s.wapen() == null ? GsWapenSoort.ONBEWAPEND : s.wapen();
    }

    /** The chosen style of the weapon in the hand. */
    public static GsWapenSoort.Stijl stijl(ServerPlayer p) {
        return wapen(p).stijl(GsGevechtData.van(p).stijl);
    }

    // ---- equip / unequip (phase 1 inputs) -------------------------------------------------------------------------------------

    /** "Hanteren" / "Dragen" the item in inventory slot {@code vak}. */
    static void trekAan(ServerPlayer p, int vak) {
        ItemStack st = GsInventaris.vak(p, vak);
        GsItemStats s = stats(st);
        if (s == null) {
            return;
        }
        for (Map.Entry<GsSkill, Integer> e : s.eisen().entrySet()) {
            if (GsSkills.level(p, e.getKey()) < e.getValue()) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.eis", e.getValue(), e.getKey().naam()));
                return;
            }
        }
        GsGevechtData d = GsGevechtData.van(p);
        GsVak v = s.vak();
        // what has to come off: the slot itself, and the shield for a two-hander / a two-hander for a shield
        ItemStack oud = d.vak(v);
        ItemStack ookUit = ItemStack.EMPTY;
        GsVak ookVak = null;
        if (v == GsVak.WAPEN && s.tweehandig() && !d.vak(GsVak.SCHILD).isEmpty()) {
            ookVak = GsVak.SCHILD;
        } else if (v == GsVak.SCHILD) {
            GsItemStats w = stats(d.vak(GsVak.WAPEN));
            if (w != null && w.tweehandig()) {
                ookVak = GsVak.WAPEN;
            }
        }
        if (ookVak != null) {
            ookUit = d.vak(ookVak);
        }
        boolean stapel = v == GsVak.MUNITIE && GsInventaris.stapelbaar(st);
        ItemStack aan = GsInventaris.neemUit(p, vak, stapel ? Integer.MAX_VALUE : 1);
        if (aan.isEmpty()) {
            return;
        }
        if (stapel && !oud.isEmpty() && ItemStack.isSameItemSameComponents(oud, aan)) {
            aan.grow(oud.getCount());
            oud = ItemStack.EMPTY;
        }
        // the old one takes the freed slot; the extra piece needs one more free slot
        if (!ookUit.isEmpty() && !oud.isEmpty() && GsInventaris.vrijeVakken(p) < 1) {
            GsInventaris.voegToe(p, aan);   // (back: no room)
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.geen_ruimte");
            return;
        }
        d.zet(v, aan);
        if (!oud.isEmpty()) {
            if (GsInventaris.vak(p, vak).isEmpty()) {
                GsInventaris.zet(p, vak, oud);   // (the old piece takes the slot of the new one, as in the genre)
            } else {
                GsInventaris.voegToe(p, oud);
            }
        }
        if (ookVak != null && !ookUit.isEmpty()) {
            d.zet(ookVak, ItemStack.EMPTY);
            GsInventaris.voegToe(p, ookUit);
        }
        if (v == GsVak.WAPEN) {
            d.specAan = false;
            d.stijl = Math.min(d.stijl, wapen(p).stijlen.size() - 1);
            if (!wapen(p).equals(GsWapenSoort.STAF)) {
                d.autocast = "";
            }
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), v == GsVak.WAPEN ? SoundEvents.ARMOR_EQUIP_IRON.value() : SoundEvents.ARMOR_EQUIP_CHAIN.value(),
                SoundSource.PLAYERS, 0.5f, 1.1f);
        d.vuil = true;
    }

    /** "Uittrekken": the item in this equipment slot back into the inventory (if there is room). */
    static void trekUit(ServerPlayer p, int vakIndex) {
        GsVak v = GsVak.van(vakIndex);
        if (v == null) {
            return;
        }
        GsGevechtData d = GsGevechtData.van(p);
        ItemStack st = d.vak(v);
        if (st.isEmpty()) {
            return;
        }
        if (!GsInventaris.pastErin(p, st)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return;
        }
        d.zet(v, ItemStack.EMPTY);
        GsInventaris.voegToe(p, st);
        if (v == GsVak.WAPEN) {
            d.specAan = false;
            d.stijl = Math.min(d.stijl, GsWapenSoort.ONBEWAPEND.stijlen.size() - 1);
            d.autocast = "";
        }
        d.vuil = true;
    }

    /** Takes {@code n} ammunition from the ammunition slot (or the thrown weapon itself); false if there is none. */
    public static boolean gebruikMunitie(ServerPlayer p, GsVak v, int n) {
        GsGevechtData d = GsGevechtData.van(p);
        ItemStack st = d.vak(v);
        if (st.getCount() < n) {
            return false;
        }
        st.shrink(n);
        if (st.isEmpty()) {
            d.zet(v, ItemStack.EMPTY);
        }
        d.vuil = true;
        return true;
    }
}
