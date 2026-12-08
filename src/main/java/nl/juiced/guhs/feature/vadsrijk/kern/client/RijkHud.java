package nl.juiced.guhs.feature.vadsrijk.kern.client;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * The HUD inside the dimension (vanilla hearts, hunger, armour, air and the xp bar are hidden there):
 * <ul>
 *   <li>above the hotbar: the Vads bar (left) and the energy bar (right), the level + xp bar in the vanilla xp spot;</li>
 *   <li>right of the hotbar: 4 skill slots with the key, a cooldown sweep + seconds, the ult's charge; a 5th small slot for the
 *   Knuffelsprong (C);</li>
 *   <li>top: the big boss bar (name, phase); a big title card (Souls/Dungeons style) for bosses, areas, level-ups;</li>
 *   <li>left: the party; top right: a first-time hint card.</li>
 * </ul>
 * The values come from the server ({@link KernPayloads.Hud}, every 5 ticks).
 */
public final class RijkHud {
    private static final Set<Identifier> VERBORGEN = Set.of(VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL,
            VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.CONTEXTUAL_INFO_BAR,
            VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND, VanillaGuiLayers.VEHICLE_HEALTH);
    @Nullable
    private static KernPayloads.Hud hud;

    /** Your own (generic) level as the HUD knows it; 0 = not known yet. */
    static int level() {
        return hud == null ? 0 : hud.generiek();
    }

    private static long hudTijd;
    @Nullable
    private static KernPayloads.BaasBalk baas;
    private static float baasGetoond = -1;
    private static List<KernPayloads.Lid> party = List.of();
    private static long partyTijd;
    // the title card
    @Nullable
    private static Component titel, onder;
    private static int titelDuur, titelKleur, titelWacht;
    private static long titelStart = -1;
    /** (integration fix round 1) A card that arrived while another had just started (< 1 s): shown right after it. */
    @Nullable
    private static Object[] titelWachtrij;
    // the hint card
    @Nullable
    private static String tip;
    private static long tipStart;
    private static long klok;

    private RijkHud() {
    }

