package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Ambacht;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtData;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 "Het Keizerrijk", slice leven: the music and ambience grey and freed per player ({@link Z11Leven}, GeluidPlan), town life
 * ({@link Z11Steden}: town-life entities in zone 11 get the freed npc-set tag; the day of the villages and Grauwhoven: {@link Z11Ritme}),
 * the crafts ({@code ambacht.Zone11Haken}; the ornamental fish of the full Schaal: {@link #vissen}), the little animals (NlBeestjes in freed
 * land, per viewer), the two music discs (the keepsakes of r1_8 and r3_8 play in a jukebox) and the sound ids the finale plays
 * ({@link #FINALE}). Called from VadsrijkFeature ({@code register}, {@code payloads}); {@code client.Z11LevenClient} from VadsrijkClient.
 * Lang prefix {@code vadsrijk.zone11leven.*}, dev command {@code /guhs vadsrijk zone11leven}. Sounds and texts:
 * tools/features/vadsrijk_zone11_leven.py; the music: tools/vadsrijk/geluid/keizerrijk.py + keizerrijk_sfeer.py.
 */
public final class Z11LevenRegistry {
    public static final String L = "vadsrijk.zone11leven.";
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Guhs.MODID);
    /** The rhythm's sounds: shutters, a sigh, the soup bell, the pump's slurp, the Radio Guh jingle, the Omroep's voice. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LUIK = geluid("vr.zone11leven.luik"), ZUCHT = geluid("vr.zone11leven.zucht"),
            SOEPBEL = geluid("vr.zone11leven.soepbel"), SLURP = geluid("vr.zone11leven.slurp"), RADIO = geluid("vr.zone11leven.radio"),
            OMROEP = geluid("vr.zone11leven.omroep"), SCHIJF_STILLEVEEN = geluid("vr.zone11leven.schijf.stilleveen"),
            SCHIJF_GRAUWHOVEN = geluid("vr.zone11leven.schijf.grauwhoven");
    /** Camembert's melting phase and the finale's phases 2-4 (GeluidPlan.CAMEMBERT_GESMOLTEN, KEIZER_FASEN: not in BAAS_THEMAS). */
    public static final DeferredHolder<SoundEvent, SoundEvent> GESMOLTEN = geluid(GeluidPlan.baasId(GeluidPlan.CAMEMBERT_GESMOLTEN));
    static {
        for (String f : GeluidPlan.KEIZER_FASEN) {
            geluid(GeluidPlan.baasId(f));
        }
    }
    /**
     * The finale's music (for the finale slice, by id; play as THE music, e.g. {@code GeluidSpeler.extra(id, false)}): {@code gave} (the music
     * box finds the guh theme and every zone's towns join, ~2 min), {@code bloeiwegen} (the theme with everything, ~85 s), {@code aftiteling}
     * (the theme + a medley, ~2 min 15), {@code na} (after the credits: a fluitje, ~20 s; the campfire is the scene's own).
     */
    public static final List<String> FINALE = List.of("gave", "bloeiwegen", "aftiteling", "na");
    static {
        for (String f : FINALE) {
            geluid(finaleId(f));
        }
    }
    /** The keepsakes of r1_8 and r3_8 (verhaal's items, by id: no call into that slice) and their jukebox songs. */
    public static final Identifier SCHIJF_STILLEVEEN_ITEM = Guhs.id("vr_zone11_npc_muziekschijf_stilleveen"),
            SCHIJF_GRAUWHOVEN_ITEM = Guhs.id("vr_zone11_npc_muziekschijf_grauwhoven");
    public static final ResourceKey<JukeboxSong> LIED_STILLEVEEN = ResourceKey.create(Registries.JUKEBOX_SONG, Guhs.id("zone11_stilleveen_zingt")),
            LIED_GRAUWHOVEN = ResourceKey.create(Registries.JUKEBOX_SONG, Guhs.id("zone11_goedemorgen_grauwhoven"));
    /** The full Schaal: ornamental fishing (after the player's finale, Vissen 80). */
    public static final int SCHAAL_LEVEL = 80;
    static final Map<UUID, Long> VISSERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> GESTUURD = new ConcurrentHashMap<>();

    private Z11LevenRegistry() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> geluid(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(Guhs.id(id)));
    }

    /** The sound id of a finale piece ("gave" -> "vr.zone11leven.finale.gave"). */
    public static String finaleId(String stuk) {
        return "vr.zone11leven.finale." + stuk;
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        Z11Leven.streken();
        Z11Leven.beestjesPlekken();
        modBus.addListener(Z11LevenRegistry::schijven);
        nl.juiced.guhs.world.TikWacht.post("Z11LevenRegistry:tick", e -> {
            Z11Ritme.tick(e.getServer());
            vissersTick(e.getServer());
            if (e.getServer().getTickCount() % 400 == 77) {
                ServerLevel sl = Vadsrijk.level(e.getServer());
                if (sl != null) {
                    sl.players().forEach(p -> stuur(p, false));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> Z11Ritme.ruim());
        NeoForge.EVENT_BUS.addListener(Z11LevenRegistry::commandos);
        NeoForge.EVENT_BUS.addListener(Z11LevenRegistry::stadslevenTag);
        NeoForge.EVENT_BUS.addListener(Z11LevenRegistry::vissen);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                stuur(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            GESTUURD.remove(e.getEntity().getUUID());
            VISSERS.remove(e.getEntity().getUUID());
        });
        NpcApi.QUEST_KLAAR.add((p, quest) -> {
            if (Z11Ritme.R1_8.equals(quest) || Z11Ritme.R3_8.equals(quest)) {
                stuur(p, true);
            }
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(Z11LevenPayload.TYPE, Z11LevenPayload.STREAM_CODEC, (s, c) -> c.enqueueWork(() -> Z11Leven.Client.bits = s.bits()));
    }

    /** This player's leven bits (Stilleveen sings, Radio Guh). */
    static int bits(ServerPlayer p) {
        return (Questlog.klaar(p, Z11Ritme.R1_8) ? Z11LevenPayload.ZINGT : 0) | (Questlog.klaar(p, Z11Ritme.R3_8) ? Z11LevenPayload.RADIO : 0);
    }

    static void stuur(ServerPlayer p, boolean altijd) {
        int b = bits(p);
        Integer oud = GESTUURD.put(p.getUUID(), b);
        if (!altijd && oud != null && oud == b) {
            return;
        }
        try {
            if (p.connection != null) {
                PacketDistributor.sendToPlayer(p, new Z11LevenPayload(b));
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }

    /**
     * Town life in zone 11 is for who freed that land: every town-life entity (StadsLeven's tag) that joins in a zone-11 town gets the
     * freed npc-set tag of its land BEFORE the tracker sees it (kleur's mixin then shows it only to those players).
     */
    private static void stadslevenTag(EntityJoinLevelEvent e) {
        Entity en = e.getEntity();
        if (e.getLevel().isClientSide() || !en.entityTags().contains(StadsLeven.TAG)) {
            return;
        }
        String tag = stadslevenTag(en.getX(), en.getY(), en.getZ());
        if (tag != null) {
            en.addTag(tag);
        }
    }

    /** The freed-set tag for a town-life entity at x/y/z (null outside zone 11). */
    static String stadslevenTag(double x, double y, double z) {
        if (VadsrijkZones.zoneVan(x, y, z) != VadsrijkZones.Zone.Z11) {
            return null;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(x, y, z);
        if (g == null) {
            return null;
        }
        Integer ring = Z11Steden.RING.get(g.id());
        int r = ring != null ? ring : g.ring();
        return r >= 1 && r <= 4 ? Z11Ritme.tag(r, true) : null;
    }

    /** The keepsakes of r1_8 and r3_8 play their songs in a jukebox (only when the story slice registered the items); one per stack. */
    private static void schijven(ModifyDefaultComponentsEvent e) {
        for (var s : List.of(Map.entry(SCHIJF_STILLEVEEN_ITEM, LIED_STILLEVEEN), Map.entry(SCHIJF_GRAUWHOVEN_ITEM, LIED_GRAUWHOVEN))) {
            if (!BuiltInRegistries.ITEM.containsKey(s.getKey())) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getValue(s.getKey());
            e.modify(item, (b, ctx, it) -> b.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(ctx.getOrThrow(s.getValue())))
                    .set(DataComponents.MAX_STACK_SIZE, 1));
        }
    }

    // ---- the ornamental fish of the full Schaal (BOUWPLAN11 3.3: after hq17, lv 80, sier only) ----------------------------------------

    /** On the Schaal's rim or balcony (inside Muur 4, the Schaal's height band)? */
    static boolean aanSchaal(double x, double y, double z) {
        return VadsrijkZones.zoneVan(x, y, z) == VadsrijkZones.Zone.Z11 && Z11WereldPlekken.straal(x, z) < 150 && y > 120 && y < 175;
    }

    /** A fishing rod used at the Schaal: no hook (there is no water in the world: the full Schaal is per player), a catch after a few seconds. */
    private static void vissen(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getItemStack().is(Items.FISHING_ROD) || GrauweNevel.OPEN.getAsInt() < Z11Ids.ZONE
                || !aanSchaal(p.getX(), p.getY(), p.getZ())) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        String nee = magVissen(p);
        if (nee != null) {
            p.sendSystemMessage(Component.translatable(nee, SCHAAL_LEVEL).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (VISSERS.containsKey(p.getUUID())) {
            return;
        }
        VISSERS.put(p.getUUID(), p.level().getGameTime() + 60 + p.getRandom().nextInt(80));
        Z11Ritme.geluid(p, SoundEvents.FISHING_BOBBER_THROW, 0.8f);
        p.sendSystemMessage(Component.translatable(L + "schaal.werp").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** Null = this player may fish at the full Schaal now; else the reason's key. */
    static String magVissen(ServerPlayer p) {
        if (!Z11Stand.vlag(p, Z11Ids.VLAG_SCHAAL_VOL)) {
            return L + "schaal.leeg";
        }
        return AmbachtData.level(p, Ambacht.VISSEN) < SCHAAL_LEVEL ? L + "schaal.te_laag" : null;
    }

    private static void vissersTick(net.minecraft.server.MinecraftServer server) {
        if (VISSERS.isEmpty()) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        long nu = sl == null ? 0 : sl.getGameTime();
        VISSERS.entrySet().removeIf(en -> {
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null || sl == null || p.level() != sl) {
                return true;
            }
            if (nu < en.getValue()) {
                return false;
            }
            if (aanSchaal(p.getX(), p.getY(), p.getZ())) {
                ItemStack vis = schaalvisje();
                if (!p.getInventory().add(vis)) {
                    p.drop(vis, false);
                }
                Z11Ritme.geluid(p, SoundEvents.FISHING_BOBBER_SPLASH, 0.8f);
                p.sendSystemMessage(Component.translatable(L + "schaal.vangst").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return true;
        });
    }

    /** The ornamental fish: a pink tropical fish with a name and a line, for the aquarium or the item frame (no material, no xp). */
    public static ItemStack schaalvisje() {
        ItemStack s = new ItemStack(Items.TROPICAL_FISH);
        s.set(DataComponents.CUSTOM_NAME, Component.translatable(L + "schaalvisje").withStyle(st -> st.withItalic(false).withColor(0xFF8FC8)));
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable(L + "schaalvisje.lore").withStyle(ChatFormatting.GRAY))));
        return s;
    }

    /** {@code zone11leven plekken | tp <groep> | moment <ochtend|radio|middag|zingt|avond|omroep|rij> | stand | vis}. */
    private static void commandos(RegisterCommandsEvent e) {
        var w = Commands.literal("zone11leven").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        w.then(Commands.literal("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Ambachtplekken van zone 11:");
            for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
                if (g.zone() == Z11Ids.ZONE) {
                    sb.append("\n").append(g.id()).append(" lv ").append(g.level()).append(" T").append(g.tier()).append(" @ ").append(g.anker() == null ? "-" : g.anker().toShortString());
                }
            }
            c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
            return 1;
        }));
        w.then(Commands.literal("tp").then(Commands.argument("groep", StringArgumentType.word()).suggests((c, b) -> {
            AmbachtPlekken.GROEPEN.stream().filter(g -> g.zone() == Z11Ids.ZONE).forEach(g -> b.suggest(g.id()));
            return b.buildFuture();
        }).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            AmbachtPlekken.Groep g = AmbachtPlekken.groep(StringArgumentType.getString(c, "groep"));
            if (g == null || g.anker() == null) {
                c.getSource().sendFailure(Component.literal("Onbekende groep"));
                return 0;
            }
            p.teleportTo(g.anker().getX() + 0.5, g.anker().getY() + 1, g.anker().getZ() + 0.5);
            return 1;
        })));
        w.then(Commands.literal("moment").then(Commands.argument("wat", StringArgumentType.word()).suggests((c, b) -> {
            for (String s : new String[] {"ochtend", "radio", "middag", "zingt", "avond", "omroep", "rij"}) {
                b.suggest(s);
            }
            return b.buildFuture();
        }).executes(c -> {
            Z11Ritme.momentNu(c.getSource().getLevel(), StringArgumentType.getString(c, "wat"));
            return 1;
        })));
        w.then(Commands.literal("stand").executes(c -> {
            ServerPlayer p = c.getSource().getPlayer();
            String s = Z11Ritme.stand() + (p == null ? "" : ", bits " + bits(p) + ", streek " + GeluidPlan.streekOp(p.getX(), p.getY(), p.getZ()));
            c.getSource().sendSuccess(() -> Component.literal(s), false);
            return 1;
        }));
        w.then(Commands.literal("vis").executes(c -> {
            c.getSource().getPlayerOrException().getInventory().add(schaalvisje());
            return 1;
        }));
        e.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
