package nl.juiced.guhs.feature.vadsrijk.kern;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;

/**
 * Round 3 (Ronde 19): the tiny "lesson" the first time a character stands on the continent (the arrival in zone 6 after
 * "Land in zicht!", or at login for a character that is there already): a title card "Het vasteland is groot!", two chat lines,
 * and a prompt on the action bar "druk 2x kort na elkaar op [C]" until you leaped twice within {@link #SAMEN} ticks (then "Top!")
 * or {@link #DUUR} ticks passed. Once per character ({@code gezien}: {@value #UITLEG}, {@value #GEDAAN}). Never during a scene,
 * only when standing on the ground.
 */
public final class SprongLes {
    public static final String UITLEG = "sprongles:uitleg", GEDAAN = "sprongles:gedaan";
    public static final int WACHT = 60, SAMEN = 60, DUUR = 20 * 45;
    /** Since when this player stands on the continent (waiting for the lesson), and when the lesson started. */
    static final Map<UUID, Long> OP_CONTINENT = new ConcurrentHashMap<>(), LES = new ConcurrentHashMap<>(), VORIGE = new ConcurrentHashMap<>();

    private SprongLes() {
    }

    /** Every 10 ticks from Knuffelsprong.tick. */
    static void tick(ServerPlayer p, long nu) {
        UUID id = p.getUUID();
        var gezien = Spelers.data(p).gezien;
        if (gezien.contains(GEDAAN)) {
            return;
        }
        Long les = LES.get(id);
        if (les != null) {
            if (nu - les > DUUR) {
                LES.remove(id);
                gezien.add(GEDAAN);   // (ran out: the lesson was shown, never nag again)
                return;
            }
            p.sendOverlayMessage(Component.translatable("vadsrijk.kern.sprongles.probeer", Component.keybind("key.guhs.vr_sprong")).withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        if (gezien.contains(UITLEG) || !Continent.op(p) || RijkScenes.bezig(p)) {
            OP_CONTINENT.remove(id);
            if (gezien.contains(UITLEG)) {
                gezien.add(GEDAAN);   // (logged out mid-lesson: done)
            }
            return;
        }
        long sinds = OP_CONTINENT.computeIfAbsent(id, k -> nu);
        if (nu - sinds >= WACHT && p.onGround()) {
            start(p, nu);
        }
    }

    /** The lesson itself (also the dev command). */
    public static void start(ServerPlayer p, long nu) {
        Spelers.data(p).gezien.add(UITLEG);
        OP_CONTINENT.remove(p.getUUID());
        LES.put(p.getUUID(), nu);
        RijkScenes.titel(p, Component.translatable("vadsrijk.kern.sprongles.titel").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.translatable("vadsrijk.kern.sprongles.onder"), 80, 0x8FD4FF);
        p.sendSystemMessage(Component.translatable("vadsrijk.kern.sprongles.1", Component.keybind("key.guhs.vr_sprong")).withStyle(ChatFormatting.LIGHT_PURPLE));
        p.sendSystemMessage(Component.translatable("vadsrijk.kern.sprongles.2").withStyle(ChatFormatting.GRAY));
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.3f);
    }

    /** A leap with 2 charges (Knuffelsprong): two within {@link #SAMEN} ticks during the lesson = done. */
    static void gesprongen(ServerPlayer p, long nu) {
        UUID id = p.getUUID();
        Long vorige = VORIGE.put(id, nu);
        if (LES.containsKey(id) && vorige != null && nu - vorige <= SAMEN) {
            LES.remove(id);
            Spelers.data(p).gezien.add(GEDAAN);
            p.sendOverlayMessage(Component.translatable("vadsrijk.kern.sprongles.top").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.translatable("vadsrijk.kern.sprongles.top").withStyle(ChatFormatting.GOLD));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        }
    }

    /** Gametests / dev. */
    public static boolean bezig(ServerPlayer p) {
        return LES.containsKey(p.getUUID());
    }

    static void vergeet(UUID id) {
        OP_CONTINENT.remove(id);
        LES.remove(id);
        VORIGE.remove(id);
    }
}
