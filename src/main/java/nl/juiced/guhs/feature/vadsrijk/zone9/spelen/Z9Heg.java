package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;

/**
 * Doornguhsje: the hedge and the nap. The hedge has three walls; a feather in it ({@code vr_z9_spel_kietel}) on both sides of each wall. Tickle
 * it and it giggles you to the other side: only you, nothing in the world opens. Going out is ALWAYS free, at every wall, and the feather in the
 * courtyard puts you outside the whole hedge at once: nobody is ever locked in. Meld {@code z9:heg} once per wall per quest.
 */
public final class Z9Heg {
    public static final int MUREN = 3, DROMEN = 14;
    private static final List<String> VEREN = new ArrayList<>();

    static {
        for (int k = 1; k <= MUREN; k++) {
            VEREN.add(buiten(k));
            VEREN.add(binnen(k));
        }
        VEREN.add("z9_02_uitgang");
    }

    private Z9Heg() {
    }

    static String buiten(int k) {
        return "z9_02_heg_" + k;
    }

    static String binnen(int k) {
        return "z9_02_heg_" + k + "_binnen";
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.KIETEL, (p, pos, st) -> kietel(p, Vec3.atBottomCenterOf(pos).subtract(0, 1, 0)));
        SpelBlok.KLIKS.put(SpelBlok.Soort.DUTKUSSEN, (p, pos, st) -> dutje(p));
        for (int k = 1; k <= MUREN; k++) {
            Vec3 a = Z9Plek.van(buiten(k)), b = Z9Plek.van(binnen(k));
            if (a != null && b != null) {
                Z9Deuren.voeg("z9_heg_" + k, BlockPos.containing(Math.min(a.x, b.x) - 2, a.y, Math.min(a.z, b.z) + 1),
                        BlockPos.containing(Math.max(a.x, b.x) + 2, a.y + 2, Math.max(a.z, b.z) - 1), "klik op de veer in de heg (van binnen altijd vrij)", true);
            }
        }
    }

    /** A tickle at the feather nearest to {@code v}. */
    public static boolean kietel(ServerPlayer p, Vec3 v) {
        String id = Z9Plek.dichtst(v, 6, VEREN);
        if (id == null || p.isSpectator()) {
            return false;
        }
        if (p.isPassenger()) {
            Z9Taak.balk(p, "afstappen");
            return false;
        }
        giechel(p);
        if (id.equals("z9_02_uitgang")) {
            naar(p, buiten(1));
            Z9Taak.balk(p, "heg.uit");
            return true;
        }
        int k = id.charAt("z9_02_heg_".length()) - '0';
        if (id.endsWith("_binnen")) {
            naar(p, buiten(k));
            Z9Taak.balk(p, "heg.uit");
            return true;
        }
        naar(p, binnen(k));
        Z9Taak.zeg(p, "heg." + k);
        tel(p, k);
        return true;
    }

    private static void naar(ServerPlayer p, String id) {
        Vec3 v = Z9Plek.nodig(id);
        // (the way you go through the wall: looking on, away from it)
        boolean uit = !id.endsWith("_binnen");
        Z9Taak.zetNeer(p, v, uit ? 0 : 180);
        giechel(p);
    }

    private static void giechel(ServerPlayer p) {
        Z9Taak.level(p).playSound(null, p.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1f, 1.2f);
        Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.7f, 1.6f + p.getRandom().nextFloat() * 0.3f);
        Z9Taak.level(p).sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1, p.getZ(), 14, 0.5, 0.7, 0.5, 0.02);
    }

    /** Counts this wall once for the quest. */
    private static void tel(ServerPlayer p, int k) {
        if (!Questlog.actief(p, "z9_do1_zzz")) {
            Z9Dag.data(p).remove("heg");
            return;
        }
        int bits = Z9Dag.data(p).getIntOr("heg", 0);
        if ((bits >> k & 1) == 0) {
            Z9Dag.data(p).putInt("heg", bits | 1 << k);
            Z9Dag.verhaal(p, "heg");
        }
    }

    // ---- the nap ----------------------------------------------------------------------------------------------------------------------

    /** A nap at the foot of the bed: one dream, another one every day. */
    public static boolean dutje(ServerPlayer p) {
        if (!Z9Dag.na(p, Z9Ids.LAATSTE.get("doorn"))) {
            Z9Taak.balk(p, "dutje.nog");
            return false;
        }
        String nee = Z9Taak.magNiet(p);
        if (nee != null) {
            Z9Taak.balk(p, net.minecraft.network.chat.Component.translatable(nee));
            return false;
        }
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
        Z9Taak.geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 0.6f);
        Z9Dag.gespeeld(p, "dutje");
        Z9Vraag.vertel(p, "vadsrijk.npc.verteller", List.of(Z9Taak.K + "dutje.begin", Z9Taak.K + "droom." + droom(), Z9Taak.K + "dutje.wakker"));
        return true;
    }

    public static int droom() {
        return Z9Dag.vandaag("droom", DROMEN);
    }
}
