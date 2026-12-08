package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Telegraaf;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid, stop 1: De Wachtrij ("achteraan aansluiten"; SPELEN11 5.1; helper Hertogin Ringeling). A huge zigzag hall: the queue to the
 * throne, three rooms of railings. Grijpers hang from rails at the ceiling and let their hooks down: Ringeling drops stars where a hook will
 * land (2 s before, solo 3 s). Who is grabbed hangs 3 s on the hook: a teammate who gives him a sock (right mouse button with a sock on him)
 * hands him down on his spot; else he is put at the back of the queue (the start of this room). Solo: your own second sock frees you after 2 s.
 * A Grijper with a gift in his hook is surprised for 6 s and can be cheered up; every room's Grijpers cheered up = its gate opens (the wave).
 * At the end the loket of Rijbewaarder Edammer-de-Oudere: "Nummer? U heeft geen nummer. U kunt niet... o. U heeft een koekje." A cookie
 * through the hatch, a stamp, "Volgende." and the door to De Loketzaal opens.
 */
final class Wachtrij extends RaidStuk {
    /** The room the queue is in now (0..2), 3 = the loket room. */
    int zaal;
    private final List<UUID> grijpers = new ArrayList<>();
    private int haakT;
    private final List<Haak> haken = new ArrayList<>();
    /** Who hangs on a hook: until when, where he was grabbed, since when. */
    final Map<UUID, long[]> hangt = new HashMap<>();
    private final Map<UUID, Vec3> hangPlek = new HashMap<>();
    boolean loketOpen;
    /** Gametests. */
    int gegrepen, losgemaakt, achteraan;

    private record Haak(Vec3 plek, long landt) {
    }

    Wachtrij() {
        super(1);
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        zaal = 0;
        loketOpen = false;
        haken.clear();
        hangt.clear();
        hangPlek.clear();
        haakT = 20 * 6;
        for (int[] m : Z11RaidPlekken.MANDEN[1]) {
            houd(HofDing.zet(sl, HofDing.MAND, 0, Z11RaidPlekken.punt(m), 0));
        }
        for (int z = 0; z < 3; z++) {   // a few hollow guhs in the queue (decor: a gift and they step aside, smiling)
            int[] r = Z11RaidPlekken.ZALEN[z];
            for (int i = 0; i < 2; i++) {
                int baan = Z11RaidPlekken.BANEN[(z + i) % 3];
                houd(HofDing.zet(sl, HofDing.HOLLE_GUH, i, Z11RaidPlekken.punt(new int[] {r[0] + 14 + i * 22, 0, baan + 2}), 90));
            }
        }
        houd(HofDing.zet(sl, HofDing.EDAMMER, 0, Z11RaidPlekken.punt(Z11RaidPlekken.LOKET), 90));
        houd(Vinger.zet(sl, Vinger.RINGELING, ringelingPlek(0), -90));
        grijpersVoor(sl, 0);
    }

    private static Vec3 ringelingPlek(int zaal) {
        int[] s = Z11RaidPlekken.ZAAL_START[Math.min(2, zaal)];
        return Z11RaidPlekken.punt(new int[] {s[0] + 3, 0, s[2] > 0 ? 13 : -13});
    }

    /** The Grijpers of a room, on the rails over its lanes. */
    void grijpersVoor(ServerLevel sl, int z) {
        grijpers.clear();
        int[] r = Z11RaidPlekken.ZALEN[z];
        int n = Z11Schaal.grijpers(n());
        for (int i = 0; i < n; i++) {
            int baan = Z11RaidPlekken.BANEN[i % 3];
            Vec3 a = Z11RaidPlekken.punt(new int[] {r[0] + 3, 1, baan}), b = Z11RaidPlekken.punt(new int[] {r[1] - 3, 1, baan});
            Grijper g = houd(Grijper.haak(sl, a, b, 0, (i * 0.37) % 1.0));
            if (g != null) {
                grijpers.add(g.getUUID());
                if (testFilter != null) {
                    g.testFilter = testFilter;
                }
            }
        }
    }

    @Nullable
    Vinger ringeling(ServerLevel sl) {
        for (UUID u : dingen) {
            if (sl.getEntity(u) instanceof Vinger v && v.soort() == Vinger.RINGELING) {
                return v;
            }
        }
        return null;
    }

    @Override
    protected void start(ServerLevel sl) {
        zeg(sl, "ringeling", "vadsrijk.zone11raid.wachtrij.start");
    }

    /** Grijpers of the room still to cheer up. */
    int over(ServerLevel sl) {
        int n = 0;
        for (UUID u : grijpers) {
            if (sl.getEntity(u) instanceof Grijper g && !g.geplofd()) {
                n++;
            }
        }
        return n;
    }

