package nl.juiced.guhs.feature.guhscape.quest;

import java.util.function.Consumer;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.stad.GsStadGuh;
import nl.juiced.guhs.feature.guhscape.stad.GsStadNpcs;

/**
 * Guhs 1.14 Guhscape, golf 3 slice <b>quests</b> (guhscape/CONTRACT_GOLF3.md): the quest system ({@link GsQuests}, own attachment
 * {@code guhs:gs_quests}), conversations in a chathead box ({@link GsGesprek}, every townsguh of Knabbelstede talks there), the quest
 * list (tab 3) with journals and "Volgen", the tracker (box, minimap arrow, a glowing marker over the target), the farm of
 * Knabbelstede ({@link GsBoerderij}: eggs, milking, grain to flour, shearing, spinning; placed by {@link GsQuestBouw}, plus a
 * proefveld copy), and the quests De Vlaaibelasting, Een Trui voor Stro-Sjaak and Het Kraaitje van Vergeetbout (the Pijlenpikker).
 * Resources: tools/features/guhscape_quests.py. Client: {@code quest.client.GsQuestClient}.
 */
public final class GsQuestFeature {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GsQuestData>> DATA = ATTACHMENTS.register("gs_quests",
            () -> AttachmentType.serializable(GsQuestData::new).copyOnDeath().build());
    /** Tests: conversations also outside the dimension (the gametest level). */
    static boolean testBuiten;

    private GsQuestFeature() {
    }

