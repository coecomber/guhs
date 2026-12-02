package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;

/**
 * The Knuffelalbum of Het Piep Paradijs: per player, every species counts once when petted (right-click). Data-driven:
 * {@code data/guhs/vadsrijk/piep/album.json} (id + rare flag, in book order; written by tools/features/vadsrijk_pp_wezens.py together
 * with the texts and pictures). Shown by the Verkenningsboek (slice leven): {@link #rijen()}, {@link #heeft}, {@link #aantal},
 * {@link #TOTAAL}. Melds: {@code pp:geaaid_<id>} (every pet, at most once per 3 s a species) and {@code pp:album_vol}.
 * Storage: {@code SpelerData.extra("pp_album")}: {@code geaaid} = "id,id", {@code vol} = told that it is full.
 */
public final class PpAlbum {
    /** One row of the album. */
    public record Rij(String id, boolean zeldzaam) {
        public String naamKey() {
            return "vadsrijk.pp_wezens.soort." + id;
        }

        /** Where to find it (always shown). */
        public String hintKey() {
            return "vadsrijk.pp_wezens.hint." + id;
        }

        /** The funny fact (shown once you petted it). */
        public String weetjeKey() {
            return "vadsrijk.pp_wezens.weetje." + id;
        }

        /** The picture (48 x 48). */
        public Identifier icoon() {
            return Guhs.id("textures/gui/vadsrijk/piep/album_" + id + ".png");
        }
    }

    private static final List<Rij> RIJEN = laad();
    /** The regular species (the rare ones are a bonus). */
    public static final int TOTAAL = (int) RIJEN.stream().filter(r -> !r.zeldzaam()).count();
    /** Ticks between two melds of the same species for one player. */
    static final int WACHT = 60;
    /** Fires when a player pets a species for the first time (other slices, tests). */
    public static final List<BiConsumer<ServerPlayer, Rij>> NIEUW = new CopyOnWriteArrayList<>();
    private static final Map<UUID, Map<String, Long>> LAATST = new ConcurrentHashMap<>();

    private PpAlbum() {
    }

    private static List<Rij> laad() {
        List<Rij> l = new ArrayList<>();
        try (InputStream in = PpAlbum.class.getResourceAsStream("/data/guhs/vadsrijk/piep/album.json")) {
            JsonArray a = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("soorten");
            for (JsonElement e : a) {
                JsonObject o = e.getAsJsonObject();
                l.add(new Rij(o.get("id").getAsString(), o.has("zeldzaam") && o.get("zeldzaam").getAsBoolean()));
            }
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("piep album: data/guhs/vadsrijk/piep/album.json", ex);
        }
        return List.copyOf(l);
    }

    // ---- the API -------------------------------------------------------------------------------------------------------------------------

    public static List<Rij> rijen() {
        return RIJEN;
    }

    @Nullable
    public static Rij rij(String id) {
        for (Rij r : RIJEN) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        return null;
    }

    private static CompoundTag tag(ServerPlayer p) {
        return Spelers.data(p).extra("pp_album");
    }

    private static Set<String> geaaid(ServerPlayer p) {
        Set<String> s = new LinkedHashSet<>();
        for (String id : tag(p).getStringOr("geaaid", "").split(",")) {
            if (!id.isEmpty()) {
                s.add(id);
            }
        }
        return s;
    }

    public static boolean heeft(ServerPlayer p, String id) {
        return geaaid(p).contains(id);
    }

    /** How many of the {@link #TOTAAL} regular species this player petted (rare ones do not count). */
    public static int aantal(ServerPlayer p) {
        Set<String> g = geaaid(p);
        return (int) RIJEN.stream().filter(r -> !r.zeldzaam() && g.contains(r.id())).count();
    }

    public static int aantalZeldzaam(ServerPlayer p) {
        Set<String> g = geaaid(p);
        return (int) RIJEN.stream().filter(r -> r.zeldzaam() && g.contains(r.id())).count();
    }

    public static boolean vol(ServerPlayer p) {
        return aantal(p) >= TOTAAL;
    }

    /** Sends {@code pp:album_vol} again when the album is full (a quest accepted afterwards calls this). True when full. */
    public static boolean controleer(ServerPlayer p) {
        if (!vol(p)) {
            return false;
        }
        NpcApi.meld(p, "pp", "album_vol");
        return true;
    }

