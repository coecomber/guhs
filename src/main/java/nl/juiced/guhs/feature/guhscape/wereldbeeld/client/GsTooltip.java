package nl.juiced.guhs.feature.guhscape.wereldbeeld.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsWereldbeeldUi;

/**
 * Guhscape golf 3 (wereldbeeld): the <b>mouse-over texts</b> (client).
 * <ul>
 *   <li>top left, always: the genre's line "&lt;Actie&gt; &lt;Doel&gt; / N opties meer" (the top line of the right-click menu = what a
 *   left click does);</li>
 *   <li>with {@code tooltip.aan} (default on): a small box at the mouse with the requirement of that action ("Vereist: 15
 *   Houthakken", red when you do not have it, green when you do; {@link GsVereisten}) or, on a monster, its name and combat
 *   level in a colour by the difference with yours (green = weaker, yellow = even, red = stronger; {@link #levelKleur}).</li>
 * </ul>
 * Drawn from kern's overlay (one call in {@code GsOverlay.tekenBoven}), so it is under the open right-click menu's logic: no box
 * while the menu is open.
 */
public final class GsTooltip {
    private static final String LOPEN = "gui.guhs.guhscape.actie.lopen";

    private GsTooltip() {
    }

    /** The top-left line and the mouse box (GUI coordinates). {@code regels} = the menu lines under the mouse, top first. */
    public static void teken(GuiGraphicsExtractor g, Font font, List<GsMenuRegel> regels, double mx, double my) {
        if (regels.isEmpty()) {
            return;
        }
        GsMenuRegel boven = regels.get(0);
        MutableComponent t = boven.tekst().copy();
        int meer = regels.size() - 1;
        if (meer > 0) {
            t.append(Component.translatable(meer == 1 ? "gui.guhs.guhscape.wereldbeeld.optie_meer" : "gui.guhs.guhscape.wereldbeeld.opties_meer", meer)
                    .withColor(0xFFFFFFFF));
        }
        g.text(font, t, 4, 4, 0xFFFFFFFF, true);
        if (!GsWereldbeeldClient.instelling("tooltip.aan", true)) {
            return;
        }
        List<Component> vak = vakje(sleutel(boven.actie()), mx, my);
        if (vak.isEmpty()) {
            return;
        }
        float s = GsWereldbeeldUi.schaal();
        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        GsWereldbeeldUi.tooltip(g, vak, (int) Math.round(mx / s) + 4, (int) Math.round(my / s) + 14);
        g.pose().popMatrix();
    }

    @Nullable
    private static String sleutel(Component c) {
        return c.getContents() instanceof TranslatableContents tc ? tc.getKey() : null;
    }

    /** What the box says for the thing under the mouse and the default action. */
    static List<Component> vakje(@Nullable String actie, double gx, double gy) {
        List<Component> uit = new ArrayList<>();
        if (LOPEN.equals(actie)) {
            return uit;
        }
        Onder o = onder(gx, gy);
        if (o.entity != null) {
            OptionalInt lv = GsVereisten.monsterLevel(o.entity);
            if (lv.isPresent()) {
                uit.add(o.entity.getDisplayName().copy().withColor(0xFFFFFF00)
                        .append(Component.translatable("gui.guhs.guhscape.wereldbeeld.level", lv.getAsInt()).withColor(levelKleur(lv.getAsInt()))));
                GsVereisten.Eis eis = GsVereisten.voor(o.entity, actie);
                if (eis != null && eis.level() > 1) {
                    uit.add(eisRegel(eis));
                }
                return uit;
            }
            GsVereisten.Eis eis = GsVereisten.voor(o.entity, actie);
            if (eis != null && eis.level() > 1) {
                uit.add(eisRegel(eis));
            }
            return uit;
        }
        if (o.blok != null) {
            GsVereisten.Eis eis = o.pos != null ? GsVereisten.voor(o.pos, o.blok, actie) : GsVereisten.voor(o.blok, actie);
            if (eis != null && eis.level() > 1) {
                uit.add(eisRegel(eis));
            }
        }
        return uit;
    }

    static Component eisRegel(GsVereisten.Eis eis) {
        return Component.translatable("gui.guhs.guhscape.wereldbeeld.vereist", eis.level(), eis.skill().naam())
                .withColor(eis.heeft() ? GsWereldbeeldUi.GROEN : GsWereldbeeldUi.ROOD);
    }

    /**
     * The colour of a monster's combat level against yours, as in the genre: yellow = the same, toward green the weaker it is,
     * toward red the stronger (full at 10 levels apart).
     */
    public static int levelKleur(int monsterLevel) {
        int d = monsterLevel - GsWereldbeeldUi.gevechtsLevel();
        double t = Math.min(10, Math.abs(d)) / 10.0;
        int r = 255, gr = 255;
        if (d > 0) {
            gr = (int) Math.round(255 * (1 - t));
        } else if (d < 0) {
            r = (int) Math.round(255 * (1 - t));
        }
        return 0xFF000000 | r << 16 | gr << 8;
    }

    // ---- what is under the mouse (the nearest creature in front of the first block that is drawn, else that block) -------------

    private record Onder(@Nullable Entity entity, @Nullable BlockState blok, @Nullable net.minecraft.core.BlockPos pos) {
    }

    private static Onder onder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !GsCamera.actief()) {
            return new Onder(null, null, null);
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        double bereik = 90;
        Vec3 van = s[0], naar = van.add(s[1].scale(bereik));
        BlockHitResult blok = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level, new ClipContext(van, naar, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player),
                mc.player.blockPosition());   // (golf 4 samenvoeg: also under a ceiling)
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? bereik : blok.getLocation().distanceTo(van);
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(bereik, blokAfstand + 2)))).inflate(1.5);
        Entity beste = null;
        double besteAfstand = Double.MAX_VALUE;
        for (Entity e : level.getEntities((Entity) null, zoek, e -> !(e instanceof Player) && !e.isRemoved() && !GsDaken.entityVerborgen(e))) {
            AABB doos = e.getBoundingBox().inflate(0.15);
            if (doos.contains(van)) {
                continue;
            }
            Optional<Vec3> raak = doos.clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.6 && a < besteAfstand) {
                    beste = e;
                    besteAfstand = a;
                }
            }
        }
        BlockState st = blok.getType() == HitResult.Type.BLOCK ? level.getBlockState(blok.getBlockPos()) : null;
        return new Onder(beste, st, st == null ? null : blok.getBlockPos());
    }
}
