package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import nl.juiced.guhs.feature.vadsrijk.bazen.BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * Zone 11 raid: raid-tier loot (lv 99; SPELEN11 5.5), like zones 6-10: EVERY clear gives a chest per player, own loot, no rolling.
 * <ul>
 *   <li><b>Raidset Welgenoeg</b> (Legendarisch, 4 pieces, soft velvet and knitted wool with a filled little bowl as emblem): 2 pieces "+27
 *       Verdediging en +270 Vads", 4 pieces "Schade tegen bazen +10%". A piece in every clear chest (the ones you miss first), and 30 % in
 *       Camembert's and Mascarpone's.</li>
 *   <li>Title <b>Deurenopener</b> ({@code vr_deurenopener}, first clear).</li>
 *   <li>Rare cosmetics (5 % per clear, never the first): the hat <b>Grijphaakje</b> (a hook with a flower in it) and the trail <b>Sokjes</b>,
 *       kept as flags {@code zone11raid:grijphaakje} / {@code zone11raid:sokjes} (the Kledingkast lists them: a request in NOTITIES_Z11_RAID).</li>
 * </ul>
 * No Keizersring here (the four rings opened the walls; this raid is not one of Vahoegje's growth steps either).
 */
public final class Z11RaidLoot {
    public static final int LEVEL = 99;
    public static final List<String> STUKKEN = List.of("welgenoeg_helm", "welgenoeg_jas", "welgenoeg_broek", "welgenoeg_sloffen");
    public static final List<Slot> SLOTS = List.of(Slot.HOOFD, Slot.BORST, Slot.BENEN, Slot.VOETEN);
    public static final String UITERLIJK = "vr_zone11_raid_welgenoeg";
    public static final String TITEL = "vr_deurenopener";
    public static final double KANS_SIER = 0.05, BAAS_FACTOR = 1.10;
    public static final List<String> SIER = List.of("grijphaakje", "sokjes");

    private Z11RaidLoot() {
    }

    public static final List<DeferredItem<Item>> SET_ITEMS = new ArrayList<>();

    static {
        for (int i = 0; i < STUKKEN.size(); i++) {
            Slot s = SLOTS.get(i);
            String id = STUKKEN.get(i);
            SET_ITEMS.add(Z11RaidRegistry.ITEMS.registerItem("vr_zone11_raid_" + id, p -> new BazenLoot.BaasItem(p, "zone11_raid_" + id),
                    () -> KernRegistry.harnasEigenschappen(s, UITERLIJK)));
        }
    }

    static void typen() {
        Object[][] set = {
                {Stat.VERDEDIGING, 39, Stat.VADS, 244, Stat.WIJSHEID, 17, Stat.KRACHT, 17},
                {Stat.VERDEDIGING, 58, Stat.VADS, 370, Stat.ELEMENTWEERSTAND, 17},
                {Stat.VERDEDIGING, 47, Stat.VADS, 306, Stat.BEHENDIGHEID, 17},
                {Stat.VERDEDIGING, 32, Stat.VADS, 209, Stat.LOOPSNELHEID, 7}};
        for (int i = 0; i < STUKKEN.size(); i++) {
            Object[] s = set[i];
            Stats basis = Stats.van(s), groei = Stats.van((Stat) s[0], ((Number) s[1]).doubleValue() * 0.1, (Stat) s[2], ((Number) s[3]).doubleValue() * 0.08);
            BasisTypes.registreer(new BasisType("zone11_raid_" + STUKKEN.get(i), "guhs:vr_zone11_raid_" + STUKKEN.get(i), SLOTS.get(i), "harnas", null,
                    Element.GEEN, 0, 0, basis, groei, 1));
        }
    }

    // ---- the set ---------------------------------------------------------------------------------------------------------

    public static int stukken(LivingEntity e) {
        if (!(e instanceof Player p)) {
            return 0;
        }
        int n = 0;
        for (EquipmentSlot es : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Uitrusting u = Rollen.van(p.getItemBySlot(es));
            if (u != null && !u.verpluisd() && u.type().startsWith("zone11_raid_welgenoeg")) {
                n++;
            }
        }
        return Math.min(4, n);
    }

    public static Stats stats(Player p) {
        Stats s = new Stats();
        if (stukken(p) >= 2) {
            s.plus(Stat.VERDEDIGING, 27);
            s.plus(Stat.VADS, 270);
        }
        return s;
    }

    // ---- chests -----------------------------------------------------------------------------------------------------------

    public static ItemStack setStuk(int i, RandomSource r) {
        BasisType t = BasisTypes.van("zone11_raid_" + STUKKEN.get(i));
        return t == null ? ItemStack.EMPTY : Rollen.stack(Rollen.rol(t, LEVEL, Zeldzaamheid.LEGENDARISCH, r).metGebonden(true));
    }

    static int ontbrekend(ServerPlayer p, RandomSource r) {
        List<Integer> mist = new ArrayList<>();
        for (int i = 0; i < STUKKEN.size(); i++) {
            String type = "zone11_raid_" + STUKKEN.get(i);
            boolean heeft = false;
            for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
                Uitrusting u = Rollen.van(s);
                heeft |= u != null && u.type().equals(type);
            }
            for (EquipmentSlot es : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                Uitrusting u = Rollen.van(p.getItemBySlot(es));
                heeft |= u != null && u.type().equals(type);
            }
            if (!heeft) {
                mist.add(i);
            }
        }
        return mist.isEmpty() ? r.nextInt(STUKKEN.size()) : mist.get(r.nextInt(mist.size()));
    }

    /** Camembert and Mascarpone: coins + 30 % a set piece. */
    public static LootTabel.Resultaat baasKist(String baas, ServerPlayer p, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        if (r.nextDouble() < 0.3) {
            items.add(setStuk(ontbrekend(p, r), r));
        }
        return new LootTabel.Resultaat(items, 1350 + r.nextInt(650));
    }

    /** The clear chest (every clear): a set piece; the rare cosmetics from the second clear on. */
    public static LootTabel.Resultaat clearKist(ServerPlayer p, @Nullable Z11Raid.Groep g, RandomSource r) {
        List<ItemStack> items = new ArrayList<>();
        CompoundTag extra = Spelers.data(p).extra(Z11Ids.RAID_DATA);
        boolean eerste = !extra.getBooleanOr("clear", false);
        items.add(setStuk(ontbrekend(p, r), r));
        if (!eerste) {
            for (String sier : SIER) {
                if (r.nextDouble() < KANS_SIER && Spelers.data(p).gezien.add("zone11raid:" + sier) && p.level() instanceof ServerLevel sl) {
                    sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.zone11raid.loot." + sier, p.getDisplayName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE), false);
                }
            }
        }
        extra.putBoolean("clear", true);
        extra.putInt("clears", extra.getIntOr("clears", 0) + 1);
        List<ItemStack> uit = new ArrayList<>();
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                uit.add(s);
            }
        }
        return new LootTabel.Resultaat(uit, 4800 + r.nextInt(1600));
    }

    static void titels(ServerPlayer p, @Nullable Z11Raid.Groep g) {
        try {
            Cosmetica.geefTitel(p, TITEL);
        } catch (RuntimeException e) {
            // (the titles feature failed: the chest stands)
        }
    }

    public static boolean heeftTitel(ServerPlayer p) {
        return Cosmetica.heeftTitel(p, TITEL);
    }
}
