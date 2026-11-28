package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;

/**
 * The personal chests of the kerker slice's bosses (zone 7, like zone 6's dungeon chests):
 * <ul>
 *   <li>Vadsmunten: the minibosses 9000 + 60·lv, De Grote Demper and De Boorkop 16000 + 90·lv;</li>
 *   <li>one piece of the zone-7 pool ({@link ZonePools#stuk}, the player's class; Zeldzaam, 15 % Episch; the end bosses two, the
 *       first kill's first one Episch);</li>
 *   <li>the end bosses: one piece of the wezens slice's dungeon set "centralewacht" (by its loot table id, null-safe);</li>
 *   <li>a few Opwindveertjes (the wezens material {@code guhs:vr_z7_opwindveertje}, when it is in this build).</li>
 * </ul>
 */
public final class Z7KerkerLoot {
    public static final double EPISCH_KANS = 0.15;

    private Z7KerkerLoot() {
    }

    public static LootTabel.Resultaat kist(String baas, ServerPlayer p, int lv, boolean eersteKill, RandomSource r) {
        boolean eind = baas.equals("grote_demper") || baas.equals("boorkop");
        List<ItemStack> buit = new ArrayList<>();
        int stukken = eind ? 2 : 1;
        for (int i = 0; i < stukken; i++) {
            BasisType t = ZonePools.stuk(7, Spelers.data(p).klasse, r);
            if (t == null) {
                t = ZonePools.stuk(6, Spelers.data(p).klasse, r);   // (no zone-7 pool in this build yet)
            }
            if (t != null) {
                Zeldzaamheid z = (eersteKill && i == 0 && eind) || r.nextDouble() < EPISCH_KANS ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM;
                buit.add(Rollen.stack(Rollen.rol(t, lv, z, r)));
            }
        }
        if (eind) {
            LootTabel set = LootTabellen.van("z7wezens:centralewacht");
            if (set != null) {
                buit.addAll(set.rol(lv, r).items());
            }
        }
        var veer = BuiltInRegistries.ITEM.getOptional(Guhs.id("vr_z7_opwindveertje"));
        veer.ifPresent(item -> buit.add(new ItemStack(item, (eind ? 3 : 1) + r.nextInt(3))));
        long munten = eind ? 16000 + 90L * lv : 9000 + 60L * lv;
        return new LootTabel.Resultaat(buit, munten);
    }
}
