package nl.juiced.guhs.feature.vadsrijk.zone8.kerker;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Who may go down: the story asks for nothing but step hq05 (De Ronde Tafel) being accepted ({@code z8_kerker:open}; also when the quest
 * is simply running or done). No level, no other zone. {@code z8_kerker:dicht} takes it away again. OP and creative always.
 */
public final class Z8KerkerToegang {
    /** In {@code SpelerData.gezien}: the story opened the gate / the player cheered up Het Lege Harnas once. */
    public static final String OPEN = "z8kerker:open", KLAAR = "z8kerker:klaar";

    private Z8KerkerToegang() {
    }

    public static boolean beheerder(ServerPlayer p) {
        return p.isCreative() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static boolean mag(ServerPlayer p) {
        return beheerder(p) || open(p);
    }

    /** Without the OP rule (tests, the hint). */
    public static boolean open(ServerPlayer p) {
        return Spelers.data(p).gezien.contains(OPEN) || Questlog.actief(p, Z8Ids.HQ05) || Questlog.klaar(p, Z8Ids.HQ05) || Questlog.vlag(p, Z8Ids.VLAG_KLAAR);
    }

    /** Has this player been at the table (the food lift goes down for him)? */
    public static boolean geweest(ServerPlayer p) {
        return Spelers.data(p).gezien.contains(KLAAR) || Questlog.vlag(p, Z8Ids.VLAG_KLAAR);
    }

    public static void zet(ServerPlayer p, boolean open) {
        if (!open) {
            Spelers.data(p).gezien.remove(OPEN);
        } else if (Spelers.data(p).gezien.add(OPEN)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.z8kerker.toegang.open").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    static void registreer() {
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_KERKER, (p, arg) -> zet(p, !"dicht".equals(arg)));
    }
}
