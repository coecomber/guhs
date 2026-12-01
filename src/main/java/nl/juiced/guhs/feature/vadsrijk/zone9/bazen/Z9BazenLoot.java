package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.bazen.BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.loot.Z9Loot;

/**
 * The loot of De Grote Boze Wolf: the same shape as the zone-7/8 field bosses (the economie table when there is one, a sure Episch+ piece
 * for your class from the zone pool, the named rolls, Gouden Veren; the first kill: a named Legendary + the trophy). Everything from a
 * chest is gebonden except the trophy and the hanky (slice spullen's deco, when it is there). Table {@link #TABEL} = the zone's open gear
 * (the list other code and the wiki read). Effects: {@link Z9BazenEffecten}.
 */
public final class Z9BazenLoot {
    public static final String TABEL = "z9bazen:wolf";
    /** The deco of slice spullen (Zakdoek Maat Wolf), given when it is registered. */
    private static final String ZAKDOEK = "vr_z9_sier_zakdoek";

    private Z9BazenLoot() {
    }

    public record Benoemd(String type, DeferredItem<Item> item, Zeldzaamheid zeldzaamheid, double kans) {
    }

    private static DeferredItem<Item> wapen(String id, String type) {
        return Z9BazenRegistry.ITEMS.registerItem(id, p -> new BazenLoot.BaasItem(p, type), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    public static final DeferredItem<Item> BREINAALD = wapen("vr_z9_baas_breinaald", "z9baas_breinaald");
    public static final DeferredItem<Item> NIESBOOG = wapen("vr_z9_baas_niesboog", "z9baas_niesboog");
    public static final DeferredItem<Item> KLUWENSTAF = wapen("vr_z9_baas_kluwenstaf", "z9baas_kluwenstaf");
    public static final DeferredItem<Item> SLAAPMUTS = Z9BazenRegistry.ITEMS.registerItem("vr_z9_baas_slaapmuts", p -> new BazenLoot.BaasItem(p, "z9baas_slaapmuts"),
            () -> KernRegistry.harnasEigenschappen(Slot.HOOFD, "vr_z9_baas_slaapmuts"));
    public static final DeferredItem<Item> SJAAL = Z9BazenRegistry.ITEMS.registerItem("vr_z9_baas_sjaal", p -> new BazenLoot.BaasItem(p, "z9baas_sjaal"),
            () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> TROFEE = Z9BazenRegistry.ITEMS.registerItem("vr_z9_baas_trofee_wolf", BazenLoot.Trofee::new, () -> new Item.Properties().stacksTo(16));

    public static final List<Benoemd> BENOEMD = List.of(
            new Benoemd("z9baas_breinaald", BREINAALD, Zeldzaamheid.LEGENDARISCH, 0.10),
            new Benoemd("z9baas_niesboog", NIESBOOG, Zeldzaamheid.LEGENDARISCH, 0.10),
            new Benoemd("z9baas_kluwenstaf", KLUWENSTAF, Zeldzaamheid.LEGENDARISCH, 0.10),
            new Benoemd("z9baas_slaapmuts", SLAAPMUTS, Zeldzaamheid.LEGENDARISCH, 0.08),
            new Benoemd("z9baas_sjaal", SJAAL, Zeldzaamheid.GUHDDELIJK, 0.02));

    /** The base types of the named items: a step above zone 8's field bosses (11.2 + 2.22), and the table. */
    public static void typen() {
        BasisTypes.registreer(BasisType.wapen("z9baas_breinaald", "guhs:vr_z9_baas_breinaald", "zwaard", Klassen.RIDDER, Element.ROZE,
                11.7, 2.33, Stats.van(Stat.KRACHT, 18, Stat.VERDEDIGING, 16), Stats.van(Stat.KRACHT, 1.23), 1));
        BasisTypes.registreer(BasisType.wapen("z9baas_niesboog", "guhs:vr_z9_baas_niesboog", "boog", Klassen.JAGER, Element.NATUUR,
                11.4, 2.3, Stats.van(Stat.BEHENDIGHEID, 17, Stat.KRITIEK, 5), Stats.van(Stat.BEHENDIGHEID, 1.23), 1));
        BasisTypes.registreer(BasisType.wapen("z9baas_kluwenstaf", "guhs:vr_z9_baas_kluwenstaf", "staf", Klassen.MAGIER, Element.ROZE,
                11.4, 2.3, Stats.van(Stat.WIJSHEID, 18, Stat.HEALKRACHT, 14), Stats.van(Stat.WIJSHEID, 1.23), 1));
        BasisTypes.registreer(new BasisType("z9baas_slaapmuts", "guhs:vr_z9_baas_slaapmuts", Slot.HOOFD, "harnas", null, Element.GEEN, 0, 0,
                Stats.van(Stat.VERDEDIGING, 27, Stat.VADS, 110, Stat.WIJSHEID, 9), Stats.van(Stat.VERDEDIGING, 3.15, Stat.VADS, 10.9), 1));
        BasisTypes.registreer(BasisType.sieraad("z9baas_sjaal", "guhs:vr_z9_baas_sjaal", Slot.CAPE,
                Stats.van(Stat.VADS, 149, Stat.ELEMENTWEERSTAND, 12, Stat.HEALKRACHT, 11), Stats.van(Stat.VADS, 7.3), 1));
        List<LootTabel.Regel> l = new ArrayList<>();
        for (String s : Z9Loot.STUKKEN.keySet()) {
            l.add(new LootTabel.Regel(s, 2));
        }
        LootTabellen.registreer(TABEL, new LootTabel(l, 1, 1.0, 4.0, 1200, 2000));
    }

    public static ItemStack maak(Benoemd b, int level, RandomSource r) {
        BasisType t = BasisTypes.van(b.type());
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, level, b.zeldzaamheid(), r).metGebonden(true));
    }

    /** De zakdoek Maat Wolf (deco), or empty while slice spullen is not here. */
    static ItemStack zakdoek() {
        return BuiltInRegistries.ITEM.getOptional(Guhs.id(ZAKDOEK)).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /** One player's chest. */
    public static LootTabel.Resultaat kist(ServerPlayer p, int level, boolean eerste, RandomSource r) {
        List<ItemStack> l = new ArrayList<>();
        long munten = 1250 + r.nextInt(800);
        for (String id : List.of("economie:z9_baas_wolf", "economie:zone9", "economie:zone8", "economie:zone7", "economie:zone6")) {
            LootTabel t = LootTabellen.van(id);
            if (t != null) {
                LootTabel.Resultaat basis = t.rol(level, r);
                l.addAll(basis.items());
                munten += basis.munten();
                break;
            }
        }
        Zeldzaamheid z = Zeldzaamheid.rol(r, 4.0);
        BasisType zeker = ZonePools.stuk(9, Spelers.data(p).klasse, r);
        if (zeker != null) {
            l.add(Rollen.stack(Rollen.rol(zeker, level, z.ordinal() < Zeldzaamheid.EPISCH.ordinal() ? Zeldzaamheid.EPISCH : z, r)));
        }
        boolean een = false;
        List<Benoemd> legendarisch = new ArrayList<>();
        for (Benoemd b : BENOEMD) {
            if (b.zeldzaamheid() == Zeldzaamheid.LEGENDARISCH) {
                legendarisch.add(b);
            }
            if (r.nextDouble() < b.kans()) {
                l.add(maak(b, level, r));
                een |= b.zeldzaamheid() == Zeldzaamheid.LEGENDARISCH;
                if (b.zeldzaamheid() == Zeldzaamheid.GUHDDELIJK && p.level() instanceof ServerLevel sl) {
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.z9bazen.loot.guhddelijk", p.getDisplayName(),
                            Component.translatable("item.guhs." + b.item().getId().getPath())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
        }
        if (eerste) {
            if (!een) {   // (a weapon for your own class when there is one)
                List<Benoemd> eigen = legendarisch.stream().filter(b -> {
                    BasisType t = BasisTypes.van(b.type());
                    return t != null && (t.klasse() == null || t.klasse().equals(Spelers.data(p).klasse));
                }).toList();
                List<Benoemd> uit = eigen.isEmpty() ? legendarisch : eigen;
                l.add(maak(uit.get(r.nextInt(uit.size())), level, r));
            }
            p.sendSystemMessage(Component.translatable("vadsrijk.bazen.kist.eerste").withStyle(ChatFormatting.GOLD));
        }
        if (eerste || r.nextDouble() < 0.25) {
            l.add(new ItemStack(TROFEE.get()));
        }
        if (eerste || r.nextDouble() < 0.2) {
            l.add(zakdoek());
        }
        GoudenVeren.geef(p, eerste ? 2 : r.nextDouble() < 0.25 ? 1 : 0);
        List<ItemStack> uit = new ArrayList<>();
        for (ItemStack s : l) {
            Uitrusting u = Rollen.van(s);
            if (u != null && !u.gebonden()) {
                s.set(KernRegistry.UITRUSTING.get(), u.metGebonden(true));
            }
            if (!s.isEmpty()) {
                uit.add(s);
            }
        }
        return new LootTabel.Resultaat(uit, munten);
    }
}
