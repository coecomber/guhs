package nl.juiced.guhs.feature.vadsrijk.zone8.leven;

import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.economie.DecoBlock;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * Zone 8 "Het Ridderrijk", slice leven: the music (GeluidPlan + {@link Z8Leven}), town life ({@link Z8Steden}, stadsleven.Ridders), the crafts
 * (ambacht.Zone8Haken), little animals and the knights' deco (post recipes). Called from VadsrijkFeature ({@code register},
 * {@code payloads}); {@code client.Z8LevenClient} from VadsrijkClient. Lang prefix {@code vadsrijk.z8leven.*}, dev command
 * {@code /guhs vadsrijk z8leven}.
 */
public final class Z8LevenRegistry {
    public static final String L = "vadsrijk.z8leven.";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    /** The knights' deco (recipe {@code post_z8_<id>}, block {@code vr_z8_sier_<id>}), in the order of {@link #DECO}. */
    public static final List<String> SIER = List.of("vaandel_hert", "vaandel_zwaan", "vaandel_beer", "soepkom", "schild", "wapenrek", "molshoop", "harnasje");
    public static final List<DeferredBlock<DecoBlock>> DECO = List.of(deco("vaandel_hert", SoundType.WOOL, 4, 16), deco("vaandel_zwaan", SoundType.WOOL, 4, 16),
            deco("vaandel_beer", SoundType.WOOL, 4, 16), deco("soepkom", SoundType.METAL, 2, 9), deco("schild", SoundType.METAL, 3, 14),
            deco("wapenrek", SoundType.WOOD, 1, 16), deco("molshoop", SoundType.ROOTED_DIRT, 2, 8), deco("harnasje", SoundType.METAL, 4, 15));

    static {
        for (DeferredBlock<DecoBlock> b : DECO) {
            ITEMS.registerSimpleBlockItem(b);
        }
    }

    private Z8LevenRegistry() {
    }

    private static DeferredBlock<DecoBlock> deco(String id, SoundType geluid, int rand, int hoog) {
        return BLOCKS.registerBlock("vr_z8_sier_" + id, p -> new DecoBlock(p, Block.box(rand, 0, rand, 16 - rand, hoog, 16 - rand)),
                () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.6f).sound(geluid).noOcclusion());
    }

    /** One piece of deco by its {@link #SIER} id. */
    public static ItemStack sier(String id) {
        return new ItemStack(DECO.get(SIER.indexOf(id)).get());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        Z8Leven.streken();
        Z8Leven.beestjesPlekken();
        NeoForge.EVENT_BUS.addListener(Z8LevenRegistry::commandos);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    /** {@code z8leven plekken} (the gathering groups with their anchors), {@code z8leven tp <groep>}. */
    private static void commandos(RegisterCommandsEvent e) {
        var w = Commands.literal("z8leven").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        w.then(Commands.literal("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Ambachtplekken van zone 8:");
            for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
                if (g.zone() == 8) {
                    sb.append("\n").append(g.id()).append(" lv ").append(g.level()).append(" T").append(g.tier()).append(" @ ").append(g.anker() == null ? "-" : g.anker().toShortString());
                }
            }
            c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
            return 1;
        }));
        w.then(Commands.literal("tp").then(Commands.argument("groep", StringArgumentType.word()).suggests((c, b) -> {
            AmbachtPlekken.GROEPEN.stream().filter(g -> g.zone() == 8).forEach(g -> b.suggest(g.id()));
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
