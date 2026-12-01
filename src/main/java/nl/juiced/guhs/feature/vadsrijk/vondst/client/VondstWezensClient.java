package nl.juiced.guhs.feature.vadsrijk.vondst.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstWezensPayload;

/**
 * The mark over the creatures your quests still need ({@link nl.juiced.guhs.feature.vadsrijk.vondst.VondstWezens}): the same small
 * diamond as {@link VondstClient}'s objects, in the quest's colour, just above the nameplate (which stays where it is). It shows
 * exactly while the nameplate does (a hidden or disguised creature has none) and within {@link #ZICHT} blocks.
 */
public final class VondstWezensClient {
    private static final double ZICHT = 24;
    /** Above the name tag: the plate's top is half a block above its attachment point. */
    private static final double BOVEN = 0.58;
    private static Map<Integer, Integer> merken = Map.of();
    private static final Map<Integer, Merk> STAAT = new HashMap<>();
    /** Entity id -> the client tick its nameplate was last drawn. */
    private static final Map<Integer, Long> PLAATJE = new HashMap<>();
    private static int volgnummer = -5_700_000;
    private static long tik;
    private static boolean luistert, kapot;

    private record Merk(Display.TextDisplay d, int kleur) {
    }

    private VondstWezensClient() {
    }

    public static void init() {
        VondstWezensPayload.ontvanger = s -> Minecraft.getInstance().execute(() -> {
            merken = Map.copyOf(s.merken());
            luister();
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (kapot) {
                return;
            }
            try {
                tick();
            } catch (RuntimeException x) {   // (a mark may never crash the game: no marks any more this session)
                kapot = true;
                com.mojang.logging.LogUtils.getLogger().error("vondst wezens", x);
                wis();
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> wis());
    }

    /** Only now, so it runs after the zones' own LOWEST listeners (which hide the plate of a creature under the sand). */
    private static void luister() {
        if (!luistert) {
            luistert = true;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
                if (!merken.isEmpty() && e.getCanRender() != TriState.FALSE && e.getEntity() instanceof VadsrijkMob m && merken.containsKey(m.getId())) {
                    PLAATJE.put(m.getId(), tik);
                }
            });
        }
    }

    private static void wis() {
        merken = Map.of();
        STAAT.values().forEach(m -> m.d().discard());
        STAAT.clear();
        PLAATJE.clear();
    }

    private static void tick() {
        tik++;
        if (merken.isEmpty() && STAAT.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !Vadsrijk.in(mc.player)) {
            wis();
            return;
        }
        for (Iterator<Map.Entry<Integer, Merk>> it = STAAT.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Merk> e = it.next();
            Display.TextDisplay d = e.getValue().d();
            if (!Integer.valueOf(e.getValue().kleur()).equals(merken.get(e.getKey())) || d.isRemoved() || d.level() != mc.level
                    || !zichtbaar(mc, mc.level.getEntity(e.getKey()), 2)) {
                d.discard();
                it.remove();
            }
        }
        merken.forEach((id, kleur) -> {
            Entity m = mc.level.getEntity(id);
            Merk k = STAAT.get(id);
            if (!zichtbaar(mc, m, k == null ? 0 : 2)) {
                return;
            }
            if (k == null) {
                STAAT.put(id, new Merk(maak(mc.level, plek(m), kleur), kleur));
            } else {   // (its old position stays the one of the last tick, so it glides along with the creature)
                k.d().setPos(plek(m));
            }
        });
        if (tik % 100 == 0) {
            PLAATJE.values().removeIf(t -> tik - t > 100);
        }
    }

    private static boolean zichtbaar(Minecraft mc, @Nullable Entity e, double extra) {
        return e instanceof VadsrijkMob m && m.isAlive() && !m.geplofd() && m.distanceToSqr(mc.player) < (ZICHT + extra) * (ZICHT + extra)
                && tik - PLAATJE.getOrDefault(m.getId(), -100L) <= 5;
    }

    private static Vec3 plek(Entity e) {
        Vec3 a = e.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, e.getYRot());
        return a == null ? e.position().add(0, e.getBbHeight() + BOVEN, 0) : e.position().add(a.x, a.y + BOVEN, a.z);
    }

    private static Display.TextDisplay maak(ClientLevel level, Vec3 v, int kleur) {
        Display.TextDisplay m = new Display.TextDisplay(EntityType.TEXT_DISPLAY, level);
        CompoundTag c = new CompoundTag();
        c.store("text", ComponentSerialization.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                Component.literal("◆").withColor(kleur));
        c.putString("billboard", "center");
        c.putInt("background", 0);
        m.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), c));
        m.setId(volgnummer--);
        m.snapTo(v.x, v.y, v.z, 0f, 0f);
        m.setOldPosAndRot();
        level.addEntity(m);
        return m;
    }
}
