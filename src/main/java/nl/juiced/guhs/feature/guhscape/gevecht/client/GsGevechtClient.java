package nl.juiced.guhs.feature.guhscape.gevecht.client;

import java.util.ArrayList;
import java.util.List;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.BoggedRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.BoggedRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.client.GsContextMenu;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.GsPicker;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen;
import nl.juiced.guhs.feature.guhscape.client.ui.GsZijpaneelHaak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtPayloads;
import nl.juiced.guhs.feature.guhscape.gevecht.GsItemStats;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMagie;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVechter;
import nl.juiced.guhs.feature.guhscape.mob.GsRat;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape combat, client side: what the server last told ({@link GsGevechtPayloads.Staat}, {@link GsGevechtPayloads.Tik}), the
 * monster renderers, the name + level of a monster in the menu, "Werpen" when a spell is chosen, and the orbs next to the minimap
 * (special attack under the run orb; the prayer orb = quick prayers, with the flick help). The tabs: {@link GsGevechtTabs}.
 */
public final class GsGevechtClient {
    // ---- the state from the server --------------------------------------------------------------------------------------------
    static final List<ItemStack> UITRUSTING = new ArrayList<>();
    static int[] bonus = new int[GsItemStats.AANTAL];
    static int wapen, stijl, snelheid = 4, spec = 1000, punten = -1, cb = 3;
    static boolean terugslaan = true, specAan, boekS, boekH;
    static String specId = "", autocast = "";
    static long actief, snel;
    static int[] boost = new int[GsSkill.AANTAL];
    static int[] levels = new int[GsSkill.AANTAL];
    /** The last game tick and when it came (ms). */
    static long tikNu;
    static long tikTijd;
    /** When the player last clicked a prayer or the orb (ms; the flick help shows a while after). */
    static long laatsteGebedKlik;

    // ---- client-only choices --------------------------------------------------------------------------------------------------
    /** The spell chosen in the book (index in GsMagie.lijst()), -1 = none. */
    static int gekozenSpreuk = -1;
    static boolean snelKiezen, bonussenTonen;

    static {
        for (int i = 0; i < GsVak.AANTAL; i++) {
            UITRUSTING.add(ItemStack.EMPTY);
        }
        java.util.Arrays.fill(levels, 1);
        levels[GsSkill.LEVENSPUNTEN.ordinal()] = 10;
    }

