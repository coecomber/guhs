package nl.juiced.guhs.feature.vadsrijk.zone10.bazen;

import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Dev command {@code /guhs vadsrijk zone10bazen ...} (op level 2):
 * <pre>
 *   naar boorworm|kristalreus|hart      to the arena
 *   reset                               both field bosses fresh in their arena
 *   hart                                the Bergeshart fight starts for you (as the story's action zone10_hart:start)
 *   wakker | fase | blij | info         the nearest zone-10 boss
 *   duik | boor | kandij | sputter      De Grote Boorworm
 *   stamp | kniel | trek | vals | toon  De Kristalreus
 *   korst | lek | warm                  Het Bergeshart
 * </pre>
 */
public final class Z10BazenCommando {
    private Z10BazenCommando() {
    }

    private interface Doe<T extends Z10Baas> {
        void doe(T b, ServerLevel sl, ServerPlayer p);
    }

    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("zone10bazen").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        naar(k, "boorworm", Z10BazenPlekken.PUT.offset(0, 0, Z10BazenPlekken.PUT_STRAAL - 2));
        naar(k, "kristalreus", Z10BazenPlekken.REUZENBED.offset(0, 0, Z10BazenPlekken.BED_STRAAL - 2));
        naar(k, "hart", Z10BazenPlekken.HARTPLATFORM.offset(0, 0, 6));
        k.then(Commands.literal("reset").executes(c -> {
            for (String a : Z10BazenRegistry.arenaIds()) {
                Arenas.reset(c.getSource().getServer(), a);
            }
            return zeg(c, "De Boorworm en De Kristalreus liggen er weer.");
        }));
        k.then(Commands.literal("hart").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Bergeshart h = Bergeshart.start(p.level(), p);
            return zeg(c, h == null ? "Geen hart." : "Het Bergeshart vecht (" + h.blockPosition().toShortString() + ").");
        }));
        doe(k, "wakker", Z10Baas.class, (b, sl, p) -> b.maakWakker(p));
        doe(k, "fase", Z10Baas.class, (b, sl, p) -> {
            b.maakWakker(p);
            b.krijgSchade(b.maxVads() * 0.4, p);
        });
        doe(k, "blij", Z10Baas.class, (b, sl, p) -> b.verslagen(p));
        doe(k, "info", Z10Baas.class, (b, sl, p) -> {
        });
        doe(k, "duik", GroteBoorworm.class, (b, sl, p) -> b.duik(sl, p));
        doe(k, "boor", GroteBoorworm.class, (b, sl, p) -> b.boor(sl, p));
        doe(k, "kandij", GroteBoorworm.class, (b, sl, p) -> {
            for (Z3Doel d : b.doelen(Z10BazenRegistry.KANDIJKIST.get())) {
                b.doelGebruikt(d, p);
                break;
            }
        });
        doe(k, "sputter", GroteBoorworm.class, (b, sl, p) -> b.gooi(sl, p));
        doe(k, "stamp", Kristalreus.class, (b, sl, p) -> b.stamp(sl));
        doe(k, "kniel", Kristalreus.class, (b, sl, p) -> b.kniel(sl));
        doe(k, "trek", Kristalreus.class, (b, sl, p) -> {
            for (int i = 0; i < 3; i++) {
                if ((b.bitjes() >> i & 1) == 0) {
                    b.trekUit(sl, i);
                    break;
                }
            }
        });
        doe(k, "vals", Kristalreus.class, (b, sl, p) -> b.vals(sl));
        doe(k, "toon", Kristalreus.class, (b, sl, p) -> b.toonGoed(sl));
        doe(k, "korst", Bergeshart.class, (b, sl, p) -> {
            for (Z3Doel d : b.doelen(Z10BazenRegistry.KORST.get())) {
                d.krijgSchade(d.vads() + 1, p);
                break;
            }
        });
        doe(k, "lek", Bergeshart.class, (b, sl, p) -> b.lek(sl, 2));
        doe(k, "warm", Bergeshart.class, (b, sl, p) -> {
            for (Z3Doel d : b.warmePlekken()) {
                if (d.stand() == 0) {
                    b.warmAan(sl, d);
                    break;
                }
            }
        });
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    private static void naar(LiteralArgumentBuilder<CommandSourceStack> k, String naam, BlockPos b) {
        k.then(Commands.literal("naar").then(Commands.literal(naam).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            if (sl == null) {
                return zeg(c, "Geen Vadsrijk.");
            }
            if (!Vadsrijk.in(p)) {
                VadsrijkCommando.naarBinnen(p, false);
            }
            sl.getChunk(b);
            p.teleportTo(sl, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, Set.of(), 180, 0, true);
            return zeg(c, "Naar " + naam + " (" + b.toShortString() + ").");
        })));
    }

    private static <T extends Z10Baas> void doe(LiteralArgumentBuilder<CommandSourceStack> k, String naam, Class<T> soort, Doe<T> d) {
        k.then(Commands.literal(naam).executes(c -> {
            T b = vind(c, soort);
            if (b == null) {
                c.getSource().sendFailure(Component.literal("Geen " + soort.getSimpleName() + " in de buurt."));
                return 0;
            }
            ServerPlayer p = c.getSource().getPlayerOrException();
            d.doe(b, p.level(), p);
            return zeg(c, naam + ": " + b.baasId() + " fase " + b.fase() + ", " + (int) (100 * b.vads() / Math.max(1, b.maxVads())) + " % op "
                    + b.blockPosition().toShortString());
        }));
    }

    @Nullable
    private static <T extends Z10Baas> T vind(CommandContext<CommandSourceStack> c, Class<T> soort) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        return p.level().getEntitiesOfClass(soort, p.getBoundingBox().inflate(64), b -> !b.geplofd()).stream()
                .min(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(p))).orElse(null);
    }

    private static int zeg(CommandContext<CommandSourceStack> c, String s) {
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }
}
