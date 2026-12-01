package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;

/**
 * Roodguhpje: soup for the wolf in bed (he says what is wrong with it, you do something about that; in the quest the four famous complaints,
 * after that three other ones every day). Guhbin Hood: the give-basket (once a day you put in something plain to eat and get what somebody else gave).
 */
public final class Z9Keuken {
    /** Daily complaints: text {@code soep.klacht.<i>}, the good choice = index in {@link #DINGEN}. */
    static final int[] KLACHTEN = {0, 1, 2, 3, 4, 0, 1, 2, 3, 4, 5, 5};
    /** wortel, pompoen, ui, meloen, kruiden, blazen */
    static final List<String> DINGEN = List.of("wortel", "pompoen", "ui", "meloen", "kruiden", "blazen");
    /** The quest's complaints (heet, koud, te weinig wortel, te veel wortel) and what helps. */
    static final List<String> QUEST = List.of("heet", "koud", "weinig", "veel");
    static final List<String> QUEST_DINGEN = List.of("blazen", "stoken", "wortel", "wortel_eruit");
    public static final int RONDES = 3;

    /** Plain food only (never anything with a level or data of its own). */
    static final List<String> ETEN = List.of("minecraft:bread", "minecraft:apple", "minecraft:cookie", "minecraft:carrot", "minecraft:baked_potato",
            "minecraft:pumpkin_pie", "minecraft:melon_slice", "minecraft:sweet_berries", "minecraft:glow_berries", "minecraft:honey_bottle", "minecraft:beetroot",
            "minecraft:potato", "guhs:kaasknabbel", "guhs:kaasknabbels");

    private Z9Keuken() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.SOEPLEPEL, (p, pos, st) -> soep(p));
        SpelBlok.KLIKS.put(SpelBlok.Soort.GEEFMAND, (p, pos, st) -> mand(p, st));
    }

    // ---- soup ---------------------------------------------------------------------------------------------------------------------------

    /** Does the story still want this soup? */
    static boolean quest(ServerPlayer p) {
        return Questlog.actief(p, "z9_ro2_lepel");
    }

    public static boolean soep(ServerPlayer p) {
        if (!Z9Dag.vanaf(p, "z9_ro2_lepel")) {
            Z9Taak.balk(p, "soep.nog");
            return false;
        }
        String nee = Z9Taak.magNiet(p);
        if (nee != null) {
            Z9Taak.balk(p, net.minecraft.network.chat.Component.translatable(nee));
            return false;
        }
        ronde(p, quest(p), 0, 0);
        return true;
    }

    /** The complaint of round {@code i} (daily soup): three different ones, others tomorrow. */
    static int klacht(int i) {
        int n = KLACHTEN.length;
        return (Z9Dag.vandaag("soep", n) * 5 + i * 7) % n;
    }

    private static void ronde(ServerPlayer p, boolean quest, int i, int fout) {
        int rondes = quest ? QUEST.size() : RONDES;
        if (i >= rondes) {
            klaar(p, quest);
            return;
        }
        List<String> dingen = quest ? QUEST_DINGEN : DINGEN;
        String tekst = Z9Taak.K + (quest ? "soep.quest." + QUEST.get(i) : "soep.klacht." + klacht(i));
        int goed = quest ? i : KLACHTEN[klacht(i)];
        Z9Vraag.stel(p, Z9Vraag.npc("z9_wolfbed"), tekst, new Object[0], dingen.stream().map(d -> Z9Taak.K + "soep.ding." + d).toList(), k -> {
            if (k == goed) {
                Z9Taak.geluid(p, SoundEvents.BREWING_STAND_BREW, 0.7f, 1.2f);
                ronde(p, quest, i + 1, fout);
                return;
            }
            Z9Taak.geluid(p, SoundEvents.VILLAGER_NO, 0.6f, 0.8f);
            if (fout + 1 >= 3) {        // (three times wrong: Oma Stamppot puts in the right thing when he isn't looking)
                Z9Taak.zeg(p, "soep.hulp");
                ronde(p, quest, i + 1, 0);
            } else {
                Z9Taak.zeg(p, "soep.fout." + (fout + i) % 4);
                ronde(p, quest, i, fout + 1);
            }
        });
    }

    private static void klaar(ServerPlayer p, boolean quest) {
        Z9Taak.geluid(p, SoundEvents.PLAYER_BURP, 0.8f, 0.8f);
        Z9Dag.verhaal(p, "soep");
        Z9Dag.gespeeld(p, "soep");
        Z9Vraag.vertel(p, Z9Vraag.npc("z9_wolfbed"), List.of(Z9Taak.K + (quest ? "soep.quest.klaar" : "soep.klaar." + Z9Dag.vandaag("soepklaar", 5))));
    }

    // ---- the give-basket -------------------------------------------------------------------------------------------------------------------

    static boolean gewoonEten(ItemStack st) {
        return !st.isEmpty() && ETEN.contains(BuiltInRegistries.ITEM.getKey(st.getItem()).toString()) && st.getComponentsPatch().isEmpty();
    }

    public static boolean mand(ServerPlayer p, ItemStack st) {
        if (!Z9Dag.na(p, "z9_gu2_geven")) {
            Z9Taak.balk(p, "mand.nog");
            return false;
        }
        Z9SpelData d = Z9SpelData.get(p.level().getServer());
        if (Z9Dag.vandaagGedaan(p, "mand")) {
            Z9Taak.balk(p, "mand.morgen", d.mand().size());
            return false;
        }
        if (!gewoonEten(st)) {
            Z9Taak.balk(p, "mand.eten", d.mand().size());
            return false;
        }
        String wie = p.getUUID().toString(), item = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
        String krijg = d.pak(wie);
        d.leg(wie, item);
        st.shrink(1);
        Item it = krijg == null ? Items.COOKIE : BuiltInRegistries.ITEM.getOptional(Identifier.parse(krijg)).orElse(Items.COOKIE);
        ItemStack terug = new ItemStack(it);
        Z9Taak.zeg(p, krijg == null ? "mand.koek" : "mand.geruild", terug.getHoverName());
        if (!p.getInventory().add(terug)) {
            p.drop(terug, false);
        }
        Z9Dag.zetGedaan(p, "mand");
        Z9Dag.gespeeld(p, "appelschieten");
        Z9Taak.geluid(p, SoundEvents.ITEM_PICKUP, 0.7f, 1f);
        return true;
    }
}
