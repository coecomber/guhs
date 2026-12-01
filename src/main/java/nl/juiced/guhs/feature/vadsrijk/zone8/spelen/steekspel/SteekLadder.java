package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.steekspel;

import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Zone 8, the joust: the ladder of twelve opponents (three per order, the Das too; before the reveal those are only very tidy, after it
 * they ride with Nummer Elf's team). You meet them in this order; beaten ones can be met again. Kept per character in
 * {@code Spelers.data(p).extra("z8rijden")}.
 */
public final class SteekLadder {
    public static final String SLICE = "z8rijden";
    static final String N = "vadsrijk.z8spelen.steek.r.";

    /**
     * @param vacht   his horse ("" the war horse, or a coat of the Ridderpaard)
     * @param schilden a fixed shield order per run (rhymes), or null
     */
    public record Ruiter(String id, String orde, int niveau, GuhVariant variant, List<GuhClothes> kleren, String vacht, @Nullable int[] schilden) {
        public SteekRit.Stijl stijl() {
            return niveau == 0 ? SteekRit.Stijl.MAKKELIJK : niveau == 1 ? SteekRit.Stijl.MIDDEN : SteekRit.Stijl.MOEILIJK;
        }

        public Component naam(@Nullable ServerPlayer kijker) {
            return Component.translatable(N + id + (das(kijker) ? ".na" : ""));
        }

        public Component zin(@Nullable ServerPlayer kijker) {
            return Component.translatable(das(kijker) ? "vadsrijk.z8spelen.steek.das.na" : N + id + ".zin");
        }

        private boolean das(@Nullable ServerPlayer p) {
            return orde.equals("das") && p != null && Questlog.vlag(p, Z8Ids.VLAG_ONTHULD);
        }

        /** His run: the shield he starts with follows his own order when he has one. */
        public SteekRit.Npc rit(int rit, Random r) {
            return schilden == null ? new SteekRit.Npc(stijl(), r) : new SteekRit.Npc(stijl(), r, schilden[rit % schilden.length]);
        }
    }

    public static final List<Ruiter> ALLE = List.of(
            r("pannenkoek", "beer", 0, GuhVariant.CHOCO, "dikke_pony", new int[] {SteekRit.MIDDEN}, GuhClothes.KNIGHT_HELMET),
            r("dommel", "beer", 0, GuhVariant.NORMAL, "dikke_pony", null, GuhClothes.KNIGHT_HELMET, GuhClothes.WINTER_SCARF),
            r("dons", "zwaan", 0, GuhVariant.SNOW, "", null, GuhClothes.KNIGHT_HELMET),
            r("mos", "hert", 0, GuhVariant.MINT, "goudvos", null, GuhClothes.BOSWACHTERSHOED),
            r("plons", "zwaan", 1, GuhVariant.PLUISGUH, "", null, GuhClothes.KNIGHT_HELMET, GuhClothes.KOORSTRIKJE),
            r("berend", "beer", 1, GuhVariant.CHOCO, "dikke_pony", null, GuhClothes.KNIGHT_HELMET, GuhClothes.KNIGHT_ARMOUR),
            r("eikel", "hert", 1, GuhVariant.BLOESEMGUH, "goudvos", null, GuhClothes.BOSWACHTERSHOED, GuhClothes.BLOESEMKRANSJE),
            r("veertig", "das", 1, GuhVariant.SNOW, "moorkop", null, GuhClothes.KNIGHT_HELMET, GuhClothes.KNIGHT_ARMOUR),
            r("takje", "hert", 2, GuhVariant.MINT, "goudvos", null, GuhClothes.BOSWACHTERSHOED, GuhClothes.KNIGHT_ARMOUR),
            r("zevenenzestig", "das", 2, GuhVariant.SNOW, "moorkop", null, GuhClothes.KNIGHT_HELMET, GuhClothes.KNIGHT_ARMOUR),
            r("veder", "zwaan", 2, GuhVariant.STARRY, "", new int[] {SteekRit.HOOG, SteekRit.LAAG, SteekRit.MIDDEN}, GuhClothes.KNIGHT_HELMET),
            r("een", "das", 2, GuhVariant.SNOW, "moorkop", null, GuhClothes.KNIGHT_HELMET, GuhClothes.KNIGHT_ARMOUR));

    private SteekLadder() {
    }

    private static Ruiter r(String id, String orde, int niveau, GuhVariant v, String vacht, @Nullable int[] schilden, GuhClothes... kleren) {
        return new Ruiter(id, orde, niveau, v, List.of(kleren), vacht, schilden);
    }

    private static CompoundTag tag(ServerPlayer p) {
        return Spelers.data(p).extra(SLICE);
    }

    private static List<String> verslagen(ServerPlayer p) {
        String s = tag(p).getStringOr("ladder", "");
        return s.isEmpty() ? List.of() : List.of(s.split(","));
    }

    public static boolean verslagen(ServerPlayer p, Ruiter r) {
        return verslagen(p).contains(r.id());
    }

    /** How many of the twelve this character has beaten. */
    public static int aantal(ServerPlayer p) {
        return verslagen(p).size();
    }

    /** The next opponent: the first one not beaten yet, or (all beaten) any of them. */
    public static Ruiter volgende(ServerPlayer p) {
        for (Ruiter r : ALLE) {
            if (!verslagen(p, r)) {
                return r;
            }
        }
        return ALLE.get(p.getRandom().nextInt(ALLE.size()));
    }

    /** Any beaten opponent, or null. */
    @Nullable
    public static Ruiter oude(ServerPlayer p) {
        List<Ruiter> l = ALLE.stream().filter(r -> verslagen(p, r)).toList();
        return l.isEmpty() ? null : l.get(p.getRandom().nextInt(l.size()));
    }

    /** Beaten: one step up the ladder (once per opponent). True when that was new. */
    public static boolean versla(ServerPlayer p, Ruiter r) {
        if (verslagen(p, r)) {
            return false;
        }
        String s = tag(p).getStringOr("ladder", "");
        tag(p).putString("ladder", s.isEmpty() ? r.id() : s + "," + r.id());
        return true;
    }

    public static void vergeet(ServerPlayer p) {
        tag(p).remove("ladder");
    }
}