    private GsGevechtClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(GsGevechtClient::renderers);
        GsGevechtPayloads.staatOntvanger = GsGevechtClient::staat;
        GsGevechtPayloads.tikOntvanger = t -> {
            tikNu = t.nu();
            tikTijd = System.currentTimeMillis();
            actief = t.actief();
            punten = t.punten();
        };
        GsGevechtPayloads.tabOntvanger = t -> {
            GsGevechtTabs.vraagTab = t.tab();
            bonussenTonen = t.extra() == 1;
            snelKiezen = t.extra() == 2;
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            gekozenSpreuk = -1;
            snelKiezen = false;
            actief = 0;
        });
    }

    private static void staat(GsGevechtPayloads.Staat s) {
        for (int i = 0; i < GsVak.AANTAL; i++) {
            UITRUSTING.set(i, i < s.uitrusting().size() ? s.uitrusting().get(i) : ItemStack.EMPTY);
        }
        bonus = s.bonus().length == GsItemStats.AANTAL ? s.bonus() : new int[GsItemStats.AANTAL];
        wapen = s.wapen();
        stijl = s.stijl();
        snelheid = s.snelheid();
        terugslaan = s.terugslaan();
        specAan = s.specAan();
        spec = s.spec();
        specId = s.specId();
        actief = s.actief();
        snel = s.snel();
        punten = s.punten();
        boost = s.boost();
        autocast = s.autocast();
        boekS = s.boekS();
        boekH = s.boekH();
        cb = s.gevechtsLevel();
        if (s.levels().length >= GsSkill.AANTAL) {
            levels = s.levels();
        }
    }

    static int level(GsSkill s) {
        return levels[s.ordinal()];
    }

    static void stuur(String soort, int a, int b) {
        if (Minecraft.getInstance().getConnection() != null) {
            ClientPacketDistributor.sendToServer(new GsGevechtPayloads.Invoer(soort, a, b));
        }
    }

    // ---- renderers --------------------------------------------------------------------------------------------------------------

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(GsGevechtFeature.RAT.get(), c -> new GeoEntityRenderer<GsRat, LivingEntityRenderState>(c,
                new DefaultedEntityGeoModel<>(Guhs.id("gs_rat"))).withScale(1.5f));
        e.registerEntityRenderer(GsGevechtFeature.REUZENSPIN.get(), SpiderRenderer::new);
        e.registerEntityRenderer(GsGevechtFeature.WOLF.get(), WolfRenderer::new);
        e.registerEntityRenderer(GsGevechtFeature.DISTELKOBOLD.get(), KoboldRenderer::new);
    }

    /** The Distelkobold: the bogged, at 70 %. */
    static final class KoboldRenderer extends BoggedRenderer {
        KoboldRenderer(EntityRendererProvider.Context c) {
            super(c);
            this.shadowRadius = 0.35f;
        }

        @Override
        protected void scale(BoggedRenderState state, PoseStack pose) {
            pose.scale(0.7f, 0.7f, 0.7f);
        }
    }

    // ---- the menu -------------------------------------------------------------------------------------------------------------

    /** "Kip (level-1)": the name yellow, the level coloured by the difference with your combat level (green lower, red higher). */
    public static Component naam(Entity e) {
        if (!(e instanceof GsVechter v)) {
            return e.getName();
        }
        MutableComponent c = Component.translatable(v.gsStats().naamSleutel()).withColor(0xFFFFFF00);
        int lv = v.gsStats().gevechtsLevel();
        return c.append(Component.translatable("gui.guhs.guhscape.level", lv).withColor(levelKleur(lv)));
    }

    /** OSRS-style level colours: from bright green (much lower) through yellow (equal) to red (much higher). */
    public static int levelKleur(int lv) {
        int d = lv - cb;
        if (d <= -10) {
            return 0xFF00FF00;
        }
        if (d < 0) {
            return 0xFF90FF30;
        }
        if (d == 0) {
            return 0xFFFFFF00;
        }
        if (d < 10) {
            return 0xFFFF9040;
        }
        return 0xFFFF3030;
    }

    /** A chosen spell: on every monster under the cursor "Werpen &lt;spreuk&gt; -&gt; &lt;monster&gt;" becomes the default line. */
    public static void regels(List<GsMenuRegel> uit, List<GsPicker.Doel> doelen) {
        if (gekozenSpreuk < 0) {
            return;
        }
        List<GsMagie.Spreuk> l = GsMagie.lijst();
        if (gekozenSpreuk >= l.size()) {
            gekozenSpreuk = -1;
            return;
        }
        GsMagie.Spreuk s = l.get(gekozenSpreuk);
        int i = 0;
        for (GsPicker.Doel d : doelen) {
            if (d.entity() instanceof GsVechter) {
                Entity e = d.entity();
                int index = gekozenSpreuk;
                Component actie = Component.translatable("gui.guhs.guhscape.gevecht.werpen", s.naam().copy().withColor(0xFF40FF40));
                uit.add(i++, new GsMenuRegel(actie, naam(e), () -> {
                    stuur("werp", e.getId(), index);
                    gekozenSpreuk = -1;
                }));
            }
        }
    }

    // ---- the orbs next to the minimap (GsMinimap hooks) -------------------------------------------------------------------------

    /** Relative to the minimap's x/y (the ui's orbs: hp {-21,8}, gebed {-28,36}, rennen {-21,64}). */
    static final int GEBED_X = -28, GEBED_Y = 36, SPEC_X = -20, SPEC_Y = 92;
    private static final Identifier ORB = Guhs.id("textures/gui/guhscape/orb.png"), ORB_LEEG = Guhs.id("textures/gui/guhscape/orb_leeg.png"),
            ORB_SPEC = Guhs.id("textures/gui/guhscape/gevecht/orb_spec.png"), ORB_SPEC_AAN = Guhs.id("textures/gui/guhscape/gevecht/orb_spec_aan.png"),
            SPEC_ICOON = Guhs.id("textures/gui/guhscape/gevecht/spec.png");

    static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0f, 0f, w, h, w, h);
    }

    static void blit(GuiGraphicsExtractor g, Identifier t, int x, int y, int u, int v, int w, int h, int tw, int th) {
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, u, v, w, h, tw, th);
    }

    public static boolean minimapRaakt(double mx, double my, int x0, int y0) {
        int ox = x0 + SPEC_X, oy = y0 + SPEC_Y;
        return GsZijpaneelHaak.binnen(mx, my, ox - 19, oy, 44, 24);
    }

    /** After the ui's orbs: the special attack orb, the quick prayer glow, the flick help. */
    public static void minimapOrbs(GuiGraphicsExtractor g, int x0, int y0, double mx, double my, List<Component> tip) {
        // the special attack orb
        int ox = x0 + SPEC_X, oy = y0 + SPEC_Y;
        int bx = ox - 19, by = oy + 7;
        g.fill(bx, by, bx + 21, by + 11, 0xE0241610);
        GsZijpaneelHaak.rand(g, bx, by, 21, 11, 0xFF5A4030);
        String w = Integer.toString(spec / 10);
        g.text(GsZijpaneelHaak.font(), w, bx + 10 - GsZijpaneelHaak.font().width(w) / 2, by + 2, specId.isEmpty() ? GsZijpaneelHaak.GRIJS
                : spec >= 750 ? GsZijpaneelHaak.GROEN : spec >= 350 ? GsZijpaneelHaak.GEEL : GsZijpaneelHaak.ROOD, true);
        blit(g, ORB_LEEG, ox + 4, oy + 4, 16, 16);
        int vol = (int) Math.round(16 * Math.max(0, Math.min(1, spec / 1000.0)));
        if (vol > 0) {
            blit(g, specAan ? ORB_SPEC_AAN : ORB_SPEC, ox + 4, oy + 4 + 16 - vol, 0, 16 - vol, 16, vol, 16, 16);
        }
        blit(g, ORB, ox, oy, 24, 24);
        g.pose().pushMatrix();
        g.pose().translate(ox + 8, oy + 8);
        g.pose().scale(0.5f, 0.5f);
        blit(g, SPEC_ICOON, 0, 0, 16, 16);
        g.pose().popMatrix();
        if (specAan) {
            GsZijpaneelHaak.rand(g, ox + 1, oy + 1, 22, 22, 0xFFFFE070);
        }
        if (GsZijpaneelHaak.binnen(mx, my, bx, oy, 44, 24)) {
            tip.add(Component.translatable("gui.guhs.guhscape.gevecht.spec"));
            tip.add(specId.isEmpty() ? Component.translatable("gui.guhs.guhscape.gevecht.spec_geen_wapen")
                    : Component.translatable("gui.guhs.guhscape.gevecht.spec_orb", spec / 10, Component.translatable("gui.guhs.guhscape.gevecht.spec." + specId)));
        }
        // the prayer orb: a glow while prayers are on, the flick help, the quick prayer tip
        int gx = x0 + GEBED_X, gy = y0 + GEBED_Y;
        if (actief != 0) {
            GsZijpaneelHaak.rand(g, gx + 1, gy + 1, 22, 22, 0xC0A0E0FF);
        }
        flickHulp(g, gx + 12, gy + 12);
        if (GsZijpaneelHaak.binnen(mx, my, gx - 19, gy, 44, 24)) {
            tip.add(Component.translatable(actief != 0 ? "gui.guhs.guhscape.gevecht.snel_uit" : "gui.guhs.guhscape.gevecht.snel_aan"));
        }
    }

    /**
     * The flick help (setting {@code hulp.gebedsflick}): a ring that shrinks onto the prayer orb during each game tick (it touches the
     * orb right when the next tick comes) and a short flash on the tick itself. Shown while a prayer is on, and a few seconds after a
     * prayer click.
     */
    static void flickHulp(GuiGraphicsExtractor g, int cx, int cy) {
        if (!GsInstellingen.aan("hulp.gebedsflick", true) || tikTijd == 0) {
            return;
        }
        long nu = System.currentTimeMillis();
        if (actief == 0 && nu - laatsteGebedKlik > 4000) {
            return;
        }
        double t = Math.min(1.0, (nu - tikTijd) / 600.0);
        int kleur = actief != 0 ? 0xA0B0FFB0 : 0x90FFFFFF;
        double r = 19 - 7 * t;
        for (int i = 0; i < 28; i++) {
            double a = i / 28.0 * Math.PI * 2;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x, y, x + 1, y + 1, kleur);
        }
        long sinds = nu - tikTijd;
        if (sinds < 140) {
            int alpha = (int) (0x70 * (1 - sinds / 140.0));
            g.fill(cx - 8, cy - 8, cx + 8, cy + 8, alpha << 24 | 0xFFFFFF);
        }
    }

    /** A click on the orbs; true = taken. */
    public static boolean minimapDruk(double mx, double my, int knop, int x0, int y0) {
        int ox = x0 + SPEC_X, oy = y0 + SPEC_Y;
        if (GsZijpaneelHaak.binnen(mx, my, ox - 19, oy, 44, 24)) {
            if (knop == 0) {
                stuur("spec", 0, 0);
                GsZijpaneelHaak.klikGeluid();
            }
            return true;
        }
        int gx = x0 + GEBED_X, gy = y0 + GEBED_Y;
        if (GsZijpaneelHaak.binnen(mx, my, gx - 19, gy, 44, 24)) {
            if (knop == 0) {
                stuur("snel", 0, 0);
                laatsteGebedKlik = System.currentTimeMillis();
            } else if (knop == 1) {
                List<GsMenuRegel> r = new ArrayList<>();
                r.add(new GsMenuRegel(Component.translatable(actief != 0 ? "gui.guhs.guhscape.gevecht.snel_uit" : "gui.guhs.guhscape.gevecht.snel_aan"), null,
                        () -> {
                            stuur("snel", 0, 0);
                            laatsteGebedKlik = System.currentTimeMillis();
                        }));
                r.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.gevecht.snel_kiezen"), null, () -> {
                    snelKiezen = true;
                    GsGevechtTabs.openTab(4);
                }));
                menu(r);
            }
            return true;
        }
        return false;
    }

    /** Opens kern's menu at the mouse (gui-scaled coordinates). */
    static void menu(List<GsMenuRegel> r) {
        Minecraft mc = Minecraft.getInstance();
        GsContextMenu.open((int) Math.round(mc.mouseHandler.getScaledXPos(mc.getWindow())), (int) Math.round(mc.mouseHandler.getScaledYPos(mc.getWindow())), r);
    }
}
