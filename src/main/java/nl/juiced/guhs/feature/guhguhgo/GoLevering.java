package nl.juiced.guhs.feature.guhguhgo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.quest.GuhQuests;

/**
 * 1.13.1 GuhGuh GO: hands out the rewards the API queued (server thread only). Idempotent: every delivered reward id is
 * remembered in the player's saved data ({@link #GELEVERD}), so a reward that comes again (its ack got lost) is acked
 * again without a second item. Only rewards this mod knows are given (and acked): a GuhGuh GO title of {@link GoTitels},
 * or an item of {@link #ITEMS} (cosmetic only: plushies and decoration). Anything else stays in the queue for a later
 * version of the mod.
 */
public final class GoLevering {
    /** One reward from {@code GET /api/mc/beloningen}. */
    public record Beloning(long id, UUID uuid, String soort, String waarde, String reden) {
    }

    /** The items GuhGuh GO may give (the API's MC_ITEM_NAAM): no gameplay power. */
    public static final Set<String> ITEMS = Set.of("guhs:knuffel_normal", "guhs:knuffel_mint", "guhs:knuffel_zeemeerguh", "guhs:knuffel_asguh",
            "guhs:knuffel_golden", "guhs:vlaggetjes");

    /** The reward ids this player got already (newest last, at most {@link #ONTHOUD}). */
    static final String GELEVERD = "guhs_go_geleverd";
    static final int ONTHOUD = 256;

    private GoLevering() {
    }

    /** Gives what can be given to the players who are online now; returns the ids to ack. */
    public static List<Long> lever(MinecraftServer server, List<Beloning> beloningen) {
        List<Long> ack = new ArrayList<>();
        for (Beloning b : beloningen) {
            ServerPlayer p = server.getPlayerList().getPlayer(b.uuid());
            if (p == null || p.hasDisconnected()) {
                continue;   // (logged out meanwhile: it comes again next time)
            }
            if (geleverd(p, b.id())) {
                ack.add(b.id());
                continue;
            }
            boolean ok = switch (b.soort()) {
                case "titel" -> geefTitel(p, b.waarde());
                case "item" -> geefItem(p, b.waarde());
                default -> false;
            };
            if (ok) {
                onthoud(p, b.id());
                ack.add(b.id());
            }
        }
        return ack;
    }

    /** A title: unlocked (quietly) with its own chat line. True also when the player had it already. */
    static boolean geefTitel(ServerPlayer p, String id) {
        if (!GoTitels.isGoTitel(id)) {
            return false;
        }
        if (GoTitels.geef(p, id)) {
            Titels.Titel t = Titels.van(id);
            Component naam = t == null ? Component.literal(id) : t.naam().withStyle(t.kleur(), ChatFormatting.BOLD);
            p.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.titel.nieuw", naam).withStyle(ChatFormatting.LIGHT_PURPLE));
            geluid(p);
        }
        return true;
    }

    /** An item of {@link #ITEMS}: into the inventory, or at the player's feet when it is full. */
    static boolean geefItem(ServerPlayer p, String id) {
        Item item = item(id);
        if (item == null) {
            return false;
        }
        ItemStack stack = new ItemStack(item);
        Component naam = stack.getHoverName();
        boolean inTas = p.getInventory().add(stack);
        if (!inTas || !stack.isEmpty()) {
            p.drop(stack, false);
        }
        p.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.item.nieuw", naam.copy().withStyle(ChatFormatting.GOLD))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        if (!inTas) {
            p.sendSystemMessage(Component.translatable("gui.guhs.guhguhgo.item.vol").withStyle(ChatFormatting.GRAY));
        }
        geluid(p);
        return true;
    }

    @Nullable
    static Item item(String id) {
        if (!ITEMS.contains(id)) {
            return null;
        }
        Identifier rl = Identifier.tryParse(id);
        Item item = rl == null ? null : BuiltInRegistries.ITEM.getValue(rl);
        return item == null || item == Items.AIR ? null : item;
    }

    static boolean geleverd(ServerPlayer p, long id) {
        return Arrays.stream(GuhQuests.saved(p).getLongArray(GELEVERD).orElse(new long[0])).anyMatch(x -> x == id);
    }

    static void onthoud(ServerPlayer p, long id) {
        CompoundTag saved = GuhQuests.saved(p);
        long[] oud = saved.getLongArray(GELEVERD).orElse(new long[0]);
        long[] nieuw = Arrays.copyOfRange(oud, Math.max(0, oud.length + 1 - ONTHOUD), oud.length + 1);
        nieuw[nieuw.length - 1] = id;
        saved.putLongArray(GELEVERD, nieuw);
    }

    /** A little sound only this player hears (26.1: ServerPlayer#playNotifySound is gone). */
    private static void geluid(ServerPlayer p) {
        if (p.connection == null) {
            return;
        }
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_LEVELUP), SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(),
                0.5f, 1.4f, p.getRandom().nextLong()));
    }
}
