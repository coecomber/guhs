package nl.juiced.guhs.feature.vadsrijk.zone10.afwerking;

import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;

/**
 * Zone 10, the finishing slice: the rare cosmetics of De Holle Berg that nobody built (SPELEN10 4.5 and 5.5):
 * <ul>
 * <li>hat <b>Vingerhoedje</b> ({@link #VINGERHOEDJE}) and trail <b>Duimafdrukjes</b> ({@link #DUIMAFDRUKJES}): the raid's clear chest sets the flags
 * {@code zone10raid:vingerhoedje} / {@code zone10raid:duimafdrukjes} in {@code SpelerData.gezien} (5 %, not on the first clear; zone10/raid/Z10RaidLoot);</li>
 * <li>aura <b>Lamp van Knipperlicht</b> ({@link #LAMP}): a carried lamp that blinks the work song's beat (kort, kort, kort, lang) while you stand
 * still; Knipperlicht's chest in De Diepe Mijn sets {@code zone10kerker:lamp} ({@link #lampKans}, 5 %, not on the first kill).</li>
 * </ul>
 * The flags become unlocks here ({@link #check}: on login and every 100 ticks for players in the Vadsrijk), through {@link Kledingkast#geheim}
 * (sources {@code geheim:<id>}). The drawing: kleding/client/Effecten (trail, aura) and the hat model {@code vr_t_kleding_accessoire_zone10_vingerhoedje}
 * (tools/features/zone10_afwerking_sier.py). Texts {@code vadsrijk.kleding.ding.<soort>.<naam>[.bron]}, {@code vadsrijk.zone10afwerking.*}.
 */
public final class Z10Sierkleding {
    public static final String VINGERHOEDJE = "accessoire:zone10_vingerhoedje", DUIMAFDRUKJES = "spoor:zone10_duimafdrukjes", LAMP = "aura:zone10_knipperlicht";
    /** gezien-flag -> geheim id (the cosmetic's source is {@code geheim:<id>}). */
    public static final Map<String, String> VLAGGEN = Map.of("zone10raid:vingerhoedje", "zone10raid_vingerhoedje", "zone10raid:duimafdrukjes",
            "zone10raid_duimafdrukjes", "zone10kerker:lamp", "zone10kerker_lamp");
    public static final String VLAG_LAMP = "zone10kerker:lamp";
    /** The lamp's chance per Knipperlicht chest (not the first kill). */
    public static final double KANS_LAMP = 0.05;
    public static final int ZONE = 10;

    private Z10Sierkleding() {
    }

    static void register() {
        Cosmetica.registreer(new Cosmetica.Ding(VINGERHOEDJE, Cosmetica.Soort.ACCESSOIRE, "geheim:zone10raid_vingerhoedje", null, 0, ZONE));
        Cosmetica.registreer(new Cosmetica.Ding(DUIMAFDRUKJES, Cosmetica.Soort.SPOOR, "geheim:zone10raid_duimafdrukjes", null, 0, ZONE));
        Cosmetica.registreer(new Cosmetica.Ding(LAMP, Cosmetica.Soort.AURA, "geheim:zone10kerker_lamp", null, 0, ZONE));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                check(p);
            }
        });
        nl.juiced.guhs.world.TikWacht.post("Z10Sierkleding", e -> {
            if (e.getServer().getTickCount() % 100 != 41) {
                return;
            }
            ServerLevel sl = Vadsrijk.level(e.getServer());
            if (sl != null) {
                for (ServerPlayer p : sl.players()) {
                    check(p);
                }
            }
        });
    }

    /** Turns the raid's and the mine's flags into the cosmetics. Returns how many were new. */
    public static int check(ServerPlayer p) {
        int nieuw = 0;
        var gezien = Spelers.data(p).gezien;
        for (Map.Entry<String, String> e : VLAGGEN.entrySet()) {
            if (gezien.contains(e.getKey()) && Kledingkast.geheim(p, e.getValue())) {
                nieuw++;
            }
        }
        return nieuw;
    }

    /**
     * Knipperlicht's chest (one line in zone10/kerker/Z10KerkerLoot.kist, z10-afwerking): not the first kill, {@link #KANS_LAMP}: the flag, a line for
     * everybody, and the lamp at once. True = it fell.
     */
    public static boolean lampKans(ServerPlayer p, boolean eerste, RandomSource r) {
        if (eerste || r.nextDouble() >= KANS_LAMP || !Spelers.data(p).gezien.add(VLAG_LAMP)) {
            return false;
        }
        if (p.level() instanceof ServerLevel sl) {
            sl.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vadsrijk.zone10afwerking.lamp.gevonden", p.getDisplayName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
        check(p);
        return true;
    }
}
