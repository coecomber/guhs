package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;

/**
 * Z8-RAID stop 2, De Machinekamer ("waar de burcht zijn pootjes heeft"): Mika's run on {@link Z8Schaal#banden} treadmills. Right-click a
 * lever = Wandelen; after {@link #WINDOW} ticks it jumps back to Rennen. All on Wandelen at once = a round; three rounds, every time other
 * treadmills. Steam puffs in circles, two belts push, knechten come. Nummer Elf (somebody in the group gave him soup) sets the first
 * treadmill himself, every round.
 */
final class Machinekamer extends RaidDeel {
    static final int WINDOW = 20 * 8, RONDES = 3;
    private final List<Integer> banden = new ArrayList<>();
    private final Map<Integer, Integer> wandelt = new HashMap<>();
    private int ronde, stoomCd, knechtCd;
    boolean elf;
    /** Gametests. */
    int geklikt;

    Machinekamer() {
        super(2);
    }

    int ronde() {
        return ronde;
    }

    /** The treadmills that run this round (empty: a breath between two rounds). */
    List<Integer> banden() {
        return banden;
    }

    int wandelen() {
        return wandelt.size();
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        ronde = 0;
        stoomCd = 100;
        knechtCd = 200;
        elf = false;
        for (int i = 0; i < Z8RaidPlekken.BANDEN.length; i++) {
            zet(sl, Z8RaidRegistry.LOPER.get(), i, 100, Z8RaidPlekken.band(i), 90);
            zet(sl, Z8RaidRegistry.HENDEL.get(), i, 100, Z8RaidPlekken.hendel(i), -90);
        }
        kies(sl);
    }

    @Override
    protected void start(ServerLevel sl) {
        zeg(sl, "loper", "vadsrijk.z8raid.machine.start.0");
        later(50, () -> zeg(sl, "loper", "vadsrijk.z8raid.machine.start.1"));
        for (ServerPlayer p : Z8Raid.leden(sl)) {
            elf |= Questlog.vlag(p, Z8Ids.VLAG_ELF);
        }
        if (elf) {
            later(80, () -> elfHelpt(sl));
        }
    }

    /** The treadmills of this round run; the others rest (the runner sits). */
    private void kies(ServerLevel sl) {
        banden.clear();
        wandelt.clear();
        int n = Z8Schaal.banden(n());
        for (int i = 0; i < n; i++) {
            banden.add((i + ronde * 2) % Z8RaidPlekken.BANDEN.length);
        }
        for (int i = 0; i < Z8RaidPlekken.BANDEN.length; i++) {
            stand(sl, i, banden.contains(i) ? 0 : 1);
        }
    }

    private void stand(ServerLevel sl, int i, int s) {
        for (var type : List.of(Z8RaidRegistry.LOPER.get(), Z8RaidRegistry.HENDEL.get())) {
            for (RaidDoel d : alle(sl, type)) {
                if (d.nummer == i) {
                    d.zetStand(s);
                }
            }
        }
    }

    void elfHelpt(ServerLevel sl) {
        if (!actief || ronde >= RONDES || banden.isEmpty()) {
            return;
        }
        int b = banden.get(0);
        stand(sl, b, 1);
        wandelt.put(b, Integer.MAX_VALUE);
        zeg(sl, "elf", "vadsrijk.z8raid.machine.elf." + Math.min(2, ronde));
        kijk(sl);
    }

    @Override
    public void gebruikt(Z3Doel d, ServerPlayer p) {
        if (d.level() instanceof ServerLevel sl && begonnen() && d.getType() == Z8RaidRegistry.HENDEL.get()) {
            klik(sl, d.nummer, p);
        }
    }

    void klik(ServerLevel sl, int i, ServerPlayer p) {
        if (!banden.contains(i) || wandelt.containsKey(i)) {
            Z8RaidBaas.meld(p, "vadsrijk.z8raid.machine.al", ChatFormatting.GRAY);
            return;
        }
        geklikt++;
        wandelt.put(i, WINDOW);
        stand(sl, i, 1);
        sl.playSound(null, p.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1f, 0.7f);
        Vfx.golf(sl, Z8RaidPlekken.hendel(i), 2.5, 0x5AC070, 10);
        for (ServerPlayer q : spelers(sl)) {
            Z8RaidBaas.meld(q, "vadsrijk.z8raid.machine.wandelt", ChatFormatting.GREEN, wandelt.size(), banden.size());
        }
        kijk(sl);
    }

    private void kijk(ServerLevel sl) {
        if (wandelt.size() < banden.size()) {
            return;
        }
        ronde++;
        sl.playSound(null, Z8RaidPlekken.midden(2), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 2f, 0.6f);
        zeg(sl, "loper", "vadsrijk.z8raid.machine.ronde." + Math.min(RONDES, ronde));
        wandelt.clear();
        banden.clear();
        if (ronde >= RONDES) {
            Z8Raid.halteKlaar(sl, 2);
            return;
        }
        later(40, () -> {
            kies(sl);
            knechten(sl, Z8Schaal.adds(n()));
            if (elf) {
                later(40, () -> elfHelpt(sl));
            }
        });
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        for (Integer i : List.copyOf(wandelt.keySet())) {
            int r = wandelt.get(i);
            if (r == Integer.MAX_VALUE) {
                continue;
            }
            if (r <= 1) {
                wandelt.remove(i);
                stand(sl, i, 0);
                Vec3 v = Z8RaidPlekken.band(i);
                sl.playSound(null, v.x, v.y, v.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1f, 0.6f);
            } else {
                wandelt.put(i, r - 1);
            }
        }
        // the two belts on the floor: z -8..-5 pushes east, z 5..8 west
        Vec3 a = Vec3.atBottomCenterOf(Z8RaidPlekken.anker());
        for (ServerPlayer p : l) {
            double dx = p.getX() - a.x, dz = p.getZ() - a.z;
            if (t % 3 == 0 && p.onGround() && dx > -24 && dx < 15.5 && Math.abs(dz) >= 4.5 && Math.abs(dz) < 8.5) {
                p.setDeltaMovement(p.getDeltaMovement().add(dz < 0 ? 0.14 : -0.14, 0, 0));
                p.hurtMarked = true;
            }
        }
        if (--stoomCd <= 0 && !l.isEmpty()) {
            stoomCd = 110;
            for (int i = 0; i < Z8Schaal.mech(n()); i++) {
                ServerPlayer p = l.get(sl.getRandom().nextInt(l.size()));
                inslag(sl, new Vec3(p.getX(), Z8RaidPlekken.voet(2), p.getZ()), 3, 34, 0.13, "stoom", ParticleTypes.CAMPFIRE_COSY_SMOKE);
            }
        }
        if (--knechtCd <= 0) {
            knechtCd = 20 * 30;
            knechten(sl, Z8Schaal.adds(n()));
        }
        if (t % 400 == 0) {
            zeg(sl, "loper", "vadsrijk.z8raid.machine.tussen." + (t / 400) % 3);
        }
    }

    @Override
    List<Object[]> hud() {
        return List.of(new Object[] {"vadsrijk.z8raid.hud.rondes", (float) ronde / RONDES, false},
                new Object[] {"vadsrijk.z8raid.hud.wandelen", banden.isEmpty() ? 0f : (float) wandelt.size() / banden.size(), false});
    }
}
