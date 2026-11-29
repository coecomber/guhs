package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * How the new creatures of Het Piep Paradijs behave (piep-wezens; Plonsje: {@link PpPlonsje}):
 * <ul>
 *   <li><b>Pluiseenhoorntje</b>: shy. Walking up to it makes it run; stand still or sneak and it comes to you. Flowers grow where it
 *       walks (client particles that fade again: no block is ever touched);</li>
 *   <li><b>Bellendraakje</b>: sits on its cheese-nibble pile at its nest, strolls a little, blows soap bubbles you can pop
 *       ({@link PpZeepbel}); at night it goes to its pile and sleeps;</li>
 *   <li><b>Glimfeetje</b>: only at dusk and night; flutters over meadow and lake, and one comes to look at a calm player.</li>
 * </ul>
 */
final class PpNieuw {
    private static final Map<UUID, Long> TIP = new HashMap<>();

    private PpNieuw() {
    }

    // ---- the unicorn -----------------------------------------------------------------------------------------------------------------------

    /** Its states. */
    private static final int RUST = 0, VLUCHT = 1, NADER = 2;

    static void vlucht(PpBewoners.Groep g, PpBewoners.Lid l, ServerPlayer p) {
        Vec3 weg = l.pos.subtract(p.position()).multiply(1, 0, 1);
        weg = weg.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : weg.normalize();
        if (l.pos.distanceToSqr(g.thuis) > g.straal * g.straal) {   // (too far from home: a curve back)
            Vec3 thuis = g.thuis.subtract(l.pos).multiply(1, 0, 1).normalize();
            weg = weg.add(thuis.scale(1.2)).normalize();
        }
        l.doel = l.pos.add(weg.scale(9));
        l.toestand = VLUCHT;
        l.t = 50;
        l.pauze = 0;
        long nu = p.level().getGameTime();
        if (nu - TIP.getOrDefault(p.getUUID(), -10000L) > 600) {
            TIP.put(p.getUUID(), nu);
            p.sendOverlayMessage(Component.translatable("vadsrijk.pp_wezens.schrik").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    static void eenhoorn(ServerLevel sl, PpBewoners.Groep g, RandomSource r) {
        boolean nacht = PpBewoners.nacht(sl);
        for (PpBewoners.Lid l : g.leden) {
            PpSoort s = l.d.soort();
            ServerPlayer p = PpBewoners.dichtbij(sl, l.pos, 12);
            double afstand = p == null ? 99 : Math.sqrt(p.distanceToSqr(l.pos));
            double v = p == null ? 0 : PpBewoners.snelheid(p);
            if (l.toestand != VLUCHT && p != null && (v > 0.13 && afstand < 5.5 || v > 0.25 && afstand < 10)) {
                vlucht(g, l, p);
            }
            if (l.toestand == VLUCHT) {
                int uit = PpBewoners.stap(sl, l, l.doel, 0.2, 1.02);
                l.d.anim("ren");
                l.d.zet(l.pos);
                if (uit != 0 || --l.t <= 0) {
                    l.toestand = RUST;
                    l.pauze = 20 + r.nextInt(30);
                    l.doel = PpBewoners.doel(g, l, r, g.straal * 0.5);
                    l.d.anim(s.look.idle());
                }
                continue;
            }
            if (p != null && PpBewoners.kalm(p) > 50 && afstand < 11 && afstand > 2.1 && l.pauze <= 0 && !nacht) {
                l.toestand = NADER;
            } else if (l.toestand == NADER) {
                l.toestand = RUST;
                if (afstand <= 2.1) {
                    l.pauze = 120;
                    l.d.kijk(p.position());
                    l.d.anim(s.look.idle());
                }
            }
            if (l.toestand == NADER) {
                if (PpBewoners.stap(sl, l, p.position(), 0.05, 1.02) < 0) {
                    l.toestand = RUST;
                    l.pauze = 60;
                    l.d.anim(s.look.idle());
                } else {
                    l.d.anim(s.look.loop());
                    l.d.zet(l.pos);
                }
                continue;
            }
            if (l.pauze > 0) {
                l.pauze--;
                if (l.d.position().distanceToSqr(l.pos) > 1e-4) {
                    l.d.setPos(l.pos);
                }
                continue;
            }
            int uit = PpBewoners.stap(sl, l, l.doel, 0.055, 1.02);
            if (uit == 0) {
                l.d.anim(s.look.loop());
                l.d.zet(l.pos);
            } else {
                boolean slaapt = nacht && r.nextInt(4) != 0;
                l.d.anim(slaapt ? s.look.slaap() : s.look.rust().get(r.nextInt(s.look.rust().size())));
                l.pauze = slaapt ? 500 : 60 + r.nextInt(140);
                l.doel = PpBewoners.doel(g, l, r, g.straal * 0.6);
            }
        }
    }

    // ---- the bubble dragon -----------------------------------------------------------------------------------------------------------------

    private static final int NEST = 0, ERUIT = 1, TERUG = 2;

    /** Its own seat round the nest. */
    private static Vec3 zetel(ServerLevel sl, PpBewoners.Groep g, int i) {
        double a = i * Math.PI * 2 / Math.max(1, g.leden.size()) + 0.6;
        double x = g.thuis.x + Math.cos(a) * 1.7, z = g.thuis.z + Math.sin(a) * 1.7, y = PpBewoners.vloer(sl, x, g.thuis.y, z, 2, 3);
        return Double.isNaN(y) ? g.thuis : new Vec3(x, y, z);
    }

    static void draak(ServerLevel sl, PpBewoners.Groep g, RandomSource r) {
        boolean nacht = PpBewoners.nacht(sl);
        for (int i = 0; i < g.leden.size(); i++) {
            PpBewoners.Lid l = g.leden.get(i);
            if (l.t > 0 && --l.t % 14 == 2) {   // blowing
                blaas(sl, l, r);
            }
            if (l.d.bezig()) {
                continue;
            }
            if (g.t == 1) {
                l.pos = zetel(sl, g, i);
                l.d.setPos(l.pos);
                l.d.anim("zit");
            }
            switch (l.toestand) {
                case NEST -> {
                    l.d.anim(nacht ? "slaap" : "zit");
                    if (--l.pauze <= 0 && !nacht) {
                        l.pauze = 120 + r.nextInt(160);
                        if (r.nextInt(3) == 0) {
                            l.toestand = ERUIT;
                            l.doel = PpBewoners.doel(g, l, r, g.straal * 0.8);
                            l.pauze = 0;
                        } else if (PpBewoners.dichtbij(sl, l.pos, 24) != null) {
                            l.d.eenmalig("blaas_nest", 40, "zit");
                            l.t = 38;
                        }
                    }
                }
                case ERUIT -> {
                    if (l.pauze > 0) {
                        l.pauze--;
                        break;
                    }
                    if (PpBewoners.stap(sl, l, l.doel, 0.06, 1.02) == 0) {
                        l.d.anim("hop");
                        l.d.zet(l.pos);
                        break;
                    }
                    if (nacht || r.nextInt(3) == 0) {
                        l.toestand = TERUG;
                        l.sprongT = 0;
                    } else {
                        l.doel = PpBewoners.doel(g, l, r, g.straal * 0.7);
                        l.pauze = 60 + r.nextInt(60);
                        ServerPlayer p = PpBewoners.dichtbij(sl, l.pos, 16);
                        if (p != null && r.nextInt(2) == 0) {
                            l.d.kijk(p.position());
                            l.d.eenmalig("blaas", 40, "idle");
                            l.t = 38;
                        } else {
                            l.d.anim("idle");
                        }
                    }
                }
                default -> {   // back to its pile (after a while it just hops over there)
                    Vec3 z = zetel(sl, g, i);
                    int uit = PpBewoners.stap(sl, l, z, 0.07, 1.02);
                    l.d.anim("hop");
                    l.d.zet(l.pos);
                    if (uit == 1 || ++l.sprongT > 400) {
                        l.pos = z;
                        l.d.setPos(z);
                        l.sprongT = -1;
                        l.toestand = NEST;
                        l.pauze = 160 + r.nextInt(200);
                    } else if (uit < 0) {
                        l.pos = l.pos.add(z.subtract(l.pos).normalize().scale(0.07));   // (over a little edge)
                    }
                }
            }
        }
    }

    private static void blaas(ServerLevel sl, PpBewoners.Lid l, RandomSource r) {
        Vec3 voor = Vec3.directionFromRotation(0, l.d.getYRot());
        float k = l.d.schaal();
        Vec3 mond = l.d.position().add(voor.scale(0.72 * k)).add(0, 0.85 * k, 0);
        if (PpZeepbel.blaas(sl, mond, voor)) {
            sl.playSound(null, l.d.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.NEUTRAL, 0.25f, 1.7f);
        }
    }

    // ---- the fairies -----------------------------------------------------------------------------------------------------------------------

    static void fee(ServerLevel sl, PpBewoners.Groep g, RandomSource r) {
        for (PpBewoners.Lid l : g.leden) {
            if (l.d.bezig()) {
                continue;
            }
            Vec3 d = l.doel.subtract(l.pos);
            double len = d.length();
            boolean klaar = len < 0.25;
            if (!klaar && l.pauze <= 0) {
                double snel = 0.075 + 0.02 * Math.sin(g.t * 0.05 + l.fase);
                Vec3 n = l.pos.add(d.scale(Math.min(1, snel / len))).add(0, Math.sin(g.t * 0.11 + l.fase) * 0.012, 0);
                BlockPos b = BlockPos.containing(n.x, n.y + 0.3, n.z);
                if (sl.getBlockState(b).getCollisionShape(sl, b).isEmpty() && sl.getFluidState(b).isEmpty()) {
                    l.pos = n;
                    l.d.anim("vlieg");
                } else {
                    klaar = true;
                }
            }
            if (klaar && --l.pauze <= 0) {
                ServerPlayer p = PpBewoners.dichtbij(sl, l.pos, 9);
                if (p != null && PpBewoners.kalm(p) > 60 && r.nextInt(3) == 0) {   // come and look
                    double a = r.nextDouble() * Math.PI * 2;
                    l.doel = p.position().add(Math.cos(a) * 1.5, 1.1 + r.nextDouble() * 0.5, Math.sin(a) * 1.5);
                } else {
                    l.doel = g.thuis.add((r.nextDouble() * 2 - 1) * g.straal, 1.0 + r.nextDouble() * 3, (r.nextDouble() * 2 - 1) * g.straal);
                }
                l.pauze = r.nextInt(3) == 0 ? 40 + r.nextInt(60) : 0;
                l.d.anim("idle");
            } else if (l.pauze > 0 && !klaar) {
                l.pauze--;
                l.d.anim("idle");
            }
            l.d.zet(l.pos);
            if (r.nextInt(50) == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, l.pos.x, l.pos.y + 0.5, l.pos.z, 1, 0.1, 0.1, 0.1, 0.005);
            }
        }
    }
}
