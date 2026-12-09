package nl.juiced.guhs.feature.vadsrijk.zone11.afwerking;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;

/**
 * Zone 11, the finishing slice: the cosmetics of Het Keizerrijk that nobody built (SPELEN11 5.5 and 6.7), the same way as zone 10's
 * Vingerhoedje (zone10/afwerking/Z10Sierkleding):
 * <ul>
 * <li>hat <b>Grijphaakje</b> ({@link #GRIJPHAAKJE}, a little hook with a flower in it) and trail <b>Sokjes</b> ({@link #SOKJES}, little socks
 * behind you): the raid's clear chest sets {@code zone11raid:grijphaakje} / {@code zone11raid:sokjes} in {@code SpelerData.gezien} (5 %, not on the
 * first clear; zone11/raid/Z11RaidLoot);</li>
 * <li>hat <b>Precies Passend Kroontje</b> ({@link #KROONTJE}, a crown that is too small and fits exactly): the finale's reward, for everybody who
 * gave the Keizer his koek ({@code extra("zone11finale").klaar}) or holds {@code keizer_verslagen} (the frozen Z11Stand flag the finale sets in
 * {@code het_oog}). Read by string, never through the finale's classes.</li>
 * </ul>
 * The flags become unlocks here ({@link #check}: on login and every 100 ticks for players in the Vadsrijk), through {@link Kledingkast#geheim}
 * (sources {@code geheim:<id>}). Drawing: kleding/client/Effecten (the trail, marked z11-afwerking) and the hat models
 * {@code vr_t_kleding_accessoire_zone11_<kroontje|grijphaakje>} (tools/features/vadsrijk_zone11_afwerking.py). Texts
 * {@code vadsrijk.kleding.ding.<soort>.<naam>[.bron]}.
 */
public final class Z11Sierkleding {
    public static final String KROONTJE = "accessoire:zone11_kroontje", GRIJPHAAKJE = "accessoire:zone11_grijphaakje", SOKJES = "spoor:zone11_sokjes";
    /** The raid's gezien-flags -> geheim id (the cosmetic's source is {@code geheim:<id>}). */
    public static final Map<String, String> VLAGGEN = new LinkedHashMap<>();
    public static final String GEHEIM_KROONTJE = "zone11finale_kroontje";
    public static final int ZONE = 11;

    static {
        VLAGGEN.put("zone11raid:grijphaakje", "zone11raid_grijphaakje");
        VLAGGEN.put("zone11raid:sokjes", "zone11raid_sokjes");
    }

    private Z11Sierkleding() {
    }

    static void register() {
        Cosmetica.registreer(new Cosmetica.Ding(KROONTJE, Cosmetica.Soort.ACCESSOIRE, "geheim:" + GEHEIM_KROONTJE, null, 0, ZONE));
        Cosmetica.registreer(new Cosmetica.Ding(GRIJPHAAKJE, Cosmetica.Soort.ACCESSOIRE, "geheim:zone11raid_grijphaakje", null, 0, ZONE));
        Cosmetica.registreer(new Cosmetica.Ding(SOKJES, Cosmetica.Soort.SPOOR, "geheim:zone11raid_sokjes", null, 0, ZONE));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                check(p);
            }
        });
        nl.juiced.guhs.world.TikWacht.post("Z11Sierkleding", e -> {
            if (e.getServer().getTickCount() % 100 != 43) {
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

    /** True once this character finished the finale: the Keizer got his koek, or the flag of hq17 is on. */
    public static boolean finaleKlaar(ServerPlayer p) {
        return Spelers.data(p).extra(Z11Ids.FINALE_DATA).getBooleanOr("klaar", false) || Z11Stand.vlag(p, Z11Ids.VLAG_KEIZER);
    }

    /** Turns the raid's flags and the finale into the cosmetics. Returns how many were new. */
    public static int check(ServerPlayer p) {
        int nieuw = 0;
        var gezien = Spelers.data(p).gezien;
        for (Map.Entry<String, String> e : VLAGGEN.entrySet()) {
            if (gezien.contains(e.getKey()) && Kledingkast.geheim(p, e.getValue())) {
                nieuw++;
            }
        }
        if (finaleKlaar(p) && Kledingkast.geheim(p, GEHEIM_KROONTJE)) {
            nieuw++;
        }
        return nieuw;
    }
}
