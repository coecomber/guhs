package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape combat: everything the fight keeps per player, its own attachment {@code guhs:gs_gevecht} (kern's GsSpelerData is not
 * touched). Saved: the 11 equipment slots, the chosen style, auto retaliate, special attack energy, prayer points and the quick
 * prayers, the stat boosts, the autocast spell, unlocked prayer books. Not saved (live, per game tick): the input buffer, active
 * prayers and when each one was switched on (flicking), the drain counter, the timers for eating / drinking / restoring.
 */
public final class GsGevechtData implements ValueIOSerializable {
    private static final Codec<List<ItemStack>> STAPELS = ItemStack.OPTIONAL_CODEC.listOf();

    /** One input from the interface, worked off in phase 1 of the next game tick (MECHANIEK 1.2). */
    public record Invoer(String soort, int a, int b) {
    }

    // ---- saved ----------------------------------------------------------------------------------------------------------------
    public final List<ItemStack> uitrusting = new ArrayList<>();
    public int stijl;
    public boolean terugslaan = true;
    /** Special attack energy in tenths of a percent (0..1000). */
    public int spec = 1000;
    /** Prayer points now (-1 = full: the Gebed level). */
    public int gebedPunten = -1;
    /** The quick prayers (bit = index in {@link GsGebeden.Gebed}). */
    public long snelGebeden;
    /** Boost per skill: current level minus base level (+ boosted, - drained). */
    public final int[] boost = new int[GsSkill.AANTAL];
    /** The autocast spell id ("" = none). */
    public String autocast = "";
    public boolean boekSchutter, boekHertog;

    // ---- live -----------------------------------------------------------------------------------------------------------------
    public final List<Invoer> invoer = new ArrayList<>();
    /** Active prayers (bit = index). */
    public long actief;
    /** The game tick each prayer was last switched on (no drain on that tick: OSRS flicking). */
    public final long[] aanSinds = new long[64];
    public int gebedTeller;
    public int herstelTeller, lpTeller, specTeller;
    public long eetKlaar, comboKlaar, drinkKlaar, begraafKlaar;
    /** "In combat" until this tick (MECHANIEK 1.3). */
    public long gevechtTot;
    /** The entity id of the monster that fought this player last (single combat), -1 = none. */
    public int laatsteVijand = -1;
    /** The special attack bar is switched on (the next attack is the special). */
    public boolean specAan;
    /** Aggression tolerance (MECHANIEK 6.2): the anchor tile and since when. */
    @Nullable
    public BlockPos tolAnker;
    public long tolSinds;
    /** Something the client shows changed: send a new state at the end of the tick. */
    public boolean vuil = true;
    /** For the flick help: the last tick a prayer was switched. */
    public long laatsteWissel = -100;
    /** The spell chosen with a click in the spell book (to cast on the next monster clicked), "" = none. */
    public String gekozenSpreuk = "";

    public GsGevechtData() {
        for (int i = 0; i < GsVak.AANTAL; i++) {
            uitrusting.add(ItemStack.EMPTY);
        }
    }

    public static GsGevechtData van(ServerPlayer p) {
        return p.getData(GsGevechtFeature.DATA.get());
    }

    public ItemStack vak(GsVak v) {
        return uitrusting.get(v.ordinal());
    }

    public void zet(GsVak v, ItemStack st) {
        uitrusting.set(v.ordinal(), st == null ? ItemStack.EMPTY : st);
        vuil = true;
    }

    public boolean gebedAan(int i) {
        return (actief & (1L << i)) != 0;
    }

    @Override
    public void serialize(ValueOutput out) {
        // (golf 3 afronding: the ammo slot holds more than an item's own stack size, e.g. 146 arrows, which the item codec refuses;
        // so the items go in with count 1 and the counts separately)
        List<ItemStack> een = new ArrayList<>();
        int[] aantal = new int[uitrusting.size()];
        for (int i = 0; i < uitrusting.size(); i++) {
            ItemStack st = uitrusting.get(i);
            een.add(st.isEmpty() ? ItemStack.EMPTY : st.copyWithCount(1));
            aantal[i] = st.isEmpty() ? 0 : st.getCount();
        }
        out.store("uitrusting", STAPELS, een);
        out.putIntArray("uitrusting_n", aantal);
        out.putInt("stijl", stijl);
        out.putBoolean("terugslaan", terugslaan);
        out.putInt("spec", spec);
        out.putInt("gebed", gebedPunten);
        out.putLong("snel", snelGebeden);
        out.putIntArray("boost", boost.clone());
        out.putString("autocast", autocast);
        out.putBoolean("boek_schutter", boekSchutter);
        out.putBoolean("boek_hertog", boekHertog);
    }

    @Override
    public void deserialize(ValueInput in) {
        List<ItemStack> l = in.read("uitrusting", STAPELS).orElse(List.of());
        int[] aantal = in.getIntArray("uitrusting_n").orElse(new int[0]);
        for (int i = 0; i < GsVak.AANTAL; i++) {
            ItemStack st = i < l.size() ? l.get(i) : ItemStack.EMPTY;
            if (!st.isEmpty() && i < aantal.length && aantal[i] > 0) {
                st = st.copyWithCount(aantal[i]);
            }
            uitrusting.set(i, st);
        }
        stijl = in.getIntOr("stijl", 0);
        terugslaan = in.getBooleanOr("terugslaan", true);
        spec = in.getIntOr("spec", 1000);
        gebedPunten = in.getIntOr("gebed", -1);
        snelGebeden = in.getLongOr("snel", 0L);
        int[] b = in.getIntArray("boost").orElse(new int[0]);
        for (int i = 0; i < boost.length; i++) {
            boost[i] = i < b.length ? b[i] : 0;
        }
        autocast = in.getStringOr("autocast", "");
        boekSchutter = in.getBooleanOr("boek_schutter", false);
        boekHertog = in.getBooleanOr("boek_hertog", false);
        vuil = true;
    }
}
