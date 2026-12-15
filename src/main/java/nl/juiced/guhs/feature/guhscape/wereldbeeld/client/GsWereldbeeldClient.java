package nl.juiced.guhs.feature.guhscape.wereldbeeld.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.lwjgl.glfw.GLFW;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen;
import nl.juiced.guhs.feature.guhscape.gebied.GsZone;
import nl.juiced.guhs.feature.guhscape.gebied.client.GsZonenaam;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;

/**
 * Guhscape golf 3 (wereldbeeld), client: daken verbergen ({@link GsDaken}), the zone name + region title ({@link GsZonenaam}),
 * the tooltip ({@link GsTooltip}, drawn from kern's overlay) and the requirements API ({@link GsVereisten}, filled here for the
 * trees and the chickens). One line in FeaturesClient.
 * <p>Settings are read from {@link GsInstellingen} (agent instellingen): {@code daken.verbergen} (default on),
 * {@code daken.boomkruinen} (off), {@code tooltip.aan} (on), {@code zonenaam.aan} (on). For tests a client command overrides
 * them until the game closes: {@code /gsbeeld <sleutel> aan|uit|weg}, {@code /gsbeeld info}, and {@code /gsbeeld muis <x y z>|kip}
 * puts the mouse on a world point (AutoCheck: {@code clientcmd gsbeeld ...}).
 */
public final class GsWereldbeeldClient {
    private static final Map<String, Boolean> DEV = new ConcurrentHashMap<>();

    private GsWereldbeeldClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Guhs.id("gs_zonenaam"), GsZonenaam::teken));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            GsDaken.tick(instelling("daken.verbergen", true), instelling("daken.boomkruinen", false));
            GsZonenaam.tick();
        });
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(Commands.literal("gsbeeld")
                .then(Commands.literal("info").executes(c -> {
                    info();
                    return 1;
                }))
                .then(Commands.literal("titel").executes(c -> {
                    GsZonenaam.toonTitel();
                    return 1;
                }))
                .then(Commands.literal("muis").then(Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(Commands.argument("y", DoubleArgumentType.doubleArg()).then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                .executes(c -> muis(new Vec3(DoubleArgumentType.getDouble(c, "x"), DoubleArgumentType.getDouble(c, "y"),
                                        DoubleArgumentType.getDouble(c, "z")))))))
                        .then(Commands.literal("kip").executes(c -> {
                            Minecraft mc = Minecraft.getInstance();
                            if (mc.player == null || mc.level == null) {
                                return 0;
                            }
                            GsKip k = mc.level.getEntitiesOfClass(GsKip.class, mc.player.getBoundingBox().inflate(30), x -> !x.isRemoved()).stream()
                                    .min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(mc.player))).orElse(null);
                            return k == null ? 0 : muis(k.getBoundingBox().getCenter());
                        })))
                .then(Commands.argument("sleutel", StringArgumentType.word())
                        .then(Commands.argument("waarde", StringArgumentType.word()).executes(c -> {
                            String k = StringArgumentType.getString(c, "sleutel"), w = StringArgumentType.getString(c, "waarde");
                            if (w.equals("weg")) {
                                DEV.remove(k);
                            } else {
                                DEV.put(k, w.equals("aan") || w.equals("true") || w.equals("1"));
                            }
                            meld("gsbeeld: " + k + " = " + (DEV.containsKey(k) ? DEV.get(k) : "(instelling)"));
                            return 1;
                        })))));
        vereisten();
    }

    /** A setting (with the test override of /gsbeeld). */
    public static boolean instelling(String sleutel, boolean standaard) {
        Boolean d = DEV.get(sleutel);
        return d != null ? d : GsInstellingen.aan(sleutel, standaard);
    }

    /** The requirements and monsters this slice knows: the trees (Houthakken) and the chickens (combat level). */
    private static void vereisten() {
        for (GsBoom.Soort s : GsBoom.Soort.values()) {
            GsVereisten.blok(s.log, GsSkill.HOUTHAKKEN, s.level, "gui.guhs.guhscape.actie.hakken");
            GsVereisten.blok(s.blad, GsSkill.HOUTHAKKEN, s.level, "gui.guhs.guhscape.actie.hakken");
        }
        GsVereisten.monster(e -> e instanceof GsKip, e -> GsKip.LEVEL);
        GsVereistenG3.koppel();   // (golf 3 afronding: the other slices' requirements and monsters)
    }

    /** Test hook: put the mouse on the screen spot of this world point (so AutoCheck can hover a tree or a chicken). */
    private static int muis(Vec3 p) {
        Minecraft mc = Minecraft.getInstance();
        double[] s = GsCamera.opScherm(p);
        if (s == null) {
            meld("gsbeeld muis: achter de camera");
            return 0;
        }
        double k = mc.getWindow().getGuiScale(), x = s[0] * k, y = s[1] * k;
        long handle = mc.getWindow().handle();
        GLFW.glfwSetCursorPos(handle, x, y);
        try {
            var m = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            m.setAccessible(true);
            m.invoke(mc.mouseHandler, handle, x, y);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // (GLFW alone then)
        }
        return 1;
    }

    private static void info() {
        Minecraft mc = Minecraft.getInstance();
        int s = GsDaken.sig();
        GsZone g = GsZonenaam.gebied(), p = GsZonenaam.plek();
        meld("gsbeeld: sig " + s + (s == 0 ? " (niets verborgen)" : " snede y " + GsDaken.snede(s) + " daken " + ((s & 1) != 0) + " kruinen " + ((s & 2) != 0))
                + ", voet y " + (mc.player == null ? "-" : mc.player.getBlockY()) + ", gebied " + (g == null ? "-" : g.id()) + ", plek " + (p == null ? "-" : p.id()));
    }

    private static void meld(String s) {
        Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.literal(s));
    }
}
