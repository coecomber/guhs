package nl.juiced.guhs.feature.vadsrijk.vondst.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstPayloads;

/**
 * The quest objects of {@link nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten} on the client: client-only item displays (so only you
 * see yours) with a glow outline nearby and a floating mark, the "Rechtsklik: ..." line when you look at one, and the click.
 */
public final class VondstClient {
    /** The mark shows within this distance, the glow outline within {@link #GLOED}. */
    private static final double MERK = 32, GLOED = 24, REIK = 5;
    private static final Map<String, Ding> DINGEN = new HashMap<>();
    private static int volgnummer = -5_200_000;
    /** The level the objects are in (a new one: start again). */
    @Nullable
    private static ClientLevel van;

    /** One object. */
    private static final class Ding {
        final String doel, id;
        final boolean klik, draait;
        final int kleur;
        final Vec3 plek;
        final AABB doos;
        final CompoundTag bron;
        @Nullable
        final Voorwerp voorwerp;
        final Vec3 merkPlek;
        @Nullable
        Display.TextDisplay merk;

        Ding(CompoundTag t, Vec3 plek, AABB doos, @Nullable Voorwerp voorwerp, Vec3 merkPlek, boolean draait) {
            this.doel = t.getStringOr("doel", "");
            this.id = t.getStringOr("id", "");
            this.klik = t.getBooleanOr("klik", false);
            this.kleur = t.getIntOr("kleur", 0xFFF27A);
            this.bron = t;
            this.plek = plek;
            this.doos = doos;
            this.voorwerp = voorwerp;
            this.merkPlek = merkPlek;
            this.draait = draait;
        }
    }

    /** A display whose outline glows when you are close (client-only, so no shared flag of a server). */
    private static final class Voorwerp extends Display.ItemDisplay {
        boolean gloeit;

        Voorwerp(ClientLevel level) {
            super(EntityType.ITEM_DISPLAY, level);
        }

        @Override
        public boolean isCurrentlyGlowing() {
            return gloeit;
        }
    }

    private VondstClient() {
    }

