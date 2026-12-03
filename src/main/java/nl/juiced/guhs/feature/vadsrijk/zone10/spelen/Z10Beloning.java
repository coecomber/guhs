package nl.juiced.guhs.feature.vadsrijk.zone10.spelen;

import java.util.function.BiConsumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;

/**
 * The rewards for three stars, once per player and cosmetic (SPELEN10 8, ZONE10_11 round 10): the B forms of two mounts through the rijden
 * slice's action ({@code zone10_rijdier:stoomlorre} for the Lorrierace, {@code zone10_rijdier:lila_glimrups} for Kristalstemmen; null-safe, and
 * the flag {@code zone10_spel_<spel>_drie} stays so it can be given later too), a deco block for home for the other two (Echobelletje,
 * Koekjesschaal). No xp, no gear.
 */
public final class Z10Beloning {
    /** The flag a player gets with three stars in a game (rijden can read it if its action came later). */
    public static String vlag(String spel) {
        return "zone10_spel_" + spel + "_drie";
    }

    /** The B form of a mount per game (rijden owns them). */
    public static final java.util.Map<String, String> RIJDIER = java.util.Map.of("lorrierace", "stoomlorre", "kristalstemmen", "lila_glimrups");

    private Z10Beloning() {
    }

    /** (from the result, three stars) gives the reward the first time. */
    public static void drieSterren(ServerPlayer p, String spel) {
        Questlog.zetVlag(p, vlag(spel), true);
        if (!Z10SpelData.eenmaal(p, "drie_" + spel)) {
            return;
        }
        String rijdier = RIJDIER.get(spel);
        if (rijdier != null) {
            BiConsumer<ServerPlayer, String> a = QuestMotor.ACTIES.get(Z10Ids.ACTIE_RIJDIER);
            if (a != null) {
                try {
                    a.accept(p, rijdier);
                } catch (RuntimeException ex) {
                    org.slf4j.LoggerFactory.getLogger("guhs").error("zone10 spelen: the mount {} failed", rijdier, ex);
                }
            }
        } else {
            ItemStack st = new ItemStack(spel.equals("echospel") ? Z10SpelenRegistry.ECHOBEL.get() : Z10SpelenRegistry.KOEKJESSCHAAL.get());
            Questlog.geef(p, st);
        }
        p.sendSystemMessage(Component.translatable(Z10Potje.K + "drie." + spel).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
