package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Effect;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;

/**
 * De Kikkerblub: Vang de Bal (three balls drop, ONE giggles: click that one; five times, three right = won) and the daily kiss (a joke and a
 * minute of frog jumps, only round the well; also after the story's kiss, meld {@code z9:kikkerkus}).
 */
public final class Z9Kikker {
    public static final int RONDES = 5, NODIG = 3, SPRONG_TICKS = 20 * 60;
    private static final Identifier SPRONG = Guhs.id("z9_kikkersprong"), VAL = Guhs.id("z9_kikkerval");

    private Z9Kikker() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.SCHEPNET, (p, pos, st) -> vang(p));
        SpelBlok.KLIKS.put(SpelBlok.Soort.KUSBEL, (p, pos, st) -> kus(p));
        NpcApi.MELD.add((p, soort, waarde) -> {
            if (soort.equals(Z9Ids.MELD) && waarde.equals("kikkerkus")) {
                sprong(p);
            }
        });
    }

    // ---- the kiss -------------------------------------------------------------------------------------------------------------------------

    public static boolean kus(ServerPlayer p) {
        if (!Z9Dag.na(p, Z9Ids.LAATSTE.get("kikker"))) {
            Z9Taak.balk(p, "kus.nog");
            return false;
        }
        Z9Taak.geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1.8f);
        Z9Taak.vonk(p, ParticleTypes.HEART, p.getEyePosition().add(p.getLookAngle()), 5, 0.4, 0);
        sprong(p);
        Z9Vraag.vertel(p, Z9Vraag.npc("z9_kikkerblub"), List.of(Z9Taak.K + "kus." + Z9Dag.vandaag("kus", 7)));
        return true;
    }

    /** A minute of frog jumps. */
    public static void sprong(ServerPlayer p) {
        Z9Effect.start(p, new Z9Effect("kikker", SPRONG_TICKS, true) {
            @Override
            protected void aan(ServerPlayer x) {
                zet(x, true);
                Z9Taak.balk(x, "kus.sprong");
            }

            @Override
            protected boolean mag(ServerPlayer x) {
                Z9WereldPlekken.Sprookje s = Z9WereldPlekken.SPROOKJES.get(Z9Ids.SPROOKJES.indexOf("kikker"));
                return Z9Taak.inRijk(x.level()) && s.bevat(x.getX(), x.getZ(), 10);
            }

            @Override
            protected void uit(ServerPlayer x, Z9Stop r) {
                zet(x, false);
                Z9Taak.zacht(x, 100);
                Z9Taak.balk(x, "kus.over");
            }
        });
    }

    private static void zet(ServerPlayer p, boolean aan) {
        mod(p.getAttribute(Attributes.JUMP_STRENGTH), SPRONG, aan, 0.35);
        mod(p.getAttribute(Attributes.SAFE_FALL_DISTANCE), VAL, aan, 16);
    }

    static void mod(AttributeInstance a, Identifier id, boolean aan, double hoeveel) {
        if (a == null) {
            return;
        }
        a.removeModifier(id);
        if (aan) {
            a.addOrUpdateTransientModifier(new AttributeModifier(id, hoeveel, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    // ---- Vang de Bal ------------------------------------------------------------------------------------------------------------------------

    public static boolean vang(ServerPlayer p) {
        if (!Z9Dag.vanaf(p, "z9_ki1_bal")) {
            Z9Taak.balk(p, "vang.nog");
            return false;
        }
        return Z9Taak.start(p, new Vang());
    }

    /** Where the three balls come down: side by side in front of the player, within reach. */
    static List<Vec3> banen(Vec3 voet, float yaw) {
        double a = Math.toRadians(yaw);
        Vec3 voor = new Vec3(-Math.sin(a), 0, Math.cos(a)), zij = new Vec3(voor.z, 0, -voor.x);
        List<Vec3> l = new ArrayList<>();
        for (int k = -1; k <= 1; k++) {
            l.add(voet.add(voor.scale(1.9)).add(zij.scale(k * 1.3)));
        }
        return l;
    }

    static final class Vang extends Z9Taak {
        private static final int VAL = 70, HOOG = 9;
        private final List<Z9Ding> ballen = new ArrayList<>();
        private List<Vec3> banen = List.of();
        int ronde, goed, wacht = 30;
        private int giechel, valTik;

        Vang() {
            super("vangdebal", Z9Plek.nodig("z9_08_vangplek"), 9);
        }

        @Override
        protected void begin(ServerPlayer p) {
            zeg(p, "vang.uitleg", NODIG, RONDES);
        }

        /** (tests) the one that giggles. */
        Z9Ding goedeBal() {
            return ballen.isEmpty() ? null : ballen.get(giechel);
        }

        List<Z9Ding> ballen() {
            return ballen;
        }

        private void nieuw(ServerPlayer p) {
            ronde++;
            valTik = 0;
            banen = banen(p.position(), Z9Plek.yaw("z9_08_vangplek"));
            giechel = p.getRandom().nextInt(3);
            for (int k = 0; k < 3; k++) {
                int nr = k;
                Z9Ding b = Z9Ding.maak(level(p), Z9Ding.Soort.BAL, 0xFFD24A, banen.get(k).add(0, HOOG, 0), 0, x -> x == p);
                if (b == null) {
                    continue;
                }
                b.leven = VAL + 40;
                b.opKlik = (x, d) -> {
                    if (x == p) {
                        klik(p, nr);
                    }
                };
                ballen.add(b);
            }
            if (ballen.size() < 3) {
                throw new IllegalStateException("no balls");
            }
        }

        void klik(ServerPlayer p, int nr) {
            if (ballen.isEmpty()) {
                return;
            }
            if (nr == giechel) {
                goed++;
                geluid(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
                vonk(p, ParticleTypes.HEART, ballen.get(nr).position().add(0, 0.6, 0), 6, 0.4, 0);
                balk(p, "vang.raak", goed, ronde);
            } else {
                geluid(p, SoundEvents.SLIME_JUMP, 0.8f, 0.7f);
                balk(p, "vang.mis");
            }
            ruim();
        }

        private void ruim() {
            ballen.forEach(net.minecraft.world.entity.Entity::discard);
            ballen.clear();
            wacht = 25;
        }

        @Override
        protected boolean stap(ServerPlayer p) {
            if (ballen.isEmpty()) {
                if (ronde >= RONDES) {
                    return true;
                }
                if (--wacht <= 0) {
                    nieuw(p);
                }
                return false;
            }
            valTik++;
            double h = HOOG * (1 - valTik / (double) VAL);
            for (int k = 0; k < ballen.size(); k++) {
                Z9Ding b = ballen.get(k);
                double wiebel = k == giechel ? Math.sin(valTik * 0.9) * 0.12 : 0;
                b.zet(banen.get(k).add(wiebel, Math.max(0, h) + 0.2, 0));
                b.rol(b.rol() + (k == giechel ? 14 : 5));
            }
            if (valTik % 9 == 0) {
                Vec3 v = ballen.get(giechel).position();
                vonk(p, ParticleTypes.NOTE, v.add(0, 1.2, 0), 1, 0.1, 1);
                geluid(p, SoundEvents.NOTE_BLOCK_BIT, 0.5f, 1.5f + p.getRandom().nextFloat() * 0.4f);
            }
            if (valTik >= VAL) {
                geluid(p, SoundEvents.PLAYER_SPLASH, 0.5f, 1.2f);
                balk(p, "vang.plons");
                ruim();
            }
            return false;
        }

        @Override
        protected void klaar(ServerPlayer p, Z9Stop r) {
            ballen.forEach(net.minecraft.world.entity.Entity::discard);
            ballen.clear();
            if (r != Z9Stop.KLAAR) {
                return;
            }
            Z9Dag.gespeeld(p, "vangdebal");
            boolean ok = goed >= NODIG;
            if (!ok && Questlog.actief(p, "z9_ki1_bal") && Z9Dag.mislukt(p, "vangdebal")) {
                ok = true;
                zeg(p, "vang.hulp");
            }
            if (ok) {
                Z9Dag.gelukt(p, "vangdebal");
                Z9Dag.verhaal(p, "ballen");
                geluid(p, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
            }
            zeg(p, ok ? "vang.klaar" : "vang.opnieuw", goed, RONDES);
        }
    }
}
