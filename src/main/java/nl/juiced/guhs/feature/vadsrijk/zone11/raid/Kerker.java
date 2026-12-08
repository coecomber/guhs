package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid, stop 3 (the corridors): De Kale Kerker ("wie wil er nog?"; SPELEN11 5.3; helper Generaal Brie van Bluf). Corridors under the
 * burchtring: hanging cages, cells, everything the Keizer ever took and did not want any more. Patrols of Grijpers with lanterns: who is seen
 * is caught and put back at the last cage (no damage). Every 40 s Brie lets his army of forty-one (four stone soldiers and a cheese horn)
 * march through the north corridor: every patrol looks that way for 8 s; that is when you walk. Three keys hang in the hooks of three jailers:
 * give one a cookie, he has to open his hook to take it, and the key falls. Three keys: the door of the cell hall opens, and Sleutelmeester
 * Mascarpone is there ({@link Mascarpone}; his defeat ends the stop and frees Graaf Piepvel).
 */
final class Kerker extends RaidStuk {
    private final List<UUID> patrouilles = new ArrayList<>(), cipiers = new ArrayList<>();
    final Map<UUID, Long> gezienOp = new HashMap<>();
    int sleutels, brieT;
    long marsTot = -1;
    @Nullable
    private UUID toeter;
    /** Gametests. */
    int gezien, marsen;

    Kerker() {
        super(3);
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        sleutels = 0;
        brieT = Z11Schaal.BRIE_TICKS / 2;
        marsTot = -1;
        toeter = null;
        gezienOp.clear();
        patrouilles.clear();
        cipiers.clear();
        for (int[] m : Z11RaidPlekken.MANDEN[3]) {
            houd(HofDing.zet(sl, HofDing.MAND, 0, Z11RaidPlekken.punt(m), 0));
        }
        houd(Vinger.zet(sl, Vinger.BRIE, Z11RaidPlekken.punt(Z11RaidPlekken.BRIE), -90));
        for (int i = 0; i < Z11Schaal.patrouilles(n()); i++) {
            int[][] p = Z11RaidPlekken.PATROUILLES[i];
            Grijper g = houd(Grijper.patrouille(sl, Z11RaidPlekken.punt(p[0]), Z11RaidPlekken.punt(p[1]), 0));
            if (g != null) {
                patrouilles.add(g.getUUID());
            }
        }
        for (int[] c : Z11RaidPlekken.CIPIERS) {
            Grijper g = houd(Grijper.cipier(sl, Z11RaidPlekken.punt(c), 0));
            if (g != null) {
                cipiers.add(g.getUUID());
            }
        }
        Z11RaidBouw.poort(sl, Z11RaidPlekken.P_CELLEN, true);
        Z11RaidBouw.poort(sl, Z11RaidPlekken.P_PIEPVEL, true);
    }

    @Override
    protected void start(ServerLevel sl) {
        zeg(sl, "brie", "vadsrijk.zone11raid.kerker.start");
    }

    List<Grijper> patrouilles(ServerLevel sl) {
        List<Grijper> l = new ArrayList<>();
        for (UUID u : patrouilles) {
            if (sl.getEntity(u) instanceof Grijper g) {
                l.add(g);
            }
        }
        return l;
    }

    @Nullable
    Vinger brie(ServerLevel sl) {
        for (UUID u : dingen) {
            if (sl.getEntity(u) instanceof Vinger v && v.soort() == Vinger.BRIE) {
                return v;
            }
        }
        return null;
    }

    boolean marcheert(ServerLevel sl) {
        return sl.getGameTime() < marsTot;
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        long nu = sl.getGameTime();
        // Brie's army: the drum warns, then forty-one stone soldiers march; every patrol looks at them
        if (--brieT == Z11Schaal.BRIE_VOOR) {
            Vinger b = brie(sl);
            if (b != null) {
                b.doe("roep", 50);
            }
            zeg(sl, "brie", "vadsrijk.zone11raid.kerker.brie." + sl.getRandom().nextInt(3));
        }
        if (brieT <= 0) {
            brieT = Z11Schaal.BRIE_TICKS;
            mars(sl);
        }
        if (marcheert(sl) && toeter != null && sl.getEntity(toeter) instanceof HofDing t) {
            for (Grijper g : patrouilles(sl)) {
                g.afgeleid(marsTot, t.position());
            }
        }
        // the patrols: who is seen is caught (back to the last cage, no damage)
        for (ServerPlayer p : l) {
            if (Z11RaidPlekken.lokaalX(p.getX()) >= Z11RaidPlekken.CELLEN_X[0] - 1 || nu - gezienOp.getOrDefault(p.getUUID(), -100L) < 40) {
                continue;
            }
            for (Grijper g : patrouilles(sl)) {
                if (g.ziet(sl, p)) {
                    gezien(sl, p, g);
                    break;
                }
            }
        }
    }

