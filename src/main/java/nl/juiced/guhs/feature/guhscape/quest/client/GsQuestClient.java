package nl.juiced.guhs.feature.guhscape.quest.client;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiBrug;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.quest.GsQT;
import nl.juiced.guhs.feature.guhscape.quest.GsQuest;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestPayloads;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestPlekken;

/**
 * Client of the quests: what the server told (the list, the tracker, the conversation, the "voltooid" scroll), the menu lines for
 * the farm (one line in kern's GsInvoer.regels), the glowing marker over the tracker's target in the world (its own gui layer
 * below everything, plus a few glow particles), and the keys of the conversation box (space = continue, 1-5 = choose). The box,
 * tracker, minimap arrow and scroll are drawn by {@link GsQuestHud} inside the ui layer; tab 3 by {@link GsQuestTab}.
 */
public final class GsQuestClient {
    static final int CYAAN = 0xFF00FFFF, GEEL = 0xFFFFFF00;
    static final Identifier PIJL = Guhs.id("textures/gui/guhscape/quest/pijl.png");

    @Nullable
    static GsQuestPayloads.Staat staat;
    @Nullable
    static GsQuestPayloads.Gesprek gesprek;
    static long gesprekSinds;
    @Nullable
    static GsQuestPayloads.Voltooid voltooid;
    static long voltooidSinds;
    private static int jingle = -1;
    private static int teller;

    private GsQuestClient() {
    }

