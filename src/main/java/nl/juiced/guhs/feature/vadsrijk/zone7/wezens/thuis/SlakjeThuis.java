package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.SpelerData;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;

/**
 * The ONE pet that may go home from Vadswatt (Ronde 9/18): the Tandwielslakje. Pets are Vadsrijk-only (they poof away when you leave,
 * {@code Huisdieren.bijwerken}) and the two inventories are separate ({@code kern.Inventaris}: the home inventory waits in the player
 * data while you are inside). So the take-home path never moves an item across: owning the PET is the source of truth, and at home the
 * player gets a survival item of its own:
 * <ol>
 *   <li>you own pet {@code tandwielslakje} (Vadsrijk pet data, it travels with the player);</li>
 *   <li>the first time you are home (outside the Vadsrijk, the home inventory active: {@code SpelerData.binnen == false}) the
 *       <b>Opwindsleuteltje</b> ({@code guhs:tandwielslakje_sleutel}) lands in your HOME inventory (or at your feet), once;
 *       {@code /guhs slakje} gives a lost one again;</li>
 *   <li>right-click the key on the ground (anywhere but the Vadsrijk) = YOUR one Tandwielslakje ({@link Tandwielslakje}) sits there;
 *       placing it again moves it (the old one goes: a generation number in your player data); sneak + right-click the snail sends it
 *       home. Support only: crops within {@link Tandwielslakje#STRAAL} blocks grow a bit faster.</li>
 * </ol>
 */
public final class SlakjeThuis {
    public static final String PET = "tandwielslakje";
    static final String TAG = "z7_slakje";

    private SlakjeThuis() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 100 == 37) {
                tick(e.getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener(SlakjeThuis::commando);
    }

    static CompoundTag tag(ServerPlayer p) {
        return Spelers.data(p).extra(TAG);
    }

    /** At home now (outside the Vadsrijk, home inventory out)? */
    public static boolean thuis(ServerPlayer p) {
        SpelerData d = Spelers.data(p);
        return !Vadsrijk.in(p) && !d.binnen;
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (thuis(p) && Huisdieren.heeft(p, PET) && !tag(p).getBooleanOr("sleutel", false)) {
                geefSleutel(p);
            }
        }
    }

    /** Puts the key in the home inventory (or at the feet). Only at home. */
    public static boolean geefSleutel(ServerPlayer p) {
        if (!thuis(p)) {
            return false;
        }
        ItemStack s = new ItemStack(Z7WezensRegistry.SLAKJE_SLEUTEL.get());
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
        tag(p).putBoolean("sleutel", true);
        p.sendSystemMessage(Component.translatable("vadsrijk.z7wezens.slakje.sleutel").withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** The current generation (an older snail of this owner goes). */
    public static int generatie(ServerPlayer p) {
        return tag(p).getIntOr("gen", 0);
    }

    /** A new snail is placed: the next generation, and the old one is told to go (when loaded). */
    static int nieuw(ServerPlayer p, ServerLevel waar) {
        CompoundTag t = tag(p);
        int gen = t.getIntOr("gen", 0) + 1;
        t.putInt("gen", gen);
        UUID oud = oud(p);
        if (oud != null) {
            for (ServerLevel sl : waar.getServer().getAllLevels()) {
                if (sl.getEntity(oud) instanceof Tandwielslakje s) {
                    s.naarHuis(false);
                }
            }
        }
        return gen;
    }

    @Nullable
    static UUID oud(ServerPlayer p) {
        String s = tag(p).getStringOr("uuid", "");
        try {
            return s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static void zetUuid(ServerPlayer p, UUID u) {
        tag(p).putString("uuid", u.toString());
    }

    private static void commando(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("slakje").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!Huisdieren.heeft(p, PET)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7wezens.slakje.geen").withStyle(ChatFormatting.GRAY));
                return 0;
            }
            if (!thuis(p)) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7wezens.slakje.alleen_thuis").withStyle(ChatFormatting.GRAY));
                return 0;
            }
            if (p.getInventory().contains(new ItemStack(Z7WezensRegistry.SLAKJE_SLEUTEL.get()))) {
                p.sendSystemMessage(Component.translatable("vadsrijk.z7wezens.slakje.heb_al").withStyle(ChatFormatting.GRAY));
                return 0;
            }
            return geefSleutel(p) ? 1 : 0;
        })));
    }
}