    List<Grijper> grijpers(ServerLevel sl) {
        List<Grijper> l = new ArrayList<>();
        for (UUID u : grijpers) {
            if (sl.getEntity(u) instanceof Grijper g && !g.geplofd()) {
                l.add(g);
            }
        }
        return l;
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        long nu = sl.getGameTime();
        // the room's Grijpers all cheered up: its gate opens
        if (zaal <= 2 && !grijpers.isEmpty() && over(sl) == 0) {
            zaalKlaar(sl);
        }
        // who hangs
        for (UUID u : List.copyOf(hangt.keySet())) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(u);
            long[] h = hangt.get(u);
            if (p == null) {
                hangt.remove(u);
                continue;
            }
            Vec3 v = hangPlek.get(u);
            if (nu >= h[0]) {
                achteraan(sl, p);
            } else if (v != null) {
                p.teleportTo(v.x, v.y + 2.2, v.z);
                p.setDeltaMovement(Vec3.ZERO);
                p.resetFallDistance();
            }
        }
        // the hooks that are on their way down
        for (Haak k : List.copyOf(haken)) {
            if (nu >= k.landt) {
                haken.remove(k);
                land(sl, k.plek, l);
            }
        }
        if (zaal > 2) {
            return;
        }
        if (--haakT <= 0) {
            haakT = Z11Schaal.haakTicks(n());
            List<ServerPlayer> hier = new ArrayList<>();
            for (ServerPlayer p : l) {
                if (!hangt.containsKey(p.getUUID()) && Z11RaidPlekken.zaal(p.getX(), p.getZ()) == zaal) {
                    hier.add(p);
                }
            }
            java.util.Collections.shuffle(hier, new java.util.Random(sl.getRandom().nextLong()));
            for (int i = 0; i < Math.min(Z11Schaal.haken(hier.size()), hier.size()); i++) {
                ster(sl, hier.get(i).position());
            }
        }
    }

    /** Ringeling drops a star where a hook will land. */
    void ster(ServerLevel sl, Vec3 v) {
        int t = Z11Schaal.sterTicks(n());
        Vec3 p = new Vec3(v.x, Z11RaidPlekken.anker().getY(), v.z);
        haken.add(new Haak(p, sl.getGameTime() + t));
        Telegraaf.cirkel(sl, p, 1.7, t, Telegraaf.GEEL);
        Vfx.deeltjes(sl, Deeltje.STER, p.add(0, 3, 0), 12, 0xFFE89A, 0.6, 0.02);
        sl.playSound(null, p.x, p.y, p.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.2f, 1.4f);
        Vinger r = ringeling(sl);
        if (r != null && sl.getRandom().nextInt(3) == 0) {
            r.doe("zweef", 30);
        }
        Grijper g = null;   // the nearest Grijper lowers his hook
        double bd = Double.MAX_VALUE;
        for (Grijper q : grijpers(sl)) {
            double d = q.distanceToSqr(p);
            if (d < bd && !q.verbaasd()) {
                bd = d;
                g = q;
            }
        }
        if (g != null) {
            g.anim("grijp");
        }
    }

    /** A hook lands: who stands on the star hangs. */
    void land(ServerLevel sl, Vec3 v, List<ServerPlayer> l) {
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.6f, 0.6f);
        sl.sendParticles(ParticleTypes.CRIT, v.x, v.y + 0.3, v.z, 10, 0.6, 0.1, 0.6, 0.05);
        for (ServerPlayer p : l) {
            double dx = p.getX() - v.x, dz = p.getZ() - v.z;
            if (dx * dx + dz * dz <= 1.7 * 1.7 && Math.abs(p.getY() - v.y) < 2 && !hangt.containsKey(p.getUUID())) {
                grijp(sl, p);
            }
        }
    }

    void grijp(ServerLevel sl, ServerPlayer p) {
        gegrepen++;
        long nu = sl.getGameTime();
        hangt.put(p.getUUID(), new long[] {nu + Z11Schaal.hangTicks(n()), nu});
        hangPlek.put(p.getUUID(), p.position());
        Z11RaidBaas.meld(p, n() == 1 ? "vadsrijk.zone11raid.wachtrij.hangt.solo" : "vadsrijk.zone11raid.wachtrij.hangt", ChatFormatting.RED);
        for (ServerPlayer q : Z11Raid.leden(sl)) {
            if (q != p && q.distanceToSqr(p) < 40 * 40) {
                Z11RaidBaas.meld(q, "vadsrijk.zone11raid.wachtrij.aangeven", ChatFormatting.GOLD, p.getDisplayName());
            }
        }
    }

    boolean hangt(ServerPlayer p) {
        return hangt.containsKey(p.getUUID());
    }

    /** A sock for who hangs: down again, on his own spot. */
    boolean los(ServerLevel sl, ServerPlayer p, @Nullable ServerPlayer gever) {
        long[] h = hangt.get(p.getUUID());
        if (h == null) {
            return false;
        }
        if (gever == p && sl.getGameTime() - h[1] < Z11Schaal.ZELF_LOS) {
            Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wachtrij.zelf.nog", ChatFormatting.GRAY);
            return false;
        }
        losgemaakt++;
        hangt.remove(p.getUUID());
        Vec3 v = hangPlek.remove(p.getUUID());
        if (v != null) {
            p.teleportTo(v.x, v.y, v.z);
        }
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        Vfx.deeltjes(sl, Deeltje.HART, p.position().add(0, 1.6, 0), 5, 0xFF8AC0, 0.4, 0.03);
        sl.playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1f, 1.2f);
        Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wachtrij.los", ChatFormatting.GREEN);
        return true;
    }

    /** Hung too long: at the back of the queue. */
    void achteraan(ServerLevel sl, ServerPlayer p) {
        achteraan++;
        hangt.remove(p.getUUID());
        hangPlek.remove(p.getUUID());
        int z = Math.max(0, Math.min(2, Math.min(zaal, Math.max(0, Z11RaidPlekken.zaal(p.getX(), p.getZ())))));
        Z11Raid.naar(p, Vec3.atBottomCenterOf(Z11RaidPlekken.zaalStart(z)), -90);
        Z11RaidBaas.meld(p, "vadsrijk.zone11raid.wachtrij.achteraan", ChatFormatting.GOLD);
    }

    /** All Grijpers of this room cheered up: its gate opens, the next room's come. */
    void zaalKlaar(ServerLevel sl) {
        int gate = zaal == 0 ? Z11RaidPlekken.P_ZAAL2 : zaal == 1 ? Z11RaidPlekken.P_ZAAL3 : Z11RaidPlekken.P_LOKET;
        Z11RaidBouw.poort(sl, gate, false);
        zaal++;
        grijpers.clear();
        for (ServerPlayer p : Z11Raid.leden(sl)) {
            Z11RaidBaas.meld(p, zaal <= 2 ? "vadsrijk.zone11raid.wachtrij.zaal" : "vadsrijk.zone11raid.wachtrij.loket", ChatFormatting.GREEN, zaal + 1);
        }
        Vinger r = ringeling(sl);
        if (r != null) {
            Vec3 v = ringelingPlek(Math.min(2, zaal));
            r.snapTo(v.x, v.y, v.z, -90, 0);
            r.doe("blij", 40);
        }
        if (zaal <= 2) {
            grijpersVoor(sl, zaal);
            zeg(sl, "ringeling", "vadsrijk.zone11raid.wachtrij.ringeling." + zaal);
        } else {
            zeg(sl, "edammer", "vadsrijk.zone11raid.loket.roep");
        }
    }

    /** The hatch of Edammer-de-Oudere: a cookie, a stamp, "Volgende." */
    void loket(ServerLevel sl, ServerPlayer p, int gave) {
        if (zaal < 3 || loketOpen) {
            Z11RaidBaas.meld(p, loketOpen ? "vadsrijk.zone11raid.loket.al" : "vadsrijk.zone11raid.loket.dicht", ChatFormatting.GRAY);
            return;
        }
        if (gave != Gaven.KOEKJE) {
            zeg(sl, "edammer", "vadsrijk.zone11raid.loket.nummer");
            return;
        }
        if (!Gaven.neemEen(p, Gaven.KOEKJE)) {
            return;
        }
        loketOpen = true;
        zeg(sl, "edammer", "vadsrijk.zone11raid.loket.koekje");
        Vec3 v = Z11RaidPlekken.punt(Z11RaidPlekken.LOKET);
        sl.playSound(null, v.x, v.y, v.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5f, 1.8f);
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v.add(0, 1.5, 0), 20, 0xFFD86A, 0.6, 0.06);
        later(30, () -> {
            zeg(sl, "edammer", "vadsrijk.zone11raid.loket.volgende");
            Z11Raid.halteKlaar(sl, 1);
        });
    }

    /** A hollow guh in the queue gets a gift: he steps aside, smiling. */
    void holleGuh(ServerLevel sl, HofDing d, ServerPlayer p, int gave) {
        if (d.stand() >= 1 || gave < 0 || !Gaven.neemEen(p, gave)) {
            if (gave < 0) {
                Z11RaidBaas.meld(p, "vadsrijk.zone11raid.holle_guh", ChatFormatting.GRAY);
            }
            return;
        }
        d.zetStand(1f);
        d.setPos(d.getX(), d.getY(), d.getZ() + (d.getZ() > Z11RaidPlekken.anker().getZ() ? 2.5 : -2.5));
        Vfx.deeltjes(sl, Deeltje.HART, d.position().add(0, 1.4, 0), 6, 0xFF8AC0, 0.4, 0.03);
        Z11RaidBaas.meld(p, "vadsrijk.zone11raid.holle_guh.opzij", ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    void stop(ServerLevel sl) {
        for (UUID u : List.copyOf(hangt.keySet())) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(u);
            Vec3 v = hangPlek.get(u);
            if (p != null && v != null) {
                p.teleportTo(v.x, v.y, v.z);
            }
        }
        hangt.clear();
        hangPlek.clear();
        haken.clear();
        grijpers.clear();
        super.stop(sl);
    }

    @Override
    List<Object[]> hud(ServerLevel sl) {
        List<Object[]> l = new ArrayList<>();
        l.add(new Object[] {"vadsrijk.zone11raid.hud.zaal", Math.min(3, zaal) / 3f, zaal >= 3});
        if (zaal <= 2) {
            int tot = Math.max(1, grijpers.size());
            l.add(new Object[] {"vadsrijk.zone11raid.hud.grijpers", (tot - over(sl)) / (float) tot, false});
        }
        return l;
    }
}
