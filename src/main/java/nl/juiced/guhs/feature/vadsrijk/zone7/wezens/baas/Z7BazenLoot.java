package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;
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
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.GoudenVeren;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;

/**
 * Zone-7 boss loot (lv 66-69). A chest = the economie boss table (when there is one), one sure Raderwacht piece (Episch or better), the
 * named rolls, Gouden Veren (2 on the first kill, then 25 % for 1). The first kill per player guarantees a named Legendary + the
 * trophy. Everything from a chest is gebonden except the trophies.
 * <ul>
 *   <li>De Ontspoorde Stoomwals: Walsknots (Ridder knots), Stoomwalslaarzen (voeten), Fluitketeltje (oorbel, Guhddelijk 2 %).</li>
 *   <li>De Vonkenkoningin: Vonkenkroon (hoofd), Bliksemboog (Jager boog), Spoelscepter (Magier staf).</li>
 * </ul>
 * Also the <b>Centralewacht</b> set for the kerker slice: {@code LootTabellen.van("z7wezens:centralewacht")} or {@link #centraleStuk}.
 * The effects are in {@link Z7BazenEffecten}.
 */
public final class Z7BazenLoot {
    private Z7BazenLoot() {
    }

    public record Benoemd(String type, DeferredItem<Item> item, Zeldzaamheid zeldzaamheid, String baas, double kans) {
    }

