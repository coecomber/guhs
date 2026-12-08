package nl.juiced.guhs.feature.vadsrijk.zone11.spelen;

import java.util.Map;
import java.util.function.BiConsumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;

/**
 * The rewards for three stars, once per player and cosmetic (SPELEN11 4 and 8): the B forms of the three new mounts through the rijden slice's
 * action ({@code zone11_rijdier:bloesemos} for De Geefronde, {@code :bloeidraisine} for De Leidingpuzzel, {@code :kindertekeningvlieger} for
 * Posterplakken; null-safe, and the flag {@code zone11_spel_<spel>_drie} stays so rijden can give it later too), a deco block for home for
 * Het Stempelspel (het Stempelrekje). No xp, no gear.
 */
public final class Z11Beloning {
    /** The B form of a mount per game (rijden owns them). */
    public static final Map<String, String> RIJDIER = Map.of("geefronde", "bloesemos", "leidingpuzzel", "bloeidraisine", "posterplakken",
            "kindertekeningvlieger");

    private Z11Beloning() {
    }

    /** The flag a player gets with three stars in a game. */
    public static String vlag(String spel) {
        return "zone11_spel_" + spel + "_drie";
    }

    /** (from the result, three stars) gives the reward the first time. */
    public static void drieSterren(ServerPlayer p, String spel) {
        Questlog.zetVlag(p, vlag(spel), true);
        if (!Z11SpelData.eenmaal(p, "drie_" + spel)) {
            return;
        }
        String rijdier = RIJDIER.get(spel);
        if (rijdier != null) {
            BiConsumer<ServerPlayer, String> a = QuestMotor.ACTIES.get(Z11Ids.ACTIE_RIJDIER);
            if (a != null) {
                try {
                    a.accept(p, rijdier);
                } catch (RuntimeException ex) {
                    org.slf4j.LoggerFactory.getLogger("guhs").error("zone11 spelen: the mount {} failed", rijdier, ex);
                }
            }
        } else {
            Questlog.geef(p, new ItemStack(Z11SpelenRegistry.STEMPELREK.get()));
        }
        p.sendSystemMessage(Component.translatable(Z11Potje.K + "drie." + spel).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