    public static void register(IEventBus modBus) {
        GsQuestItems.ITEMS.register(modBus);
        ATTACHMENTS.register(modBus);
        GsQuests.registreer(new KokQuest());
        GsQuests.registreer(new WolQuest());
        GsQuests.registreer(new PijlenpikkerQuest());
        GsQuestBouw.registreerExtra();
        GsStadNpcs.praatHaak = GsGesprekken::praat;
        nl.juiced.guhs.world.TikWacht.post("GsQuests", e -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            GsQuests.vergeet(e.getEntity().getUUID());
            GsGesprek.vergeet(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                GsGesprek.sluit(p);
                if (GsKern.isInGuhscape(p)) {
                    GsQuests.syncNu(p);
                }
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsQuestPayloads.register(registrar);
    }

    /** Client only (FeaturesClient). */
    public static void client(IEventBus modBus) {
        nl.juiced.guhs.feature.guhscape.quest.client.GsQuestClient.init(modBus);
    }

    public static void creative(Consumer<ItemStack> output) {
        GsQuestItems.creative(output);
    }

    static void tick(MinecraftServer server) {
        GsQuests.tick(server);
        GsGesprek.tick(server);
        if (server.getTickCount() % 40 != 23) {
            return;
        }
        ServerLevel level = GsKern.level(server);
        if (level == null || level.players().isEmpty()) {
            return;
        }
        GsQuestBouw.zorgStad(level);
        GsBoerderij.tick(level);
    }

    // =====================================================================================================================
    // commands (op): /guhs guhscape quest ...
    // =====================================================================================================================

    private static final SuggestionProvider<CommandSourceStack> IDS = (c, b) -> SharedSuggestionProvider.suggest(
            GsQuests.alle().stream().map(q -> q.id), b);

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> q = Commands.literal("quest").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        q.then(Commands.literal("proefveld").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null || !GsKern.isInGuhscape(p)) {
                c.getSource().sendFailure(Component.literal("Eerst inloggen in Guhscape."));
                return 0;
            }
            GsQuestBouw.bouwProefveld(level);
            GsKern.zetOp(p, GsQuestPlekken.proef(new int[] {12, 0, 4}));
            return 1;
        }));
        q.then(Commands.literal("bouw").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level != null) {
                GsQuestBouw.bouwStad(level);
            }
            c.getSource().sendSuccess(() -> Component.literal("Knabbelstede: boerderij, maalhoek en Het Scheve Torentje geplaatst."), true);
            return 1;
        }));
        q.then(Commands.literal("naar").then(Commands.argument("waar", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[] {"kippenhof", "molen", "koeien", "schapen", "toren", "kok", "boerin"}, b))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    int[] s = switch (StringArgumentType.getString(c, "waar")) {
                        case "kippenhof" -> new int[] {84, 7, 51};
                        case "molen" -> new int[] {50, 7, 66};
                        case "koeien" -> new int[] {66, 7, 20};
                        case "schapen" -> new int[] {44, 8, 38};
                        case "toren" -> new int[] {66, 7, 79};
                        case "kok" -> new int[] {84, 7, 70};
                        case "boerin" -> new int[] {46, 8, 37};
                        default -> null;
                    };
                    return s != null && GsKern.zetOp(p, GsQuestPlekken.stad(s)) ? 1 : 0;
                })));
        q.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (GsQuest x : GsQuests.alle()) {
                String regel = x.id + ": " + GsQuests.status(p, x.id) + " stap " + GsQuests.stap(p, x.id);
                c.getSource().sendSuccess(() -> Component.literal(regel), false);
            }
            c.getSource().sendSuccess(() -> Component.literal("questpunten " + GsQuests.questPunten(p) + "/" + GsQuests.maxQuestPunten()), false);
            return 1;
        }));
        q.then(Commands.literal("reset").executes(c -> {
            GsQuests.reset(c.getSource().getPlayerOrException(), null);
            return 1;
        }).then(Commands.argument("id", StringArgumentType.word()).suggests(IDS).executes(c -> {
            GsQuests.reset(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"));
            return 1;
        })));
        q.then(Commands.literal("start").then(Commands.argument("id", StringArgumentType.word()).suggests(IDS).executes(c -> {
            GsQuests.start(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"));
            return 1;
        })));
        q.then(Commands.literal("stap").then(Commands.argument("id", StringArgumentType.word()).suggests(IDS)
                .then(Commands.argument("n", IntegerArgumentType.integer(0, 99)).executes(c -> {
                    GsQuests.zetStap(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"), IntegerArgumentType.getInteger(c, "n"));
                    return 1;
                }))));
        q.then(Commands.literal("klaar").then(Commands.argument("id", StringArgumentType.word()).suggests(IDS).executes(c -> {
            GsQuests.klaar(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id"));
            return 1;
        })));
        q.then(Commands.literal("volg").then(Commands.argument("id", StringArgumentType.word()).suggests(IDS).executes(c ->
                GsQuests.volg(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id")) ? 1 : 0)));
        q.then(Commands.literal("praat").then(Commands.argument("npc", StringArgumentType.word()).executes(GsQuestFeature::praat)));
        q.then(Commands.literal("antwoord").then(Commands.argument("n", IntegerArgumentType.integer(-2, 4)).executes(c -> {
            GsGesprek.antwoord(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n"));
            return 1;
        })));
        q.then(Commands.literal("doe").then(Commands.argument("wat", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[] {"ei", "melk", "pluk", "trechter", "hendel", "schep", "schaar", "scheer", "spin", "schiet"}, b))
                .executes(c -> doe(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "wat")) ? 1 : 0)));
        q.then(Commands.literal("tekst").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            String t = GsGesprek.wacht(p) + ": " + GsGesprek.tekstNu(p);
            c.getSource().sendSuccess(() -> Component.literal(t), false);
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(q)));
    }

    /** Test helper (AutoCheck): the menu's farm action on the nearest such thing, as if clicked. */
    private static boolean doe(ServerPlayer p, String wat) {
        if (!(p.level() instanceof ServerLevel level) || !GsKern.isInGuhscape(p)) {
            return false;
        }
        net.minecraft.core.BlockPos bij = p.blockPosition();
        switch (wat) {
            case "melk", "scheer" -> {
                Class<? extends net.minecraft.world.entity.Entity> soort = wat.equals("melk") ? net.minecraft.world.entity.animal.cow.Cow.class
                        : net.minecraft.world.entity.animal.sheep.Sheep.class;
                var e = level.getEntitiesOfClass(soort, p.getBoundingBox().inflate(48), x -> GsQuestActies.isOnze(x)
                                && !(x instanceof net.minecraft.world.entity.animal.sheep.Sheep s && s.isSheared()))
                        .stream().min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                if (e == null) {
                    return false;
                }
                GsQuestActies.klik(p, level, wat.equals("melk") ? "q_melk" : "q_scheer", e, e.blockPosition());
                return true;
            }
            case "pluk" -> {
                net.minecraft.core.BlockPos best = null;
                for (net.minecraft.core.BlockPos b : net.minecraft.core.BlockPos.betweenClosed(bij.offset(-24, -3, -24), bij.offset(24, 3, 24))) {
                    if (GsQuestPlekken.isGraan(level, b) && (best == null || b.distSqr(bij) < best.distSqr(bij))) {
                        best = b.immutable();
                    }
                }
                if (best == null) {
                    return false;
                }
                GsQuestActies.klik(p, level, "q_pluk", null, best);
                return true;
            }
            default -> {
                GsQuestPlekken.Soort s = switch (wat) {
                    case "ei" -> GsQuestPlekken.Soort.NEST;
                    case "trechter" -> GsQuestPlekken.Soort.TRECHTER;
                    case "hendel" -> GsQuestPlekken.Soort.HENDEL;
                    case "schep" -> GsQuestPlekken.Soort.MEELBAK;
                    case "spin" -> GsQuestPlekken.Soort.SPINNEWIEL;
                    case "schaar" -> GsQuestPlekken.Soort.SPIJKER;
                    case "schiet" -> GsQuestPlekken.Soort.OEFENSCHIJF;
                    default -> null;
                };
                if (s == null) {
                    return false;
                }
                net.minecraft.core.BlockPos best = null;
                for (var e : GsQuestPlekken.kaart().entrySet()) {
                    net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.of(e.getKey());
                    if (e.getValue() == s && (best == null || b.distSqr(bij) < best.distSqr(bij))) {
                        best = b;
                    }
                }
                if (best == null) {
                    return false;
                }
                GsQuestActies.klik(p, level, "q_" + (wat.equals("ei") ? "ei" : wat), null, best);
                return true;
            }
        }
    }

    /** Test helper: walk to the nearest townsguh with this id and talk (the menu's "Praten-met"). */
    private static int praat(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(c, "npc");
        GsStadGuh g = p.level().getEntitiesOfClass(GsStadGuh.class, p.getBoundingBox().inflate(80), x -> id.equals(x.npcId())).stream()
                .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
        if (g == null || !GsKern.isInGuhscape(p)) {
            return 0;
        }
        nl.juiced.guhs.feature.guhscape.kern.GsTick.vervang(p, new GsStadNpcs.Praat(g));
        return 1;
    }
}