    static void init(IEventBus modBus) {
        KernPayloads.hudOntvanger = h -> {
            hud = h;
            hudTijd = klok;
        };
        KernPayloads.baasOntvanger = b -> {
            baas = b.entityId() < 0 ? null : b;
            if (!nl.juiced.guhs.feature.vadsrijk.geluid.client.GeluidSpeler.zet(baas == null ? -1 : b.entityId(), baas == null ? "" : b.muziek())) {   // T-GELUID: boss themes
                BaasMuziek.zet(baas == null ? "" : b.muziek());
            }
        };
        KernPayloads.partyOntvanger = p -> {
            party = p.leden();
            partyTijd = klok;
        };
        KernPayloads.tipOntvanger = t -> {
            tip = t.key();
            tipStart = klok;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
            }
        };
        modBus.addListener((RegisterGuiLayersEvent e) -> {
            e.registerAbove(VanillaGuiLayers.HOTBAR, Guhs.id("vr_hud"), RijkHud::teken);
            e.registerAboveAll(Guhs.id("vr_titel"), RijkHud::tekenTitel);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (RenderGuiLayerEvent.Pre e) -> {
            if (binnen() && (VERBORGEN.contains(e.getName()) || "appleskin".equals(e.getName().getNamespace()) || (SceneSpeler.actief() && !e.getName().equals(Guhs.id("vr_titel"))))) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            klok++;
            if (titelWacht > 0 && --titelWacht == 0) {
                titelStart = klok;
            }
            if (titelWachtrij != null && (titel == null || (titelStart >= 0 && klok - titelStart > titelDuur))) {
                Object[] q = titelWachtrij;
                titelWachtrij = null;
                zetTitel((Component) q[0], (Component) q[1], (Integer) q[2], (Integer) q[3]);
            }
            if (!binnen() && baas != null) {
                baas = null;
                BaasMuziek.zet("");
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            hud = null;
            baas = null;
            party = List.of();
            titel = null;
            titelWachtrij = null;
            tip = null;
        });
    }

    // ---- (fix round 2, g-ui) skill slots for the hover tooltip and the icons -------------------------------------------------

    private static final java.util.Map<String, Boolean> HEEFT_ICOON = new java.util.HashMap<>();

    /** (I-AUDIO) Does a boss bar show (a boss fight with its own music)? The town music keeps quiet then. */
    public static boolean baasActief() {
        return baas != null;
    }

    /** Are the HUD skill slots drawn right now (in the dimension, HUD on)? */
    public static boolean skillsZichtbaar() {
        return binnen() && hud != null && !Minecraft.getInstance().options.hideGui;
    }

    /** Slot {@code i} (0..3 = R/V/G/Z, 4 = the Knuffelsprong) on a gui of w x h: {x, y, size}. */
    public static int[] skillVak(int i, int w, int h) {
        int sx = w / 2 + 98, sy = h - 22;
        int[] r = i < 4 ? new int[] {sx + i * 23, sy, 20} : new int[] {sx + 4 * 23 + 1, sy + 4, 16};
        return PLAATSER == null ? r : PLAATSER.vak("skills", r, w, h);   // U-HUD: moved/scaled by the HUD editor
    }

    /** The skill id in HUD slot {@code i} (from its lang key), or null. */
    @Nullable
    public static String skillId(int i) {
        KernPayloads.Hud h = hud;
        if (h == null || i >= h.skills().size() || h.skills().get(i).isEmpty()) {
            return null;
        }
        String k = h.skills().get(i);
        return k.substring(k.lastIndexOf('.') + 1);
    }

    /** The icon of a skill (textures/gui/vadsrijk/skill/&lt;id&gt;.png, 32x32, made by tools/vadsrijk/maak_skill_iconen.py), or null. */
    @Nullable
    public static Identifier skillIcoon(@Nullable String skillId) {
        if (skillId == null || skillId.isEmpty()) {
            return null;
        }
        Identifier id = Guhs.id("textures/gui/vadsrijk/skill/" + skillId + ".png");
        boolean er = HEEFT_ICOON.computeIfAbsent(skillId, x -> Minecraft.getInstance().getResourceManager().getResource(id).isPresent());
        return er ? id : null;
    }

    /** Draws a skill icon (32x32 source) at (x, y) in a z x z square. */
    public static void tekenIcoon(GuiGraphicsExtractor g, Identifier tex, int x, int y, int z) {
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, x, y, 0, 0, z, z, 32, 32, 32, 32);
    }

    /** (npc's quest tracker, top right) Where the top of the screen is free: below the boss bar while one shows, else 0. */
    public static int bovenVrij() {
        return baas != null ? 46 + BOVEN_EXTRA.getAsInt() : 0;   // (T-OPSLAG: + the boss cast bar)
    }

    // ---- T-OPSLAG: the HUD API for every slice (NOTITIES_T_OPSLAG.md) ------------------------------------------------------

    /** An extra HUD element; drawn in the dimension with the HUD on, after kern's own parts, by {@link #voegToe} order. */
    public interface Element {
        void teken(GuiGraphicsExtractor g, Font f, int w, int h, float pt);
    }

    private record Extra(String id, int volgorde, Element element) {
    }