    /** Puts a species in the album (the first pet, or dev). True when it was new. */
    public static boolean geef(ServerPlayer p, String id) {
        Rij r = rij(id);
        Set<String> g = geaaid(p);
        if (r == null || !g.add(id)) {
            return false;
        }
        tag(p).putString("geaaid", String.join(",", g));
        for (BiConsumer<ServerPlayer, Rij> l : NIEUW) {
            l.accept(p, r);
        }
        Component naam = Component.translatable(r.naamKey());
        RijkScenes.titel(p, Component.translatable("vadsrijk.pp_wezens.nieuw." + (r.zeldzaam() ? "zeldzaam.titel" : "titel")).withStyle(ChatFormatting.LIGHT_PURPLE),
                r.zeldzaam() ? naam : Component.translatable("vadsrijk.pp_wezens.nieuw.onder", naam, aantal(p), TOTAAL), 50, r.zeldzaam() ? 0xFFD040 : 0xFF9CC8);
        p.sendSystemMessage(Component.translatable("vadsrijk.pp_wezens.nieuw.chat", naam.copy().withStyle(ChatFormatting.GOLD),
                Component.translatable(r.weetjeKey()).withStyle(ChatFormatting.ITALIC)).withStyle(ChatFormatting.LIGHT_PURPLE));
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, r.zeldzaam() ? 1.8f : 1.4f);
        if (vol(p) && !tag(p).getBooleanOr("vol", false)) {
            tag(p).putBoolean("vol", true);
            RijkScenes.titel(p, Component.translatable("vadsrijk.pp_wezens.vol.titel").withStyle(ChatFormatting.LIGHT_PURPLE),
                    Component.translatable("vadsrijk.pp_wezens.vol.onder"), 90, 0xFF7FC0);
            p.sendSystemMessage(Component.translatable("vadsrijk.pp_wezens.vol.chat").withStyle(ChatFormatting.LIGHT_PURPLE));
            p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.3f);
            NpcApi.meld(p, "pp", "album_vol");
        }
        return true;
    }

    /** Dev / tests: an empty album. */
    public static void reset(ServerPlayer p) {
        Spelers.data(p).extra.remove("pp_album");
        LAATST.remove(p.getUUID());
    }

    static void vergeet(ServerPlayer p) {
        LAATST.remove(p.getUUID());
    }

    // ---- petting -------------------------------------------------------------------------------------------------------------------------

    /** Player p right-clicks creature d: hearts, its happy animation and sound, the album row, the quest meld. */
    static void aai(ServerPlayer p, PpDier d) {
        if (d.isRemoved() || d.verstopt()) {
            return;
        }
        PpSoort s = d.soort();
        if (PpBewoners.voer(p, d)) {
            return;   // (Plonsje got something tasty)
        }
        ServerLevel sl = p.level();
        if (!d.bezig()) {
            blij(sl, d);
        }
        PpBewoners.geaaid(p, d);
        geef(p, s.id());
        meld(p, s.id(), sl.getGameTime());
        if (s == PpSoort.PLONSJE) {
            PpPlonsje.lustNiet(p);   // (petted all the same; tells what it would like to eat)
        }
    }

    /** The happy moment: animation, hearts, its sound. */
    static void blij(ServerLevel sl, PpDier d) {
        PpSoort s = d.soort();
        boolean nest = s == PpSoort.BELLENDRAAKJE && (d.anim().equals("zit") || d.anim().equals("slaap") || d.anim().endsWith("_nest"));
        d.eenmalig(nest ? "blij_nest" : s.look.blij(), 26, d.anim().startsWith("1:") ? s.look.idle() : d.anim());
        sl.sendParticles(ParticleTypes.HEART, d.getX(), d.getY() + d.getBbHeight() + 0.15, d.getZ(), s.zeldzaam() ? 6 : 3, 0.25, 0.15, 0.25, 0.01);
        geluid(sl, d, 0.7f);
    }

    static void geluid(ServerLevel sl, PpDier d, float volume) {
        PpSoort s = d.soort();
        Identifier id = s.geluid.contains(":") ? Identifier.parse(s.geluid) : Guhs.id(s.geluid);
        SoundEvent e = BuiltInRegistries.SOUND_EVENT.getOptional(id).orElseGet(() -> SoundEvent.createVariableRangeEvent(id));
        float klein = s == PpSoort.GUH_EENDJE && d.variant() == 1 ? 1.5f : 1f;
        sl.playSound(null, d.blockPosition(), e, SoundSource.NEUTRAL, volume, Math.min(2f, s.toon * klein * (0.94f + sl.getRandom().nextFloat() * 0.12f)));
    }

    static void meld(ServerPlayer p, String id, long nu) {
        Map<String, Long> m = LAATST.computeIfAbsent(p.getUUID(), u -> new ConcurrentHashMap<>());
        Long vorige = m.get(id);
        if (vorige != null && nu - vorige < WACHT && nu >= vorige) {
            return;
        }
        m.put(id, nu);
        NpcApi.meld(p, "pp", "geaaid_" + id);
    }

    /** A hit: no damage, a friendly word (the shy ones run off). */
    static void nietSlaan(ServerPlayer p, PpDier d) {
        p.sendOverlayMessage(Component.translatable("vadsrijk.pp_wezens.niet_slaan").withStyle(ChatFormatting.LIGHT_PURPLE));
        PpBewoners.schrik(d, p);
    }
}
