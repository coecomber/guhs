package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Z8-RAID stop 1 (part 1), De achtervolging: everybody on a borrowed horse ({@link RaidRit}) next to the driving castle.
 * <ul>
 *   <li>The wheel with the yellow paint is loose: hit it until it comes off. {@link Z8Schaal#wielen} of the eight must; then the next
 *       ones get paint. Every wheel slows the castle down;</li>
 *   <li>hay and market stalls come at you (jump, or ride round), cheese from the cannons falls in red circles;</li>
 *   <li>the castle reaches the tournament field after {@link Z8Schaal#tijd} seconds: too slow = wipe ("Bolle Bram sets it back");</li>
 *   <li>all wheels: three little bridges to the deck (the swan, the cable of the Hert, a throw by Bram): ride to one.</li>
 * </ul>
 */
final class Achtervolging extends RaidDeel {
    private static final String[] WIE_SPRONG = {"zwaan", "kabel", "bram"};
    private final List<Integer> rij = new ArrayList<>();
    private final Set<Integer> geel = new HashSet<>();
    private final Map<UUID, Integer> botsRust = new HashMap<>();
    private final Map<UUID, Integer> teVoet = new HashMap<>();
    private final Set<UUID> gesprongen = new HashSet<>(), onderweg = new HashSet<>();
    private int af, nodig, kanonCd, sprongT = -1;
    /** Seconds to the field for this group (longer for who is far below the raid's level). */
    int tijd = 330;
    double afstand;
    /** Gametests. */
    int botsingen, inslagen;

    Achtervolging() {
        super(1);
    }

    int af() {
        return af;
    }

    int nodig() {
        return nodig;
    }

    Set<Integer> geel() {
        return geel;
    }

    boolean springen() {
        return sprongT >= 0;
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        af = 0;
        afstand = 0;
        sprongT = -1;
        kanonCd = 120;
        geel.clear();
        rij.clear();
        gesprongen.clear();
        onderweg.clear();
        botsRust.clear();
        teVoet.clear();
        nodig = Z8Schaal.wielen(n());
        List<Integer> levels = new ArrayList<>();
        for (ServerPlayer p : Z8Raid.leden(sl)) {
            levels.add(nl.juiced.guhs.feature.vadsrijk.kern.Spelers.level(p));
        }
        tijd = Z8Schaal.tijd(n(), levels);
        // solo first the south side, then the north side; a group gets both sides at once
        int[] volg = n() == 1 ? new int[] {6, 5, 2, 1, 7, 4, 3, 0} : new int[] {6, 1, 5, 2, 7, 0, 4, 3};
        for (int i = 0; i < nodig; i++) {
            rij.add(volg[i]);
        }
        for (int i = 0; i < Z8RaidPlekken.AANTAL_WIELEN; i++) {
            zet(sl, Z8RaidRegistry.WIEL.get(), i, Z8Schaal.wielVads(n()), Z8RaidPlekken.wiel(i), i < 4 ? 180 : 0);
        }
        Decorbaan.begin(sl, 4 + n() / 2);
        geelErbij(sl);
    }

    @Override
    protected void start(ServerLevel sl) {
        zeg(sl, "brie", "vadsrijk.z8raid.achtervolging.start");
        later(70, () -> zeg(sl, "trompetje", "vadsrijk.z8raid.achtervolging.trompetje"));
    }

    @Nullable
    RaidDoel wiel(ServerLevel sl, int i) {
        for (RaidDoel d : alle(sl, Z8RaidRegistry.WIEL.get())) {
            if (d.nummer == i) {
                return d;
            }
        }
        return null;
    }

    private void geelErbij(ServerLevel sl) {
        while (geel.size() < Z8Schaal.geel(n()) && !rij.isEmpty()) {
            int i = rij.remove(0);
            geel.add(i);
            RaidDoel d = wiel(sl, i);
            if (d != null) {
                d.zetStand(1);
                d.zetRaakbaar(true);
                Vfx.zuil(sl, d.position(), 12, 0xFFD62A, 60);
            }
        }
    }

    @Override
    public void geraakt(Z3Doel d, double n, @Nullable LivingEntity bron) {
        if (d.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, d.getX(), d.getY() + 5, d.getZ(), 4, 1.5, 2, 0.6, 0.1);
        }
    }

    @Override
    public void kapot(Z3Doel d, @Nullable LivingEntity bron) {
        if (!(d.level() instanceof ServerLevel sl) || !geel.remove(d.nummer)) {
            return;
        }
        af++;
        Vec3 v = d.position().add(0, 6, 0);
        Vfx.deeltjes(sl, Deeltje.ROOK, v, 30, 0xC8A070, 3, 0.1);
        sl.sendParticles(ParticleTypes.EXPLOSION, v.x, v.y, v.z, 6, 2, 2, 1, 0);
        sl.playSound(null, d.blockPosition(), SoundEvents.ITEM_BREAK.value(), SoundSource.HOSTILE, 2f, 0.5f);
        Vfx.schud(sl, d.position(), 60, 0.4f, 10);
        dingen.remove(d.getUUID());
        d.discard();
        Decorbaan.snelheid(sl, Decorbaan.SNEL * (1 - 0.05f * af));
        if (af >= nodig) {
            zeg(sl, "brie", "vadsrijk.z8raid.achtervolging.laatste");
            springKlaar(sl);
            return;
        }
        zeg(sl, "brie", "vadsrijk.z8raid.achtervolging.wiel." + (af % 2));
        for (ServerPlayer p : spelers(sl)) {
            Z8RaidBaas.meld(p, "vadsrijk.z8raid.achtervolging.af", ChatFormatting.GOLD, af, nodig);
        }
        geelErbij(sl);
    }

    private void springKlaar(ServerLevel sl) {
        sprongT = 0;
        Decorbaan.vrij(sl);
        for (int i = 0; i < 3; i++) {
            RaidDoel d = zet(sl, Z8RaidRegistry.SPRONG.get(), i, 100, Z8RaidPlekken.sprong(i), i == 0 ? 180 : i == 1 ? 90 : 0);
            if (d != null) {
                d.zetStand(i);
            }
            Vfx.zuil(sl, Z8RaidPlekken.sprong(i), 20, 0x7AE0FF, 20 * 30);
        }
        Z8Raid.titelAlle(sl, "vadsrijk.z8raid.achtervolging.spring", "vadsrijk.z8raid.achtervolging.spring.onder");
    }

    private void spring(ServerLevel sl, ServerPlayer p, int i) {
        gesprongen.add(p.getUUID());
        onderweg.add(p.getUUID());
        RaidRit.stop(p);
        Vec3 d = Vec3.atBottomCenterOf(Z8RaidPlekken.anker()).subtract(p.position()).multiply(1, 0, 1).normalize();
        p.setDeltaMovement(d.x * 0.5, 1.5, d.z * 0.5);
        p.hurtMarked = true;
        zeg(sl, WIE_SPRONG[i], "vadsrijk.z8raid.achtervolging.sprong." + i);
        sl.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1f, 1.3f);
        sl.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 16, 0.5, 0.3, 0.5, 0.05);
        later(22, () -> {
            onderweg.remove(p.getUUID());
            if (!p.hasDisconnected()) {
                Z8Raid.naar(p, Vec3.atBottomCenterOf(Z8RaidPlekken.landing(2)), 90);
            }
        });
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        // everybody in the saddle (also who got off, fainted or logged in again)
        for (ServerPlayer p : l) {
            if (gesprongen.contains(p.getUUID()) || p.isCreative() && p.getAbilities().flying) {
                continue;
            }
            if (RaidRit.rijdt(p)) {
                teVoet.remove(p.getUUID());
            } else if (teVoet.merge(p.getUUID(), 1, Integer::sum) >= 12) {
                teVoet.remove(p.getUUID());
                if (p.isPassenger()) {
                    p.stopRiding();
                }
                RaidRit.start(p, Z8RaidPlekken.baan(), Z8RaidPlekken.BAAN_BREED, Raidpaard.TOP, null);
                Z8RaidBaas.meld(p, "vadsrijk.z8raid.achtervolging.paard", ChatFormatting.GOLD);
            }
        }
        botsen(sl, l);
        if (t % 20 == 0) {
            // 1.12.4 (Luc: no wheel took damage): a new raid sets the wheels up before anybody is in the pocket, so its chunks are
            // not loaded yet and geelErbij could not find the yellow ones to mark them. Every second: the yellow ones are loose.
            for (int i : geel) {
                RaidDoel d = wiel(sl, i);
                if (d != null && d.vads() > 0 && (!d.raakbaar() || d.stand() != 1)) {
                    d.zetStand(1);
                    d.zetRaakbaar(true);
                    Vfx.zuil(sl, d.position(), 12, 0xFFD62A, 60);
                }
            }
        }
        if (sprongT >= 0) {
            springTick(sl, l);
            return;
        }
        afstand += (1.0 - 0.05 * af) / (tijd * 20.0);
        if (afstand >= 1) {
            zeg(sl, "brie", "vadsrijk.z8raid.achtervolging.telaat");
            zeg(sl, "bram", "vadsrijk.z8raid.achtervolging.bram");
            Z8Raid.wipe(sl, g);
            return;
        }
        if (--kanonCd <= 0 && !l.isEmpty()) {
            kanonCd = n() == 1 ? 100 : 80;
            int m = Math.min(l.size(), Z8Schaal.mech(n()));
            for (int i = 0; i < m; i++) {
                ServerPlayer p = l.get(sl.getRandom().nextInt(l.size()));
                Vec3 v = new Vec3(p.getX(), Z8RaidPlekken.anker().getY(), p.getZ());
                inslagen++;
                inslag(sl, v, 3.2, 34, 0.15, "kaaskogel", ParticleTypes.ITEM_SLIME);
            }
            sl.playSound(null, Z8RaidPlekken.anker().above(20), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 1.5f, 1.3f);
        }
        if (t % 300 == 0) {
            zeg(sl, "trompetje", "vadsrijk.z8raid.achtervolging.tussen." + (t / 300) % 4);
        }
        if (t % 100 == 0) {
            for (int i : geel) {
                RaidDoel d = wiel(sl, i);
                if (d != null) {
                    Vfx.zuil(sl, d.position(), 12, 0xFFD62A, 50);
                }
            }
        }
    }

    private void botsen(ServerLevel sl, List<ServerPlayer> l) {
        botsRust.replaceAll((k, v) -> v - 1);
        botsRust.values().removeIf(v -> v <= 0);
        List<RaidDecor> stukken = null;
        for (ServerPlayer p : l) {
            Raidpaard e = RaidRit.paard(p);
            if (e == null || e.inLucht() || botsRust.containsKey(p.getUUID())) {
                continue;
            }
            if (stukken == null) {
                stukken = Decorbaan.stukken(sl);
            }
            for (RaidDecor d : stukken) {
                if (d.hindernis() && Math.abs(d.getX() - e.getX()) < 1.7 && Math.abs(d.getZ() - e.getZ()) < 1.9) {
                    botsingen++;
                    botsRust.put(p.getUUID(), 30);
                    e.bots();
                    raak(p, 0.07, "hooibaal");
                    break;
                }
            }
        }
    }

    private void springTick(ServerLevel sl, List<ServerPlayer> l) {
        sprongT++;
        for (ServerPlayer p : l) {
            if (gesprongen.contains(p.getUUID())) {
                continue;
            }
            for (int i = 0; i < 3; i++) {
                Vec3 v = Z8RaidPlekken.sprong(i);
                double dx = p.getX() - v.x, dz = p.getZ() - v.z;
                if (dx * dx + dz * dz < 3.6 * 3.6 || sprongT > 20 * 60) {
                    spring(sl, p, i);
                    break;
                }
            }
        }
        boolean over = false;
        for (ServerPlayer p : l) {
            over |= !gesprongen.contains(p.getUUID());
        }
        if (!gesprongen.isEmpty() && !over && onderweg.isEmpty()) {
            Z8Raid.halteKlaar(sl, 1);
        }
    }

    @Override
    void stop(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (RaidRit.paard(p) != null) {
                RaidRit.stop(p);
            }
        }
        super.stop(sl);
    }

    @Override
    List<Object[]> hud() {
        if (sprongT >= 0) {
            return List.of(new Object[][] {{"vadsrijk.z8raid.hud.springen", 1f, true}});
        }
        return List.of(new Object[] {"vadsrijk.z8raid.hud.wielen", nodig == 0 ? 0f : (float) af / nodig, false},
                new Object[] {"vadsrijk.z8raid.hud.veld", (float) afstand, false});
    }
}
