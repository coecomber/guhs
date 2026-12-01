package nl.juiced.guhs.feature.vadsrijk.zone9.spullen.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9Kleren;
import nl.juiced.guhs.feature.vadsrijk.zone9.spullen.Z9KlerenPayloads;

/** Client: what everyone wears on feet, legs and chest, what you have, and the rows of the wardrobe's tab "Kleren". */
public final class Z9KlerenCache {
    private static final Map<UUID, CompoundTag> UITERLIJK = new ConcurrentHashMap<>();
    private static final CompoundTag LEEG = new CompoundTag();
    private static CompoundTag kast = LEEG;

    /** A row in the wardrobe. {@code regel}: what the piece says about itself (have it) or how to get it. */
    public record Rij(Component naam, Component regel, boolean heb, boolean aan, Runnable klik) {
    }

    private Z9KlerenCache() {
    }

    static void zet(UUID u, CompoundTag t) {
        UITERLIJK.put(u, t);
    }

    static void kast(CompoundTag t) {
        kast = t;
    }

    static void wis() {
        UITERLIJK.clear();
        kast = LEEG;
    }

    /** (read only) */
    static CompoundTag van(UUID u) {
        return UITERLIJK.getOrDefault(u, LEEG);
    }

    /** Is this piece on loan to that player now? */
    public static boolean leent(UUID u, String id) {
        String l = van(u).getStringOr("leen", "");
        return !l.isEmpty() && List.of(l.split(",")).contains(id);
    }

    /** What to draw at a place: a loan first, else the own choice ("" = nothing). */
    static String aan(UUID u, Z9Kleren.Plek plek) {
        CompoundTag t = van(u);
        for (String id : t.getStringOr("leen", "").split(",")) {
            Z9Kleren.Stuk s = Z9Kleren.STUKKEN.get(id);
            if (s != null && s.plek() == plek) {
                return id;
            }
        }
        return t.getStringOr(plek.id(), "");
    }

    /** A hat on loan ("" = none). */
    static String hoed(UUID u) {
        for (String id : van(u).getStringOr("leen", "").split(",")) {
            if (Z9Kleren.HOOFD.containsKey(id)) {
                return id;
            }
        }
        return "";
    }

    // ---- the wardrobe's tab ----------------------------------------------------------------------------------------------------------
    private static boolean heb(String id) {
        return kast.getCompoundOrEmpty("heeft").getBooleanOr(id, false);
    }

    /** Is there anything to show in the tab (you have a piece, or the zone is open)? */
    public static boolean tabZichtbaar() {
        return kast.getBooleanOr("open", false) || Z9Kleren.STUKKEN.keySet().stream().anyMatch(Z9KlerenCache::heb);
    }

    public static List<Rij> rijen() {
        List<Rij> l = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return l;
        }
        CompoundTag nu = van(mc.player.getUUID());
        for (Z9Kleren.Stuk s : Z9Kleren.STUKKEN.values()) {
            boolean heb = heb(s.id());
            if (s.plek() == Z9Kleren.Plek.RUG || !heb && !kast.getBooleanOr("open", false)) {
                continue;
            }
            boolean aan = nu.getStringOr(s.plek().id(), "").equals(s.id());
            l.add(new Rij(Component.translatable(s.naamKey()), Component.translatable(s.naamKey() + (heb ? ".grap" : ".bron")), heb, aan,
                    () -> ClientPacketDistributor.sendToServer(new Z9KlerenPayloads.Kies(s.plek().id(), aan ? "" : s.id()))));
        }
        return l;
    }
}
