package nl.juiced.guhs.feature.guhscape.poppetje.client;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.geckolib.renderer.base.BoneSnapshots;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.poppetje.GsPoppetjePayloads;
import nl.juiced.guhs.feature.guhscape.poppetje.GsUiterlijk;
import nl.juiced.guhs.registry.ModEntities;

/**
 * Client: inside Guhscape every player is drawn as a guh (the same trick as the Snuffeleiland's dog form, {@code HondClient}): the
 * player itself is not drawn; in its place a {@link GuhEntity} that only exists in this client (one per player, never in the level)
 * is drawn at exactly the player's spot, turned like the player, with the player's name above it (not your own, as always). It
 * walks and idles with the guh's own GeckoLib animations (the walk speed is the player's), and when the player swings (chopping,
 * attacking: the server swings the arm every action) the guh nods and swipes a front paw.
 * <p>The look ({@link GsUiterlijk}) goes through one {@link GuhRenderer#hook}: the fur texture (as a NORMAL guh, so only base
 * bones), the ear shape (the base ear bones scaled / turned) and the swing; the outfit is real guh clothes on the copy.
 */
public final class GsPoppetjeClient {
    private static final Map<UUID, GsUiterlijk> UITERLIJK = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> GEMAAKT = new ConcurrentHashMap<>();
    private static final Map<Player, GuhEntity> KOPIEEN = new WeakHashMap<>();
    /** Every guh drawn as a poppetje (players' stand-ins and the creator's previews) and how it looks this frame. */
    private static final Map<GuhEntity, Stand> STANDEN = Collections.synchronizedMap(new WeakHashMap<>());

    /** How one copy looks (only values: the hook copies them into the frame). */
    static final class Stand {
        GsUiterlijk uiterlijk;
        Identifier tex;
        /** 0..1: how far into an arm swing (chopping, attacking). */
        float zwaai;
    }

    private GsPoppetjeClient() {
    }

