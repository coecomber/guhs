package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Z7-RAID: after the clear the horns of the tower play <b>Muzikant Mo's song</b> (VASTELAND_REVAMP ronde 7). Always audible, also
 * before the ambacht slice adds the real track {@link Z7RaidMuziek#MO}: the melody is played as note-block notes from the wall
 * lamps' ring of the Wijsplatform AND from the stair foot outside the tower (the whole Wijstorenplein hears it), flute + harp,
 * with a tuba bass every bar. When the sound {@code guhs:vr.z7raid.muziek.mo} exists it plays once on top (the client ignores an
 * unknown id).
 */
public final class Z7RaidMo {
    /** The tune: semitones (0 = F#3 on a note block, 12 = F#4); -1 = rest. 4 ticks per step. "Vadswatt zingt weer". */
    static final int[] LIED = {
            12, 14, 16, 12, 16, 17, 19, -1, 19, 21, 19, 17, 16, 12, -1, -1,
            12, 14, 16, 12, 9, 12, 14, -1, 14, 16, 14, 12, 11, 12, -1, -1,
            19, 19, 21, 19, 17, 16, 17, -1, 16, 16, 17, 16, 14, 12, 14, -1,
            12, 14, 16, 12, 16, 17, 19, 24, 23, 21, 19, 17, 16, 14, 12, -1};
    static final int[] BAS = {0, 5, 7, 0};
    static final int STAP = 4;
    private static long start = -1;
    /** Gametests: notes played. */
    public static int noten;

    private Z7RaidMo() {
    }

    public static void speel(ServerLevel sl) {
        start = sl.getGameTime();
        noten = 0;
        for (ServerPlayer p : sl.players()) {
            if (Z7RaidPlekken.inToren(p.getX(), p.getY(), p.getZ())) {
                p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("vadsrijk.z7raid.mo").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
            }
        }
        sl.getServer().getPlayerList().getPlayers().forEach(p -> {
            if (p.level() == sl && p.blockPosition().closerThan(Z7RaidPlekken.midden(Z7RaidPlekken.VERDIEPINGEN), 48)) {
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(Holder.direct(SoundEvent.createVariableRangeEvent(Z7RaidMuziek.MO)),
                        SoundSource.RECORDS, p.getX(), p.getY(), p.getZ(), 1f, 1f, sl.getRandom().nextLong()));
            }
        });
    }

    public static boolean speelt() {
        return start >= 0;
    }

    static void stop() {
        start = -1;
    }

    static float toon(int semi) {
        return (float) Math.pow(2, (semi - 12) / 12.0);
    }

    static List<Vec3> bronnen() {
        List<Vec3> l = new ArrayList<>();
        for (int i = 0; i < Z7RaidPlekken.LAMPEN; i += 4) {
            l.add(Vec3.atCenterOf(Z7RaidPlekken.lamp(Z7RaidPlekken.VERDIEPINGEN, i)));
        }
        l.add(Vec3.atCenterOf(Z7RaidPlekken.buiten().above(6)));
        return l;
    }

    static void tick(ServerLevel sl) {
        if (start < 0) {
            return;
        }
        long t = sl.getGameTime() - start;
        if (t % STAP != 0) {
            return;
        }
        int i = (int) (t / STAP);
        if (i >= LIED.length * 2) {   // twice through
            start = -1;
            return;
        }
        int noot = LIED[i % LIED.length];
        List<Vec3> waar = bronnen();
        for (Vec3 v : waar) {
            BlockPos b = BlockPos.containing(v);
            if (!sl.hasChunkAt(b)) {
                continue;
            }
            if (noot >= 0) {
                sl.playSound(null, b, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 2.5f, toon(noot));
                sl.playSound(null, b, SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.RECORDS, 1.2f, toon(noot));
                sl.sendParticles(ParticleTypes.NOTE, v.x, v.y + 0.8, v.z, 1, 0.2, 0.2, 0.2, noot / 24.0);
            }
            if (i % 8 == 0) {
                sl.playSound(null, b, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.RECORDS, 2f, toon(BAS[(i / 8) % BAS.length] + 6));
            }
        }
        if (noot >= 0) {
            noten++;
        }
    }
}
