package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Who sees which of the zone-11 people (per player; the world is shared, the story is not). An NPC that is not in here is seen by everyone.
 * <ul>
 *   <li>{@link #SET}: the two-set people (BOUWPLAN11 4.2 C: "voor" until their ring is freed, "na" after). They carry the entity tag
 *   {@code zone11_set:<ring>:voor|na}; the kleur slice decides per viewer (its mixin, the wave front included). While that slice is not in
 *   the tree we decide here ourselves, on the ring flag.</li>
 *   <li>{@link #REGELS}: who appears only at a moment of the story (Kaarsvet of zone 11 only for who came by boat or through the cat flap;
 *   Krabbel in De Poortkamer after hq16; Piepvel after the raid; Drukduim once gate 4 is open; the three Vingers at the rim after their letters).</li>
 * </ul>
 * {@link Z11Guh} asks it in {@code broadcastToPlayer}, the click asks it on the server.
 */
public final class Z11Zicht {
    /** Two-set people: NpcDef id -> {ring, 1 = the "na" figure}. */
    static final Map<String, int[]> SET = Map.of(
            "zone11_opa_zucht", new int[] {1, 0}, "zone11_opa_zucht_na", new int[] {1, 1},
            "zone11_edammer", new int[] {1, 0}, "zone11_edammer_na", new int[] {1, 1},
            "zone11_moos", new int[] {1, 1}, "zone11_pikkie", new int[] {1, 1},
            "zone11_raclette", new int[] {2, 0}, "zone11_raclette_na", new int[] {2, 1},
            "zone11_volgende", new int[] {3, 0}, "zone11_volgende_na", new int[] {3, 1});
    /** People of a moment. */
    private static final Map<String, Predicate<ServerPlayer>> REGELS = Map.of(
            "zone11_kaarsvet", Z11Zicht::kaarsvet,
            "zone11_krabbel", p -> Questlog.klaar(p, Z11Ids.HOOFD.get(15)) || Questlog.actief(p, Z11Ids.HOOFD.get(16)),
            "zone11_piepvel", Z11Zicht::naRaid,
            "zone11_drukduim", p -> Z11Stand.poortOpen(p, 4) || Questlog.klaar(p, Z11Ids.HOOFD.get(15)),
            "zone11_ringeling", Z11Zicht::vingers,
            "zone11_wijsneus", Z11Zicht::vingers,
            "zone11_brie", Z11Zicht::vingers);
    private static Boolean kleur;

    private Z11Zicht() {
    }

    /**
     * Kelderguh Kaarsvet of zone 11 (in De Kaarskelder, where zone 10's Kaarsvet stood): for who may start the Keizerrijk (hq01 asks
     * {@link Z11Ids#NA_BOOT} OR {@link Z11Ids#NA_LUIK}: the quest json cannot say "or", so the giver is only there for them) or already did.
     * Zone 10's {@code zone10_kaarsvet} hides for exactly these players (Z10Zicht, "z11-verhaal VERZOEK"): one figure, one place.
     */
    public static boolean kaarsvet(ServerPlayer p) {
        if (Z11Ids.QUESTS.stream().anyMatch(q -> Questlog.statusLees(p, q) != 0) || ZonePoort.BOEK_VRIJ.contains(p.getUUID())) {
            return true;   // (BOEK_VRIJ: the quest robot plays this zone alone, without zone 10 before it)
        }
        return !ZonePoort.serverDicht(p, Z11Ids.ZONE) && (Questlog.klaarLees(p, Z11Ids.NA_BOOT) || Questlog.klaarLees(p, Z11Ids.NA_LUIK));
    }

    /** After the first raid clear (its flag, or the meld counted, or hq17 further). */
    static boolean naRaid(ServerPlayer p) {
        return Questlog.vlag(p, Z11Ids.VLAG_RAID) || Questlog.klaar(p, Z11Ids.HOOFD.get(16)) || Z11Haken.stand(p, Z11Ids.MELD + ":raid_klaar") > 0;
    }

    /** Ringeling, Wijsneus and Brie at the rim of the full Schaal: once their letters are out (na_3). */
    static boolean vingers(ServerPlayer p) {
        return Questlog.klaar(p, "zone11_na_3_hand") || Z11Haken.stand(p, Z11Ids.MELD + ":vingers_samen") >= 3;
    }

    /** Is this person there for this player at all (the moment rules; the two sets are only a look: either figure answers)? */
    public static boolean aanwezig(ServerPlayer p, String defId) {
        if (Z11Npcs.RAID.contains(defId) && Z11Npcs.raidSlice()) {
            return true;   // (the raid's own figure: its own rules)
        }
        Predicate<ServerPlayer> r = REGELS.get(persoon(defId));
        return r == null || r.test(p);
    }

    public static boolean ziet(ServerPlayer p, String defId) {
        Predicate<ServerPlayer> r = REGELS.get(defId);
        if (r != null && !r.test(p)) {
            return false;
        }
        int[] s = SET.get(defId);
        return s == null || kleurSlice() || (s[1] == 1) == Z11Stand.vrij(p, s[0]);
    }

    /** The entity tag of a two-set figure ({@code zone11_set:<ring>:voor|na}, the kleur slice's format), null for everyone else. */
    @Nullable
    public static String setTag(String defId) {
        int[] s = SET.get(defId);
        return s == null ? null : "zone11_set:" + s[0] + (s[1] == 1 ? ":na" : ":voor");
    }

    /** The person a figure stands for: the "_na" figure is the same person as its "voor" figure. */
    public static String persoon(String defId) {
        if (defId.endsWith("_na")) {
            String basis = defId.substring(0, defId.length() - 3);
            if (SET.containsKey(basis)) {
                return basis;
            }
        }
        return defId;
    }

    /** The NPCs that are not for everyone. */
    static Set<String> ids() {
        java.util.Set<String> s = new java.util.HashSet<>(REGELS.keySet());
        s.addAll(SET.keySet());
        return s;
    }

    /**
     * Hands {@link #ziet} to the wezens slice's cast figures when that slice is in this tree (its {@code Z11Figuren.ZICHT}, by reflection: nothing
     * here needs that slice; as zone 10's Z10Zicht did). Their figure replaces our {@link Z11Guh} for the ids of its role table.
     */
    @SuppressWarnings("unchecked")
    static boolean verbind() {
        try {
            java.util.function.BiPredicate<ServerPlayer, String> f = Z11Zicht::ziet;
            Object o = Class.forName("nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Figuren").getField("ZICHT").get(null);
            return ((java.util.List<java.util.function.BiPredicate<ServerPlayer, String>>) o).add(f);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return false;   // (not there: our own guhs)
        }
    }

    /** Is the kleur slice (the per-viewer npc sets with the wave) in this tree? */
    static boolean kleurSlice() {
        if (kleur == null) {
            try {
                Class.forName("nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11NpcSets");
                kleur = true;
            } catch (ClassNotFoundException | LinkageError ex) {
                kleur = false;
            }
        }
        return kleur;
    }
}