    private static final List<Extra> EXTRA = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** Extra pixels taken below the boss bar (T-OPSLAG's boss cast bar), so {@link #bovenVrij} moves the quest tracker down. */
    public static java.util.function.IntSupplier BOVEN_EXTRA = () -> 0;
    /** Z7-RAID: HUD parts hidden right now (the Wijstoren's silence hides some hints): "tip" or an {@link #voegToe} id. Add-only. */
    public static final List<java.util.function.Predicate<String>> STIL_VERBORGEN = new java.util.concurrent.CopyOnWriteArrayList<>();

    static boolean verborgen(String id) {
        for (java.util.function.Predicate<String> v : STIL_VERBORGEN) {
            if (v.test(id)) {
                return true;
            }
        }
        return false;
    }

    // ---- U-HUD: the HUD editor (feature/vadsrijk/hud, NOTITIES_U_HUD.md) -------------------------------------------------------

    /** U-HUD: moves/scales HUD parts (the player's own layout). Null = everything at its default spot. */
    public interface Plaatser {
        /** {@link #plek} goes through here: inside a part that is already moved, the default; else the moved spot. */
        int[] plek(String id, int[] standaard, int w, int h);

        /** Before drawing kern's part {@code id}: pushes its move/scale on the pose. Always pair with {@link #eind}. */
        void begin(GuiGraphicsExtractor g, String id, int w, int h);

        void eind(GuiGraphicsExtractor g);

        /** Around each {@link #voegToe} element: a {@link #plek} call inside it moves the element along. */
        void extraBegin(GuiGraphicsExtractor g, String extraId, int w, int h);

        void extraEind(GuiGraphicsExtractor g);

        /** A square {x, y, size} inside part {@code id} on screen (hover tests). */
        int[] vak(String id, int[] xyz, int w, int h);
    }

    public static volatile Plaatser PLAATSER = null;
    /** U-HUD: true = the party is drawn by the party frames (feature/vadsrijk/hud), so kern's simple list stays away. */
    public static java.util.function.BooleanSupplier EIGEN_PARTY = () -> false;

    private static void deel(GuiGraphicsExtractor g, String id, int w, int h) {
        if (PLAATSER != null) {
            PLAATSER.begin(g, id, w, h);
        }
    }

    private static void deelUit(GuiGraphicsExtractor g) {
        if (PLAATSER != null) {
            PLAATSER.eind(g);
        }
    }

    /**
     * Adds (or replaces, same id) a HUD element. volgorde: lower draws first (T-OPSLAG uses 100-130; leave room).
     * Example (t-items, the drankjesriem): {@code RijkHud.voegToe("drankjesriem", 200, (g, f, w, h, pt) -> { int[] p =
     * RijkHud.plek("drankjesriem", w, h); ... });}
     */
    public static synchronized void voegToe(String id, int volgorde, Element e) {
        List<Extra> l = new java.util.ArrayList<>(EXTRA);
        l.removeIf(x -> x.id().equals(id));
        l.add(new Extra(id, volgorde, e));
        l.sort(java.util.Comparator.comparingInt(Extra::volgorde));
        EXTRA.clear();
        EXTRA.addAll(l);
    }

    /**
     * Reserved HUD spots on a gui of w x h (all GUI scales; nothing of kern's is there):
     * <ul>
     *   <li>"drankjesriem": {x, y, vak, stap}: 3 slots of vak x vak, the first at (x, y), the next at x + stap (above the skills);</li>
     *   <li>"buffs": {xLinks, y, xRechts, vak}: buffs from xLinks to the right, debuffs from xRechts to the left (above the bars);</li>
     *   <li>"doelframe": {x, y, breed, hoog} (top centre, below the boss bar);</li>
     *   <li>"gietbalk": {x, y, breed, hoog} (your own cast bar, centre, above the buff row);</li>
     *   <li>"baasgiet": {x, y, breed, hoog} (the boss's cast bar, under the boss bar).</li>
     * </ul>
     */
    public static int[] plek(String id, int w, int h) {
        int[] d = standaardPlek(id, w, h);
        return PLAATSER == null ? d : PLAATSER.plek(id, d, w, h);   // U-HUD: the HUD editor's layout
    }

    /** U-HUD: the default spot of {@link #plek} (without the player's own layout). */
    public static int[] standaardPlek(String id, int w, int h) {
        int c = w / 2;
        return switch (id) {
            case "drankjesriem" -> new int[] {c + 98, h - 42, 16, 19};
            case "buffs" -> new int[] {c - 91, h - 56, c + 91, 12};
            case "doelframe" -> new int[] {c - 75, 4 + bovenVrij(), 150, 28};
            case "gietbalk" -> new int[] {c - 60, h - 72, 120, 9};
            case "baasgiet" -> new int[] {c - 80, 45, 160, 9};
            case "party" -> new int[] {4, h / 2 - 62, 114, 124};   // U-HUD: party frames {x, y, breed, hoog}
            case "z6raid" -> new int[] {w - 118 - 4, 58, 118, 150};   // V-INT: u-z6raid's raid frames {x, y, breed, hoog} (right edge)
            case "z7raid" -> new int[] {w - 118 - 4, 58, 118, 150};   // Z7-RAID: De Wijstoren's raid frames (same spot: never both at once)
            case "z8raid", "zone10raid", "zone11raid" -> new int[] {w - 118 - 4, 58, 118, 150};   // z8: De Rijdende Burcht's raid frames (its client registers the part in the HUD editor); z10: De Grote Pers, the same spot
            default -> new int[] {0, 0, 0, 0};
        };
    }

    static boolean binnen() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && Vadsrijk.in(mc.player) && hud != null && hud.binnen();
    }

