package nl.juiced.guhs.feature.guhscape.inv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Guhscape: the actions on an inventory item (both sides use this list: the client builds the right-click menu from it, the
 * server only accepts an action that is in it). The FIRST action is the default (left click).
 */
public enum GsItemActie {
    EET("eet"),
    DRINK("drink"),
    HANTEER("hanteer"),
    DRAAG("draag"),
    ZETTEN("zetten"),   // (golf 3 skills-bos: lay a trap)
    BEGRAAF("begraaf"),
    SCHOONMAKEN("schoonmaken"),   // (golf 3, skills-dorp: a dirty herb)
    GEBRUIK("gebruik"),
    LAAT_VALLEN("laat_vallen"),
    ONDERZOEK("onderzoek");

    public final String id;

    GsItemActie(String id) {
        this.id = id;
    }

    public Component naam() {
        return Component.translatable("guhscape.actie." + id);
    }

    public static GsItemActie van(String id) {
        for (GsItemActie a : values()) {
            if (a.id.equals(id)) {
                return a;
            }
        }
        return null;
    }

    /** The menu of an item, default action first. */
    public static List<GsItemActie> voor(ItemStack st) {
        List<GsItemActie> l = new ArrayList<>();
        if (st.isEmpty()) {
            return l;
        }
        if (eetbaar(st) || nl.juiced.guhs.feature.guhscape.gevecht.GsEten.isEten(st)) {
            l.add(EET);
        }
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtItems.acties(st, l);   // (gevecht: Drinken / Hanteren / Dragen)
        if (nl.juiced.guhs.feature.guhscape.skill.bos.GsJagen.ValSoort.van(st.getItem()) != null) {
            l.add(ZETTEN);   // (golf 3 skills-bos)
        }
        if (st.is(Items.BONE) || nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtItems.isBot(st)) {
            l.add(BEGRAAF);
        }
        if (nl.juiced.guhs.feature.guhscape.skill.dorp.Kruidenkunde.isVuilKruid(st)) {
            l.add(SCHOONMAKEN);   // (golf 3, skills-dorp)
        }
        l.add(GEBRUIK);
        l.add(LAAT_VALLEN);
        l.add(ONDERZOEK);
        return l;
    }

    /** Food that is not raw (raw meat and fish are cooked first, as it should be). */
    public static boolean eetbaar(ItemStack st) {
        String pad = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
        return st.has(DataComponents.FOOD) && !pad.startsWith("raw_") && !pad.contains("rauw");
    }
}
