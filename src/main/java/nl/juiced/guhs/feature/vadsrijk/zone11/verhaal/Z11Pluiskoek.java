package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * The pluiskoek of Kok Knapperkorst (VERHAAL11 BESLOTEN V3): "Hier, een warme pluiskoek," she says at the end of zone 1's very first quest.
 * Now it is a real thing: a silent quest item ({@code vr_zone11_pluiskoek}) in everyone's bag from that moment, also with retroactive effect
 * (logged in, zone 1's hq01 done long ago: it is just there, without a word). Krabbel "finds" it before the finale (hq17; a new one only when
 * it is gone), the finale slice takes it from you when you give it to the Keizer (by id), and back home the cook gives you a new one (hq18).
 */
public final class Z11Pluiskoek {
    /** Zone 1's first quest (the cook's line "Hier, een warme pluiskoek"). */
    static final String HQ01 = "hq01_welkom";
    /** Got it once (the retroactive gift never comes twice, also after giving it away). */
    static final String VLAG = "zone11_pluiskoek";

    private Z11Pluiskoek() {
    }

    static boolean heeft(ServerPlayer p) {
        return p.getInventory().contains(new ItemStack(Z11VerhaalRegistry.PLUISKOEK.get()));
    }

    /**
     * @param thuis true: the new one of the cook after hq18 (once, with a line); false: make sure it is in the bag (Krabbel, the first gift)
     */
    static void geef(ServerPlayer p, boolean thuis) {
        if (thuis) {
            if (Z11Haken.eenmalig(p, "pluiskoek_thuis")) {
                Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.PLUISKOEK.get()));
            }
            return;
        }
        Questlog.zetVlag(p, VLAG, true);
        if (!heeft(p) && !Questlog.vlag(p, nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids.VLAG_KEIZER)) {
            Questlog.geef(p, new ItemStack(Z11VerhaalRegistry.PLUISKOEK.get()));
        }
    }

    /** Every 5 s: the retroactive gift for who finished zone 1's first quest before this existed (silent: it was always there). */
    static void netten(ServerPlayer p) {
        if (!Questlog.vlag(p, VLAG) && Questlog.klaarLees(p, HQ01)) {
            geef(p, false);
        }
    }

    /** (dev) the line that says where it is. */
    static void zeg(ServerPlayer p) {
        Z11Verhaal.zeg(p, "pluiskoek", ChatFormatting.GRAY);
    }
}
