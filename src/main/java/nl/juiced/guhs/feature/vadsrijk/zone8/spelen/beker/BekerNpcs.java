package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension.GastenBoek;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart.Taart;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * The Gouden Knabbelbeker and what hangs on it: Uilke mumbles the score and falls asleep (nobody ever hears a number), the three bars on
 * the board beside him, the Das's column (per player, {@code z8_onthuld}), the week's excuse, the honest hints of whoever polishes the
 * medals (after the raid), the Minnestreel's extra verse; the titles and the Verkenningsboek pages of the tournament.
 */
public final class BekerNpcs {
    public static final String UILKE = "z8_uilke", BRIE = "z8_brie", MINNESTREEL = "z8_minnestreel";
    static final String SLEUTEL = "vr_z8_beker";
    public static final String LINTRIDDER = "vr_z8_ridder_van_het_lintje", BLUFFER = "vr_z8_grootste_bluffer";
    public static final int UILKE_ZINNEN = 4, TIPS = 2, BREED = 12;

    private BekerNpcs() {
    }

    public static void init() {
        optie(UILKE, "vierkamp", p -> !Z8SpelKern.bezig(p) && !Vierkamp.bezig(p) && !Vierkamp.kanMeedoen(p), Vierkamp::begin);
        optie(UILKE, "vierkamp.meedoen", Vierkamp::kanMeedoen, Vierkamp::begin);
        optie(UILKE, "vierkamp.stop", Vierkamp::bezig, Vierkamp::stop);
        optie(UILKE, "stand", p -> true, BekerNpcs::stand);
        optie(UILKE, "weekbord", p -> true, BekerNpcs::weekbord);
        optie(UILKE, "borden", p -> true, p -> SpelBord.open(p, null));
        optie(MINNESTREEL, "couplet", p -> !excuus(p).isEmpty(), BekerNpcs::couplet);
        optie(BRIE, "tip", p -> Questlog.vlag(p, Z8Ids.VLAG_BRIE_OM), BekerNpcs::tip);
        Praat.luister(SLEUTEL, (p, e, o) -> {
        });
        Praat.luister(SpelBord.SLEUTEL, (p, e, o) -> {
        });
        titels();
        boek();
        // slice wapen only reports: remembered here for the book
        NpcApi.MELD.add((p, soort, waarde) -> {
            if (soort.equals(Z8Ids.MELD_SPEL) && waarde.equals("wapen:gemaakt")) {
                Lintjes.tag(p).putBoolean("wapen", true);
            }
        });
    }

    private static void optie(String npc, String id, Predicate<ServerPlayer> zichtbaar, Consumer<ServerPlayer> doe) {
        QuestMotor.EXTRA.computeIfAbsent(npc, k -> new CopyOnWriteArrayList<>()).add(new QuestMotor.ExtraOptie(Z8SpelKern.K + "optie." + id, zichtbaar, doe));
    }

    /** The NPC when it is near, for the portrait. */
    @Nullable
    public static Entity npc(ServerPlayer p, String id) {
        Entity e = p.level() instanceof ServerLevel sl ? Npcs.levend(sl, id) : null;
        return e != null && e.distanceTo(p) < 16 ? e : null;
    }

    public static Praat.Regel regel(ServerPlayer p, String npc, String sleutel, Object... args) {
        return new Praat.Regel(npc(p, npc), "vadsrijk.npc.naam." + npc, Z8SpelKern.K + sleutel, args);
    }

    private static String excuus(ServerPlayer p) {
        return Z8SpelData.get(p.level().getServer()).excuus();
    }

    // ---- Uilke -------------------------------------------------------------------------------------------------------------------------

