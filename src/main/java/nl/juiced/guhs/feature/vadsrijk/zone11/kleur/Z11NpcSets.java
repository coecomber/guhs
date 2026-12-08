package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Zone 11 kleur, layer C (BOUWPLAN11 4.2): two npc sets per land. An entity with the tag {@code zone11_set:<ring>:voor} is only sent to
 * players whose ring is NOT freed (for them, at its spot: behind the wave it goes), one with {@code zone11_set:<ring>:na} only to those who
 * freed it. The entity tracker asks {@code Entity#broadcastToPlayer} (mixin {@code RingZichtMixin}, one line); {@link #kijkOpnieuw} makes it ask
 * again when a flag flips and while a wave runs. Other slices only add the tag ({@link #tag}); nothing else to call.
 */
public final class Z11NpcSets {
    public static final String VOORVOEGSEL = "zone11_set:";

    private Z11NpcSets() {
    }

    /** The tag for a set member: ring 1..5, {@code na} = the freed set. */
    public static String tag(int ring, boolean na) {
        return VOORVOEGSEL + ring + (na ? ":na" : ":voor");
    }

    /** {ring, 1 = na / 0 = voor}, or null when the entity is in no set. */
    @Nullable
    static int[] lees(Set<String> tags) {
        if (tags.isEmpty()) {
            return null;
        }
        for (String t : tags) {
            if (t.length() >= 15 && t.startsWith(VOORVOEGSEL)) {
                int ring = t.charAt(11) - '0';
                if (ring < 1 || ring > 5 || t.charAt(12) != ':') {
                    continue;
                }
                String rest = t.substring(13);
                if (rest.equals("na")) {
                    return new int[] {ring, 1};
                }
                if (rest.equals("voor")) {
                    return new int[] {ring, 0};
                }
            }
        }
        return null;
    }

    /** May this player's game know about this entity (as far as the sets go)? */
    public static boolean magZien(ServerPlayer p, Entity e) {
        if (e instanceof Player) {
            return true;
        }
        int[] s = lees(e.entityTags());
        if (s == null) {
            return true;
        }
        boolean vrij = Z11Kleur.vrijOp(p, s[0], e.getX(), e.getZ());
        return (s[1] == 1) == vrij;
    }

    /** The tracker looks again for this player now (a flag flipped, or the wave moved on). */
    static void kijkOpnieuw(ServerPlayer p) {
        if (p.connection != null && p.level() != null) {
            try {
                p.level().getChunkSource().move(p);
            } catch (RuntimeException e) {
                // (a test player that is not tracked)
            }
        }
    }
}
