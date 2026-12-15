package nl.juiced.guhs.feature.guhscape.ritme;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;

/**
 * Guhs 1.14 Guhscape, golf 3, agent ritme: the ritme arena ({@link RitmeArena}), a proof of concept for tick-exact dodging in boss
 * fights. Registers the ritme-Mika entity, the payload, the commands and the hooks. Hooks in shared files (one line each):
 * Features (register + payloads), FeaturesClient (client), GsInvoer.regels ("Aanvallen Ritme-Mika") and GsKlikken.klik
 * ("ritme_aanval" / "ritme_onderzoek" -> {@link #klik}).
 * <p>
 * Commands ({@code /guhs guhscape ritme ...}, creative players or operators only): {@code makkelijk | medium | moeilijk} (into the
 * arena), {@code uit}; test helpers: {@code pauze} (stop / go on with the beat), {@code toon <links|midden|rechts|beide>} (show that cone red + play its slam),
 * {@code aanval} (attack the Mika, as the menu line).
 */
public final class RitmeFeature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<RitmeMika>> RITME_MIKA = ENTITY_TYPES.register("gs_ritme_mika",
            () -> EntityType.Builder.of(RitmeMika::new, MobCategory.MISC).sized(4.9f, 5.3f).eyeHeight(4.2f).clientTrackingRange(10)
                    .updateInterval(2).noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_ritme_mika"))));

    private RitmeFeature() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        RitmeOefenset.register(modBus);   // (the practice kit's saved own things)
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(RITME_MIKA.get(), RitmeMika.attributen().build()));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        nl.juiced.guhs.world.TikWacht.post("GsRitme", e -> RitmeArena.serverTick(e.getServer()));   // (after GsTick: registered later)
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                RitmeArena.weg(p.getUUID(), p, p.level().getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getFrom() == GsKern.DIM) {
                RitmeArena.weg(p.getUUID(), p, p.level().getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                RitmeArena.naLogin(p);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        RitmePayloads.register(registrar);
    }

    /** The kern's click actions for the Mika ("ritme_aanval", "ritme_onderzoek") and the siphons ("ritme_sifon"): one line in GsKlikken.klik. */
    public static void klik(ServerPlayer p, String actie, @javax.annotation.Nullable Entity e, net.minecraft.core.BlockPos pos) {
        if ("ritme_sifon".equals(actie)) {
            RitmeArena.Sessie s = RitmeArena.sessie(p);
            if (s != null && s.sifons.contains(pos)) {
                GsTick.vervang(p, new RitmeSifonActie(pos.immutable()));
            }
            return;
        }
        if (!(e instanceof RitmeMika m) || !m.levend()) {
            return;
        }
        if ("ritme_onderzoek".equals(actie)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.ritme.onderzoek");
            return;
        }
        if (!p.getUUID().equals(m.speler)) {
            GsBericht.stuur(p, "gui.guhs.guhscape.ritme.niet_jouw");
            return;
        }
        nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval.klik(p, m);   // (golf 3 afronding: gevecht's real attack, bow and magic too)
    }

    // =====================================================================================================================
    // commands
    // =====================================================================================================================

    /** Creative players and operators. */
    private static boolean mag(CommandSourceStack s) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s) || (s.getEntity() instanceof ServerPlayer p && p.isCreative());
    }

    private static int zetHp(ServerPlayer p, double deel) {
        RitmeArena.Sessie s = RitmeArena.sessie(p);
        if (s == null || s.mika == null) {
            return 0;
        }
        s.mika.hp = Math.max(1, (int) Math.floor(s.niveau.hp * deel));
        if (deel <= RitmeFasen.WOEDE_DEEL) {
            s.drempel = RitmeFasen.DREMPELS.length;   // (straight to the enrage: the siphon phases count as done)
        }
        return 1;
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal("ritme").requires(RitmeFeature::mag);
        for (RitmeNiveau n : RitmeNiveau.values()) {
            r.then(Commands.literal(n.id()).executes(c -> RitmeArena.begin(c.getSource().getPlayerOrException(), n) ? 1 : 0));
        }
        r.then(Commands.literal("uit").executes(c -> RitmeArena.uit(c.getSource().getPlayerOrException()) ? 1 : 0));
        r.then(Commands.literal("pauze").executes(c -> {
            RitmeArena.Sessie s = RitmeArena.sessie(c.getSource().getPlayerOrException());
            if (s == null) {
                return 0;
            }
            s.pauze = !s.pauze;
            c.getSource().sendSuccess(() -> Component.literal("Ritme: " + (s.pauze ? "pauze" : "verder")), false);
            return 1;
        }));
        for (RitmeKegel.Kant k : RitmeKegel.Kant.values()) {
            r.then(Commands.literal("toon").then(Commands.literal(k.id()).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                RitmeArena.Sessie s = RitmeArena.sessie(p);
                if (s == null || !(p.level() instanceof ServerLevel sl)) {
                    return 0;
                }
                RitmeArena.herstel(sl, s, p);
                RitmeArena.toon(sl, s, p, k, Blocks.RED_CONCRETE.defaultBlockState());
                if (s.mika != null) {
                    s.mika.slag(k);   // (and the model's slam for it, to check which paw goes with which cone)
                }
                return 1;
            })));
        }
        r.then(Commands.literal("info").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            RitmeArena.Sessie s = RitmeArena.sessie(p);
            if (s == null) {
                c.getSource().sendSuccess(() -> Component.literal("Ritme: geen gevecht"), false);
                return 0;
            }
            RitmeMika m = s.mika;
            String mika = m == null ? "geen" : "id " + m.getId() + " hp " + m.hp + " levend " + m.levend() + " in wereld " + (m.level().getEntity(m.getId()) == m)
                    + " op " + m.blockPosition().toShortString();
            c.getSource().sendSuccess(() -> Component.literal("Ritme: slot " + s.slot + ", " + s.niveau.id() + ", fase " + s.fase + (s.woest ? " (woest)" : "")
                    + ", sifons " + s.sifonsOm.size() + "/" + s.sifons.size() + ", ingestort " + s.ingestort.size() + ", tick " + GsTick.nu()
                    + ", volgende " + s.volgende + " " + s.kant + ", poging " + s.pogingen + ", geraakt " + s.geraakt + ", mika " + mika), false);
            return 1;
        }));
        // test helpers for the phases: his Levenspunten to a threshold (the next tick starts it), all siphons turned
        r.then(Commands.literal("fase").then(Commands.literal("sifon").executes(c -> zetHp(c.getSource().getPlayerOrException(), 0.8)))
                .then(Commands.literal("woede").executes(c -> zetHp(c.getSource().getPlayerOrException(), RitmeFasen.WOEDE_DEEL))));
        r.then(Commands.literal("draai").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            RitmeArena.Sessie s = RitmeArena.sessie(p);
            if (s == null || !(p.level() instanceof ServerLevel sl)) {
                return 0;
            }
            for (net.minecraft.core.BlockPos t : new java.util.ArrayList<>(s.sifons)) {
                RitmeFasen.draaiOm(sl, s, p, t);
            }
            return 1;
        }));
        r.then(Commands.literal("aanval").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            RitmeArena.Sessie s = RitmeArena.sessie(p);
            if (s == null || s.mika == null) {
                return 0;
            }
            klik(p, "ritme_aanval", s.mika, s.mika.blockPosition());
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(r)));
    }
}