    public static void init(IEventBus modBus) {
        GsPoppetjePayloads.uiterlijkOntvanger = u -> {
            UITERLIJK.put(u.speler(), u.uiterlijk());
            GEMAAKT.put(u.speler(), u.gemaakt());
        };
        GsPoppetjePayloads.openOntvanger = o -> Minecraft.getInstance().setScreen(new GsPoppetjeScherm(o.inloggen()));
        GuhRenderer.hook(GsPoppetjeClient::hook);
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre<?> e) -> teken(e));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            UITERLIJK.clear();
            GEMAAKT.clear();
            KOPIEEN.clear();
        });
    }

    // =====================================================================================================================
    // the creator
    // =====================================================================================================================

    /**
     * The login screen's "Inloggen" (GsLoginScherm): the first time (no poppetje yet) the creator opens instead, and its "Klaar!"
     * logs in. Returns true when it took over.
     */
    public static boolean eersteKeer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || GEMAAKT.getOrDefault(mc.player.getUUID(), false)) {
            return false;
        }
        mc.setScreen(new GsPoppetjeScherm(true));
        return true;
    }

    /** How this player looks (the default when the server has not said). */
    public static GsUiterlijk van(UUID speler) {
        return UITERLIJK.getOrDefault(speler, GsUiterlijk.STANDAARD);
    }

    /** A loose guh with this look (for the creator's previews), or null without a level. */
    @Nullable
    static GuhEntity maak(Level level, GsUiterlijk u) {
        GuhEntity g = ModEntities.GUH.get().create(level, EntitySpawnReason.TRIGGERED);
        if (g != null) {
            kleed(g, u);
        }
        return g;
    }

    /** Give a copy this look (clothes only change when the outfit changed). */
    static void kleed(GuhEntity g, GsUiterlijk u) {
        Stand s = STANDEN.get(g);
        if (s == null) {
            s = new Stand();
            STANDEN.put(g, s);
        }
        if (u.equals(s.uiterlijk)) {
            return;
        }
        if (s.uiterlijk == null || s.uiterlijk.outfit() != u.outfit()) {
            g.setVariant(GuhVariant.NORMAL);
            g.takeOffClothes();
            for (GuhClothes c : u.outfitSoort().kleren()) {
                g.wear(c);
            }
        }
        s.uiterlijk = u;
        s.tex = Guhs.id("textures/entity/" + u.vachtSoort().tex() + ".png");
    }

    // =====================================================================================================================
    // drawing
    // =====================================================================================================================

    /** The guh renderer's hook: fur, ears and the swing of a poppetje (every other guh is left alone). */
    private static void hook(GuhEntity guh, float partialTick, GuhRenderFrame frame) {
        Stand s = STANDEN.get(guh);
        if (s == null || s.uiterlijk == null) {
            return;
        }
        frame.texture(s.tex, 1000);
        int oren = s.uiterlijk.oren();
        if (oren != GsUiterlijk.RONDJES) {
            frame.bones(b -> oren(b, oren));
        }
        if (s.zwaai > 0) {
            float a = (float) Math.sin(s.zwaai * Math.PI);
            frame.bones(b -> {
                b.ifPresent("head", h -> h.setRotX(h.getRotX() - 0.32f * a));                // a nod (into the tree / at the chicken)
                b.ifPresent("leg_front_right", l -> l.setRotX(l.getRotX() + 1.25f * a));     // and a swipe of the front paw
                b.ifPresent("body", l -> l.setTranslateZ(l.getTranslateZ() - 1.2f * a));
            });
        }
    }

    /** The ear shapes, from the base guh's two ear bones (pivot at the ear's foot, so they grow out of the head). */
    static void oren(BoneSnapshots b, int vorm) {
        switch (vorm) {
            case GsUiterlijk.PUNTJES -> {
                b.ifPresent("ear_left", e -> e.setScaleX(e.getScaleX() * 0.62f).setScaleY(e.getScaleY() * 1.75f).setRotZ(e.getRotZ() - 0.12f));
                b.ifPresent("ear_right", e -> e.setScaleX(e.getScaleX() * 0.62f).setScaleY(e.getScaleY() * 1.75f).setRotZ(e.getRotZ() + 0.12f));
            }
            case GsUiterlijk.FLAPOORTJES -> {
                b.ifPresent("ear_left", e -> e.setScaleY(e.getScaleY() * 1.3f).setRotZ(e.getRotZ() - 1.75f));
                b.ifPresent("ear_right", e -> e.setScaleY(e.getScaleY() * 1.3f).setRotZ(e.getRotZ() + 1.75f));
            }
            case GsUiterlijk.MUIZENOREN -> {
                b.ifPresent("ear_left", e -> e.setScaleX(e.getScaleX() * 1.55f).setScaleY(e.getScaleY() * 1.55f).setScaleZ(e.getScaleZ() * 1.3f));
                b.ifPresent("ear_right", e -> e.setScaleX(e.getScaleX() * 1.55f).setScaleY(e.getScaleY() * 1.55f).setScaleZ(e.getScaleZ() * 1.3f));
            }
            default -> {
            }
        }
    }

    /** golf 3 quests: the guh that stands in for this player (for the conversation box's portrait), or null. */
    @Nullable
    public static GuhEntity portret(Player p) {
        return kopie(p);
    }

    /** The stand-in of this player (made when needed; a new one when the level changed). */
    @Nullable
    private static GuhEntity kopie(Player p) {
        GuhEntity k = KOPIEEN.get(p);
        if (k == null || k.level() != p.level()) {
            k = ModEntities.GUH.get().create(p.level(), EntitySpawnReason.TRIGGERED);
            if (k == null) {
                return null;
            }
            KOPIEEN.put(p, k);
        }
        kleed(k, van(p.getUUID()));
        return k;
    }

    /** In Guhscape a player is drawn as its guh, exactly where the player is. */
    private static void teken(RenderPlayerEvent.Pre<?> event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !GsKern.in(level) || !(level.getEntity(event.getRenderState().id) instanceof Player p)) {
            return;
        }
        event.setCanceled(true);
        event.getRenderState().shadowPieces.clear();   // (the guh brings its own, smaller shadow)
        if (p.isInvisible() || p.isSpectator()) {
            return;
        }
        GuhEntity k = kopie(p);
        if (k == null) {
            return;
        }
        float pt = event.getPartialTick();
        k.tickCount = p.tickCount;
        k.setPos(p.getX(), p.getY(), p.getZ());
        k.xo = p.xo;
        k.yo = p.yo;
        k.zo = p.zo;
        k.xOld = p.xOld;
        k.yOld = p.yOld;
        k.zOld = p.zOld;
        k.setYRot(p.getYRot());
        k.yRotO = p.yRotO;
        k.setXRot(0);   // (the player's pitch follows the camera up there; a guh just looks ahead)
        k.xRotO = 0;
        k.yBodyRot = p.yBodyRot;
        k.yBodyRotO = p.yBodyRotO;
        k.yHeadRot = p.yHeadRot;
        k.yHeadRotO = p.yHeadRotO;
        k.hurtTime = p.hurtTime;
        k.deathTime = p.deathTime;
        k.setOnGround(p.onGround());
        k.walkAnimation.setSpeed(p.walkAnimation.speed());
        Stand s = STANDEN.get(k);
        if (s != null) {
            s.zwaai = p.getAttackAnim(pt);
        }
        // the guh carries the player's name (your own is not drawn, like your own name never is)
        k.setCustomName(p.getDisplayName());
        k.setCustomNameVisible(p != mc.player && !p.isDiscrete());
        var dispatcher = mc.getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.extractEntity(k, pt);
        state.lightCoords = event.getRenderState().lightCoords;
        if (p == mc.player) {
            state.nameTag = null;   // (a guh may show its name on its own; your own name is never drawn)
        }
        dispatcher.submit(state, mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState, 0, 0, 0, event.getPoseStack(),
                event.getSubmitNodeCollector());
    }
}
