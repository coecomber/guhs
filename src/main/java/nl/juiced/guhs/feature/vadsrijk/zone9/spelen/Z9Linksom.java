package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * De Gelaarsde Guh: the test lap on two left boots. Your feet pull to the left (the client turns its own steering while it is told so); walk
 * round the ring, counter-clockwise, through eight sparkling spots within a minute. Meld {@code z9:linksom}.
 */
public final class Z9Linksom {
    public static final int PUNTEN = 8, TIJD = 20 * 60;
    public static final double STRAAL = 8;
    /** How far the boots turn your steps (degrees to the left). */
    public static final float TREK = 32;

    private Z9Linksom() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.LAARZENKIST, (p, pos, st) -> start(p));
    }

    public static boolean start(ServerPlayer p) {
        if (!Z9Dag.vanaf(p, "z9_la1_linksom")) {
            Z9Taak.balk(p, "linksom.nog");
            return false;
        }
        return Z9Taak.start(p, new Ronde());
    }

    /** Spot 0 = the start (south), then east, north, west: counter-clockwise seen from above. */
    static Vec3 punt(int i) {
        Vec3 m = Z9Plek.nodig("z9_12_testrondje").add(0, 0, -STRAAL);
        double a = i * 2 * Math.PI / PUNTEN;
        return m.add(Math.sin(a) * STRAAL, 0, Math.cos(a) * STRAAL);
    }

    static final class Ronde extends Z9Taak {
        int volgende = 1;

        Ronde() {
            super("linksom", Z9Plek.nodig("z9_12_testrondje").add(0, 0, -STRAAL), 20);
        }

        @Override
        protected void begin(ServerPlayer p) {
            Z9SpelPayloads.staat(p, Z9SpelPayloads.LINKS);
            zeg(p, "linksom.uitleg");
            geluid(p, SoundEvents.ARMOR_EQUIP_LEATHER, 1f, 0.8f);
        }

        @Override
        protected boolean stap(ServerPlayer p) {
            Vec3 w = punt(volgende % PUNTEN);
            if (tik % 4 == 0) {
                vonk(p, ParticleTypes.HAPPY_VILLAGER, w.add(0, 0.7, 0), 3, 0.35, 0);
                vonk(p, ParticleTypes.END_ROD, w.add(0, 1.6, 0), 1, 0.1, 0);
            }
            double dx = p.getX() - w.x, dz = p.getZ() - w.z;
            if (dx * dx + dz * dz < 2.4 * 2.4) {
                volgende++;
                geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.7f, 0.8f + volgende * 0.1f);
                if (volgende > PUNTEN) {
                    return true;
                }
            }
            if (tik % 10 == 0) {
                balk(p, "linksom.tijd", volgende - 1, PUNTEN, tijd(tik));
            }
            if (tik >= TIJD) {
                verloren(p);
                Z9Taak.stop(p, Z9Stop.ZELF);
            }
            return false;
        }

        private void verloren(ServerPlayer p) {
            if (Questlog.actief(p, "z9_la1_linksom") && Z9Dag.mislukt(p, "linksom")) {
                zeg(p, "linksom.hulp");
                gewonnen(p);
            } else {
                zeg(p, "linksom.duizelig");
            }
        }

        private void gewonnen(ServerPlayer p) {
            Z9Dag.gelukt(p, "linksom");
            Z9Dag.verhaal(p, "linksom");
            Z9Dag.gespeeld(p, "linksom");
            geluid(p, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
        }

        @Override
        protected void klaar(ServerPlayer p, Z9Stop r) {
            Z9SpelPayloads.staat(p, 0);
            if (r == Z9Stop.KLAAR) {
                gewonnen(p);
                nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Borden.zet(p, "linksom", tik);
                boolean best = Z9Dag.record(p, "linksom", tik, true);
                zeg(p, best ? "linksom.best" : "linksom.klaar", tijd(tik), tijd(Z9Dag.best(p, "linksom")));
            } else if (r == Z9Stop.WEG) {
                balk(p, "linksom.weg");
            }
        }
    }
}