    static void titel(Component t, Component o, int ticks, int kleur) {
        // two cards in the same second (a level-up and the boss's "Opgevrolijkt!"): the second one waits for the first
        if (titel != null && titelStart >= 0 && klok - titelStart < 20 && titelWacht == 0) {
            titelWachtrij = new Object[]{t, o, ticks, kleur};
            return;
        }
        zetTitel(t, o, ticks, kleur);
    }

    private static void zetTitel(Component t, Component o, int ticks, int kleur) {
        titel = t;
        onder = o;
        titelDuur = ticks;
        titelKleur = kleur;
        titelWacht = 0;
        titelStart = klok;
    }

    /** A title card that starts {@code wacht} ticks from now (scenes). */
    static void titelLater(Component t, Component o, int ticks, int kleur, int wacht) {
        zetTitel(t, o, ticks, kleur);
        if (wacht > 0) {
            titelWacht = wacht;
            titelStart = -1;
        }
    }

    // ---- the HUD --------------------------------------------------------------------------------------------------------

    private static void teken(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        KernPayloads.Hud h = hud;
        if (!binnen() || h == null || mc.options.hideGui) {
            return;
        }
        Font f = mc.font;
        int w = g.guiWidth(), hh = g.guiHeight(), c = w / 2;
        // Vads and energy above the hotbar
        deel(g, "balken", w, hh);   // (U-HUD: every part below can be moved/scaled in the HUD editor)
        balk(g, f, c - 91, hh - 41, 88, 8, h.vads() / Math.max(1, h.maxVads()), 0xFFE0457A, 0xFFFF8FB8,
                Component.literal((int) Math.ceil(h.vads()) + " / " + (int) h.maxVads()));
        balk(g, f, c + 3, hh - 41, 88, 8, h.energie() / Math.max(1, h.maxEnergie()), 0xFF3C7DE0, 0xFF8CC4FF,
                Component.literal((int) h.energie() + " / " + (int) h.maxEnergie()));
        deelUit(g);
        // xp in the vanilla spot
        deel(g, "xp", w, hh);
        int xpY = hh - 29;
        g.fill(c - 91, xpY, c + 91, xpY + 3, 0xC0202020);
        float xp = h.gXpNodig() <= 0 ? 1 : (float) h.gXpIn() / h.gXpNodig();   // (g-klassen: gold = generic, pink line = class)
        g.fill(c - 91, xpY, c - 91 + (int) (182 * Mth.clamp(xp, 0, 1)), xpY + 2, 0xFFFFD24A);
        float kxp = h.xpNodig() <= 0 ? 1 : (float) h.xpIn() / h.xpNodig();
        g.fill(c - 91, xpY + 2, c - 91 + (int) (182 * Mth.clamp(kxp, 0, 1)), xpY + 3, h.grijs() ? 0xFF8A7A84 : 0xFFFF7AC8);
        deelUit(g);
        // skills right of the hotbar
        deel(g, "skills", w, hh);
        int sx = c + 98, sy = hh - 22;
        for (int i = 0; i < 4; i++) {
            slot(g, f, sx + i * 23, sy, i, h);
        }
        if (h.cd().length > 4) {
            sprong(g, f, sx + 4 * 23 + 1, sy + 4, h);
        }
        deelUit(g);
        deel(g, "info", w, hh);
        // small info: duizelig, opgevrolijkt, munten (left of the hotbar)
        int ly = hh - 22;
        // g-klassen: two levels. "Generiek nv X" (Vads, Verdediging, areas, quests) and "<class/title> nv Y" (the weapon in
        // your hand); without a class weapon the class line is grey (the last active class).
        String gen = Component.translatable("vadsrijk.kern.hud.generiek", h.generiek()).getString();
        g.text(f, gen, c - 98 - f.width(gen), ly - 22, 0xFFFFE27A, true);
        String titel = Component.translatable("vadsrijk.kern.hud.klasse", Component.translatable(h.klasse()), h.level()).getString();
        g.text(f, titel, c - 98 - f.width(titel), ly - 11, h.grijs() ? 0xFF8A7A84 : 0xFFFFC2E8, true);
        String munten = Spelers.munten(h.munten());
        g.text(f, munten, c - 98 - f.width(munten), ly + 2, 0xFFFFD86B, true);
        String opg = Component.translatable("vadsrijk.kern.hud.opgevrolijkt", h.opgevrolijkt()).getString();
        g.text(f, opg, c - 98 - f.width(opg), ly + 12, 0xFFFF9AD5, true);
        deelUit(g);
        if (h.duizelig() > 0) {
            String d = Component.translatable("vadsrijk.kern.hud.duizelig", (h.duizelig() + 19) / 20).getString();
            g.text(f, d, c - f.width(d) / 2, hh - 52, 0xFFB98CFF, true);
        }
        if (h.bevroren() > 0) {   // (integration: zone-2 status Bevroren gets a HUD line)
            String b = Component.translatable("vadsrijk.kern.hud.bevroren", (h.bevroren() + 19) / 20).getString();
            g.text(f, b, c - f.width(b) / 2, hh - (h.duizelig() > 0 ? 62 : 52), 0xFF9EE3FF, true);
        }
        deel(g, "baasbalk", w, hh);
        bossBalk(g, f, w, dt.getGameTimeDeltaPartialTick(false));
        deelUit(g);
        if (!EIGEN_PARTY.getAsBoolean()) {   // (U-HUD: the party frames draw the party)
            party(g, f, hh);
        }
        if (!verborgen("tip")) {   // (Z7-RAID: hidden in the Wijstoren's silence)
            deel(g, "tip", w, hh);
            tip(g, f, w);
            deelUit(g);
        }
        for (Extra x : EXTRA) {   // (T-OPSLAG: the HUD API)
            if (verborgen(x.id())) {
                continue;
            }
            Plaatser pl = PLAATSER;   // (U-HUD: a plek() call inside the element moves it along)
            if (pl != null) {
                pl.extraBegin(g, x.id(), w, hh);
            }
            try {
                x.element().teken(g, f, w, hh, dt.getGameTimeDeltaPartialTick(false));
            } finally {
                if (pl != null) {
                    pl.extraEind(g);
                }
            }
        }
    }

