package nl.juiced.guhs.feature.vadsrijk.piep.sfeer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPayloads;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;

/**
 * Het Piep Paradijs, the mood of the basin (piep-ambacht slice): the cheese mill block, the sounds, the rainbow's strength and the dev
 * command. The client side is {@code piep.sfeer.client} (rainbow, sparkles) and {@code geluid.client.PiepGeluiden} (point sounds).
 * <p>No own music (user's choice): {@link #STREEK} is a streek without themes, so the zone music fades out in the basin and only the
 * bed {@code paradijs} (birds and leaves; at night {@code feetjes}: crickets and fairy chimes) and the sounds of the places are left.
 */
public final class PiepSfeer {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Guhs.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Guhs.MODID);

    public static final DeferredBlock<KaasmolentjeBlok> KAASMOLENTJE = BLOCKS.registerBlock("pp_kaasmolentje", KaasmolentjeBlok::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1f, 3600000f).noLootTable().noOcclusion().sound(SoundType.WOOD)
                    .pushReaction(PushReaction.BLOCK));

    /** The loops of places ({@code pp.lus.<x>}) and the now-and-then sounds ({@code pp.los.<x>}). */
    public static final List<String> LUSSEN = List.of("waterval", "beek", "molentje", "blubkoor");
    public static final List<String> LOS = List.of("kopjes", "piep", "feetjes", "molen");
    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> GELUID = new LinkedHashMap<>();

    /** The basin's streek: no music, its own bed. */
    public static final GeluidPlan.Streek STREEK = new GeluidPlan.Streek("pp_paradijs", List.of(), "paradijs");

    static {
        LUSSEN.forEach(l -> geluidId("pp.lus." + l));
        LOS.forEach(l -> geluidId("pp.los." + l));
    }

    private PiepSfeer() {
    }

    private static void geluidId(String id) {
        GELUID.put(id, SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(Guhs.id(id))));
    }

    /** One of our sounds by its full id ({@code pp.los.piep}). */
    public static SoundEvent geluid(String id) {
        return GELUID.get(id).get();
    }

    public static List<String> geluiden() {
        return List.copyOf(GELUID.keySet());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        SOUNDS.register(modBus);
        GeluidPlan.PLEK_STREKEN.add((x, y, z) -> PiepGebied.in(x, y, z) ? STREEK : null);
        nl.juiced.guhs.world.TikWacht.post("PiepSfeer.kaasmolentje", e -> KaasMaken.tik(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> KaasMaken.vergeet(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(PiepSfeer::commandos);
    }

    // ---- the quest events -------------------------------------------------------------------------------------------------------------

    /** The events this slice reports as {@code pp:<event>}. */
    public static final List<String> EVENTS = List.of("geplukt", "fruit", "gevist", "honing", "kaasgemaakt");

    /** Reports {@code pp:<event>} to the quests and counts it for this player ({@link #gedaan}). */
    public static void meld(ServerPlayer p, String event) {
        CompoundTag t = Spelers.data(p).extra("pp_ambacht");
        t.putInt(event, t.getIntOr(event, 0) + 1);
        NpcApi.meld(p, "pp", event);
    }

    /** How often this player did this (since the Paradise opened). */
    public static int gedaan(ServerPlayer p, String event) {
        return Spelers.data(p).extra("pp_ambacht").getIntOr(event, 0);
    }

    // ---- the rainbow's strength (pure; the client draws it) ---------------------------------------------------------------------------

    /** How long (ticks) a rain shower keeps the rainbow extra bright. */
    public static final int NAGLANS = 20 * 180;

    /**
     * The rainbow at the Sluierval, 0..1: ALWAYS there, how well depends on the light and the weather. Bright by day, brightest right
     * after rain ({@code naRegen} 1 -> 0 over {@link #NAGLANS}), a soft glimmer at night and while it rains ({@code regen}) or thunders.
     *
     * @param tijd time of day, 0 = sunrise, 6000 noon, 12000 sunset, 18000 midnight
     */
    public static float regenboog(long tijd, float regen, float onweer, float naRegen) {
        float dag = daglicht(tijd);
        float helder = 0.10f + 0.45f * dag;                       // night 0.10, day 0.55
        helder += 0.40f * naRegen * (0.25f + 0.75f * dag);        // a fresh shower: up to 0.95
        helder *= 1f - 0.60f * Math.max(0f, Math.min(1f, regen)); // a cloudy, wet sky
        helder *= 1f - 0.35f * Math.max(0f, Math.min(1f, onweer));
        return Math.max(0.04f, Math.min(1f, helder));
    }

    /** 0 at night, 1 by day, soft round sunrise and sunset. */
    public static float daglicht(long tijd) {
        long t = Math.floorMod(tijd, 24000L);
        if (t < 1000) {
            return 0.5f + t / 2000f;
        }
        if (t <= 11500) {
            return 1f;
        }
        if (t <= 13500) {
            return 1f - (t - 11500) / 2000f;
        }
        if (t >= 23000) {
            return (t - 23000) / 2000f;
        }
        return 0f;
    }

    // ---- dev ----------------------------------------------------------------------------------------------------------------------------

    private static void commandos(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("piepsfeer").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(c -> stuur(c.getSource(), "info"));
        k.then(Commands.literal("info").executes(c -> stuur(c.getSource(), "info")));
        k.then(Commands.literal("regenboog").then(Commands.argument("kracht", StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(List.of("auto", "uit", "50", "100"), b))
                .executes(c -> stuur(c.getSource(), "regenboog:" + StringArgumentType.getString(c, "kracht")))));
        k.then(Commands.literal("geluid").then(Commands.argument("naam", StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                        java.util.stream.Stream.concat(LUSSEN.stream(), LOS.stream()), b))
                .executes(c -> stuur(c.getSource(), "geluid:" + StringArgumentType.getString(c, "naam")))));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    /** Goes over the geluid packet (soort "piep"): no packet of our own. */
    private static int stuur(CommandSourceStack src, String wat) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        PacketDistributor.sendToPlayer(src.getPlayerOrException(), new GeluidPayloads.Speel("piep", wat));
        return 1;
    }
}