    void mars(ServerLevel sl) {
        marsen++;
        long nu = sl.getGameTime();
        marsTot = nu + Z11Schaal.AFGELEID;
        Vec3 van = Z11RaidPlekken.punt(Z11RaidPlekken.MARS_VAN), naar = Z11RaidPlekken.punt(Z11RaidPlekken.MARS_NAAR);
        Vec3 stap = naar.subtract(van).scale(1.0 / Z11Schaal.AFGELEID);
        for (int i = 0; i < 5; i++) {
            HofDing d = houd(HofDing.zet(sl, HofDing.SOLDAAT, i, van.add(-i * 1.6, 0, 0), -90));
            if (d != null) {
                d.vaart = stap;
                d.totT = marsTot + 10;
                if (i == 4) {
                    toeter = d.getUUID();
                }
            }
        }
        sl.playSound(null, van.x, van.y, van.z, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.NEUTRAL, 2f, 1.3f);
        for (Grijper g : patrouilles(sl)) {
            g.afgeleid(marsTot, van);
        }
        for (ServerPlayer p : Z11Raid.leden(sl)) {
            if (Z11Raid.doetMee(p, 3)) {
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.kerker.mars", ChatFormatting.GOLD);
            }
        }
    }

    /** Seen: caught, back to the last cage you passed (no damage). */
    void gezien(ServerLevel sl, ServerPlayer p, Grijper g) {
        gezien++;
        gezienOp.put(p.getUUID(), sl.getGameTime());
        g.anim("grijp");
        g.spreek("vadsrijk.zone11raid.kerker.grijp");
        Vec3 k = Vec3.atBottomCenterOf(Z11RaidPlekken.kooiPlek(Z11RaidPlekken.kooi(p.getX())));
        Z11Raid.naar(p, k, -90);
        Z11RaidBaas.meld(p, "vadsrijk.zone11raid.kerker.gezien", ChatFormatting.RED);
        sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.4f, 0.7f);
    }

    /** A cookie for a jailer: his key falls. */
    boolean sleutel(ServerLevel sl, ServerPlayer p, Grijper g) {
        if (!cipiers.contains(g.getUUID()) || !g.sleutel || !Gaven.neemEen(p, Gaven.KOEKJE)) {
            return false;
        }
        g.neemKoekje(sl);
        sleutels++;
        Vfx.deeltjes(sl, Deeltje.STER, g.position().add(0, 0.5, 0), 12, 0xFFD86A, 0.4, 0.05);
        sl.playSound(null, g.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 1.4f);
        for (ServerPlayer q : Z11Raid.leden(sl)) {
            Z11RaidBaas.meld(q, "vadsrijk.zone11raid.kerker.sleutel", ChatFormatting.GREEN, sleutels, Z11Schaal.SLEUTELS);
        }
        if (sleutels >= Z11Schaal.SLEUTELS) {
            Z11RaidBouw.poort(sl, Z11RaidPlekken.P_CELLEN, false);
            zeg(sl, "brie", "vadsrijk.zone11raid.kerker.open");
        }
        return true;
    }

    boolean cellenOpen() {
        return sleutels >= Z11Schaal.SLEUTELS;
    }

    @Override
    List<Object[]> hud(ServerLevel sl) {
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[] {"vadsrijk.zone11raid.hud.sleutels", Math.min(1f, sleutels / (float) Z11Schaal.SLEUTELS), cellenOpen()});
        if (!cellenOpen()) {
            l.add(new Object[] {marcheert(sl) ? "vadsrijk.zone11raid.hud.mars" : "vadsrijk.zone11raid.hud.brie",
                    marcheert(sl) ? (marsTot - sl.getGameTime()) / (float) Z11Schaal.AFGELEID : 1f - Math.max(0, brieT) / (float) Z11Schaal.BRIE_TICKS, marcheert(sl)});
        }
        return l;
    }
}
