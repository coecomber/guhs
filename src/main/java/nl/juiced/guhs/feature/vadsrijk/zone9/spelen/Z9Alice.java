package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Effect;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * Alice in Guhland: the shaft you fall down slowly, the little bottle (DRINK MIJ: small, again: normal; only under the tree, gone at every stop)
 * with the giant key you may push off the table when you are small (meld {@code z9:klein}), and the tea party (somebody calls OPSCHUIVEN: move
 * to the sparkling chair in time; anything else they call: stay; meld {@code z9:opschuiven}).
 */
public final class Z9Alice {
    /** The shaft: this far round the landing, this high above it. */
    public static final double SCHACHT_R = 7, SCHACHT_HOOG = 28.5;
    public static final int KLEIN_TICKS = 20 * 60 * 5, DUWEN = 5, STOELEN = 18, RONDES = 5, NODIG = 3;
    public static final double KLEIN = -0.6;
    private static final Identifier MAAT = Guhs.id("z9_klein");

    private Z9Alice() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.DRANKJE, (p, pos, st) -> drink(p));
        SpelBlok.KLIKS.put(SpelBlok.Soort.SLEUTEL, (p, pos, st) -> duw(p));
        SpelBlok.KLIKS.put(SpelBlok.Soort.THEEBEL, (p, pos, st) -> thee(p));
    }

    // ---- the shaft -----------------------------------------------------------------------------------------------------------------------------

    /** Falling down the rabbit hole here? */
    static boolean inSchacht(Vec3 v) {
        Vec3 l = Z9Plek.van("z9_11_landing");
        if (l == null) {
            return false;
        }
        double dx = v.x - l.x, dz = v.z - l.z, dy = v.y - l.y;
        return dx * dx + dz * dz < SCHACHT_R * SCHACHT_R && dy > -1.5 && dy < SCHACHT_HOOG;
    }

    static void tick(MinecraftServer s) {
        ServerLevel sl = Vadsrijk.level(s);
        if (sl == null || s.getTickCount() % 4 != 1) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            schacht(p);
        }
    }

    /** (also for tests) */
    static boolean schacht(ServerPlayer p) {
        if (p.isSpectator() || !inSchacht(p.position())) {
            return false;
        }
        if (!p.onGround()) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 12, 0, false, false));
            p.resetFallDistance();
            if (p.level().getGameTime() % 40 == 0) {
                Z9Taak.vonk(p, ParticleTypes.ENCHANT, p.position().add(0, 1, 0), 6, 1.2, 0.2);
            }
        }
        Z9Taak.zacht(p, 20);
        return true;
    }

    // ---- small -------------------------------------------------------------------------------------------------------------------------------------

    /** The room with the giant table, the corridor and the shaft: the only place where you may be small. */
    static boolean inHol(Vec3 v) {
        Vec3 l = Z9Plek.van("z9_11_landing"), k = Z9Plek.van("z9_11_kamer");
        if (l == null || k == null || v.y < l.y - 4 || v.y > l.y + 25) {
            return false;
        }
        Vec3 m = l.add(k).scale(0.5);
        double dx = v.x - m.x, dz = v.z - m.z;
        return dx * dx + dz * dz < 40 * 40;
    }

    public static boolean drink(ServerPlayer p) {
        if (Z9Effect.heeft(p, "klein")) {
            boolean ok = Z9Effect.probeerStop(p, "klein", Z9Stop.ZELF);
            if (!ok) {
                Z9Taak.balk(p, "klein.krap");
            }
            return ok;
        }
        if (!inHol(p.position())) {
            Z9Taak.balk(p, "klein.hier_niet");
            return false;
        }
        if (p.isPassenger()) {
            Z9Taak.balk(p, "afstappen");
            return false;
        }
        Z9Effect.start(p, new Klein());
        Z9Taak.geluid(p, SoundEvents.GENERIC_DRINK, 0.9f, 1.3f);
        Z9Taak.balk(p, "klein.aan");
        return true;
    }

    private static final class Klein extends Z9Effect {
        Klein() {
            super("klein", KLEIN_TICKS, true);
        }

        @Override
        protected void aan(ServerPlayer p) {
            zet(p, true);
        }

        @Override
        protected boolean mag(ServerPlayer p) {
            return Z9Taak.inRijk(p.level()) && inHol(p.position()) && !p.isPassenger();
        }

        /** Is there room for a grown guh? */
        @Override
        protected boolean magUit(ServerPlayer p) {
            AABB b = p.getBoundingBox();
            double h = b.getYsize() / (1 + KLEIN), w = b.getXsize() / (1 + KLEIN) / 2 - 0.02;
            return p.level().noBlockCollision(p, new AABB(p.getX() - w, p.getY() + 0.02, p.getZ() - w, p.getX() + w, p.getY() + h, p.getZ() + w));
        }

        @Override
        protected void uit(ServerPlayer p, Z9Stop r) {
            zet(p, false);
            Z9Taak.geluid(p, SoundEvents.SLIME_SQUISH, 0.7f, 0.7f);
            Z9Taak.balk(p, "klein.uit");
        }
    }

    private static void zet(ServerPlayer p, boolean aan) {
        AttributeInstance a = p.getAttribute(Attributes.SCALE);
        if (a == null) {
            return;
        }
        a.removeModifier(MAAT);
        if (aan) {
            a.addOrUpdateTransientModifier(new AttributeModifier(MAAT, KLEIN, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        p.refreshDimensions();
    }

    // ---- the key --------------------------------------------------------------------------------------------------------------------------------------

    /** Push the key (only when you are small): five times and it rolls off the table. */
    public static boolean duw(ServerPlayer p) {
        if (!Z9Effect.heeft(p, "klein")) {
            Z9Taak.balk(p, "sleutel.groot");
            return false;
        }
        long nu = p.level().getGameTime();
        if (nu < Z9Dag.data(p).getLongOr("duw_tot", 0) && Z9Dag.data(p).getLongOr("duw_tot", 0) < nu + 40) {
            return false;
        }
        Z9Dag.data(p).putLong("duw_tot", nu + 10);
        int n = Z9Dag.data(p).getIntOr("duw", 0) + 1;
        if (n < DUWEN) {
            Z9Dag.data(p).putInt("duw", n);
            Z9Taak.geluid(p, SoundEvents.CHAIN_STEP, 0.8f, 0.7f + n * 0.1f);
            Z9Taak.balk(p, "sleutel.duw", n, DUWEN);
            return true;
        }
        Z9Dag.data(p).remove("duw");
        rol(p);
        Z9Taak.zeg(p, "sleutel.klaar");
        Z9Dag.verhaal(p, "klein");
        return true;
    }

    /** The key tumbles over the edge (seen by this player). */
    private static void rol(ServerPlayer p) {
        Vec3 a = Z9Plek.nodig("z9_11_sleutel").add(1.5, 0.2, 0);
        Z9Ding d = Z9Ding.maak(Z9Taak.level(p), Z9Ding.Soort.SLEUTEL, 0xF4C430, a, 90, x -> x == p);
        Z9Taak.geluid(p, SoundEvents.CHAIN_BREAK, 1f, 0.8f);
        if (d == null) {
            return;
        }
        d.leven = 60;
        VALLEND.add(new Object[] {d, a, p});
    }

    private static final List<Object[]> VALLEND = new ArrayList<>();

    static void sleutelTick() {
        VALLEND.removeIf(o -> {
            Z9Ding d = (Z9Ding) o[0];
            Vec3 a = (Vec3) o[1];
            if (d.isRemoved()) {
                return true;
            }
            double t = d.tickCount;
            double val = Math.max(0, t - 8);
            double y = Math.max(Z9Plek.nodig("z9_11_landing").y, a.y - val * val * 0.04);
            d.zet(new Vec3(a.x + Math.min(3.5, t * 0.25), y, a.z));
            d.rol(d.rol() + 22);
            if (y <= Z9Plek.nodig("z9_11_landing").y + 1e-3) {
                d.leven = Math.min(d.leven, d.tickCount + 30);
                Z9Taak.geluid((ServerPlayer) o[2], SoundEvents.BELL_BLOCK, 0.8f, 1.8f);
                return true;
            }
            return false;
        });
    }

    // ---- the tea party ----------------------------------------------------------------------------------------------------------------------------------

    public static boolean thee(ServerPlayer p) {
        return Z9Taak.start(p, new Thee());
    }

    static final class Thee extends Z9Taak {
        static final int OP_TIJD = 45;
        int stoel, ronde, goed;
        private int wacht = 60, roep = -1;
        /** What was called: 0 = OPSCHUIVEN, else something that only sounds like it. */
        int wat = -1;

        Thee() {
            super("thee", Z9Plek.nodig("z9_theetafel"), 22);
        }

        @Override
        protected void begin(ServerPlayer p) {
            zeg(p, "thee.uitleg");
            List<String> ids = new ArrayList<>();
            for (int k = 1; k <= STOELEN; k++) {
                ids.add("z9_11_stoel_" + k);
            }
            String d = Z9Plek.dichtst(p.position(), 40, ids);
            stoel = d == null ? 1 : ids.indexOf(d) + 1;
        }

        static String id(int k) {
            return "z9_11_stoel_" + k;
        }

        /** The next chair on the same side of the table (odd ones north, even ones south; at the end back to the start of the row). */
        static int volgende(int k) {
            return k + 2 <= STOELEN ? k + 2 : k - 2;
        }

        private boolean opStoel(ServerPlayer p, int k) {
            return Z9Plek.bij(p.position(), id(k), 1.25);
        }

        /** Somebody calls (tests pass the word). */
        void roep(ServerPlayer p, int w) {
            wat = w;
            roep = tik;
            balk(p, net.minecraft.network.chat.Component.translatable(K + "thee.roep." + w)
                    .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD));
            geluid(p, SoundEvents.BELL_BLOCK, 0.7f, 1.2f);
        }

        @Override
        protected boolean stap(ServerPlayer p) {
            int doel = wat == 0 ? volgende(stoel) : stoel;
            if (tik % 5 == 0) {
                vonk(p, ParticleTypes.HAPPY_VILLAGER, Z9Plek.nodig(id(doel)).add(0, 0.6, 0), 2, 0.25, 0);
            }
            if (wat < 0) {
                if (!opStoel(p, stoel)) {
                    if (tik % 40 == 0) {
                        balk(p, "thee.ga_zitten");
                    }
                    return false;
                }
                if (--wacht <= 0) {
                    ronde++;
                    roep(p, p.getRandom().nextInt(10) < 7 ? 0 : 1 + p.getRandom().nextInt(4));
                }
                return false;
            }
            if (tik - roep < OP_TIJD) {
                return false;
            }
            boolean ok = opStoel(p, doel);
            if (ok) {
                goed++;
                balk(p, wat == 0 ? "thee.goed" : "thee.goed_blijf", goed, ronde);
                geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1.5f);
            } else {
                balk(p, wat == 0 ? "thee.laat" : "thee.blijf");
                level(p).playSound(null, p.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.5f, 1.4f);
                vonk(p, ParticleTypes.SPLASH, p.position().add(0, 2, 0), 30, 0.3, 0.1);
            }
            stoel = doel;
            wat = -1;
            wacht = 40 + p.getRandom().nextInt(50);
            return ronde >= RONDES;
        }

        @Override
        protected void klaar(ServerPlayer p, Z9Stop r) {
            if (r != Z9Stop.KLAAR) {
                return;
            }
            boolean ok = goed >= NODIG;
            if (!ok && Questlog.actief(p, "z9_al1_hol") && Z9Dag.mislukt(p, "thee")) {
                ok = true;
                zeg(p, "thee.hulp");
            }
            if (ok) {
                Z9Dag.gelukt(p, "thee");
                Z9Dag.verhaal(p, "opschuiven");
                geluid(p, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
            }
            zeg(p, ok ? "thee.klaar" : "thee.opnieuw", goed, RONDES);
        }
    }
}
