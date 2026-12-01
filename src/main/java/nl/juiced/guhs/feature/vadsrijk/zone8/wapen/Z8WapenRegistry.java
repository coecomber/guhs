package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.world.TikWacht;

/**
 * Zone 8 "Het Ridderrijk", slice wapen: the self-drawn coat of arms (see {@link Z8Wapens}). Called from VadsrijkFeature ({@code register},
 * {@code payloads}) and {@code client.Z8WapenClient} from VadsrijkClient. Lang prefix {@code vadsrijk.z8wapen.*}, generator
 * tools/features/vadsrijk_z8wapen.py, dev command {@code /guhs vadsrijk z8wapen teken | lijst | wis <naam> | ridder <orde> | hang <orde> |
 * los | roep | zet}.
 */
public final class Z8WapenRegistry {
    public static final String VAANDEL_ID = "vr_z8_wapenvaandel";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Guhs.MODID);

    public static final DeferredBlock<WapenVaandelBlok> VAANDEL = BLOCKS.registerBlock(VAANDEL_ID, WapenVaandelBlok::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1f, 3_600_000f).sound(SoundType.WOOL).noOcclusion().noCollision().noLootTable());
    public static final DeferredItem<BlockItem> VAANDEL_ITEM = ITEMS.registerSimpleBlockItem(VAANDEL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WapenVaandelBlok.Leeg>> VAANDEL_BE = BLOCK_ENTITIES.register(VAANDEL_ID,
            () -> new BlockEntityType<>(WapenVaandelBlok.Leeg::new, VAANDEL.get()));

    private Z8WapenRegistry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        Z8Wapens.KAAP.id();   // (loads the class: the cloak is in the wardrobe's catalogue from the start)
        QuestMotor.ACTIES.put(Z8Ids.ACTIE_WAPEN, (p, a) -> {
            if (a.isEmpty() || a.equals("teken")) {
                Z8Wapens.open(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                Z8Wapens.login(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Z8Wapens.uitgelogd(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> Z8Wapens.wisAlles());
        TikWacht.post("Z8Wapens", e -> Z8Wapens.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(Z8WapenRegistry::commandos);
    }

    public static void payloads(PayloadRegistrar registrar) {
        Z8WapenPayloads.register(registrar);
    }

    /**
     * The banner that belongs on this world spot, or null: {@code z8_vaandel_<orde>_1|2} = gate, {@code _3|4} = hall, the row of honour and
     * the moles' little one. The world builder places the same states (Z8_CONTRACT 8, wapen), with the anchor's own rotation.
     */
    @Nullable
    public static BlockState opPlek(String id) {
        BlockState b = VAANDEL.get().defaultBlockState();
        if (id.matches("z8_vaandel_(hert|zwaan|beer)_[1-4]")) {
            return b.setValue(WapenVaandelBlok.SOORT, id.endsWith("_1") || id.endsWith("_2") ? WapenVaandelBlok.Soort.POORT : WapenVaandelBlok.Soort.ZAAL);
        }
        if (id.matches("(anker_)?z8_rij_van_eer_\\d+")) {
            int n = Integer.parseInt(id.substring(id.lastIndexOf('_') + 1)) - 1;
            return n < 0 || n >= WapenVaandelBlok.NUMMERS ? null
                    : b.setValue(WapenVaandelBlok.SOORT, WapenVaandelBlok.Soort.EER).setValue(WapenVaandelBlok.NUMMER, n).setValue(WapenVaandelBlok.ROTATIE, 8);
        }
        return id.equals("z8_vijfde_vaandel") ? b.setValue(WapenVaandelBlok.SOORT, WapenVaandelBlok.Soort.MOL) : null;
    }

    // ---- dev / OP -----------------------------------------------------------------------------------------------------------------------

    private static LiteralArgumentBuilder<CommandSourceStack> dev(String naam) {
        return Commands.literal(naam).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    }

    @Nullable
    private static Wapen zoek(MinecraftServer s, String naam) {
        return Z8WapenData.van(s).alle().stream().filter(w -> w.naam().equalsIgnoreCase(naam) || w.maker().toString().equals(naam)).findFirst().orElse(null);
    }

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("z8wapen");
        w.then(dev("teken").executes(c -> {
            Z8Wapens.open(c.getSource().getPlayerOrException());
            return 1;
        }));
        w.then(dev("lijst").executes(c -> {
            Z8WapenData d = Z8WapenData.van(c.getSource().getServer());
            c.getSource().sendSuccess(() -> Component.literal(d.alle().size() + " wapens, " + d.ridders().size() + " in de rij van eer"), false);
            d.alle().forEach(x -> c.getSource().sendSuccess(() -> Component.literal(" - " + x.naam() + " v" + x.versie() + " " + x.vorm().id()
                    + (x.armschild() ? " +armschild" : "") + (x.ridder() > 0 ? " ridder" : "")), false));
            return d.alle().size();
        }));
        w.then(dev("wis").then(Commands.argument("naam", StringArgumentType.word()).executes(c -> {
            Wapen x = zoek(c.getSource().getServer(), StringArgumentType.getString(c, "naam"));
            if (x == null) {
                c.getSource().sendFailure(Component.literal("Geen wapen van die naam (zie lijst)"));
                return 0;
            }
            Z8Wapens.wis(c.getSource().getServer(), x.maker());
            c.getSource().sendSuccess(() -> Component.literal("Wapen van " + x.naam() + " is weg"), true);
            return 1;
        })));
        for (String wat : new String[]{"ridder", "hang"}) {
            w.then(dev(wat).then(Commands.argument("orde", StringArgumentType.word()).suggests((c, b) -> {
                Z8Wapens.ORDES.forEach(b::suggest);
                return b.buildFuture();
            }).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                String o = StringArgumentType.getString(c, "orde");
                if (!Z8Wapens.ORDES.contains(o)) {
                    return 0;
                }
                if (wat.equals("ridder")) {
                    Questlog.zetVlag(p, "z8_" + o, true);
                    Z8Wapens.stuurStaat(p);
                    Z8Wapens.ridder(p);
                    return 1;
                }
                return Z8Wapens.hang(p, o) ? 1 : 0;
            })));
        }
        w.then(dev("los").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Spelers.data(p).extra(Z8Wapens.DATA).remove("zalen");
            Spelers.data(p).extra(Z8Wapens.DATA).remove("geteld");
            Z8Wapens.stuurStaat(p);
            return 1;
        }));
        w.then(dev("roep").executes(c -> {
            for (int i = 1; i <= Z8Wapens.ROEPEN; i++) {
                Component r = Z8Wapens.roep(i);
                c.getSource().sendSuccess(() -> r, false);
            }
            return Z8Wapens.ROEPEN;
        }));
        // places every banner on its world spot (for a map that does not have them yet)
        w.then(dev("zet").executes(c -> {
            ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
            int n = 0;
            for (Map.Entry<String, BlockPos> e : Z8WereldPlekken.ALLE.entrySet()) {
                BlockState s = opPlek(e.getKey());
                if (sl != null && s != null && sl.getBlockState(e.getValue()).isAir()) {
                    sl.setBlock(e.getValue(), s, Block.UPDATE_ALL);
                    n++;
                }
            }
            int k = n;
            c.getSource().sendSuccess(() -> Component.literal(k + " vaandels gezet"), true);
            return n;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
