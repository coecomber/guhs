package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Effect;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Rit;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Vraag;

/** Het Lelijke Guhje: brooding on an egg until it hatches (every day something else) and the Spiegelwater (a minute of swan wings, for the eye only). */
public final class Z9Lelijk {
    public static final int BROEDTIJD = 20 * 15, VLEUGELTIJD = 20 * 60, UITKOMSTEN = 9;

    private Z9Lelijk() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.BROEDEI, (p, pos, st) -> broed(p));
    }

    public static boolean broed(ServerPlayer p) {
        if (!Z9Dag.na(p, "z9_le1_koor")) {
            Z9Taak.balk(p, "broed.nog");
            return false;
        }
        Vec3 v = Z9Plek.nodig("z9_09_broeden");
        boolean ok = Z9Taak.start(p, new Z9Rit("broeden", List.of(v.add(0, 0.15, 0)), 0, BROEDTIJD, v, Z9Plek.yaw("z9_09_broeden"), v).elkeTik(x -> {
            Z9Taak t = Z9Taak.van(x);
            int n = t instanceof Z9Rit r ? r.tikken() : 0;
            if (n % 20 == 0) {
                Z9Taak.balk(x, n >= BROEDTIJD - 60 ? "broed.krak" : "broed.warm", (BROEDTIJD - n) / 20);
                Z9Taak.geluid(x, n >= BROEDTIJD - 60 ? SoundEvents.TURTLE_EGG_CRACK : SoundEvents.WOOL_STEP, 0.6f, 1.2f);
            }
        }).aangekomen(x -> {
            Z9Taak.geluid(x, SoundEvents.TURTLE_EGG_HATCH, 0.9f, 1.3f);
            Z9Taak.vonk(x, ParticleTypes.POOF, x.position().add(0, 0.5, 0), 10, 0.4, 0.02);
            Z9Dag.gespeeld(x, "koor");
            Z9Vraag.vertel(x, "vadsrijk.npc.verteller", List.of(Z9Taak.K + "broed.uit." + Z9Dag.vandaag("ei", UITKOMSTEN)));
        }).vroeg(x -> Z9Taak.balk(x, "broed.koud")));
        if (ok) {
            Z9Taak.balk(p, "broed.begin");
        }
        return ok;
    }

    // ---- the mirror water -------------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer s) {
        if (s.getTickCount() % 10 != 6) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(s);
        Vec3 w = Z9Plek.van("z9_09_spiegel_plank");
        if (sl == null || w == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && p.position().distanceToSqr(w) < 2.2 * 2.2) {
                vleugels(p);
            }
        }
    }

    /** Swan wings (again: the minute starts anew, without another word). */
    public static void vleugels(ServerPlayer p) {
        if (Z9Effect.heeft(p, "zwaan")) {
            if (Z9Effect.over(p, "zwaan") < 30) {
                Z9Effect.verleng(p, "zwaan");
            }
            return;
        }
        Z9Effect.stop(p, "pak", nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop.ZELF);
        Z9Effect.start(p, new Z9Leen("zwaan", VLEUGELTIJD, List.of(List.of("leen:zwanenvleugels", "vleugel:pluis")), -1));
        Z9Taak.balk(p, "zwaan." + p.getRandom().nextInt(3));
        Z9Taak.geluid(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.4f);
        Z9Taak.vonk(p, ParticleTypes.END_ROD, p.position().add(0, 1.2, 0), 14, 0.6, 0.02);
    }
}
