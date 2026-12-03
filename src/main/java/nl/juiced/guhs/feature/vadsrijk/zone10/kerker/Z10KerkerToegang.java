package nl.juiced.guhs.feature.vadsrijk.zone10.kerker;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Who may go into De Diepe Mijn: whoever Bikkel hummed the work song for (VERHAAL10 6.3b): the per-player state flag
 * {@link Z10Ids#VLAG_SCHACHT_NUL} (bit 6), which also opens the contract's per-player gate {@code zone10_schacht_nul} (Z10Barrieres).
 * The story sets it with the quest action {@code zone10_kerker:open} (after hq05; {@code zone10_kerker:dicht} takes it away); who has hq05
 * done and walks up to Schacht Nul without it gets the same moment by himself (nothing can get stuck on a missing call). The moment: Oude
 * Bikkel hums "een, twee, hak", the carved face on the door opens its eyes (once per player), meld {@code zone10:kerker_open}. No level,
 * no other zone. OP and creative always.
 */
public final class Z10KerkerToegang {
    public static final String HQ05 = "zone10_hq05_wiewil";
    private static final Map<UUID, Long> BIJ = new ConcurrentHashMap<>();

    private Z10KerkerToegang() {
    }

    public static boolean beheerder(ServerPlayer p) {
        return p.isCreative() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static boolean mag(ServerPlayer p) {
        return beheerder(p) || open(p);
    }

    /** Without the OP rule (tests, the hint). */
    public static boolean open(ServerPlayer p) {
        return Z10Stand.vlag(p, Z10Ids.VLAG_SCHACHT_NUL);
    }

    /** Cheered up Het Diepste Gat once (the liftkooi, Kiezelbaard in the ploughhouse, the extra verse). */
    public static boolean klaar(ServerPlayer p) {
        return Z10Stand.vlag(p, Z10Ids.VLAG_KERKER_KLAAR);
    }

    /** Opens (with the moment, once) or shuts Schacht Nul for this player. */
    public static void zet(ServerPlayer p, boolean open) {
        if (!open) {
            Z10Stand.zet(p, Z10Ids.VLAG_SCHACHT_NUL, false);
            return;
        }
        if (open(p)) {
            return;
        }
        Z10Stand.zet(p, Z10Ids.VLAG_SCHACHT_NUL, true);
        NpcApi.meld(p, Z10Ids.MELD, "kerker_open");
        for (int i = 1; i <= 3; i++) {
            p.sendSystemMessage(Component.translatable("vadsrijk.zone10kerker.open." + i).withStyle(i == 3 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        }
        if (p.level() instanceof ServerLevel sl) {
            BlockPos d = deur();
            float[] lied = {0.8f, 0.9f, 0.6f, 1.2f};
            for (int i = 0; i < lied.length; i++) {
                sl.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.2f, lied[i]);
            }
            sl.sendParticles(p, ParticleTypes.GLOW, true, false, d.getX() + 0.5, d.getY() + 2.5, d.getZ() + 0.5, 30, 1.2, 0.8, 0.4, 0.01);
            sl.playSound(null, d, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1f, 0.6f);
        }
    }

    /** Where the per-player gate of Schacht Nul is (the land's anchor; the contract's as a fallback). */
    public static BlockPos deur() {
        BlockPos b = Z10WereldPlekken.plek("zone10_schacht_nul");
        return b != null ? b : Z10KerkerPlekken.DEUR_VOOR.south(14);
    }

    /** Every second, near the gate: who did hq05 but never heard Bikkel gets the moment now; the others a line why it is shut. */
    static void bijDeGate(ServerLevel sl, ServerPlayer p) {
        BlockPos d = deur();
        if (p.distanceToSqr(d.getX() + 0.5, d.getY(), d.getZ() + 0.5) > 7 * 7 || open(p)) {
            return;
        }
        if (Questlog.klaar(p, HQ05)) {
            zet(p, true);
            return;
        }
        long nu = sl.getGameTime();
        Long vorig = BIJ.get(p.getUUID());
        if (vorig == null || nu - vorig > 200 || nu < vorig) {
            BIJ.put(p.getUUID(), nu);
            p.sendOverlayMessage(Component.translatable("vadsrijk.zone10kerker.dicht").withStyle(ChatFormatting.GRAY));
        }
    }

    static void registreer() {
        QuestMotor.ACTIES.put(Z10Ids.ACTIE_KERKER, (p, arg) -> zet(p, !"dicht".equals(arg)));
    }
}
