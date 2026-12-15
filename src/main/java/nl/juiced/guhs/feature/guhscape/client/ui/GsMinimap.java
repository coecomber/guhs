package nl.juiced.guhs.feature.guhscape.client.ui;

import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * Guhscape ui (client): the minimap top right (top-down block colours, 2 logical pixels per block, turning with the camera like
 * in the genre; the Instellingen can keep it north-up) in a stone ring with guh ears, a compass, dots (yellow = creatures,
 * red = items on the ground, white = other players, pink = you), and the three orbs on its left: Levenspunten, Gebed, Rennen
 * (click = run on/off).
 */
final class GsMinimap {
    static final int W = 104, MID = 52, R_BLOKKEN = 20;
    private static final int TEX = 2 * R_BLOKKEN + 2;   // 42 texels, the player's block at 21
    private static final Identifier ID = Guhs.id("dynamic/gs_minimap");
    private static DynamicTexture tex;
    private static int teller;

    private static final int ORB_HP = 0, ORB_GEBED = 1, ORB_REN = 2;
    private static final int[][] ORB_POS = {{-21, 8}, {-28, 36}, {-21, 64}};

    private GsMinimap() {
    }

    static int x() {
        return GsUiTeken.lw() - W - 2;
    }

    static int y() {
        return 2;
    }

    static boolean raakt(double mx, double my) {
        int cx = x() + MID, cy = y() + MID;
        if (Math.hypot(mx - cx, my - cy) <= 50) {
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (GsUiTeken.binnen(mx, my, x() + ORB_POS[i][0] - 20, y() + ORB_POS[i][1], 44, 24)) {
                return true;
            }
        }
        return nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtClient.minimapRaakt(mx, my, x(), y());   // (gevecht: special attack orb)
    }

    // ---- the map texture ------------------------------------------------------------------------------------------------------

    static void tick() {
        if (++teller % 5 != 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel lv = mc.level;
        if (lv == null || mc.player == null) {
            return;
        }
        if (tex == null) {
            tex = new DynamicTexture(() -> "guhscape minimap", new NativeImage(TEX, TEX, true));
            mc.getTextureManager().register(ID, tex);
        }
        NativeImage img = tex.getPixels();
        if (img == null) {
            return;
        }
        int bx = mc.player.getBlockX(), bz = mc.player.getBlockZ();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] vorigeRij = new int[TEX];
        for (int i = 0; i < TEX; i++) {
            vorigeRij[i] = hoogte(lv, bx + i - R_BLOKKEN - 1, bz - R_BLOKKEN - 2);
        }
        for (int j = 0; j < TEX; j++) {
            for (int i = 0; i < TEX; i++) {
                int x = bx + i - R_BLOKKEN - 1, z = bz + j - R_BLOKKEN - 1;
                double d = Math.hypot(i + 0.5 - (TEX / 2.0), j + 0.5 - (TEX / 2.0));
                int h = hoogte(lv, x, z);
                int kleur = 0;
                if (d <= R_BLOKKEN + 0.5) {
                    kleur = 0xFF10100C;
                    if (h > lv.getMinY()) {
                        BlockState st = null;
                        MapColor mc2 = MapColor.NONE;
                        for (int y = h - 1; y >= Math.max(lv.getMinY(), h - 4) && mc2 == MapColor.NONE; y--) {
                            pos.set(x, y, z);
                            st = lv.getBlockState(pos);
                            mc2 = st.getMapColor(lv, pos);
                        }
                        if (mc2 != MapColor.NONE) {
                            MapColor.Brightness b = h > vorigeRij[i] ? MapColor.Brightness.HIGH
                                    : h < vorigeRij[i] ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                            if (mc2 == MapColor.WATER) {
                                b = MapColor.Brightness.NORMAL;
                            }
                            kleur = mc2.calculateARGBColor(b) | 0xFF000000;
                        }
                    }
                }
                vorigeRij[i] = h;
                img.setPixel(i, j, kleur);
            }
        }
        tex.upload();
    }

