package nl.juiced.guhs.feature.vadsrijk.zone9.leven;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;

/**
 * Zone 9 "Het Opengeslagen Boek", slice leven: the music (GeluidPlan + {@link Z9Leven}), town life ({@link Z9Steden}, stadsleven.Lezers),
 * the crafts (ambacht.Zone9Haken, the recipes) and the little animals. Called from VadsrijkFeature ({@code register}, {@code payloads});
 * {@code client.Z9LevenClient} from VadsrijkClient (nothing to do there). Lang prefix {@code vadsrijk.z9leven.*}, dev command
 * {@code /guhs vadsrijk z9leven}.
 */
public final class Z9LevenRegistry {
    public static final String L = "vadsrijk.z9leven.";

    private Z9LevenRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z9Leven.streken();
        Z9Leven.beestjesPlekken();
        // a closing line is back: the last bars of Het Slotlied with their last note (as long as the wings of the decor take to open)
        Z9Stand.BIJ_SLOT.add((p, i) -> GeluidRegistry.stinger(p, "slotregel"));
        NeoForge.EVENT_BUS.addListener(Z9LevenRegistry::commandos);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    /** {@code z9leven plekken} (the gathering groups with their anchors), {@code z9leven tp <groep>}. */
    private static void commandos(RegisterCommandsEvent e) {
        var w = Commands.literal("z9leven").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        w.then(Commands.literal("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Ambachtplekken van zone 9:");
            for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
                if (g.zone() == 9) {
                    sb.append("\n").append(g.id()).append(" lv ").append(g.level()).append(" T").append(g.tier()).append(" @ ").append(g.anker() == null ? "-" : g.anker().toShortString());
                }
            }
            c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
            return 1;
        }));
        w.then(Commands.literal("tp").then(Commands.argument("groep", StringArgumentType.word()).suggests((c, b) -> {
            AmbachtPlekken.GROEPEN.stream().filter(g -> g.zone() == 9).forEach(g -> b.suggest(g.id()));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            AmbachtPlekken.Groep g = AmbachtPlekken.groep(StringArgumentType.getString(c, "groep"));
            if (g == null || g.anker() == null) {
                c.getSource().sendFailure(Component.literal("Onbekende groep"));
                return 0;
            }
            p.teleportTo(g.anker().getX() + 0.5, g.anker().getY() + 2, g.anker().getZ() + 0.5);
            return 1;
        })));
        e.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