    public static void init(IEventBus modBus) {
        GsQuestPayloads.staatOntvanger = s -> staat = s;
        GsQuestPayloads.gesprekOntvanger = g -> {
            if (g.soort() == 2) {
                gesprek = null;
            } else {
                if (gesprek == null || g.soort() != gesprek.soort() || !g.tekst().equals(gesprek.tekst())) {
                    gesprekSinds = System.currentTimeMillis();
                }
                gesprek = g;
            }
        };
        GsQuestPayloads.voltooidOntvanger = v -> {
            voltooid = v;
            voltooidSinds = System.currentTimeMillis();
            jingle = 0;
        };
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(Guhs.id("gs_quest_markering"), GsQuestClient::markering));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((InputEvent.Key e) -> toets(e));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            staat = null;
            gesprek = null;
            voltooid = null;
        });
    }

    static void stuur(net.minecraft.network.protocol.common.custom.CustomPacketPayload p) {
        if (Minecraft.getInstance().getConnection() != null) {
            ClientPacketDistributor.sendToServer(p);
        }
    }

    static void antwoord(int keuze) {
        stuur(new GsQuestPayloads.Antwoord(keuze));
        if (keuze == -2) {
            gesprek = null;
        }
    }

    // =====================================================================================================================
    // ticks and keys
    // =====================================================================================================================

    private static boolean wasActief;

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        boolean actief = GsUiBrug.actief();
        if (actief && !wasActief) {
            stuur(new GsQuestPayloads.VraagStaat());
        }
        wasActief = actief;
        if (!actief || mc.level == null || mc.player == null) {
            return;
        }
        // the jingle of a finished quest: a little rising tune on the bell
        if (jingle >= 0) {
            float[] toon = {0.84f, 1.0f, 1.12f, 1.33f, 0f, 1.68f};
            int stap = jingle / 4;
            if (jingle % 4 == 0 && stap < toon.length && toon[stap] > 0) {
                mc.player.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.7f, toon[stap]);
            }
            jingle = stap >= toon.length ? -1 : jingle + 1;
        }
        if (voltooid != null && System.currentTimeMillis() - voltooidSinds > 12000) {
            voltooid = null;
        }
        // the glow over the target
        GsQuest.Doel d = doel();
        if (d != null && ++teller % 6 == 0 && GsCamera.actief()) {
            Vec3 p = doelPunt(d, mc.level);
            double a = teller * 0.21;
            mc.level.addParticle(ParticleTypes.END_ROD, p.x + Math.cos(a) * 0.45, p.y - 0.2, p.z + Math.sin(a) * 0.45, 0, 0.02, 0);
        }
    }

    private static void toets(InputEvent.Key e) {
        if (gesprek == null || e.getAction() != GLFW.GLFW_PRESS || !GsUiBrug.actief() || Minecraft.getInstance().screen != null) {
            return;
        }
        int k = e.getKey();
        if (gesprek.soort() == 0 && k == GLFW.GLFW_KEY_SPACE) {
            antwoord(-1);
        } else if (gesprek.soort() == 1 && k >= GLFW.GLFW_KEY_1 && k <= GLFW.GLFW_KEY_5 && k - GLFW.GLFW_KEY_1 < gesprek.keuzes().size()) {
            antwoord(k - GLFW.GLFW_KEY_1);
        } else if (k == GLFW.GLFW_KEY_ESCAPE) {
            antwoord(-2);
        }
    }

    // =====================================================================================================================
    // the target
    // =====================================================================================================================

    @Nullable
    static GsQuest.Doel doel() {
        GsQuestPayloads.Staat s = staat;
        return s == null || s.tracker() == null ? null : s.tracker().doel();
    }

    /** Where the marker floats: over the entity (when we see it) or the spot. */
    static Vec3 doelPunt(GsQuest.Doel d, ClientLevel level) {
        if (d.entity() >= 0) {
            Entity e = level.getEntity(d.entity());
            if (e != null) {
                return e.position().add(0, e.getBbHeight() + 0.55, 0);
            }
        }
        return d.pos().add(0, 0.5, 0);
    }

    /** The glowing arrow over the target, bobbing (its own layer below the interface). */
    private static void markering(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        GsQuest.Doel d = doel();
        if (d == null || !GsCamera.actief() || mc.level == null || mc.options.hideGui || mc.player == null) {
            return;
        }
        Vec3 p = doelPunt(d, mc.level);
        if (p.distanceToSqr(mc.player.position()) > 48 * 48) {
            return;
        }
        double t = System.currentTimeMillis() / 1000.0;
        double[] s = GsCamera.opScherm(p.add(0, 0.15 * Math.sin(t * 3.2), 0));
        if (s == null) {
            return;
        }
        int x = (int) Math.round(s[0]), y = (int) Math.round(s[1]);
        // a soft glow behind it
        int puls = (int) (40 + 30 * (0.5 + 0.5 * Math.sin(t * 4)));
        for (int r = 13; r >= 3; r -= 2) {
            int alfa = puls * (14 - r) / 14;
            g.fill(x - r, y - r - 10, x + r + 1, y + r - 9, (alfa << 24) | 0xFFE070);
        }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1.5f, 1.5f);
        g.blit(RenderPipelines.GUI_TEXTURED, PIJL, -8, -16, 0f, 0f, 16, 16, 16, 16);
        g.pose().popMatrix();
    }

    // =====================================================================================================================
    // the menu lines of the farm (kern's GsInvoer.regels)
    // =====================================================================================================================

    /** Adds the farm's lines for what is under this GUI point (the action first, examining last). */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !GsCamera.actief()) {
            return;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        double bereik = 90;
        Vec3 van = s[0], naar = van.add(s[1].scale(bereik));
        BlockHitResult blok = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level, van, naar);
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? bereik : blok.getLocation().distanceTo(van);
        // an animal of the farm (nearest along the ray, not behind a block)
        Entity dier = null;
        double best = Double.MAX_VALUE;
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(bereik, blokAfstand + 2)))).inflate(1.5);
        for (Entity e : level.getEntities((Entity) null, zoek, e -> (e instanceof Cow || e instanceof Sheep || modelKoe(e) || modelRam(e)) && nl.juiced.guhs.feature.guhscape.client.GsPicker.zichtbaar(e))) {
            Optional<Vec3> raak = e.getBoundingBox().inflate(0.1).clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.6 && a < best) {
                    best = a;
                    dier = e;
                }
            }
        }
        if (dier != null) {
            final Entity d = dier;
            Component naam = dier.getCustomName() != null ? dier.getCustomName().copy().withColor(GEEL)
                    : modelKoe(dier) || modelRam(dier) ? dier.getType().getDescription().copy().withColor(GEEL)
                    : Component.translatable(dier instanceof Cow ? "entity.minecraft.cow" : "entity.minecraft.sheep").withColor(GEEL);
            int id = d.getId();
            BlockPos pos = d.blockPosition();
            boolean koe = d instanceof Cow || modelKoe(d);
            uit.add(0, new GsMenuRegel(koe ? GsQT.T("menu.melken", "Melken") : GsQT.T("menu.scheren", "Scheren"), naam,
                    () -> klik(koe ? "q_melk" : "q_scheer", id, pos, gx, gy)));
            uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), naam, () -> klik("q_dier_onderzoek", id, pos, gx, gy)));
            return;
        }
        if (blok.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos b = blok.getBlockPos();
        if (GsQuestPlekken.isGraan(level, b)) {
            MutableComponent naam = GsQT.T("ding.graan", "Graan").withColor(CYAAN);
            uit.add(0, new GsMenuRegel(GsQT.T("menu.plukken", "Plukken"), naam, () -> klik("q_pluk", -1, b, gx, gy)));
            uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), naam, () -> klik("q_onderzoek", -1, b, gx, gy)));
            return;
        }
        GsQuestPlekken.Soort soort = GsQuestPlekken.soort(b);
        if (soort == null) {
            return;
        }
        MutableComponent naam = switch (soort) {
            case NEST -> GsQT.T("ding.nest", "Nest");
            case TRECHTER -> GsQT.T("ding.trechter", "Trechter");
            case HENDEL -> GsQT.T("ding.hendel", "Hendel");
            case MEELBAK -> GsQT.T("ding.meelbak", "Meelbak");
            case SPINNEWIEL -> GsQT.T("ding.spinnewiel", "Spinnewiel");
            case SPIJKER -> GsQT.T("ding.schaar", "Schapenschaar");
            case OEFENSCHIJF -> GsQT.T("ding.schijf", "Oefenschijf");
        };
        naam = naam.withColor(CYAAN);
        String actie = switch (soort) {
            case NEST -> "q_ei";
            case TRECHTER -> "q_trechter";
            case HENDEL -> "q_hendel";
            case MEELBAK -> "q_schep";
            case SPINNEWIEL -> "q_spin";
            case SPIJKER -> "q_schaar";
            case OEFENSCHIJF -> "q_schiet";
        };
        Component wat = switch (soort) {
            case NEST -> GsQT.T("menu.ei", "Ei rapen");
            case TRECHTER -> GsQT.T("menu.trechter", "Graan doen");
            case HENDEL -> GsQT.T("menu.hendel", "Overhalen");
            case MEELBAK -> GsQT.T("menu.schep", "Meel scheppen");
            case SPINNEWIEL -> GsQT.T("menu.spin", "Spinnen");
            case SPIJKER -> GsQT.T("menu.pak", "Pakken");
            case OEFENSCHIJF -> GsQT.T("menu.schiet", "Schieten");
        };
        Component n = naam;
        uit.add(0, new GsMenuRegel(wat, n, () -> klik(actie, -1, b, gx, gy)));
        uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), n,
                () -> klik(soort == GsQuestPlekken.Soort.NEST ? "q_nest_onderzoek" : "q_onderzoek", -1, b, gx, gy)));
    }

    private static void klik(String actie, int entity, BlockPos pos, double gx, double gy) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, entity, pos));
    }

    /** Golf 4 samenvoeg: the models' koe (not a calf) gives milk, the models' ram can be shorn (the farm animals of Oud-Guhland). */
    static boolean modelKoe(Entity e) {
        return e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m && "koe".equals(m.gsModel()) && !m.gsVariantKey().contains("kalf");
    }

    static boolean modelRam(Entity e) {
        return e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m && "ram".equals(m.gsModel());
    }
}
