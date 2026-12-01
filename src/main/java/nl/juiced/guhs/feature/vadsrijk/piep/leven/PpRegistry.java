package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;

/**
 * Het Piep Paradijs, slice leven: the residents ({@link PpNpcs}, {@link PpNpc}), the little quests (data
 * data/guhs/vadsrijk/npc/quests_pp.json, ids {@code pp_*}; texts tools/features/vadsrijk_pp_leven.py), the hooks ({@link PpHaken}), the
 * Blub-koortje ({@link PpKoortje}) and the Verkenningsboek page ({@link PpBoek}). Dev: {@code /guhs vadsrijk piepleven ...}.
 */
public final class PpRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<PpNpc>> MUIS = ENTITIES.register("vr_pp_muis",
            () -> EntityType.Builder.<PpNpc>of((t, l) -> new PpNpc(t, l, false), MobCategory.MISC).sized(0.75f, 0.75f).eyeHeight(0.5f).clientTrackingRange(10)
                    .noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_pp_muis"))));
    public static final DeferredHolder<EntityType<?>, EntityType<PpNpc>> BLUB = ENTITIES.register("vr_pp_blub",
            () -> EntityType.Builder.<PpNpc>of((t, l) -> new PpNpc(t, l, true), MobCategory.MISC).sized(0.8f, 0.85f).eyeHeight(0.5f).clientTrackingRange(10)
                    .noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_pp_blub"))));
    public static final DeferredHolder<EntityType<?>, EntityType<PpKijker>> KIJKER = ENTITIES.register("vr_pp_kijker",
            () -> EntityType.Builder.<PpKijker>of(PpKijker::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10)
                    .noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("vr_pp_kijker"))));

    /** The quest objects you see lying about (1.11.6, VondstLook): only looks, nobody ever has one. */
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    static {
        for (String id : java.util.List.of("vr_pp_herinnering", "vr_pp_spaak", "vr_pp_kopje", "vr_pp_hoefje", "vr_pp_lampje", "vr_pp_eitje")) {
            ITEMS.registerSimpleItem(id, () -> new net.minecraft.world.item.Item.Properties());
        }
    }

    private PpRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(MUIS.get(), GuhEntity.createAttributes().build());
            e.put(BLUB.get(), GuhEntity.createAttributes().build());
            e.put(KIJKER.get(), GuhEntity.createAttributes().build());
        });
        PpNpcs.init();
        PpHaken.registreer();
        PpBoek.registreer();
        Cosmetica.registreer(new Cosmetica.Ding("accessoire:bloemenkransje", Cosmetica.Soort.ACCESSOIRE, "boek:" + PpBoek.ID + ":50", null, 0, Garderobe.VERBORGEN));
        Cosmetica.registreer(new Cosmetica.Ding("accessoire:muisjesoortjes", Cosmetica.Soort.ACCESSOIRE, "boek:" + PpBoek.ID + ":100", null, 0, Garderobe.VERBORGEN));
        nl.juiced.guhs.world.TikWacht.post("PpRegistry:tick", e -> PpHaken.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(PpHaken::opKlik);
        NeoForge.EVENT_BUS.addListener(PpHaken::opSpawn);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> PpHaken.vergeet(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && PpHaken.uitgerust(p) && !Vadsrijk.in(p)) {
                PpHaken.stopRust(p);   // (nothing of it leaves the Vadsrijk)
            }
        });
        NeoForge.EVENT_BUS.addListener(PpRegistry::commando);
    }

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> m = Commands.literal("piepleven").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        m.then(Commands.literal("tp").then(Commands.argument("plek", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(PpLevenPlekken.POI.keySet().stream(),
                        PpLevenPlekken.NPC.keySet().stream()), b)).executes(c -> {
                    String id = StringArgumentType.getString(c, "plek");
                    BlockPos b = PpLevenPlekken.POI.containsKey(id) ? PpLevenPlekken.POI.get(id) : PpLevenPlekken.NPC.get(id);
                    ServerLevel sl = Vadsrijk.level(c.getSource().getServer());
                    if (b == null || sl == null) {
                        return 0;
                    }
                    sl.getChunk(b.getX() >> 4, b.getZ() >> 4);
                    BlockPos s = Npcs.staanPlek(sl, b);
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.teleport(new TeleportTransition(sl, new Vec3(s.getX() + 0.5, s.getY(), s.getZ() + 2.5), Vec3.ZERO, 180f, 10f, TeleportTransition.DO_NOTHING));
                    return 1;
                })));
        m.then(Commands.literal("koortje").executes(c -> {
            PpKoortje.begin(c.getSource().getPlayerOrException());
            return 1;
        }));
        m.then(Commands.literal("rust").executes(c -> {
            PpHaken.rust(c.getSource().getPlayerOrException(), "hangmat");
            return 1;
        }));
        m.then(Commands.literal("gevonden").executes(c -> {
            Questlog.zetVlag(c.getSource().getPlayerOrException(), PpGebied.GEVONDEN, true);
            return 1;
        }));
        m.then(Commands.literal("reset").executes(c -> {   // (as if you were never there: quests, finds, the book's own memory stays)
            ServerPlayer p = c.getSource().getPlayerOrException();
            PpHaken.wis(p);
            for (Quest q : Quests.alle().values()) {
                if (q.id().startsWith("pp_")) {
                    Questlog.vergeet(p, q.id());
                }
            }
            c.getSource().sendSuccess(() -> Component.literal("Piep Paradijs: quests, vondsten en plekjes gewist"), false);
            return 1;
        }));
        m.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Voltooiing.Telling t = Voltooiing.tel(p, Voltooiing.zone(PpBoek.ID));
            c.getSource().sendSuccess(() -> Component.literal("gevonden=" + PpGebied.gevonden(p) + " in=" + PpGebied.in(p) + " boek=" + t.klaar() + "/" + t.totaal()
                    + " wereld=" + PpLevenPlekken.metWereld() + " (" + PpLevenPlekken.WERELD.size() + " plekken) album=" + PpAlbumBrug.soorten().size()), false);
            return 1;
        }));
        event.getDispatcher().register(VadsrijkCommando.wortel(m));
    }
}