    private static int hoogte(ClientLevel lv, int x, int z) {
        return lv.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------

    private static float draai() {
        if (!nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen.aan("ui.minimap_draait", true)) {   // (golf 3: saved setting)
            return 0f;
        }
        return (float) Math.toRadians(180.0 - Minecraft.getInstance().gameRenderer.getMainCamera().yRot());
    }

    static void teken(GuiGraphicsExtractor g, double mx, double my, List<Component> tip) {
        Minecraft mc = Minecraft.getInstance();
        int x0 = x(), y0 = y(), cx = x0 + MID, cy = y0 + MID;
        float hoek = draai();
        // the map, turned around the player's block
        if (tex != null && mc.player != null) {
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate(hoek);
            GsUiTeken.blit(g, ID, -TEX - 1, -TEX - 1, 0, 0, TEX * 2, TEX * 2, TEX * 2, TEX * 2);
            // dots
            double px = mc.player.getBlockX() + 0.5, pz = mc.player.getBlockZ() + 0.5;
            if (mc.level != null) {
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e == mc.player) {
                        continue;
                    }
                    double dx = e.getX() - px, dz = e.getZ() - pz;
                    if (dx * dx + dz * dz > (R_BLOKKEN - 1) * (R_BLOKKEN - 1)) {
                        continue;
                    }
                    int kleur = e instanceof Player ? 0xFFFFFFFF : e instanceof ItemEntity ? 0xFFE83030 : e instanceof LivingEntity ? 0xFFFFE040 : 0;
                    if (kleur != 0) {
                        int ex = (int) Math.round(dx * 2), ez = (int) Math.round(dz * 2);
                        g.fill(ex - 1, ez - 1, ex + 1, ez + 1, kleur);
                    }
                }
            }
            g.pose().popMatrix();
        }
        // you: a pink dot in the middle
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        g.fill(cx, cy - 1, cx + 1, cy + 2, GsUiTeken.ROZE);
        g.fill(cx - 1, cy, cx + 2, cy + 1, GsUiTeken.ROZE);
        GsUiTeken.blit(g, GsUiTeken.MINIMAP_RAND, x0, y0, W, W);
        // the compass (turns with the map; north = the pink needle)
        int kx = x0 + 4, ky = y0 + 84;
        g.pose().pushMatrix();
        g.pose().translate(kx + 7.5f, ky + 7.5f);
        g.pose().rotate(hoek);
        GsUiTeken.blit(g, GsUiTeken.KOMPAS, -7, -7, 15, 15);
        g.pose().popMatrix();
        if (GsUiTeken.binnen(mx, my, kx, ky, 15, 15)) {
            tip.add(Component.translatable("guhscape.kompas"));
        }
        orbs(g, mx, my, tip);
        nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtClient.minimapOrbs(g, x(), y(), mx, my, tip);   // (gevecht: spec orb, quick prayers, flick help)
    }

    private static void orbs(GuiGraphicsExtractor g, double mx, double my, List<Component> tip) {
        int hpMax = GsUiStaat.level(GsSkill.LEVENSPUNTEN), gebMax = GsUiStaat.level(GsSkill.GEBED);
        int hp = GsUiStaat.hp < 0 ? hpMax : GsUiStaat.hp, geb = GsUiStaat.gebed < 0 ? gebMax : GsUiStaat.gebed;
        int ren = GsUiStaat.energie / 100;
        orb(g, ORB_HP, Integer.toString(hp), hp / (double) Math.max(1, hpMax), GsUiTeken.ORB_HP, GsSkill.LEVENSPUNTEN, mx, my, tip,
                Component.translatable("guhscape.orb.hp", hp, hpMax));
        orb(g, ORB_GEBED, Integer.toString(geb), geb / (double) Math.max(1, gebMax), GsUiTeken.ORB_GEBED, GsSkill.GEBED, mx, my, tip,
                Component.translatable("guhscape.orb.gebed", geb, gebMax));
        orb(g, ORB_REN, Integer.toString(ren), GsUiStaat.energie / 10000.0, GsUiStaat.rennen ? GsUiTeken.ORB_REN_AAN : GsUiTeken.ORB_REN,
                GsSkill.BEHENDIGHEID, mx, my, tip, Component.translatable(GsUiStaat.rennen ? "guhscape.orb.ren_aan" : "guhscape.orb.ren_uit", ren));
    }

    private static void orb(GuiGraphicsExtractor g, int i, String waarde, double deel, Identifier vul, GsSkill icoon, double mx, double my,
            List<Component> tip, Component uitleg) {
        int ox = x() + ORB_POS[i][0], oy = y() + ORB_POS[i][1];
        // the number box on the left
        int bx = ox - 19, by = oy + 7;
        g.fill(bx, by, bx + 21, by + 11, 0xE0241610);
        GsUiTeken.rand(g, bx, by, 21, 11, 0xFF5A4030);
        deel = Math.max(0, Math.min(1, deel));
        int kleur = deel > 0.75 ? GsUiTeken.GROEN : deel > 0.35 ? GsUiTeken.GEEL : GsUiTeken.ROOD;
        GsUiTeken.midden(g, waarde, bx + 10, by + 2, kleur);
        // the orb: empty, then the fill from the bottom up, the ring, the icon at half size
        GsUiTeken.blit(g, GsUiTeken.ORB_LEEG, ox + 4, oy + 4, 16, 16);
        int vol = (int) Math.round(16 * deel);
        if (vol > 0) {
            GsUiTeken.blit(g, vul, ox + 4, oy + 4 + 16 - vol, 0, 16 - vol, 16, vol, 16, 16);
        }
        GsUiTeken.blit(g, GsUiTeken.ORB, ox, oy, 24, 24);
        g.pose().pushMatrix();
        g.pose().translate(ox + 8, oy + 8);
        g.pose().scale(0.5f, 0.5f);
        GsUiTeken.blit(g, icoon.icoon(), 0, 0, 16, 16);
        g.pose().popMatrix();
        if (GsUiTeken.binnen(mx, my, bx, oy, 44, 24)) {
            tip.add(icoon == GsSkill.BEHENDIGHEID ? Component.translatable("guhscape.orb.ren") : icoon.naam());
            tip.add(uitleg);
        }
    }

    static void druk(double mx, double my, int knop) {
        if (nl.juiced.guhs.feature.guhscape.gevecht.client.GsGevechtClient.minimapDruk(mx, my, knop, x(), y())) {   // (gevecht: spec + quick prayers)
            return;
        }
        int ox = x() + ORB_POS[ORB_REN][0], oy = y() + ORB_POS[ORB_REN][1];
        if (knop == 0 && GsUiTeken.binnen(mx, my, ox - 19, oy, 44, 24)) {
            GsUiStaat.rennen = !GsUiStaat.rennen;
            GsUiClient.stuur(new GsUiPayloads.Rennen(GsUiStaat.rennen));
            GsUiClient.klikGeluid();
            return;
        }
        if (knop == 0 && GsUiTeken.binnen(mx, my, x() + 4, y() + 84, 15, 15)) {
            GsUiClient.kompasHaak.run();
        }
    }
}
