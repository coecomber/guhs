package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.economie.Post;
import nl.juiced.guhs.feature.vadsrijk.kleding.KledingData;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Zone 9: what a tale's closing line gives (VERHAAL9 5): clothes, deco and a title, all by itself through {@link Z9Stand#BIJ_SLOT} (and a
 * check every ten seconds inside, for lines that were back before). The quests hand out none of it. Deco goes HOME by the Post (deco is only
 * ever placed there and in the Knuffelkwartier, both the home side), once per account. Clothes: {@link Z9Kleren}. Titles: the account keeps them.
 */
public final class Z9Beloningen {
    /** Tale -> deco id -> how many. */
    public static final Map<String, Map<String, Integer>> SIER = new LinkedHashMap<>();
    public static final String VERTELLER = "vr_z9_verteller", LEZER = "vr_z9_lezer", UITSLAPER = "vr_z9_uitslaper", BIGGUH = "vr_z9_vierde_bigguh",
            BENDE = "vr_z9_vrolijke_bende";
    private static final Map<String, Predicate<ServerPlayer>> TITELS = new LinkedHashMap<>();

    static {
        SIER.put("toren", Map.of("staarttouw", 8));
        SIER.put("doorn", Map.of("kussen", 2));
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String s : List.of("wafelmuur", "peperkoekmuur", "kaasmuur")) {
            m.put(s, 32);
        }
        SIER.put("bigguhs", m);
        SIER.put("oma", Map.of("groepsfoto", 1));
        m = new LinkedHashMap<>();
        m.put("handspiegeltje", 1);
        for (String h : Z9Sier.HANDDOEKJES) {
            m.put(h, 1);
        }
        SIER.put("blubs", m);
        SIER.put("guheizer", Map.of("eerste_sok", 1));
        SIER.put("repel", Map.of("gouden_draad", 16));
        TITELS.put(VERTELLER, Z9Stand::alle);
        TITELS.put(LEZER, p -> Z9Stand.strookjes(p) == Z9Ids.STROOKJES);
        TITELS.put(UITSLAPER, p -> Z9Stand.slot(p, "doorn"));
        TITELS.put(BIGGUH, p -> Z9Stand.slot(p, "bigguhs"));
        TITELS.put(BENDE, p -> Z9Stand.slot(p, "guhbin"));
    }

    private Z9Beloningen() {
    }

    static void registreer() {
        titel(VERTELLER, ChatFormatting.GOLD, "minecraft:writable_book");
        titel(LEZER, ChatFormatting.YELLOW, "minecraft:paper");
        titel(UITSLAPER, ChatFormatting.LIGHT_PURPLE, "guhs:vr_z9_sier_kussen");
        titel(BIGGUH, ChatFormatting.GOLD, "guhs:vr_z9_sier_wafelmuur");
        titel(BENDE, ChatFormatting.GREEN, "minecraft:cookie");
        Z9Stand.BIJ_SLOT.add((p, i) -> beloon(p, Z9Ids.SPROOKJES.get(i)));
    }

    private static void titel(String id, ChatFormatting kleur, String icoon) {
        Titels.registreer(new Titels.Titel(id, "gui.guhs.titels.naam." + id, kleur, icoon, p -> heeftTitel(p, id)));
    }

    public static boolean heeftTitel(ServerPlayer p, String id) {
        return KledingData.deel(p, "z9titels").getBooleanOr(id, false) || TITELS.get(id).test(p);
    }

    /** Everything of one tale that this account does not have yet. */
    static void beloon(ServerPlayer p, String tale) {
        Z9Kleren.HOOFD.forEach((naam, t) -> {
            if (t.equals(tale)) {
                Z9Kleren.hoofd(p, naam);
            }
        });
        Z9Kleren.STUKKEN.values().forEach(s -> {
            if (s.sprookje().equals(tale)) {
                Z9Kleren.ontgrendel(p, s.id(), true);
            }
        });
        sier(p, "slot:" + tale, SIER.get(tale));
    }

    /** Sends deco home, once per account and {@code bron}. True = sent now. */
    public static boolean sier(ServerPlayer p, String bron, @Nullable Map<String, Integer> wat) {
        if (wat == null || KledingData.deel(p, "z9sier").getBooleanOr(bron, false)) {
            return false;
        }
        KledingData.deel(p, "z9sier").putBoolean(bron, true);
        KledingData.bewaard(p);
        MutableComponent lijst = Component.empty();
        int n = 0;
        for (Map.Entry<String, Integer> e : wat.entrySet()) {
            ItemStack s = Z9Sier.stapel(e.getKey(), e.getValue());
            if (s.isEmpty() || !ThuisWaren.mag(s)) {
                continue;
            }
            Component naam = s.getHoverName();
            Post.stuur(p, s);
            if (n++ > 0) {
                lijst.append(", ");
            }
            lijst.append(e.getValue() == 1 ? naam : Component.translatable(Z9Kleren.P + "sier.aantal", e.getValue(), naam));
        }
        if (n > 0) {
            p.sendSystemMessage(Component.translatable(Z9Kleren.P + "sier.thuis", lijst).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return n > 0;
    }

    /** The quest action {@code z9_sier:<id>} or {@code z9_sier:<id>:<how many>}: that deco goes home (once per account and id). */
    static void actie(ServerPlayer p, @Nullable String arg) {
        if (arg == null || arg.isEmpty()) {
            return;
        }
        String[] a = arg.split(":");
        int n = 1;
        try {
            n = a.length > 1 ? Math.clamp(Integer.parseInt(a[1]), 1, 64) : 1;
        } catch (NumberFormatException e) {
            // (one)
        }
        if (Z9Sier.ids().contains(a[0])) {
            sier(p, "los:" + a[0], Map.of(a[0], n));
        }
    }

    /** Inside, every ten seconds: what came back before is given now; earned titles are kept by the account. */
    public static void check(ServerPlayer p) {
        var st = Z9Stand.van(p);
        if (st.slots() == 0 && st.strookjes() == 0) {
            return;
        }
        for (int i = 0; i < Z9Ids.AANTAL; i++) {
            if ((st.slots() >> i & 1) != 0) {
                beloon(p, Z9Ids.SPROOKJES.get(i));
            }
        }
        TITELS.forEach((id, test) -> {
            if (!KledingData.deel(p, "z9titels").getBooleanOr(id, false) && test.test(p)) {
                KledingData.deel(p, "z9titels").putBoolean(id, true);
                KledingData.bewaard(p);
            }
        });
    }

    /** Dev: every piece of clothing (the wings stay on loan). */
    static void alles(ServerPlayer p) {
        Z9Kleren.HOOFD.keySet().forEach(n -> Kledingkast.ontgrendel(p, Z9Kleren.hoofdId(n), false));
        Z9Kleren.STUKKEN.keySet().forEach(n -> Z9Kleren.ontgrendel(p, n, false));
    }
}
