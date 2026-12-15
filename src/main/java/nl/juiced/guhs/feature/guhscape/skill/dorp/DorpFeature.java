package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape golf 3, <b>skills-dorp</b>: the first tiers (lv 1 to ~40) of Landbouw ({@link Landbouw}), Kruidenkunde ({@link Kruidenkunde}),
 * Dieverij ({@link Dieverij}) and Behendigheid ({@link Behendigheid}), with their places in and around Knabbelstede and a copy on the
 * dorpsveld next to the test area ({@link DorpPlekken}, built by {@link DorpBouw}). Own items ({@link DorpItems}), entities (the louche
 * {@link DorpMika}, the stall owner {@link DorpKraamGuh}), attachment ({@link DorpSpelerData}), network ({@link DorpPayloads}).
 * Hooks into shared files (one line each): Features/FeaturesClient, GsKlikken ("dorp:" clicks + busy), GsInvoer.regels (the menu
 * lines), GsItemActie/GsInventaris ("Schoonmaken"), GsBeweging.beweegLangs. Resources: tools/features/guhscape_dorp.py.
 */
public final class DorpFeature {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<DorpMika>> MIKA = ENTITY_TYPES.register("gs_dorp_mika",
            () -> EntityType.Builder.<DorpMika>of(DorpMika::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10).noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_dorp_mika"))));
    public static final DeferredHolder<EntityType<?>, EntityType<DorpKraamGuh>> KRAAM_GUH = ENTITY_TYPES.register("gs_dorp_kraam_guh",
            () -> EntityType.Builder.<DorpKraamGuh>of(DorpKraamGuh::new, MobCategory.MISC).sized(0.9f, 0.8f).eyeHeight(0.55f).clientTrackingRange(10)
                    .noSave().build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("gs_dorp_kraam_guh"))));
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DorpSpelerData>> DATA = ATTACHMENTS.register("gs_dorp",
            () -> AttachmentType.serializable(DorpSpelerData::new).copyOnDeath().build());

    private static long laatsteSlot = -1;

    private DorpFeature() {
    }

    public static void register(IEventBus modBus) {
        DorpItems.ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(MIKA.get(), DorpMika.attributen().build());
            e.put(KRAAM_GUH.get(), GuhEntity.createAttributes().build());
        });
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            DorpItems.stapelbaar();
            Kruidenkunde.registreerDranken();
            // item on item: our recipes first, then whatever was there (other agents chain the same way)
            GsInventaris.GebruikOp oud = GsInventaris.gebruikOpHaak;
            GsInventaris.gebruikOpHaak = (p, a, b) -> Kruidenkunde.gebruikOp(p, a, b) || oud.probeer(p, a, b);
        }));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
        nl.juiced.guhs.world.TikWacht.post("DorpBouw", e -> DorpBouw.tick(e.getServer()));
        nl.juiced.guhs.world.TikWacht.post("DorpGroei", e -> groei(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                syncVakken(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getTo() == GsKern.DIM) {
                syncVakken(p);
            }
        });
    }

    /** Our own NPCs may be in Guhscape (one line in GsKern's mob filter; that filter also runs on the client, where tags are unknown). */
    public static boolean magErin(net.minecraft.world.entity.Entity e) {
        return e instanceof DorpMika || e instanceof DorpKraamGuh;
    }

    public static void payloads(PayloadRegistrar registrar) {
        DorpPayloads.register(registrar);
    }

    /** Every growth slot (5 min of world time): the players in Guhscape see their patches grow. */
    static void groei(MinecraftServer server) {
        if (server.getTickCount() % 20 != 9) {
            return;
        }
        long slot = server.overworld().getGameTime() / Landbouw.SLOT_TICKS;
        if (slot == laatsteSlot) {
            return;
        }
        laatsteSlot = slot;
        ServerLevel level = GsKern.level(server);
        if (level != null) {
            for (ServerPlayer p : level.players()) {
                syncVakken(p);
            }
        }
    }

    /** Works out and sends this player's patches and bins (both places). */
    public static void syncVakken(ServerPlayer p) {
        Landbouw.bij(p);
        DorpSpelerData d = DorpSpelerData.van(p);
        List<DorpPayloads.Toestand> l = new ArrayList<>();
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (pl.soort.isVak()) {
                Landbouw.Vak v = d.vak(pl.id);
                Landbouw.Gewas g = v.gewas();
                int fase = g == null ? DorpPayloads.LEEG : v.dood ? DorpPayloads.DOOD : v.ziek ? DorpPayloads.ZIEK
                        : v.stap >= g.stappen ? DorpPayloads.KLAAR : DorpPayloads.GROEIT;
                l.add(new DorpPayloads.Toestand(pl.id, fase, g == null ? -1 : g.ordinal(), Landbouw.stadium(v, 7), v.onkruid, v.compost));
            } else if (pl.soort == DorpPlekken.Soort.COMPOSTBAK) {
                Landbouw.Bak b = d.bak(pl.id);
                int fase = b.klaar > 0 ? DorpPayloads.BAK_KLAAR : b.dicht >= 0 ? DorpPayloads.BAK_ROT : DorpPayloads.BAK_OPEN;
                l.add(new DorpPayloads.Toestand(pl.id, fase, b.superC ? 1 : 0, 0, 0, b.klaar > 0 ? b.klaar : b.aantal));
            }
        }
        DorpPayloads.stuur(p, new DorpPayloads.Vakken(l));
    }

    // =====================================================================================================================
    // /guhs guhscape dorp ...
    // =====================================================================================================================

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> dorp = Commands.literal("dorp").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        dorp.then(Commands.literal("bouw").executes(c -> {
            ServerLevel level = GsKern.level(c.getSource().getServer());
            if (level == null) {
                return 0;
            }
            DorpWereldData d = DorpWereldData.van(level);
            for (DorpPlekken.Plaats p : DorpPlekken.Plaats.values()) {
                DorpBouw.bouw(level, p);
                d.zetVersie(p, DorpBouw.VERSIE);
            }
            DorpBouw.npcs(level);
            c.getSource().sendSuccess(() -> Component.literal("skills-dorp: Knabbelstede + dorpsveld gebouwd"), true);
            return 1;
        }));
        dorp.then(Commands.literal("tp").then(Commands.argument("plaats", StringArgumentType.word()).then(Commands.argument("wat", StringArgumentType.word())
                .executes(c -> tp(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "plaats"), StringArgumentType.getString(c, "wat")) ? 1 : 0))));
        dorp.then(Commands.literal("groei").executes(c -> groeiCmd(c.getSource().getPlayerOrException(), 1))
                .then(Commands.argument("n", IntegerArgumentType.integer(1, 100)).executes(c -> groeiCmd(c.getSource().getPlayerOrException(),
                        IntegerArgumentType.getInteger(c, "n")))));
        dorp.then(Commands.literal("spullen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            spullen(p);
            return 1;
        }));
        dorp.then(Commands.literal("klik").then(Commands.argument("actie", StringArgumentType.greedyString()).executes(c -> {
            // (test helper: the same as a menu line "dorp:<plek>:<option>")
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (DorpBezig.weigert(p)) {
                return 0;   // (like a real click: ignored while busy)
            }
            DorpKlik.klik(p, "dorp:" + StringArgumentType.getString(c, "actie"), null, p.blockPosition());
            return 1;
        })));
        dorp.then(Commands.literal("zak").executes(c -> {
            // (test helper: pickpocket the nearest Mika)
            ServerPlayer p = c.getSource().getPlayerOrException();
            DorpMika m = p.level().getEntitiesOfClass(DorpMika.class, p.getBoundingBox().inflate(30)).stream()
                    .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
            if (m == null) {
                return 0;
            }
            GsTick.vervang(p, new Dieverij.Zakkenrol(m));
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(dorp)));
    }

    private static int groeiCmd(ServerPlayer p, int n) {
        DorpSpelerData.van(p).extraSlots += n;
        syncVakken(p);
        return 1;
    }

    /** Dev kit: tools, seeds, herbs, flasks, a few levels. */
    static void spullen(ServerPlayer p) {
        for (String t : new String[] {"gs_hark", "gs_plantschepje", "gs_gieter", "gs_snoeischaar"}) {
            GsInventaris.voegToe(p, DorpItems.stapel(t, 1));
        }
        GsInventaris.voegToe(p, DorpItems.stapel("gs_zaad_aardappel", 9));
        GsInventaris.voegToe(p, DorpItems.stapel("gs_zaad_bermkruid", 3));
        GsInventaris.voegToe(p, DorpItems.stapel("gs_zaad_goudsbloem", 2));
        GsInventaris.voegToe(p, DorpItems.stapel("gs_compost", 1));
        GsInventaris.voegToe(p, DorpItems.stapel("gs_vuil_bermkruid", 2));
        GsInventaris.voegToe(p, DorpItems.stapel("gs_flesje", 2));
        GsInventaris.voegToe(p, DorpItems.stapel("gs_kikkerdril", 2));
        for (GsSkill s : new GsSkill[] {GsSkill.LANDBOUW, GsSkill.KRUIDENKUNDE, GsSkill.DIEVERIJ, GsSkill.BEHENDIGHEID}) {
            if (GsSkills.level(p, s) < 10) {
                GsSkills.zetXp(p, s, nl.juiced.guhs.feature.guhscape.skill.GsXp.xpVoor(10));
            }
        }
    }

    /** {@code /guhs guhscape dorp tp <ks|test> <landbouw|dieverij|behendigheid>}. */
    static boolean tp(ServerPlayer p, String plaats, String wat) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null || !GsKern.isInGuhscape(p)) {
            return false;
        }
        DorpPlekken.Plaats pl = "ks".equalsIgnoreCase(plaats) ? DorpPlekken.Plaats.KS : DorpPlekken.Plaats.TEST;
        BlockPos doel = switch (wat) {
            case "dieverij" -> {
                Dieverij.KraamPlek k = Dieverij.kraamPlekken().stream().filter(x -> x.plaats() == pl).findFirst().orElseThrow();
                yield k.counter().relative(k.kant(), 2);
            }
            case "behendigheid" -> DorpPlekken.baan(pl).offset(0, 0, 2);
            default -> DorpPlekken.tuin(pl).offset(-1, 0, 3);
        };
        BlockPos t = GsPad.grond(level, doel.getX(), doel.getY(), doel.getZ());
        if (t == null) {
            t = doel;
        }
        GsTick.stop(p);
        Vec3 pos = GsBeweging.stand(level, t);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, t);
        syncVakken(p);
        return true;
    }
}