    private static DeferredItem<Item> wapen(String id) {
        return Z7WezensRegistry.ITEMS.registerItem("vr_z7_baas_" + id, p -> new BazenLoot.BaasItem(p, "z7baas_" + id), () -> new Item.Properties().stacksTo(1)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
    }

    private static DeferredItem<Item> harnas(String id, Slot slot) {
        return Z7WezensRegistry.ITEMS.registerItem("vr_z7_baas_" + id, p -> new BazenLoot.BaasItem(p, "z7baas_" + id), () -> KernRegistry.harnasEigenschappen(slot, null));
    }

    private static DeferredItem<Item> sieraad(String id) {
        return Z7WezensRegistry.ITEMS.registerItem("vr_z7_baas_" + id, p -> new BazenLoot.BaasItem(p, "z7baas_" + id), () -> new Item.Properties().stacksTo(1));
    }

    public static final DeferredItem<Item> WALSKNOTS = wapen("walsknots");
    public static final DeferredItem<Item> STOOMWALSLAARZEN = harnas("stoomwalslaarzen", Slot.VOETEN);
    public static final DeferredItem<Item> FLUITKETELTJE = sieraad("fluitketeltje");
    public static final DeferredItem<Item> VONKENKROON = harnas("vonkenkroon", Slot.HOOFD);
    public static final DeferredItem<Item> BLIKSEMBOOG = wapen("bliksemboog");
    public static final DeferredItem<Item> SPOELSCEPTER = wapen("spoelscepter");

    public static final List<String> BAZEN = List.of("stoomwals", "vonkenkoningin");
    public static final List<DeferredItem<Item>> TROFEEEN = BAZEN.stream()
            .map(b -> Z7WezensRegistry.ITEMS.<Item>registerItem("vr_z7_baas_trofee_" + b, p -> new BazenLoot.Trofee(p), () -> new Item.Properties().stacksTo(16)))
            .toList();

    public static final List<Benoemd> BENOEMD = List.of(
            new Benoemd("z7baas_walsknots", WALSKNOTS, Zeldzaamheid.LEGENDARISCH, "stoomwals", 0.12),
            new Benoemd("z7baas_stoomwalslaarzen", STOOMWALSLAARZEN, Zeldzaamheid.LEGENDARISCH, "stoomwals", 0.10),
            new Benoemd("z7baas_fluitketeltje", FLUITKETELTJE, Zeldzaamheid.GUHDDELIJK, "stoomwals", 0.02),
            new Benoemd("z7baas_vonkenkroon", VONKENKROON, Zeldzaamheid.LEGENDARISCH, "vonkenkoningin", 0.10),
            new Benoemd("z7baas_bliksemboog", BLIKSEMBOOG, Zeldzaamheid.LEGENDARISCH, "vonkenkoningin", 0.12),
            new Benoemd("z7baas_spoelscepter", SPOELSCEPTER, Zeldzaamheid.LEGENDARISCH, "vonkenkoningin", 0.12));

    /** Base types: the two boss sets and the named items. */
    public static void typen() {
        // Raderwacht (field bosses): brass plates with little turning gears
        Z7Loot.stuk("raderwachtwanten", 0, 0, Stat.VERDEDIGING, 17, Stat.KRACHT, 9, Stat.BEHENDIGHEID, 9);
        Z7Loot.stuk("raderwachtcape", 0, 0, Stat.VADS, 86, Stat.ELEMENTWEERSTAND, 8, Stat.WIJSHEID, 6);
        Z7Loot.stuk("raderwachtarmband", 0, 0, Stat.AANVALSSNELHEID, 6, Stat.KRITIEK, 3, Stat.BAZENSCHADE, 2);
        Z7Loot.stuk("raderwachtlaarzen", 24, 73, Stat.LOOPSNELHEID, 7, Stat.KRACHT, 7, Stat.WIJSHEID, 7);
        // Centralewacht (the dungeon, for the kerker slice): riveted copper with pink glowing tubes
        Z7Loot.stuk("centralehelm", 28, 80, Stat.WIJSHEID, 9, Stat.KRACHT, 9, Stat.KRITIEK, 3);
        Z7Loot.stuk("centraleharnas", 44, 130, Stat.VERDEDIGING, 11, Stat.ELEMENTSCHADE, 6);
        Z7Loot.stuk("centralebroek", 38, 110, Stat.BEHENDIGHEID, 10, Stat.WIJSHEID, 10);
        Z7Loot.stuk("centralelaarzen", 23, 71, Stat.LOOPSNELHEID, 6, Stat.COOLDOWNREDUCTIE, 3);
        Z7Loot.stuk("centralehandschoenen", 0, 0, Stat.KRITIEKSCHADE, 13, Stat.VERDEDIGING, 11);
        Z7Loot.stuk("centralecape", 0, 0, Stat.VADS, 82, Stat.COOLDOWNREDUCTIE, 3, Stat.HEALKRACHT, 7);
        List<LootTabel.Regel> c = new ArrayList<>();
        for (String s : Z7Loot.CENTRALEWACHT) {
            c.add(new LootTabel.Regel(s, 3));
        }
        LootTabellen.registreer("z7wezens:centralewacht", new LootTabel(c, 1, 1.0, 4.0, 0, 0));
        // the named items: a step above zone 6's
        BasisTypes.registreer(BasisType.wapen("z7baas_walsknots", "guhs:vr_z7_baas_walsknots", "knots", Klassen.RIDDER, Element.VUUR,
                10.3, 2.05, Stats.van(Stat.KRACHT, 15, Stat.KRITIEKSCHADE, 13), Stats.van(Stat.KRACHT, 1.08), 1));
        BasisTypes.registreer(new BasisType("z7baas_stoomwalslaarzen", "guhs:vr_z7_baas_stoomwalslaarzen", Slot.VOETEN, "harnas", null, Element.VUUR, 0, 0,
                Stats.van(Stat.VERDEDIGING, 24, Stat.VADS, 97, Stat.LOOPSNELHEID, 8), Stats.van(Stat.VERDEDIGING, 2.8, Stat.VADS, 9.7), 1));
        BasisTypes.registreer(BasisType.sieraad("z7baas_fluitketeltje", "guhs:vr_z7_baas_fluitketeltje", Slot.OORBEL,
                Stats.van(Stat.VADS, 130, Stat.ELEMENTWEERSTAND, 11, Stat.HEALKRACHT, 11), Stats.van(Stat.VADS, 6.5), 1));
        BasisTypes.registreer(new BasisType("z7baas_vonkenkroon", "guhs:vr_z7_baas_vonkenkroon", Slot.HOOFD, "harnas", null, Element.ROZE, 0, 0,
                Stats.van(Stat.VERDEDIGING, 22, Stat.WIJSHEID, 11, Stat.KRACHT, 11), Stats.van(Stat.VERDEDIGING, 2.6, Stat.WIJSHEID, 0.55), 1));
        BasisTypes.registreer(BasisType.wapen("z7baas_bliksemboog", "guhs:vr_z7_baas_bliksemboog", "boog", Klassen.JAGER, Element.ROZE,
                10.1, 2.03, Stats.van(Stat.BEHENDIGHEID, 14, Stat.KRITIEK, 5), Stats.van(Stat.BEHENDIGHEID, 1.08), 1));
        BasisTypes.registreer(BasisType.wapen("z7baas_spoelscepter", "guhs:vr_z7_baas_spoelscepter", "staf", Klassen.MAGIER, Element.ROZE,
                10.1, 2.03, Stats.van(Stat.WIJSHEID, 15, Stat.ELEMENTSCHADE, 11), Stats.van(Stat.WIJSHEID, 1.08), 1));
    }

    public static ItemStack maak(Benoemd b, int level, RandomSource r) {
        BasisType t = BasisTypes.van(b.type());
        if (t == null) {
            return ItemStack.EMPTY;
        }
        return Rollen.stack(Rollen.rol(t, level, b.zeldzaamheid(), r).metGebonden(true));
    }

    public static ItemStack trofee(String baas) {
        int i = BAZEN.indexOf(baas);
        return i < 0 ? ItemStack.EMPTY : new ItemStack(TROFEEEN.get(i).get());
    }

    @Nullable
    static LootTabel tabel(String baas) {
        for (String id : List.of("economie:z7_baas_" + baas, "economie:zone7", "economie:zone6", "economie:zone5")) {
            LootTabel t = LootTabellen.van(id);
            if (t != null) {
                return t;
            }
        }
        return null;
    }

    private static ItemStack zekerStuk(List<String> pool, int level, RandomSource r) {
        BasisType t = BasisTypes.van(pool.get(r.nextInt(pool.size())));
        if (t == null) {
            return ItemStack.EMPTY;
        }
        Zeldzaamheid z = Zeldzaamheid.rol(r, 4.0);
        if (z.ordinal() < Zeldzaamheid.EPISCH.ordinal()) {
            z = Zeldzaamheid.EPISCH;
        }
        return Rollen.stack(Rollen.rol(t, level, z, r));
    }

    /** For the kerker slice (reflection-friendly): one Centralewacht piece, Episch or better, gebonden. */
    public static ItemStack centraleStuk(int level, RandomSource r) {
        ItemStack s = zekerStuk(Z7Loot.CENTRALEWACHT, level, r);
        Uitrusting u = Rollen.van(s);
        if (u != null) {
            s.set(KernRegistry.UITRUSTING.get(), u.metGebonden(true));
        }
        return s;
    }

    /** One player's chest. */
    public static LootTabel.Resultaat kist(String baas, ServerPlayer p, int level, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        long munten = 1000 + r.nextInt(650);
        LootTabel t = tabel(baas);
        if (t != null) {
            LootTabel.Resultaat basis = t.rol(level, r);
            items.addAll(basis.items());
            munten += basis.munten();
        }
        items.add(zekerStuk(Z7Loot.RADERWACHT, level, r));
        CompoundTag extra = Spelers.data(p).extra("z7wezens");
        String sleutel = "eerste_" + baas;
        boolean eerste = !extra.getBooleanOr(sleutel, false);
        List<Benoemd> legendarisch = new ArrayList<>();
        for (Benoemd b : BENOEMD) {
            if (!b.baas().equals(baas)) {
                continue;
            }
            if (b.zeldzaamheid() == Zeldzaamheid.LEGENDARISCH) {
                legendarisch.add(b);
            }
            if (r.nextDouble() < b.kans()) {
                items.add(maak(b, level, r));
                if (b.zeldzaamheid() == Zeldzaamheid.GUHDDELIJK && p.level() instanceof ServerLevel sl) {
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.z7wezens.loot.guhddelijk", p.getDisplayName(),
                            Component.translatable("item.guhs." + b.item().getId().getPath())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
        }
        if (eerste && !legendarisch.isEmpty()) {
            boolean alEen = items.stream().anyMatch(s -> {
                Uitrusting u = Rollen.van(s);
                return u != null && u.type().startsWith("z7baas_") && u.zeldzaamheid() == Zeldzaamheid.LEGENDARISCH;
            });
            if (!alEen) {
                items.add(maak(legendarisch.get(r.nextInt(legendarisch.size())), level, r));
            }
            p.sendSystemMessage(Component.translatable("vadsrijk.bazen.kist.eerste").withStyle(ChatFormatting.GOLD));
        }
        if (eerste || r.nextDouble() < 0.25) {
            items.add(trofee(baas));
        }
        GoudenVeren.geef(p, eerste ? 2 : r.nextDouble() < 0.25 ? 1 : 0);
        if (eerste) {
            extra.putBoolean(sleutel, true);
        }
        List<ItemStack> uit = new ArrayList<>();
        for (ItemStack s : items) {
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
