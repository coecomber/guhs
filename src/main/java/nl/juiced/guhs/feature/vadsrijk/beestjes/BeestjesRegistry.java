package nl.juiced.guhs.feature.vadsrijk.beestjes;

import java.util.Map;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * Ronde 19: the little animals of the no-man's-land ({@link NlBeestjes}): the prop type {@code guhs:vr_nl_beest}, the server tick and
 * the dev command {@code /guhs vadsrijk beestjes [lijst | hier <soort> | weg]}.
 */
public final class BeestjesRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<NlBeest>> BEEST = ENTITIES.register("vr_nl_beest",
            () -> EntityType.Builder.<NlBeest>of(NlBeest::new, MobCategory.MISC).sized(0.4f, 0.4f).noSave().fireImmune()
                    .clientTrackingRange(5).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_nl_beest"))));
    /**
     * z10-leven: the same prop at guh size for the atmosphere figures of De Holle Berg (the Dieptal choir, the knitting circle of Onderdak:
     * {@code zone10.leven.Z10Ritme}): an existing GeckoLib model by name, never saved, seen from 8 chunks (they stand in big open halls).
     */
    public static final DeferredHolder<EntityType<?>, EntityType<NlBeest>> FIGUUR = ENTITIES.register("vr_zone10_leven_figuur",
            () -> EntityType.Builder.<NlBeest>of(NlBeest::new, MobCategory.MISC).sized(0.9f, 1.9f).noSave().fireImmune()
                    .clientTrackingRange(8).updateInterval(4).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_zone10_leven_figuur"))));

    private BeestjesRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        nl.juiced.guhs.world.TikWacht.post("BeestjesRegistry:tick", e -> {
            ServerLevel sl = e.getServer().getLevel(Vadsrijk.DIM);
            if (sl != null) {
                NlBeestjes.tick(sl);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> NlBeestjes.alleWeg());
        NeoForge.EVENT_BUS.addListener(BeestjesRegistry::commando);
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("beestjes").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        b.then(Commands.literal("lijst").executes(c -> {
            StringBuilder sb = new StringBuilder("Niemandsland-beestjes: " + NlBeestjes.groepen().size() + " groepjes (max " + NlBeestjes.MAX + "), gemaakt "
                    + NlBeestjes.gemaakt + ", weg " + NlBeestjes.weg + ".");
            for (Map.Entry<NlBeestjes.Soort, Integer> e : NlBeestjes.telling().entrySet()) {
                sb.append("\n ").append(e.getKey().name().toLowerCase(java.util.Locale.ROOT)).append(": ").append(e.getValue());
            }
            ServerPlayer p = c.getSource().getPlayer();
            if (p != null) {
                sb.append("\nJij staat ").append(NlBeestjes.niemandsland(p.getX(), p.getY(), p.getZ()) ? "IN" : "NIET in").append(" het niemandsland.");
            }
            String s = sb.toString();
            c.getSource().sendSuccess(() -> Component.literal(s), false);
            return 1;
        }));
        b.then(Commands.literal("hier").then(Commands.argument("soort", StringArgumentType.word())
                .suggests((c, s) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(NlBeestjes.Soort.values())
                        .map(x -> x.name().toLowerCase(java.util.Locale.ROOT)), s))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    NlBeestjes.Soort s;
                    try {
                        s = NlBeestjes.Soort.valueOf(StringArgumentType.getString(c, "soort").toUpperCase(java.util.Locale.ROOT));
                    } catch (IllegalArgumentException ex) {
                        c.getSource().sendFailure(Component.literal("Onbekende soort."));
                        return 0;
                    }
                    var g = NlBeestjes.maak(p.level(), s, p.position(), null, p.getRandom(), 16);
                    c.getSource().sendSuccess(() -> Component.literal(g == null ? "Geen geschikte plek (water/gras) binnen 16 blokken."
                            : "Een groepje " + s.name().toLowerCase(java.util.Locale.ROOT) + " (" + g.aantal() + ")."), false);
                    return g == null ? 0 : 1;
                })));
        b.then(Commands.literal("weg").executes(c -> {
            int n = NlBeestjes.alleWeg();
            c.getSource().sendSuccess(() -> Component.literal(n + " groepjes weg."), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(b));
    }
}
