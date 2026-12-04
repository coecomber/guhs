package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.kern.KernRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;

/**
 * The chests of De Diepe Mijn (everything gebonden), like the zone-8 dungeon's:
 * <ul>
 *   <li><b>Knipperlicht, De Stutreus</b>: one piece of the zone pool for your class (15 % Episch, else Zeldzaam) and coins;</li>
 *   <li><b>Het Diepste Gat</b>: two pool pieces (the first kill's first one Episch) + one piece of the dungeon set "Mijnkoning" (the wezens +
 *       bazen slice's set table {@link #SET}: copper helmet with a crystal lamp, leather apron with little carved stones, mittens, boots;
 *       not in the open world: ZonePools leaves {@code zone10_kerker_*} out) and more coins. Without the set table (a build without that
 *       slice) a third pool piece instead.</li>
 * </ul>
 */
public final class Z10KerkerLoot {
    /** The set table of the wezens + bazen slice (VERZOEK in NOTITIES_Z10_KERKER.md). */
    public static final String SET = nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Loot.TABEL_MIJNKONING;
    public static final double EPISCH_KANS = 0.15;

    private Z10KerkerLoot() {
    }

    /** A piece of the zone pool for this player's class (an older pool while zone 10 has none). */
    static ItemStack poolStuk(ServerPlayer p, int level, Zeldzaamheid z, RandomSource r) {
        for (int zone = 10; zone >= 6; zone--) {
            BasisType t = ZonePools.stuk(zone, Spelers.data(p).klasse, r);
            if (t != null) {
                return Rollen.stack(Rollen.rol(t, level, z, r));
            }
        }
        return ItemStack.EMPTY;
    }

    public static LootTabel.Resultaat kist(String baas, ServerPlayer p, int level, boolean eerste, RandomSource r) {
        List<ItemStack> l = new ArrayList<>();
        long munten;
        if ("diepste_gat".equals(baas)) {
            for (int i = 0; i < 2; i++) {
                l.add(poolStuk(p, level, eerste && i == 0 || r.nextDouble() < EPISCH_KANS ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM, r));
            }
            LootTabel set = LootTabellen.van(SET);
            if (set != null) {
                l.addAll(set.rol(level, r).items());
            } else {
                l.add(poolStuk(p, level, Zeldzaamheid.ZELDZAAM, r));
            }
            munten = 20000 + 110L * level;
            if (eerste) {
                p.sendSystemMessage(Component.translatable("vadsrijk.bazen.kist.eerste").withStyle(ChatFormatting.GOLD));
            }
        } else {
            l.add(poolStuk(p, level, r.nextDouble() < EPISCH_KANS ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM, r));
            munten = 11000 + 70L * level;
            if ("knipperlicht".equals(baas)) {   // z10-afwerking: the rare Lamp van Knipperlicht (5 %, not the first kill; zone10/afwerking/Z10Sierkleding)
                nl.juiced.guhs.feature.vadsrijk.zone10.afwerking.Z10Sierkleding.lampKans(p, eerste, r);
            }
        }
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
