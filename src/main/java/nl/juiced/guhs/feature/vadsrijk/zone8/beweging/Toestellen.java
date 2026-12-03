package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Z8-BEWEGING: the clickable things of the zone ({@link Z8Toestel}) and what a click does. They are put back whenever a player comes
 * near their spot (like an NPC), at the builder's own anchor; nothing of the map changes.
 */
public final class Toestellen {
    static final String SLEUTEL = "vr_z8beweging_halte";
    static final String K = Z8BewegingRegistry.K + "toestel.";

    /** How it looks (client) and what it is. */
    public enum Soort { KABEL, GLIJBAAN, STEIGER, KATROL, GEWICHTEN, LESSENAAR }

    public record Toestel(String id, Soort soort, String plek, String rit) {
    }

    public static final Map<String, Toestel> ALLE = new LinkedHashMap<>();

    private static void t(String id, Soort s, String plek, String rit) {
        ALLE.put(id, new Toestel(id, s, plek, rit));
    }

    static {
        t("vliegbaan_1", Soort.KABEL, "z8_vliegbaan_1", "vliegbaan_1");
        t("vliegbaan_2", Soort.GLIJBAAN, "z8_vliegbaan_2", "vliegbaan_2");
        t("vliegbaan_3", Soort.GLIJBAAN, "z8_vliegbaan_3", "vliegbaan_3");
        t("lange_baan", Soort.KABEL, "z8_lange_baan", "lange_baan");
        t("steiger", Soort.STEIGER, "z8_steiger", "zwaan_rond");
        t("katrol_1", Soort.KATROL, "z8_katrol_1", "");
        t("katrol_2", Soort.KATROL, "z8_katrol_2", "");
        t("katrol_3", Soort.KATROL, "z8_katrol_3", "");
        t("puzzel_hert", Soort.GEWICHTEN, "z8_puzzel_hert", "");
        t("puzzel_zwaan", Soort.LESSENAAR, "z8_puzzel_zwaan", "");
    }

    private static final Map<String, UUID> STAAT = new HashMap<>();
    /** The garden-swan stops in the menu of the jetty. */
    private static final int STOP = 99;

    private Toestellen() {
    }

    static void init() {
        Praat.luister(SLEUTEL, Toestellen::antwoord);
    }

    /** Every second: a thing stands wherever a player is near (and zone 8 is open). */
    static void tik(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (Toestel t : ALLE.values()) {
            BlockPos b = Banen.plek(t.plek());
            Entity e = STAAT.get(t.id()) == null ? null : sl.getEntity(STAAT.get(t.id()));
            boolean nodig = b != null && ZonePoort.open() >= Z8Ids.ZONE && sl.isLoaded(b) && sl.players().stream().anyMatch(p -> p.distanceToSqr(Vec3.atCenterOf(b)) < 80 * 80);
            if (!nodig) {
                if (e != null && (b == null || ZonePoort.open() < Z8Ids.ZONE)) {
                    e.discard();
                }
            } else if (e == null || e.isRemoved()) {
                for (Z8Toestel oud : sl.getEntitiesOfClass(Z8Toestel.class, new net.minecraft.world.phys.AABB(b).inflate(6))) {
                    if (oud.toestel().equals(t.id())) {
                        oud.discard();
                    }
                }
                Z8Toestel n = Z8BewegingRegistry.TOESTEL.get().create(sl, EntitySpawnReason.EVENT);
                if (n != null) {
                    n.zet(t.id());
                    n.snapTo(b.getX() + 0.5, Npcs.vloer(sl, b), b.getZ() + 0.5, Banen.yaw(t.plek()), 0);
                    sl.addFreshEntity(n);
                    STAAT.put(t.id(), n.getUUID());
                }
            }
        }
    }

    /** A click on one. */
    static void klik(ServerPlayer p, String id) {
        Toestel t = ALLE.get(id);
        if (t == null || p.getVehicle() instanceof BaanZitje) {
            return;
        }
        switch (t.soort()) {
            case KABEL, GLIJBAAN -> Z8Banen.start(p, t.rit());
            case STEIGER -> {
                if (nl.juiced.guhs.feature.vadsrijk.npc.Questlog.actief(p, "z8_zn3_premiere") && !BewegingData.opgelost(p, "zwaan")) {
                    zeg(p, K + "steiger.lessenaar", ChatFormatting.YELLOW);   // 1.12.3 (Luc): the ring is set at the lectern, not here
                }
                Praat.scene(p, SLEUTEL, List.of(new Praat.Regel(null, K + "steiger", K + (BewegingData.opgelost(p, "zwaan") ? "steiger.ballet" : "steiger.vraag"))),
                        new Praat.Optie(0, K + "steiger.rond"), new Praat.Optie(STOP, K + "blijf"));
            }
            case KATROL -> Z8Puzzels.katrol(p, id.charAt(id.length() - 1) - '0');
            case GEWICHTEN -> Z8Puzzels.open(p, "hert");
            case LESSENAAR -> Z8Puzzels.open(p, "zwaan");
        }
    }

    private static void antwoord(ServerPlayer p, Entity spreker, int optie) {
        if (optie < 0) {
            return;
        }
        Praat.sluit(p);
        if (optie == 0) {
            Z8Banen.start(p, "zwaan_rond");
        }
    }

    static void zeg(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendSystemMessage(Component.translatable(key, args).withStyle(kleur));
    }
}