    public static void init() {
        VondstPayloads.syncOntvanger = s -> Minecraft.getInstance().execute(() -> zet(s.data()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(VondstClient::klik);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> wis());
    }

    private static void wis() {
        DINGEN.values().forEach(VondstClient::weg);
        DINGEN.clear();
    }

    private static void weg(Ding d) {
        if (d.voorwerp != null) {
            d.voorwerp.discard();
        }
        if (d.merk != null) {
            d.merk.discard();
            d.merk = null;
        }
    }

    private static void zet(CompoundTag data) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        if (van != level) {
            wis();
            van = level;
        }
        ListTag l = data.getListOrEmpty("l");
        Map<String, CompoundTag> nieuw = new HashMap<>();
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompoundOrEmpty(i);
            nieuw.put(t.getStringOr("doel", "") + "|" + t.getStringOr("id", ""), t);
        }
        for (String k : new ArrayList<>(DINGEN.keySet())) {
            Ding d = DINGEN.get(k);
            if (!d.bron.equals(nieuw.get(k)) || d.voorwerp != null && (d.voorwerp.level() != level || d.voorwerp.isRemoved())) {
                weg(d);
                DINGEN.remove(k);
            }
        }
        nieuw.forEach((k, t) -> DINGEN.computeIfAbsent(k, x -> maak(level, t)));
    }

    private static Ding maak(ClientLevel level, CompoundTag t) {
        String stand = t.getStringOr("stand", "grond"), naam = t.getStringOr("item", "");
        boolean muur = stand.equals("muur");
        float schaal = t.getFloatOr("schaal", 1f);
        Vec3 v = new Vec3(t.getDoubleOr("x", 0) + t.getFloatOr("dx", 0f), t.getDoubleOr("y", 0) + t.getFloatOr("hoog", 0f),
                t.getDoubleOr("z", 0) + t.getFloatOr("dz", 0f));
        Identifier item = naam.isEmpty() ? null : Identifier.tryParse(naam);
        Voorwerp ding = null;
        if (item != null && BuiltInRegistries.ITEM.containsKey(item)) {
            ding = new Voorwerp(level);
            CompoundTag c = new CompoundTag();
            c.store("item", ItemStack.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                    new ItemStack(BuiltInRegistries.ITEM.getValue(item)));
            c.putString("item_display", muur ? "fixed" : "ground");
            c.putInt("glow_color_override", t.getIntOr("kleur", 0xFFF27A));
            // ("ground" item models are half size: twice the scale makes them as big as the real thing)
            float s = muur ? schaal : schaal * 2;
            CompoundTag tr = new CompoundTag();
            tr.put("scale", lijst(s, s, s));
            tr.put("translation", lijst(0, muur ? 0 : 0.25f * schaal, 0));
            tr.put("left_rotation", lijst(0, 0, 0, 1));
            tr.put("right_rotation", lijst(0, 0, 0, 1));
            c.put("transformation", tr);
            ding.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), c));
            zetNeer(level, ding, v, t.getFloatOr("draai", 0f));
        }
        double r = Math.max(0.35, 0.45 * schaal), onder = muur ? -r : -0.1;
        AABB doos = new AABB(v.x - r, v.y + onder, v.z - r, v.x + r, v.y + onder + 2 * r + 0.1, v.z + r);
        return new Ding(t, v, doos, ding, v.add(0, ding == null ? 1.4 : 0.75 * schaal + 0.35, 0), stand.equals("zweef") || stand.equals("water"));
    }

    private static ListTag lijst(float... f) {
        ListTag l = new ListTag();
        for (float x : f) {
            l.add(FloatTag.valueOf(x));
        }
        return l;
    }

    private static void zetNeer(ClientLevel level, Display d, Vec3 v, float draai) {
        d.setId(volgnummer--);
        d.snapTo(v.x, v.y, v.z, draai, 0f);
        d.setOldPosAndRot();
        level.addEntity(d);
    }

    /** The floating mark: a small diamond in the quest's colour that always faces you. */
    private static Display.TextDisplay merk(ClientLevel level, Ding d) {
        Display.TextDisplay m = new Display.TextDisplay(EntityType.TEXT_DISPLAY, level);
        CompoundTag c = new CompoundTag();
        c.store("text", ComponentSerialization.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                Component.literal("◆").withColor(d.kleur));
        c.putString("billboard", "center");
        c.putInt("background", 0);
        m.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), c));
        zetNeer(level, m, d.merkPlek, 0f);
        return m;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || DINGEN.isEmpty()) {
            return;
        }
        if (!Vadsrijk.in(mc.player) || van != mc.level) {
            wis();
            return;
        }
        long t = mc.level.getGameTime();
        for (Ding d : DINGEN.values()) {
            double afstand = Math.sqrt(d.plek.distanceToSqr(mc.player.position()));
            if (d.voorwerp != null) {
                d.voorwerp.gloeit = afstand < GLOED;
                if (d.draait) {
                    d.voorwerp.setYRot(Mth.wrapDegrees(t * 3f));
                }
            }
            if (afstand < MERK && (d.merk == null || d.merk.isRemoved())) {
                d.merk = merk(mc.level, d);
            } else if (afstand >= MERK + 2 && d.merk != null) {
                d.merk.discard();
                d.merk = null;
            }
        }
        Ding d = bekeken(mc);
        if (d != null && t % 4 == 0) {
            mc.gui.setOverlayMessage(Component.translatable(d.klik ? "vadsrijk.vondst.rechtsklik" : "vadsrijk.vondst.hier",
                    Component.translatable(VondstLook.tipKey(d.doel))).withStyle(ChatFormatting.YELLOW), false);
        }
    }

    /** The object you look at, within reach and not behind a block. */
    @Nullable
    private static Ding bekeken(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return null;
        }
        Vec3 oog = mc.player.getEyePosition(1f), eind = oog.add(mc.player.getViewVector(1f).scale(REIK));
        HitResult blok = mc.level.clip(new ClipContext(oog, eind, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        double ver = blok.getType() == HitResult.Type.MISS ? REIK : Math.sqrt(blok.getLocation().distanceToSqr(oog)) + 0.5;
        Ding beste = null;
        for (Ding d : DINGEN.values()) {
            Vec3 hit = d.doos.contains(oog) ? oog : d.doos.clip(oog, eind).orElse(null);
            if (hit != null && Math.sqrt(hit.distanceToSqr(oog)) < ver) {
                ver = Math.sqrt(hit.distanceToSqr(oog));
                beste = d;
            }
        }
        return beste;
    }

    private static void klik(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isUseItem() || mc.player == null || DINGEN.isEmpty() || !Vadsrijk.in(mc.player)) {
            return;
        }
        Ding d = bekeken(mc);
        if (d == null || !d.klik) {
            return;   // (a mark without its own click: the thing under it gets the click)
        }
        e.setCanceled(true);
        e.setSwingHand(true);
        if (!d.bron.getBooleanOr("altijd", false)) {   // (a lift is not picked up)
            mc.player.playSound(SoundEvents.ITEM_PICKUP, 0.6f, 1.2f);
        }
        ClientPacketDistributor.sendToServer(new VondstPayloads.Pak(d.doel, d.id));
    }
}