    private static void balk(GuiGraphicsExtractor g, Font f, int x, int y, int bw, int bh, float frac, int kleur, int licht, Component tekst) {
        g.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, 0xFF1A1018);
        g.fill(x, y, x + bw, y + bh, 0xFF3A2A33);
        int v = (int) (bw * Mth.clamp(frac, 0, 1));
        g.fill(x, y, x + v, y + bh, kleur);
        g.fill(x, y, x + v, y + 2, licht);
        String s = tekst.getString();
        g.pose().pushMatrix();
        g.pose().translate(x + bw / 2f, y + 1);
        g.pose().scale(0.75f, 0.75f);
        g.text(f, s, -f.width(s) / 2, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
    }

    private static void slot(GuiGraphicsExtractor g, Font f, int x, int y, int i, KernPayloads.Hud h) {
        boolean ult = i == 3;
        int rand = ult ? (h.ult() >= 100 && h.cd()[i] <= 0 ? 0xFFFFD24A : 0xFF8A5A2A) : 0xFF6A3A5A;
        g.fill(x - 1, y - 1, x + 21, y + 21, rand);
        g.fill(x, y, x + 20, y + 20, 0xE0281A24);
        Identifier icoon = skillIcoon(skillId(i));
        if (icoon != null) {
            tekenIcoon(g, icoon, x + 1, y + 1, 18);
        } else {
            String naam = i < h.skills().size() ? Component.translatable(h.skills().get(i)).getString() : "";
            String letters = naam.isEmpty() ? "?" : naam.substring(0, Math.min(2, naam.length()));
            g.text(f, letters, x + 10 - f.width(letters) / 2, y + 6, 0xFFFFC2E8, true);
        }
        int cd = h.cd()[i], max = Math.max(1, h.cdMax()[i]);
        if (ult && h.ult() < 100) {
            int vol = (int) (20 * h.ult() / 100f);
            g.fill(x, y + 20 - vol, x + 20, y + 20, 0x60FFD24A);
            String p = (int) h.ult() + "%";
            g.pose().pushMatrix();
            g.pose().translate(x + 10, y + 14);
            g.pose().scale(0.6f, 0.6f);
            g.text(f, p, -f.width(p) / 2, 0, 0xFFFFE27A, true);
            g.pose().popMatrix();
        }
        if (cd > 0) {
            int hoog = (int) Math.ceil(20f * cd / max);
            g.fill(x, y + 20 - hoog, x + 20, y + 20, 0xB0000000);
            String s = String.valueOf((cd + 19) / 20);
            g.text(f, s, x + 10 - f.width(s) / 2, y + 6, 0xFFFFFFFF, true);
        }
        KeyMapping k = KernClient.SKILLS[i];
        String toets = k.getTranslatedKeyMessage().getString();
        if (toets.length() > 3) {
            toets = toets.substring(0, 3);
        }
        g.pose().pushMatrix();
        g.pose().translate(x + 1, y + 1);
        g.pose().scale(0.6f, 0.6f);
        g.text(f, toets, 0, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
    }

    /** The 5th, smaller slot: the Knuffelsprong (every class), with its key and cooldown. */
    private static void sprong(GuiGraphicsExtractor g, Font f, int x, int y, KernPayloads.Hud h) {
        int z = 16;
        int cd = h.cd()[4], max = Math.max(1, h.cdMax()[4]);
        int lad = h.cd().length > 5 ? h.cd()[5] : (cd > 0 ? 0 : 1), ladMax = h.cdMax().length > 5 ? Math.max(1, h.cdMax()[5]) : 1;   // round 3: charges
        boolean leeg = lad <= 0;
        g.fill(x - 1, y - 1, x + z + 1, y + z + 1, leeg ? 0xFF4A3A4A : 0xFF8FD4FF);
        g.fill(x, y, x + z, y + z, 0xE0281A24);
        Identifier icoon = skillIcoon(skillId(4));
        if (icoon != null) {
            tekenIcoon(g, icoon, x, y, z);
        } else {
            sprongTekening(g, x, y);
        }
        if (cd > 0) {
            int hoog = (int) Math.ceil(z * (float) cd / max);
            g.fill(x, y + z - hoog, x + z, y + z, leeg ? 0xB0000000 : 0x60000000);   // (a charge left: only a light shade)
            if (leeg) {
                String s = String.valueOf((cd + 19) / 20);
                g.text(f, s, x + z / 2 - f.width(s) / 2, y + 4, 0xFFFFFFFF, true);
            }
        }
        if (ladMax > 1) {   // round 3 (continent): one pip per charge under the slot, filled = ready
            for (int i = 0; i < ladMax; i++) {
                int px = x + z / 2 - ladMax * 3 + i * 6 + 1;
                g.fill(px, y + z + 2, px + 4, y + z + 5, 0xFF1A1018);
                g.fill(px + 1, y + z + 3, px + 3, y + z + 4, i < lad ? 0xFF8FD4FF : 0xFF5A4A5A);
            }
        }
        String toets = KernClient.SKILLS[4].getTranslatedKeyMessage().getString();
        if (toets.length() > 3) {
            toets = toets.substring(0, 3);
        }
        g.pose().pushMatrix();
        g.pose().translate(x + 1, y + 1);
        g.pose().scale(0.6f, 0.6f);
        g.text(f, toets, 0, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
    }

    /** The old hand-drawn leap (fallback when the icon texture is missing). */
    private static void sprongTekening(GuiGraphicsExtractor g, int x, int y) {
        int[][] boog = {{2, 12}, {3, 10}, {4, 8}, {5, 7}, {6, 6}, {7, 5}, {8, 5}, {9, 5}, {10, 6}, {11, 7}, {12, 8}, {13, 10}};
        for (int[] b : boog) {
            g.fill(x + b[0], y + b[1], x + b[0] + 1, y + b[1] + 1, 0xFFFFC2E8);
        }
        g.fill(x + 7, y + 2, x + 8, y + 3, 0xFFFF6AA8);
        g.fill(x + 9, y + 2, x + 10, y + 3, 0xFFFF6AA8);
        g.fill(x + 7, y + 3, x + 10, y + 4, 0xFFFF6AA8);
        g.fill(x + 8, y + 4, x + 9, y + 5, 0xFFFF6AA8);
    }

    private static void bossBalk(GuiGraphicsExtractor g, Font f, int w, float pt) {
        KernPayloads.BaasBalk b = baas;
        if (b == null) {
            baasGetoond = -1;
            return;
        }
        float frac = b.vads() / Math.max(1, b.max());
        baasGetoond = baasGetoond < 0 ? frac : Mth.lerp(0.08f, baasGetoond, frac);
        int bw = Math.min(300, w - 40), x = w / 2 - bw / 2, y = 22;
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, 6);
        g.pose().scale(1.25f, 1.25f);
        Component naam = b.naam();
        g.text(f, naam, -f.width(naam) / 2, 0, 0xFFFF6A6A, true);
        g.pose().popMatrix();
        g.fill(x - 2, y - 2, x + bw + 2, y + 9, 0xFF120A0E);
        g.fill(x, y, x + bw, y + 7, 0xFF3A1A22);
        g.fill(x, y, x + (int) (bw * baasGetoond), y + 7, 0xFFFFE0A0);
        g.fill(x, y, x + (int) (bw * frac), y + 7, 0xFFC23A3A);
        g.fill(x, y, x + (int) (bw * frac), y + 2, 0xFFFF7A7A);
        for (float t : new float[] {0.5f, 0.2f}) {
            g.fill(x + (int) (bw * t), y - 1, x + (int) (bw * t) + 1, y + 8, 0xFFFFFFFF);
        }
        String fase = Component.translatable("vadsrijk.kern.hud.fase", b.fase()).getString();
        g.text(f, fase, x + bw - f.width(fase), y + 11, 0xFFFFC2C2, true);
        String getal = (int) b.vads() + " / " + (int) b.max();
        g.text(f, getal, x, y + 11, 0xFFDDDDDD, true);
    }

    private static void party(GuiGraphicsExtractor g, Font f, int hh) {
        if (party.isEmpty() || klok - partyTijd > 60) {
            return;
        }
        int y = hh / 2 - party.size() * 14 / 2;
        for (KernPayloads.Lid l : party) {
            String n = (l.leider() ? "★ " : "") + l.naam() + " Nv" + l.level();
            g.text(f, n, 6, y, 0xFFFFFFFF, true);
            g.fill(6, y + 9, 86, y + 12, 0xFF3A2A33);
            g.fill(6, y + 9, 6 + (int) (80 * Mth.clamp(l.vads() / Math.max(1, l.max()), 0, 1)), y + 12, 0xFFE0457A);
            y += 16;
        }
    }

    private static void tip(GuiGraphicsExtractor g, Font f, int w) {
        if (tip == null) {
            return;
        }
        // fix round 1: top left (the quest tracker owns the top right), below the boss bar when one shows; longer hints stay longer
        int bw = 190, x = 8, y = 8 + bovenVrij();
        String titelKey = tip + ".titel";
        List<FormattedCharSequence> regels = f.split(Component.translatable(tip), bw - 12);
        int duur = 200 + 30 * Math.max(0, regels.size() - 3);
        if (klok - tipStart > duur) {
            return;
        }
        int hoog = 20 + regels.size() * 10;
        float in = Mth.clamp((klok - tipStart) / 6f, 0, 1) * Mth.clamp((duur - (klok - tipStart)) / 10f, 0, 1);
        int a = (int) (in * 235) << 24;
        g.fill(x, y, x + bw, y + hoog, a | 0x2A1424);
        g.fill(x, y, x + 2, y + hoog, a | 0xFF7AC8);
        if (in > 0.1f) {
            g.text(f, net.minecraft.client.resources.language.I18n.exists(titelKey) ? Component.translatable(titelKey) : Component.literal("Tip"), x + 7, y + 5,
                    0xFFFF9AD5, true);
            int ry = y + 17;
            for (FormattedCharSequence r : regels) {
                g.text(f, r, x + 7, ry, 0xFFEFE6EC, true);
                ry += 10;
            }
            // a thin bar that runs out: how long the hint stays
            int rest = (int) ((bw - 4) * Mth.clamp(1 - (klok - tipStart) / (float) duur, 0, 1));
            g.fill(x + 2, y + hoog - 2, x + 2 + rest, y + hoog - 1, a | 0xFF9AD5);
        }
    }

    // ---- title cards and the scene bars -----------------------------------------------------------------------------------

    private static void tekenTitel(GuiGraphicsExtractor g, DeltaTracker dt) {
        float pt = dt.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), hh = g.guiHeight();
        float b = SceneSpeler.balk(pt);
        if (b > 0) {
            int bar = (int) (hh * 0.12f * b);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, hh - bar, w, hh, 0xFF000000);
        }
        float zw = SceneSpeler.zwart(pt);   // W-SPEL: black while the world of a cutscene shot loads (and a short fade after)
        if (zw > 0) {
            g.fill(0, 0, w, hh, (int) (zw * 255) << 24);
            if (SceneSpeler.ladenTekst()) {
                g.centeredText(Minecraft.getInstance().font, Component.translatable("vadsrijk.kern.scene.laden"), w / 2, hh / 2 - 4, 0xFFE8D6DF);
            }
        }
        Component t = titel;
        if (t == null || titelStart < 0) {
            return;
        }
        float tijd = klok - titelStart + pt;
        if (tijd > titelDuur) {
            titel = null;
            return;
        }
        float in = Mth.clamp(tijd / 8f, 0, 1) * Mth.clamp((titelDuur - tijd) / 10f, 0, 1);
        if (in <= 0.02f) {
            return;
        }
        Font f = Minecraft.getInstance().font;
        int a = (int) (in * 255) << 24;
        int y = (int) (hh * 0.38f);
        // dark band, the accent line, the big title, the subtitle
        g.fillGradient(0, y - 22, w, y + 34, 0, 0);
        g.fill(0, y - 18, w, y + 30, (int) (in * 140) << 24);
        int lijn = (int) (Math.min(1, tijd / 12f) * w * 0.35f);
        g.fill(w / 2 - lijn, y + 17, w / 2 + lijn, y + 18, a | (titelKleur & 0xFFFFFF));
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, y - 10);
        float s = 2.4f + 0.15f * (1 - Math.min(1, tijd / 15f));
        g.pose().scale(s, s);
        g.text(f, t, -f.width(t) / 2, 0, a | 0xFFFFFF, true);
        g.pose().popMatrix();
        if (onder != null) {
            g.centeredText(f, onder, w / 2, y + 21, a | 0xE8D6DF);
        }
    }
}
