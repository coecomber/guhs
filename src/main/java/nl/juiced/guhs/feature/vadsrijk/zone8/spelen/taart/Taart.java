package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.taart;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/** The cake fight ("taart"): the kind of game, and Banketbakster Bavarois' choices (play, which team, cream on your visor). */
public final class Taart {
    public static final String NPC = "z8_bavarois", BAKGEWONDE = "vr_z8_bakgewonde";
    public static final int VOOR_TITEL = 100;

    private Taart() {
    }

    public static void init() {
        Z8SpelKern.registreer(new SpelSoort("taart", TaartPotje::new, 12, SpelPlekken::taart, 36, () -> {
            var v = SpelPlekken.vind("z8_bavarois");
            return v != null ? v : SpelPlekken.taart().add(2, 0, -25.5);
        }, new int[] {12, 20, 28}, false, 600, 400, 2));
        Z8SpelKern.bijNpc(NPC, "taart");
        List<QuestMotor.ExtraOptie> l = QuestMotor.EXTRA.computeIfAbsent(NPC, k -> new java.util.concurrent.CopyOnWriteArrayList<>());
        l.add(new QuestMotor.ExtraOptie(Z8SpelKern.K + "optie.team", p -> !Z8SpelKern.bezig(p), Taart::volgendTeam));
        l.add(new QuestMotor.ExtraOptie(Z8SpelKern.K + "optie.slagroom", p -> true, Taart::slagroom));
    }

    /** The next wish: any, Beer, Zwaan, Hert (the Das picks its own). */
    static void volgendTeam(ServerPlayer p) {
        int nu = Lintjes.tag(p).getIntOr("team", -1) + 1;
        nu = nu > 2 ? -1 : nu;
        Lintjes.tag(p).putInt("team", nu);
        p.sendSystemMessage((nu < 0 ? Component.translatable(Z8SpelKern.K + "taart.team.maaktniet")
                : Component.translatable(Z8SpelKern.K + "taart.team.wens", Component.translatable(Z8SpelKern.K + "orde." + TaartPotje.TEAMS.get(nu))))
                .withStyle(ChatFormatting.GOLD));
    }

    /** Cream on your visor: on, small, off. */
    static void slagroom(ServerPlayer p) {
        int nu = Math.floorMod(Lintjes.tag(p).getIntOr("slagroom", 2) - 1, 3);
        Lintjes.tag(p).putInt("slagroom", nu);
        p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "taart.slagroom." + nu).withStyle(ChatFormatting.GOLD));
    }

    /** One more time caked: 100 times is a title. */
    static void telIngetaart(ServerPlayer p) {
        int n = Lintjes.tag(p).getIntOr("ingetaart", 0) + 1;
        Lintjes.tag(p).putInt("ingetaart", n);
        if (n >= VOOR_TITEL) {
            Cosmetica.geefTitel(p, BAKGEWONDE);
        }
    }
}
