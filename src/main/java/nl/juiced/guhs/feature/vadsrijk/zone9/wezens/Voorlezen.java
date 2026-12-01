package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierEntity;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;

/**
 * The Boekenwurmpje reads to you when you pet it (empty hand, right-click at it): one sentence of "Het einde dat geen zin meer had" per
 * click ({@code vadsrijk.z9verhaal.strook.<1..32>}, slice verhaal), from the first to the last, in a text line above the pet and in the
 * chat of everybody near (who is near may listen). Every seventh time it eats a comma instead. Kept per player until he logs out.
 */
public final class Voorlezen {
    public static final String PET = "boekenwurmpje", ZIN = "vadsrijk.z9verhaal.strook.";
    /** How near the pet must be, how far others hear it. */
    public static final double BEREIK = 5, HOREN = 10;
    private static final Map<UUID, Integer> BLADZIJ = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAATST = new ConcurrentHashMap<>();

    private Voorlezen() {
    }

    static void klik(ServerPlayer p) {
        HuisdierEntity h = Huisdieren.uit(p);
        if (h == null || !PET.equals(h.soortId()) || h.distanceTo(p) > BEREIK || !(p.level() instanceof ServerLevel sl)) {
            return;
        }
        long nu = sl.getGameTime();
        Long vorig = LAATST.put(p.getUUID(), nu);
        if (vorig != null && nu - vorig < 8 && nu >= vorig) {
            return;
        }
        Component zin = volgende(p.getUUID());
        Component regel = Component.translatable("vadsrijk.z9wezens.wurm.blad", zin).withStyle(ChatFormatting.GREEN);
        for (ServerPlayer q : sl.players()) {
            if (q.distanceTo(h) <= HOREN) {
                q.sendSystemMessage(regel);
            }
        }
        nl.juiced.guhs.feature.vadsrijk.kern.Getallen.tekst(sl, h.getX(), h.getY() + 1.2, h.getZ(), zin, 0.8f);
        sl.sendParticles(ParticleTypes.HEART, h.getX(), h.getY() + 0.9, h.getZ(), 1, 0.2, 0.1, 0.2, 0);
        sl.playSound(null, h.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1f, 1.3f);
    }

    /** What it reads now for this player, and one page further. */
    static Component volgende(UUID p) {
        int n = BLADZIJ.merge(p, 1, Integer::sum) - 1;
        if (n % 8 == 7) {
            return Component.translatable("vadsrijk.z9wezens.wurm.burp");
        }
        int k = (n - n / 8) % Z9Ids.STROOKJES + 1;
        return Component.translatable(Language.getInstance().has(ZIN + k) ? ZIN + k : "vadsrijk.z9wezens.wurm.burp");
    }

    static void vergeet(UUID p) {
        BLADZIJ.remove(p);
        LAATST.remove(p);
    }
}
