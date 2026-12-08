package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import nl.juiced.guhs.feature.guheinde.GuheindeReis;
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11WezensPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * The non-enemies of the Keizerrijk at their spots ({@link Z11WezensPlekken#FIGUREN}) and what giving does (SPELEN11 1.2, 1.4; VERHAAL11 15 "voer"):
 * <ul>
 *   <li><b>holle guh</b>: give THREE times, a moment apart: a koekje (nothing), a sok (nothing), then hum (a click: you hum, his head turns).
 *       At the third gift colour creeps into him and he steps out of the queue: meld {@code zone11:voer_holle_guh}. He stays filled for you
 *       (for others he still stands in the queue) when a quest of yours asked for it; otherwise for 10 minutes;</li>
 *   <li><b>skinny mouse / skinny Blub / caged guh</b>: one gift (a koekje from the Geefmandje, or a kaasknabbel): round and happy in a moment,
 *       meld {@code zone11:voer_muisje} / {@code voer_blub} / {@code voer_gegrepen_guh}; round for you for 20 minutes (then hungry again, so a
 *       later quest can ask for them too).</li>
 * </ul>
 * Freed land ({@code zone11_ring<n>_vrij}): everything there is round and filled for that player; a gift still counts when a quest of his asks
 * for one (no quest can get stuck). The figures live while a player is within {@link #WAKKER} blocks and are never saved.
 */
public final class Z11Beestjes {
    public static final String KEY = Z11WezensRegistry.KEY;
    public static final String DATA = "zone11wezens";
    public static final int WAKKER = 56, TUSSEN = 16;
    public static final long KORT_HOL = 20 * 60 * 10, KORT_VOER = 20 * 60 * 20;
    /** Spot id -> the figure there now. */
    private static final Map<String, UUID> LEVEND = new HashMap<>();
    /** Per player and holle guh: which gift is next and when the last one was given. */
    private static final Map<String, long[]> STAP = new HashMap<>();
    private static boolean geregistreerd;

    private Z11Beestjes() {
    }

    public static void registreer() {
        if (geregistreerd) {
            return;
        }
        geregistreerd = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
    }

    public static String meldVoor(String soort) {
        return switch (soort) {
            case "holle_guh" -> "voer_holle_guh";
            case "gegrepen_guh" -> "voer_gegrepen_guh";
            case "magere_blub" -> "voer_blub";
            default -> "voer_muisje";
        };
    }

    // ---- per player ----------------------------------------------------------------------------------------------------------------

    private static CompoundTag vol(ServerPlayer p) {
        CompoundTag d = Spelers.data(p).extra(DATA);
        CompoundTag v = d.getCompoundOrEmpty("vol");
        if (!d.contains("vol")) {
            d.put("vol", v);
        }
        return v;
    }

    /** Did this player feed / fill the figure at this spot (and is it still round for him)? */
    public static boolean gevoerd(ServerPlayer p, String plek) {
        return vol(p).getLongOr(plek, 0L) > p.level().getGameTime();
    }

    static void zetGevoerd(ServerPlayer p, String plek, long tot) {
        CompoundTag v = vol(p).copy();
        v.putLong(plek, tot);
        Spelers.data(p).extra(DATA).put("vol", v);
        sync(p);
    }

    /** The spots this player sees round / filled now. */
    public static List<String> gevoerdLijst(ServerPlayer p) {
        long nu = p.level().getGameTime();
        List<String> l = new ArrayList<>();
        CompoundTag v = vol(p);
        for (String k : v.keySet()) {
            if (v.getLongOr(k, 0L) > nu) {
                l.add(k);
            }
        }
        return l;
    }

    public static void sync(ServerPlayer p) {
        KernPayloads.stuur(p, new Z11VoerPayload(gevoerdLijst(p)));
    }

    /** Does a quest of this player ask for this meld now ({@code zone11:<meld>} on an open goal)? */
    public static boolean wilt(ServerPlayer p, String meld) {
        String sleutel = Z11Ids.MELD + ":" + meld;
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                Quest.Doel d = q.doelen().get(i);
                if (d.type() == Quest.Doel.Type.MELD && (d.doel().equals(sleutel) || d.doel().equals(Z11Ids.MELD + ":*")) && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- giving ------------------------------------------------------------------------------------------------------------------------

    private static void zeg(ServerPlayer p, String key, ChatFormatting kleur, Object... args) {
        p.sendOverlayMessage(Component.translatable(KEY + key, args).withStyle(kleur));
    }

    /** A right-click on a figure. */
    public static void klik(ServerPlayer p, Z11Beestje b) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        String plek = b.plek().isEmpty() ? "los_" + b.getUUID() : b.plek();
        String meld = meldVoor(b.soort());
        boolean vrij = Z11Wezen.vrij(p, b.ring()), wil = wilt(p, meld);
        if ((vrij || gevoerd(p, plek)) && !wil) {
            zeg(p, "voer.al." + b.soort(), ChatFormatting.LIGHT_PURPLE);
            b.blij();
            return;
        }
        if (gevoerd(p, plek)) {
            zeg(p, "voer.al." + b.soort(), ChatFormatting.LIGHT_PURPLE);
            return;
        }
        if (b.soort().equals("holle_guh")) {
            holleGuh(sl, p, b, plek, wil);
            return;
        }
        ItemStack hand = p.getMainHandItem();
        String gave = null;
        if (GuheindeReis.isKnabbel(hand)) {
            hand.shrink(1);
            gave = "knabbel";
        } else if (!Z11Geefmandje.mandje(p).isEmpty()) {
            gave = Z11Geefmandje.neemIets(p, "koekje");
        }
        if (gave == null) {
            zeg(p, Z11Geefmandje.mandje(p).isEmpty() ? "voer.niks" : "geefmand.leeg", ChatFormatting.GRAY);
            return;
        }
        gevoed(sl, p, b, plek, meld, KORT_VOER);
    }

    private static void holleGuh(ServerLevel sl, ServerPlayer p, Z11Beestje b, String plek, boolean wil) {
        String sleutel = p.getUUID() + "|" + plek;
        long nu = sl.getGameTime();
        long[] s = STAP.computeIfAbsent(sleutel, k -> new long[] {0, -1000});
        if (nu - s[1] > 20 * 60) {
            s[0] = 0;   // (walked away for a minute: start again)
        }
        if (s[0] > 0 && nu - s[1] < TUSSEN) {
            zeg(p, "voer.wacht", ChatFormatting.GRAY);
            return;
        }
        if (s[0] < 2) {
            String gave = s[0] == 0 ? "koekje" : "sok";
            if (!Z11Geefmandje.neem(p, gave)) {
                zeg(p, Z11Geefmandje.mandje(p).isEmpty() ? "voer.niks" : "voer.geen." + gave, ChatFormatting.GRAY);
                return;
            }
            s[0]++;
            s[1] = nu;
            zeg(p, "voer.holle_guh." + gave, ChatFormatting.WHITE);
            sl.playSound(null, b.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.NEUTRAL, 0.8f, 1f);
            sl.sendParticles(ParticleTypes.SMOKE, b.getX(), b.getY() + 1.2, b.getZ(), 2, 0.1, 0.1, 0.1, 0.01);
            return;
        }
        STAP.remove(sleutel);
        zeg(p, "voer.holle_guh.neurie", ChatFormatting.LIGHT_PURPLE);
        sl.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.1, p.getZ(), 4, 0.3, 0.2, 0.3, 0.5);
        b.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        gevoed(sl, p, b, plek, "voer_holle_guh", wil ? Long.MAX_VALUE / 4 : KORT_HOL);
    }

    private static void gevoed(ServerLevel sl, ServerPlayer p, Z11Beestje b, String plek, String meld, long duur) {
        zetGevoerd(p, plek, duur >= Long.MAX_VALUE / 8 ? Long.MAX_VALUE / 4 : sl.getGameTime() + duur);
        b.blij();
        Z11Wezen.vullen(sl, b.position(), b.getBbHeight(), Math.max(0.5, b.getBbWidth()));
        sl.playSound(null, b.blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.NEUTRAL, 1f, b.guh() ? 1.0f : 1.6f);
        Getallen.tekst(sl, b.getX(), b.getY() + b.getBbHeight() + 0.5, b.getZ(), Component.translatable(KEY + "voer.zin." + b.soort() + "." + sl.getRandom().nextInt(3))
                .withStyle(ChatFormatting.LIGHT_PURPLE), 0.8f);
        NpcApi.meld(p, Z11Ids.MELD, meld);
    }

    // ---- keeping them at their spots -----------------------------------------------------------------------------------------------

    @Nullable
    public static EntityType<Z11Beestje> type(String soort) {
        var t = Z11WezensRegistry.FIGUUR_TYPES.get(soort);
        return t == null ? null : t.get();
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 40 != 11 || Z11WezensPlekken.FIGUREN.isEmpty()) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        if (server.getTickCount() % 1200 == 11) {
            for (ServerPlayer p : sl.players()) {
                sync(p);   // (what went hungry again)
            }
        }
        for (ServerPlayer p : sl.players()) {   // (the camps hand out baskets and fill them up)
            if (!p.isSpectator() && p.tickCount > 100 && Z11Geefmandje.bijKamp(p)) {
                Z11Geefmandje.vul(p, true);
            }
        }
        for (Z11WezensPlekken.Figuur f : Z11WezensPlekken.FIGUREN) {
            UUID id = LEVEND.get(f.id());
            Entity e = id == null ? null : sl.getEntity(id);
            boolean nodig = iemandBij(sl, f.plek());
            if (e != null && (!e.isAlive() || e.isRemoved())) {
                e = null;
            }
            if (!nodig) {
                if (e != null) {
                    e.discard();
                }
                LEVEND.remove(f.id());
                continue;
            }
            if (e == null && sl.isLoaded(f.plek())) {
                Z11Beestje b = zet(sl, f);
                if (b != null) {
                    LEVEND.put(f.id(), b.getUUID());
                }
            }
        }
    }

    private static boolean iemandBij(ServerLevel sl, BlockPos b) {
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && Math.abs(p.getY() - b.getY()) < 48) {
                double dx = p.getX() - b.getX(), dz = p.getZ() - b.getZ();
                if (dx * dx + dz * dz < WAKKER * WAKKER) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Puts the figure of a spot there (on the floor near the spot; a caged guh hangs at the spot itself). */
    @Nullable
    public static Z11Beestje zet(ServerLevel sl, Z11WezensPlekken.Figuur f) {
        EntityType<Z11Beestje> t = type(f.soort());
        Z11Beestje b = t == null ? null : t.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (b == null) {
            return null;
        }
        Vec3 v = f.soort().equals("gegrepen_guh") ? Vec3.atBottomCenterOf(f.plek()) : vloer(sl, f.plek());
        b.snapTo(v.x, v.y, v.z, sl.getRandom().nextFloat() * 360, 0);
        b.zet(f.id(), f.ring(), v);
        sl.addFreshEntity(b);
        return b;
    }

    static Vec3 vloer(ServerLevel sl, BlockPos c) {
        for (int dy = 6; dy >= -10; dy--) {
            BlockPos b = c.offset(0, dy, 0);
            if (!sl.getBlockState(b.below()).getCollisionShape(sl, b.below()).isEmpty() && sl.getBlockState(b).getCollisionShape(sl, b).isEmpty()
                    && sl.getBlockState(b.above()).getCollisionShape(sl, b.above()).isEmpty()) {
                return Vec3.atBottomCenterOf(b);
            }
        }
        return Vec3.atBottomCenterOf(c);
    }

    /** Tests and the dev command: forget this player's fed figures. */
    public static void vergeet(ServerPlayer p) {
        Spelers.data(p).extra(DATA).remove("vol");
        STAP.keySet().removeIf(k -> k.startsWith(p.getUUID().toString()));
        sync(p);
    }

    /** Tests: the figure of a spot made now (else null). */
    @Nullable
    public static UUID levend(String plek) {
        return LEVEND.get(plek);
    }

    /** Client: does the viewer see this figure round / filled? */
    public static boolean rondVoorKijker(Z11Beestje b) {
        return Z11VoerPayload.VOL.contains(b.plek()) || nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.Client.vrij(b.ring() >= 11 ? b.ring() - 10 : b.ring())
                && (b.ring() < 11 || nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.Client.vlag(Z11Ids.restgrauwVrij(b.ring() - 10)));
    }

    static void deeltjes(ServerLevel sl, Vec3 v) {
        sl.sendParticles(new DustParticleOptions(0xFF7AC8, 1f), v.x, v.y + 0.5, v.z, 6, 0.3, 0.3, 0.3, 0);
    }
}
