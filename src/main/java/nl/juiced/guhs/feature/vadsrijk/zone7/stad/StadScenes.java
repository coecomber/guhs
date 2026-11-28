package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * Z7-STAD: the big moments of the city, per player (VASTELAND_REVAMP ronde 8 "epische momenten"):
 * <ul>
 *   <li><b>De ophaalbrug zakt</b> ({@link #brug}): the arrival scene: the camera on the south bank, the copper bridge deck is up and
 *   comes down by hand (the Poortwachter turns the winch), the silent skyline, title card "Vadswatt"; then meld
 *   {@code z7:brug_omlaag}.</li>
 *   <li><b>De Centrale ontwaakt</b> ({@link #ontwaak}): the giant Guhrad turns, pink steam, the light wave runs out ring by ring
 *   (client: {@link StadPayloads.Ontwaak}), title card.</li>
 *   <li>A ward lights up ({@link #wijkLicht}): a small title + sound.</li>
 * </ul>
 */
public final class StadScenes {
    static final String K = Z7Stad.K;
    /** The drawbridge scene: total ticks, when the deck starts to move and how long it takes. */
    static final int BRUG_DUUR = 240, BRUG_WACHT = 40, BRUG_ZAKT = 110;
    /** The awakening: scene ticks and the light wave's duration. */
    static final int ONTWAAK_DUUR = 320, GOLF = 240;

    /** Players whose bridge scene ends at this game time (then the meld). */
    private static final Map<UUID, Long> BRUG_KLAAR = new ConcurrentHashMap<>();

    private StadScenes() {
    }

    static Vec3 plek(String id, double x, double y, double z) {
        BlockPos b = Z7WereldPlekken.plek(id);
        return b == null ? new Vec3(x, y, z) : Vec3.atBottomCenterOf(b);
    }

    // ---- de ophaalbrug -------------------------------------------------------------------------------------------------------

    /** Plays the drawbridge arrival scene for this player; the meld follows when it ends. */
    public static void brug(ServerPlayer p) {
        Vec3 deel = plek("anker_ophaalbrug_deel", 3840, 65, -1676);
        Vec3 poort = plek("zuidpoort", 3840, 64, -1694);
        Vec3 kern = plek("centrale_guhrad", 3840, 96, -1890);
        RijkScene s = RijkScene.maak("z7stad:brug", BRUG_DUUR)
                .camera(0, new Vec3(deel.x + 16, deel.y + 9, deel.z + 40), poort.add(0, 14, 0))
                .camera(BRUG_WACHT, new Vec3(deel.x + 18, deel.y + 6, deel.z + 22), deel.add(0, 4, -2))
                .camera(BRUG_WACHT + BRUG_ZAKT, new Vec3(deel.x + 12, deel.y + 4, deel.z + 14), deel)
                .camera(BRUG_WACHT + BRUG_ZAKT + 20, new Vec3(deel.x + 2, deel.y + 12, deel.z + 34), kern.add(0, 10, 0))
                .camera(BRUG_DUUR, new Vec3(deel.x, deel.y + 22, deel.z + 30), kern.add(0, 20, 0))
                .titel(K + "brug.titel", K + "brug.onder", BRUG_WACHT + BRUG_ZAKT + 15, BRUG_DUUR - BRUG_WACHT - BRUG_ZAKT - 10, 0xC98A4A)
                .bouw();
        RijkScenes.speel(p, s);
        StadPayloads.stuur(p, new StadPayloads.Brug(BRUG_WACHT, BRUG_ZAKT));
        geluid(p, SoundEvents.CHAIN_PLACE, 1f, 0.5f);
        BRUG_KLAAR.put(p.getUUID(), p.level().getGameTime() + BRUG_DUUR);
    }

    /** The end of the bridge scene: the flag (the client keeps the deck down) and the meld for the quest. */
    static void brugKlaar(ServerPlayer p) {
        BRUG_KLAAR.remove(p.getUUID());
        StadData.zetVlag(p, "brug", true);
        p.sendSystemMessage(Component.translatable(K + "brug.chat").withStyle(ChatFormatting.GOLD));
        NpcApi.meld(p, "z7", "brug_omlaag");
    }

    static void tik(MinecraftServer server) {
        if (BRUG_KLAAR.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<UUID, Long>> it = BRUG_KLAAR.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Long> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) {
                it.remove();
            } else if (p.level().getGameTime() >= e.getValue()) {
                it.remove();
                brugKlaar(p);
            }
        }
    }

    /** Logging out during the scene: finish it now (the meld must not get lost). */
    static void uitgelogd(ServerPlayer p) {
        if (BRUG_KLAAR.containsKey(p.getUUID())) {
            brugKlaar(p);
        }
    }

    /** (tests) is a bridge scene waiting to end for this player? */
    static boolean brugBezig(ServerPlayer p) {
        return BRUG_KLAAR.containsKey(p.getUUID());
    }

    // ---- de Centrale ontwaakt --------------------------------------------------------------------------------------------------

    /** Everything full + the awakening scene (the client runs the light wave). */
    static void ontwaak(ServerPlayer p) {
        StadPayloads.stuur(p, new StadPayloads.Ontwaak(GOLF));
        StadData.zetVlag(p, "vol", true);   // (sync: the client applies "vol" behind the wave)
        Vec3 rad = plek("centrale_guhrad", 3840, 96, -1890);
        Vec3 plein = plek("centrale_plein", 3840, 64, -1866);
        Vec3 dak = plek("uitkijk_centrale_dak", 3840, 150, -1924);
        RijkScene s = RijkScene.maak("z7stad:ontwaak", ONTWAAK_DUUR)
                .camera(0, plein.add(10, 4, 34), rad)
                .camera(70, plein.add(4, 8, 22), rad.add(0, -2, 0))
                .camera(130, plein.add(-26, 30, 40), rad.add(0, 8, 0))
                .camera(220, dak.add(60, 40, 120), dak.add(0, -70, -40))
                .camera(ONTWAAK_DUUR, dak.add(110, 70, 200), dak.add(0, -80, -60))
                .titel(K + "ontwaak.titel", K + "ontwaak.onder", 150, 150, 0xFF5FC8)
                .bouw();
        RijkScenes.speel(p, s);
        geluid(p, SoundEvents.BEACON_ACTIVATE, 1f, 0.6f);
        geluid(p, SoundEvents.BELL_BLOCK, 1f, 0.5f);
    }

    // ---- a ward lights up -----------------------------------------------------------------------------------------------------

    static void wijkLicht(ServerPlayer p, int w) {
        String n = Z7Wijken.naam(w);
        if (n == null) {
            return;
        }
        RijkScenes.titel(p, Component.translatable(K + "licht." + n + ".titel").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable(K + "licht." + n + ".onder"), 80, 0xFF5FC8);
        p.sendSystemMessage(Component.translatable(K + "licht.chat", Component.translatable(K + "wijk." + n),
                StadData.aantalWijken(p), Z7Wijken.WIJKEN.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
        geluid(p, SoundEvents.BEACON_POWER_SELECT, 1f, 1.2f);
    }

    static void geluid(ServerPlayer p, SoundEvent s, float volume, float toon) {
        if (p.connection == null) {
            return;
        }
        Holder<SoundEvent> h = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s);
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.AMBIENT, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }

    static void geluid(ServerPlayer p, Holder<SoundEvent> h, float volume, float toon) {
        if (p.connection == null) {
            return;
        }
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.AMBIENT, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
    }
}
