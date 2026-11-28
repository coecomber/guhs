package nl.juiced.guhs.feature.vadsrijk.rijdier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Round 3 (user request): the Pluimguh training. The quest action {@code nl_pluimguh:training} (the quest line is the leven slice's,
 * the stable the land slice's) gives this character's Pluimguh a permanent +{@link #BONUS} base speed (+50 points: 350 % becomes
 * 400 %) in EVERY zone, the islands too; on the continent the flat +100 comes on top (500 %). Flag {@value #VLAG} in
 * {@code Spelers.data(p).gezien}. Shown in the mount screen and {@code /guhs vadsrijk z7rijdier status}; dev
 * {@code /guhs vadsrijk z7rijdier pluimtraining aan|uit}.
 */
public final class PluimTraining {
    public static final String ACTIE = "nl_pluimguh", VLAG = "pluimguh:getraind";
    public static final double BONUS = 0.05;

    private PluimTraining() {
    }

    static void register() {
        QuestMotor.ACTIES.put(ACTIE, (p, arg) -> {
            if ("training".equals(arg == null ? "" : arg.trim())) {
                zet(p, true);
            }
        });
    }

    public static boolean getraind(ServerPlayer p) {
        return Spelers.data(p).gezien.contains(VLAG);
    }

    public static void zet(ServerPlayer p, boolean aan) {
        boolean nieuw = aan && !getraind(p);
        if (aan) {
            Spelers.data(p).gezien.add(VLAG);
        } else {
            Spelers.data(p).gezien.remove(VLAG);
        }
        if (nieuw) {
            p.sendSystemMessage(Component.translatable("vadsrijk.rijdier.pluimtraining.klaar").withStyle(ChatFormatting.GOLD));
        }
    }

    /** The extra base speed this player's mount of this kind gets (the trained Pluimguh: +0.05, else 0). */
    public static double bonus(ServerPlayer p, RijdierSoort s) {
        return s == RijdierSoort.PLUIMGUH && getraind(p) ? BONUS : 0;
    }
}
