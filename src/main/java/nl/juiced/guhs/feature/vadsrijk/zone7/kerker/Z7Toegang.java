package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;

/**
 * Who may go where (string contract Z7_CONTRACT / Z7_IDS "kerker"):
 * <ul>
 *   <li>{@code z7_kerker:open} (main step 4 accepted): the hatch in the Asput opens for this player (flag {@code z7kerker:open} in
 *       {@code SpelerData.gezien}); {@code z7_kerker:dicht} takes it away again (dev/tests);</li>
 *   <li>{@code z7_grot:open} (side quest Kopermijn accepted): marks De Kopermijn open for this player; since 1.11.5 it is open for everybody
 *       ({@link #MIJN_LV} is advice; the quest only marks it);</li>
 *   <li>OP (gamemaster) and creative players may always.</li>
 * </ul>
 */
public final class Z7Toegang {
    public static final String KERKER = "z7kerker:open", GROT = "z7grot:open";
    public static final int MIJN_LV = 66;

    private Z7Toegang() {
    }

    public static boolean beheerder(ServerPlayer p) {
        return p.isCreative() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static boolean kerker(ServerPlayer p) {
        return beheerder(p) || Spelers.data(p).gezien.contains(KERKER);
    }

    public static boolean grot(ServerPlayer p) {
        return true;   // 1.11.5: nothing on the continent asks for a level (it was lv 66 or the quest); MIJN_LV is the advised level
    }

    public static void zetKerker(ServerPlayer p, boolean open) {
        if (open) {
            if (Spelers.data(p).gezien.add(KERKER)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7kerker.toegang.open").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        } else {
            Spelers.data(p).gezien.remove(KERKER);
        }
    }

    public static void zetGrot(ServerPlayer p, boolean open) {
        if (open) {
            if (Spelers.data(p).gezien.add(GROT)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7grot.toegang.open").withStyle(ChatFormatting.GOLD));
            }
        } else {
            Spelers.data(p).gezien.remove(GROT);
        }
    }

    /** The two quest actions (QuestMotor splits "z7_kerker:open" into the action and its argument). */
    public static void registreer() {
        QuestMotor.ACTIES.put("z7_kerker", (p, arg) -> zetKerker(p, !"dicht".equals(arg)));
        QuestMotor.ACTIES.put("z7_grot", (p, arg) -> zetGrot(p, !"dicht".equals(arg)));
    }

    /** A meld for the story ({@code z7:<waarde>}) plus the per-boss meld {@code z7_baas:<id>}. */
    public static void meld(ServerPlayer p, String waarde) {
        NpcApi.meld(p, "z7", waarde);
    }
}
