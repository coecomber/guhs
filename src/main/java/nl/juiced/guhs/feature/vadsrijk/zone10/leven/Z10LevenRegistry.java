package nl.juiced.guhs.feature.vadsrijk.zone10.leven;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;

/**
 * Zone 10 "De Holle Berg", slice leven: the music and ambience ({@link Z10Leven}, GeluidPlan), town life ({@link Z10Steden}, the day of
 * Onderdak and the shift change of Dieptal: {@link Z10Ritme}), the crafts ({@code ambacht.Zone10Haken}), the little animals (NlBeestjes'
 * mountain kinds) and the music disc "Slaap maar, berg" (the keepsake of hq06, {@link #SCHIJF_ITEM}, plays in a jukebox: jukebox song
 * {@link #SCHIJF_LIED}). Called from VadsrijkFeature ({@code register}, {@code payloads}); {@code client.Z10LevenClient} from VadsrijkClient.
 * Lang prefix {@code vadsrijk.zone10leven.*}, dev command {@code /guhs vadsrijk zone10leven}. Sounds and texts:
 * tools/features/vadsrijk_zone10_leven.py; the music: tools/vadsrijk/geluid/holleberg.py + holleberg_sfeer.py.
 */
public final class Z10LevenRegistry {
    public static final String L = "vadsrijk.zone10leven.";
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Guhs.MODID);
    /** The lantern chains of Onderdak, the soup bell, the mine bell of Dieptal, knitting needles, the disc. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RATEL = geluid("vr.zone10leven.ratel"), SOEPBEL = geluid("vr.zone10leven.soepbel"),
            MIJNBEL = geluid("vr.zone10leven.mijnbel"), BREI = geluid("vr.zone10leven.brei"), SCHIJF = geluid("vr.zone10leven.schijf");
    /** Maarschalk Drukduim's third phase (GeluidPlan.alias reads {@code vr.zone10raid.muziek.drukduim_3} as this loop). */
    public static final DeferredHolder<SoundEvent, SoundEvent> DRUKDUIM_ZACHT = geluid(GeluidPlan.baasId(GeluidPlan.DRUKDUIM_ZACHT));
    /** verhaal's keepsake (VERHAAL10, hq06): made a real music disc here, by its id (no call into the story slice). */
    public static final Identifier SCHIJF_ITEM = Guhs.id("vr_zone10_npc_muziekschijf");
    public static final ResourceKey<JukeboxSong> SCHIJF_LIED = ResourceKey.create(Registries.JUKEBOX_SONG, Guhs.id("zone10_slaap_maar_berg"));

    private Z10LevenRegistry() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> geluid(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(Guhs.id(id)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        Z10Leven.streken();
        Z10Leven.beestjesPlekken();
        modBus.addListener(Z10LevenRegistry::schijf);
        nl.juiced.guhs.world.TikWacht.post("Z10LevenRegistry:tick", e -> Z10Ritme.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> Z10Ritme.ruim());
        NeoForge.EVENT_BUS.addListener(Z10LevenRegistry::commandos);
    }

    public static void payloads(PayloadRegistrar registrar) {
    }

    /** The keepsake disc plays "Slaap maar, berg" in a jukebox (only when the story slice registered the item); one per stack, like every disc (z10-afwerking). */
    private static void schijf(ModifyDefaultComponentsEvent e) {
        if (!BuiltInRegistries.ITEM.containsKey(SCHIJF_ITEM)) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.getValue(SCHIJF_ITEM);
        e.modify(item, (b, ctx, it) -> b.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(ctx.getOrThrow(SCHIJF_LIED))).set(DataComponents.MAX_STACK_SIZE, 1));
    }

    /**
     * {@code zone10leven plekken} (the gathering groups with their anchors), {@code tp <groep>}, {@code ploeg} (the shift change now),
     * {@code moment op|soep|brei|neer} (Onderdak's moments now), {@code stand} (figures, who came in today).
     */
    private static void commandos(RegisterCommandsEvent e) {
        var w = Commands.literal("zone10leven").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        w.then(Commands.literal("plekken").executes(c -> {
            StringBuilder sb = new StringBuilder("Ambachtplekken van zone 10:");
            for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
                if (g.zone() == 10) {
                    sb.append("\n").append(g.id()).append(" lv ").append(g.level()).append(" T").append(g.tier()).append(" @ ").append(g.anker() == null ? "-" : g.anker().toShortString());
                }
            }
            c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
            return 1;
        }));
        w.then(Commands.literal("tp").then(Commands.argument("groep", StringArgumentType.word()).suggests((c, b) -> {
            AmbachtPlekken.GROEPEN.stream().filter(g -> g.zone() == 10).forEach(g -> b.suggest(g.id()));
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
        w.then(Commands.literal("ploeg").executes(c -> {
            Z10Ritme.ploegNu(c.getSource().getLevel());
            c.getSource().sendSuccess(() -> Component.literal("Ploegwissel in Dieptal."), false);
            return 1;
        }));
        w.then(Commands.literal("moment").then(Commands.argument("wat", StringArgumentType.word()).suggests((c, b) -> {
            for (String s : new String[] {"op", "soep", "brei", "neer"}) {
                b.suggest(s);
            }
            return b.buildFuture();
        }).executes(c -> {
            int m = switch (StringArgumentType.getString(c, "wat")) {
                case "soep" -> Z10Ritme.SOEP_1;
                case "brei" -> Z10Ritme.BREIUUR;
                case "neer" -> Z10Ritme.LAMPEN_NEER;
                default -> Z10Ritme.LAMPEN_OP;
            };
            Z10Ritme.momentNu(c.getSource().getLevel(), m);
            return 1;
        })));
        w.then(Commands.literal("stand").executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal(Z10Ritme.stand()), false);
            return 1;
        }));
        e.getDispatcher().register(VadsrijkCommando.wortel(w));
    }
}