    /** The bell: he wakes up, starts on the score, and is asleep before he says it. */
    static void stand(ServerPlayer p) {
        Potje.geluid(p, Holder.direct(SoundEvents.BELL_BLOCK), 0.8f, 1.4f);
        int k = p.getRandom().nextInt(UILKE_ZINNEN);
        List<Praat.Regel> r = new ArrayList<>();
        r.add(regel(p, UILKE, "uilke.wakker." + k));
        r.add(regel(p, UILKE, "uilke.stand." + k));
        String e = excuus(p);
        if (!e.isEmpty()) {
            r.add(regel(p, UILKE, "uilke.excuus", Component.translatable(Z8SpelKern.K + "orde." + e)));
        }
        r.add(regel(p, UILKE, Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) ? "onthuld.uilke.das" : "uilke.das"));
        r.add(regel(p, UILKE, "uilke.eeuwig"));
        Praat.scene(p, SLEUTEL, r);
    }

    /** The board beside him: three bars without a number ("about this much"). */
    static void weekbord(ServerPlayer p) {
        Z8SpelData d = Z8SpelData.get(p.level().getServer());
        int[] s = d.stand();
        Object[] a = new Object[4];
        for (int i = 0; i < 3; i++) {
            a[i] = balk(s[i], Math.max(1, Math.max(s[0], Math.max(s[1], s[2]))));
        }
        a[3] = Component.translatable(Z8SpelKern.K + (Questlog.vlag(p, Z8Ids.VLAG_ONTHULD) ? "onthuld.bord.das" : "weekbord.das"));
        List<Praat.Regel> r = new ArrayList<>();
        r.add(new Praat.Regel(null, Z8SpelKern.K + "weekbord.titel", Z8SpelKern.K + "weekbord", a));
        String podium = d.podiumNaam();
        if (!podium.isEmpty()) {
            r.add(new Praat.Regel(null, Z8SpelKern.K + "weekbord.titel", Z8SpelKern.K + "weekbord.podium", podium));
        }
        Praat.scene(p, SLEUTEL, r);
    }

    static Component balk(int n, int max) {
        int vol = n == 0 ? 0 : Math.max(1, Math.round(n * BREED / (float) max));
        return Component.literal("█".repeat(vol)).withStyle(ChatFormatting.GOLD).append(Component.literal("░".repeat(BREED - vol)).withStyle(ChatFormatting.GRAY));
    }

    private static void couplet(ServerPlayer p) {
        Praat.scene(p, SLEUTEL, List.of(regel(p, MINNESTREEL, "couplet." + excuus(p))));
    }

    private static void tip(ServerPlayer p) {
        List<String> s = List.of("steek", "taart", "boog", "valk", "zeepkist");
        Praat.scene(p, SLEUTEL, List.of(regel(p, BRIE, "onthuld.brie.begin"),
                regel(p, BRIE, "onthuld.brie.tip." + s.get(p.getRandom().nextInt(s.size())) + "." + p.getRandom().nextInt(TIPS))));
    }

    // ---- titles ----------------------------------------------------------------------------------------------------------------------

    private static void titels() {
        Titels.registreer(new Titels.Titel(LINTRIDDER, "gui.guhs.titels.naam." + LINTRIDDER, ChatFormatting.LIGHT_PURPLE, "guhs:vr_z8_taart", Lintjes::overalEenSter));
        Titels.registreer(new Titels.Titel(BLUFFER, "gui.guhs.titels.naam." + BLUFFER, ChatFormatting.GOLD, "guhs:vr_item_ridderhelmpje",
                p -> Lintjes.ster(p, "steek") >= 3));
        Titels.registreer(new Titels.Titel(Taart.BAKGEWONDE, "gui.guhs.titels.naam." + Taart.BAKGEWONDE, ChatFormatting.YELLOW, "guhs:vr_z8_bruidstaart",
                p -> Cosmetica.heeftTitel(p, Taart.BAKGEWONDE)));
    }

    // ---- the Verkenningsboek ---------------------------------------------------------------------------------------------------------

    private static Voltooiing.Ding ding(String id, String plek, Predicate<ServerPlayer> klaar) {
        var v = SpelPlekken.vind(plek);
        return new Voltooiing.Ding("z8spel_" + id, Z8SpelKern.K + "boek." + id, "", Z8SpelKern.K + "boek." + id + ".hint", "", false,
                p -> klaar.test(p) ? Voltooiing.Staat.KLAAR : Voltooiing.Staat.NIETS, v == null ? null : BlockPos.containing(v));
    }

    private static void boek() {
        Voltooiing.extraCategorie("zone8", () -> new Voltooiing.Categorie("toernooi", Z8SpelKern.K + "boek.cat", "guhs:vr_z8_taart", List.of(
                ding("steek", "z8_lijst", p -> Lintjes.ster(p, "steek") > 0),
                ding("taart", "z8_taart_midden", p -> Lintjes.ster(p, "taart") > 0),
                ding("schieten", "z8_schietbaan", p -> Lintjes.ster(p, "boog") > 0 || Lintjes.ster(p, "valk") > 0),
                ding("zeepkist", "z8_zeepkist_start", p -> Lintjes.ster(p, "zeepkist") > 0),
                ding("pension", "z8_pension", GastenBoek::eersteGast),
                ding("wapen", "z8_atelier", p -> Lintjes.tag(p).getBooleanOr("wapen", false)))));
        Voltooiing.extraCategorie("zone8", () -> new Voltooiing.Categorie("toernooi_later", Z8SpelKern.K + "boek.cat_later", "guhs:vr_z8_bruidstaart", List.of(
                ding("steek3", "z8_lijst", p -> Lintjes.ster(p, "steek") >= 3),
                ding("taart3", "z8_taart_midden", p -> Lintjes.ster(p, "taart") >= 3),
                ding("boog3", "z8_schietbaan", p -> Lintjes.ster(p, "boog") >= 3),
                ding("valk3", "z8_valkplatform", p -> Lintjes.ster(p, "valk") >= 3),
                ding("zeepkist3", "z8_zeepkist_start", p -> Lintjes.ster(p, "zeepkist") >= 3),
                ding("draken", "z8_pension", GastenBoek::alleGasten)), true));
    }
}
