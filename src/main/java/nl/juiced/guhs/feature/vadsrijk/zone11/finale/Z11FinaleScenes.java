package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.rijdier.VahoegjeGroei;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 finale: its scenes (VERHAAL11 4.6, 4.7; SPELEN11 4.1). Every scene is a non-click camera ({@link RijkScenes}) with its lines in the
 * subtitle panel ({@code client.Z11FinaleHud}, also in chat), and things that happen on cue ({@link Loopt#stap}):
 * <ul>
 *   <li>in the copy: {@code binnenkomst} (the head comes over the rim), after the koek {@code hapje} (meld {@code zone11:wie_wil_er_nog} after
 *       it), {@code wie_wil_er_nog} (he breaks the koek, Vahoegje dives in, the Schaal fills, he shrinks), {@code het_oog} (the Oog blinks and
 *       turns pink: here the flags {@code keizer_verslagen} + {@code zone11_schaal_vol} go on), {@code klein_katje} ("...Dank je.", and off it
 *       runs with the koek);</li>
 *   <li>in the world, right after (hq18 open, or a minute after the finale if there is no hq18): {@code vahoegje_groot} (meld
 *       {@code zone11:vahoegje}) and at once {@code vleugels} (meld {@code zone11:vleugels}; the user's rule of ronde 13: a clear scene of its
 *       own that explains the wings: shared fastest on the ground, flying over zones 1-5 once those books are 100 %, over the continent once
 *       zones 6-11 are; Het Piep Paradijs does not count; with the Gids page Vleugels in view);</li>
 *   <li>riding (Vahoegje, or on foot) into Kamp Laatste Tree after that: meld {@code zone11:rit}, then {@code bloeiwegen} (Vahoegnir carries you west, the pink
 *       wave rolls over the world map; meld {@code zone11:bloeiwegen}), and you are set down at Onderdak;</li>
 *   <li>{@code zone11_aftiteling} (verhaal, after hq18): the credits, then {@code na_de_aftiteling} at the campfire of Knuffelkamp.</li>
 * </ul>
 * A scene of the world can be seen again ({@code zone11_finale:scene:<id>}, the Gids' Herinneringen); the copy's scenes come back with a replay.
 */
public final class Z11FinaleScenes {
    static final String T = Z11Finale.T + "scene.";
    /** Ticks per line in the subtitle panel. */
    public static final int REGEL = 76;
    /** Lines per scene (texts {@code vadsrijk.zone11finale.scene.<id>.<i>}, title {@code .titel} / {@code .onder}). */
    public static final Map<String, Integer> REGELS = Map.ofEntries(Map.entry("binnenkomst", 7), Map.entry("hapje", 7), Map.entry("wie_wil_er_nog", 8),
            Map.entry("het_oog", 4), Map.entry("klein_katje", 8), Map.entry("vahoegje_groot", 4), Map.entry("vleugels", 9), Map.entry("bloeiwegen", 6),
            Map.entry("aftiteling", 0), Map.entry("na_de_aftiteling", 5));
    /** The scenes that can be seen again in the world (the Gids). */
    public static final List<String> HERINNERBAAR = List.of("vahoegje_groot", "vleugels", "bloeiwegen", "aftiteling", "na_de_aftiteling");
    public static final int AFTITELING_TICKS = 20 * 75, VLEUGELPANEEL_TICKS = 20 * 16;
    /** How many lines the credits have ({@code vadsrijk.zone11finale.aftiteling.<i>}; tools/features/vadsrijk_zone11_finale.py AFTITELING). */
    public static final int AFTITELING_REGELS = 46;

    record Loopt(String id, long begin, int duur, int regels, IntConsumer stap, Runnable na) {
    }

    static final Map<UUID, Loopt> LOOPT = new HashMap<>();
    /** Figures this player's scenes placed (taken away with the copy / after the scene). */
    static final Map<UUID, List<UUID>> FIGUREN = new HashMap<>();
    /** After bloeiwegen: set down at Onderdak. Gametests read what was played. */
    public static final List<String> GESPEELD = new ArrayList<>();

    private Z11FinaleScenes() {
    }

    public static boolean bezig(ServerPlayer p) {
        return LOOPT.containsKey(p.getUUID());
    }

    public static int duur(String id) {
        return duur(id, 0);
    }

    static int duur(String id, int extra) {
        int n = REGELS.getOrDefault(id, 3) + extra;
        return switch (id) {
            case "aftiteling" -> AFTITELING_TICKS;
            case "vleugels" -> n * REGEL + VLEUGELPANEEL_TICKS + 30;
            default -> n * REGEL + 30;
        };
    }

    // ---- playing -----------------------------------------------------------------------------------------------------------------

    static void speel(ServerPlayer p, String id, @Nullable Z11Finale.Sessie s, Runnable na) {
        speel(p, id, s, t -> {
        }, na);
    }

    /** Plays scene id now (camera + lines), runs stap(t) every tick of it and na at its end. */
    static void speel(ServerPlayer p, String id, @Nullable Z11Finale.Sessie s, IntConsumer stap, Runnable na) {
        int extra = EXTRA.getOrDefault(p.getUUID(), 0);
        int duur = duur(id, extra);
        GESPEELD.add(id);
        Vec3[] k = camera(p, id, s);
        RijkScene.Builder b = RijkScene.maak("zone11finale:" + id, duur);
        for (int i = 0; i < k.length / 2; i++) {
            b.camera(i * duur / Math.max(1, k.length / 2 - 1), k[2 * i], k[2 * i + 1]);
        }
        b.titel(T + id + ".titel", T + id + ".onder", 12, 70, id.equals("het_oog") || id.startsWith("vleugels") || id.equals("bloeiwegen") ? 0xFF8AD0 : 0xC8B8D0);
        try {
            if (p.connection != null) {
                RijkScenes.speel(p, b.bouw());
            }
        } catch (RuntimeException e) {
            // (a test player)
        }
        CompoundTag t = new CompoundTag();
        t.putString("t", "regels");
        t.putString("id", id);
        t.putInt("n", REGELS.getOrDefault(id, 0) + extra);
        t.putInt("tik", REGEL);
        t.putInt("duur", duur);
        if (id.equals("vleugels")) {
            t.put("vleugels", vleugelStand(p));
            t.putInt("paneel", REGELS.get(id) * REGEL);
        }
        if (id.equals("bloeiwegen")) {
            t.putInt("kaart", 3 * REGEL);
        }
        if (id.equals("aftiteling")) {
            t.putBoolean("aftiteling", true);
            t.putBoolean("briefjes", briefjes(p));
        }
        Z11FinalePayloads.stuur(p, t);
        LOOPT.put(p.getUUID(), new Loopt(id, p.level().getGameTime(), duur, REGELS.getOrDefault(id, 0) + extra, stap, na));
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        long nu = sl.getGameTime();
        for (Map.Entry<UUID, Loopt> e : List.copyOf(LOOPT.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Loopt l = e.getValue();
            if (p == null) {
                LOOPT.remove(e.getKey());
                continue;
            }
            int t = (int) (nu - l.begin());
            if (t >= 20 && (t - 20) % REGEL == 0 && (t - 20) / REGEL < l.regels()) {
                p.sendSystemMessage(Component.translatable(T + l.id() + "." + (t - 20) / REGEL).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
            try {
                l.stap().accept(t);
            } catch (RuntimeException ex) {
                com.mojang.logging.LogUtils.getLogger().warn("zone11 finale scene {}: {}", l.id(), ex.toString());
            }
            if (t >= l.duur()) {
                LOOPT.remove(e.getKey());
                l.na().run();
            }
        }
        if (nu % 20 == 0) {
            for (ServerPlayer p : sl.players()) {
                naFinale(p, false);
                rit(p);
            }
        }
    }

    /** Dev/gametests: the running scene ends now. */
    public static void sla(ServerPlayer p) {
        Loopt l = LOOPT.remove(p.getUUID());
        if (l != null) {
            for (int t = 0; t <= l.duur(); t++) {
                l.stap().accept(t);
            }
            RijkScenes.vergeet(p);
            l.na().run();
        }
    }

    // ---- the camera -------------------------------------------------------------------------------------------------------------

    /** Keyframes (pos, look) pairs, spread evenly over the scene. */
    static Vec3[] camera(ServerPlayer p, String id, @Nullable Z11Finale.Sessie s) {
        if (s != null) {
            int n = s.slot;
            Vec3 kop = Z11FinaleKom.kop(n).add(0, 8, -4), oog = Z11FinaleKom.oog(n), m = Z11FinaleKom.lokaal(n, 0, 0, 0);
            return switch (id) {
                case "binnenkomst" -> new Vec3[] {Z11FinaleKom.balkon(n).add(0, 3, 0), kop, m.add(14, 30, -10), kop, m.add(-6, 10, 34), kop.add(0, 4, 0)};
                case "hapje" -> new Vec3[] {m.add(9, 4, 44), kop.add(0, -2, -8), m.add(-7, 5, 46), kop.add(0, -3, -8)};
                case "wie_wil_er_nog" -> new Vec3[] {m.add(0, 6, 40), kop, m.add(16, 26, 4), kop.add(0, -6, 0), m.add(0, 44, -40), m};
                case "het_oog" -> new Vec3[] {m.add(0, 3, 8), oog, m.add(4, 6, 2), oog};
                case "klein_katje" -> new Vec3[] {m.add(2.5, 1.8, 47), m.add(0, 0.6, 52), m.add(-2, 2.2, 47.5), m.add(0, 0.8, 52), m.add(0, 6, 40), m.add(0, 2, 60)};
                default -> new Vec3[] {p.getEyePosition().add(0, 2, -4), p.getEyePosition(), p.getEyePosition().add(4, 3, 0), p.getEyePosition()};
            };
        }
        Vec3 o = p.position();
        BlockPos schaal = Z11WereldPlekken.plek(Z11Ids.SCHAAL);
        Vec3 sc = schaal == null ? o.add(30, 0, -30) : Vec3.atCenterOf(schaal).add(0, 75, 0);
        boolean bijSchaal = schaal != null && o.distanceTo(Vec3.atCenterOf(schaal)) < 300;
        return switch (id) {
            case "vahoegje_groot" -> bijSchaal ? new Vec3[] {o.add(0, 6, 0), sc, o.lerp(sc, 0.4).add(0, 8, 0), sc}
                    : new Vec3[] {o.add(-5, 3, -5), o.add(0, 1, 0), o.add(5, 4, 5), o.add(0, 1, 0)};
            case "vleugels" -> new Vec3[] {o.add(-7, 4, -7), o.add(0, 1.5, 0), o.add(0, 10, -12), o.add(0, 1, 0), o.add(8, 5, 8), o.add(0, 1.5, 0)};
            case "bloeiwegen" -> {
                BlockPos g = Z11WereldPlekken.plek("zone11_grenspoort_buiten");
                Vec3 burcht = schaal == null ? o.add(0, 60, 0) : Vec3.atCenterOf(schaal).add(0, 190, 0);
                Vec3 poort = g == null ? o.add(-400, 80, 300) : Vec3.atCenterOf(g).add(0, 80, 0);
                Vec3 west = poort.add(-500, 40, 30);
                yield new Vec3[] {burcht, burcht.add(-300, -60, 300), burcht.lerp(poort, 0.5), poort, poort, west, west.add(-200, 0, 0), west.add(-700, -40, 0)};
            }
            case "na_de_aftiteling" -> {
                BlockPos vuur = WereldPlekken.plek("kampvuur_kamp");
                Vec3 v = vuur == null || o.distanceTo(Vec3.atCenterOf(vuur)) > 160 ? o : Vec3.atCenterOf(vuur);
                yield new Vec3[] {v.add(-6, 3, -6), v, v.add(-3, 2, 5), v.add(-3, 0.5, 3), v.add(4, 6, 6), v.add(0, 8, 0)};
            }
            default -> new Vec3[] {o.add(0, 30, 0), o.add(40, 0, 40), o.add(30, 40, 0), o.add(-40, 0, 40), o.add(0, 50, -30), o.add(0, 0, 40)};
        };
    }

    // ---- after the koek: the four scenes in the copy --------------------------------------------------------------------------------

    static void naGave(ServerPlayer p, Z11Finale.Sessie s, @Nullable Z11Figuur keizer, @Nullable UUID oogId) {
        if (!(p.level() instanceof ServerLevel sl)) {
            return;
        }
        if (keizer != null) {
            figuur(p, keizer);
        }
        Z11FinaleDing oog = oogId != null && sl.getEntity(oogId) instanceof Z11FinaleDing d ? d : null;
        Z11FinaleDing vloeistof = Z11FinaleDing.zet(sl, Z11FinaleDing.VLOEISTOF, 0, Z11FinaleKom.lokaal(s.slot, 0, 0.02, 0), 0);
        if (vloeistof != null) {
            vloeistof.eigenaar = p.getUUID();
            figuurDing(p, vloeistof);
        }
        if (oog != null) {
            figuurDing(p, oog);
        }
        Z11Figuur vahoegje = Z11Figuur.zet(sl, Z11Figuur.VAHOEGJE, Z11FinaleKom.lokaal(s.slot, 8, 0, 42), 150f, "idle");
        if (vahoegje != null) {
            vahoegje.eigenaar = p.getUUID();
            vahoegje.zetSchaal(0.55f);
            figuur(p, vahoegje);
        }
        speel(p, "hapje", s, t -> {
            if (keizer != null) {
                keizer.zetAnim(t < 3 * REGEL ? "hapje" : "warm");
                keizer.zetGloed(0);
            }
            if (t == 2 * REGEL) {   // one moment he glows warm, pink, from his belly
                Vfx.deeltjes(sl, Deeltje.GLOED, Z11FinaleKom.kop(s.slot).add(0, 4, 0), 50, 0xFF8AD0, 5, 0.05);
            }
            if (t == 5 * REGEL) {
                sl.playSound(null, BlockPos.containing(Z11FinaleKom.kop(s.slot)), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3f, 0.5f);
            }
        }, () -> {
            if (!s.opnieuw) {
                NpcApi.meld(p, Z11Ids.MELD, "wie_wil_er_nog");   // hq17 goal 4
            }
            wieWilErNog(p, s, keizer, vahoegje, vloeistof, oog);
        });
    }

    static void wieWilErNog(ServerPlayer p, Z11Finale.Sessie s, @Nullable Z11Figuur keizer, @Nullable Z11Figuur vahoegje, @Nullable Z11FinaleDing vloeistof,
            @Nullable Z11FinaleDing oog) {
        ServerLevel sl = (ServerLevel) p.level();
        int vul0 = 3 * REGEL, vul1 = 7 * REGEL;
        speel(p, "wie_wil_er_nog", s, t -> {
            if (keizer != null) {
                keizer.zetAnim(t < 2 * REGEL ? "breek" : "houd");
                float f = t < vul0 ? 1f : Math.max(0.05f, 1f - 0.95f * Math.min(1f, (t - vul0) / (float) (vul1 - vul0)));
                keizer.zetSchaal(f);
            }
            if (vahoegje != null && t == 3 * REGEL - 20) {   // Vahoegje jumps off the rim and snaps up the half
                vahoegje.zetAnim("sprong");
                vahoegje.vaart = 0.5;
                vahoegje.naar = Z11FinaleKom.lokaal(s.slot, 1, 0, 54);
            }
            if (vahoegje != null && t == 3 * REGEL + 15) {
                vahoegje.zetAnim("idle");
                Vfx.deeltjes(sl, Deeltje.HART, vahoegje.position().add(0, 2, 0), 16, 0xFF8AD0, 1.5, 0.05);
                sl.sendParticles(ParticleTypes.CHERRY_LEAVES, vahoegje.getX(), vahoegje.getY() + 2.5, vahoegje.getZ(), 30, 1, 1, 1, 0.02);   // the pink burp
            }
            if (vloeistof != null && t >= vul0) {
                vloeistof.zetStand(1.4f * Math.min(1f, (t - vul0) / (float) (vul1 - vul0)));
            }
        }, () -> hetOog(p, s, keizer, vahoegje, oog));
    }

    static void hetOog(ServerPlayer p, Z11Finale.Sessie s, @Nullable Z11Figuur keizer, @Nullable Z11Figuur vahoegje, @Nullable Z11FinaleDing oog) {
        ServerLevel sl = (ServerLevel) p.level();
        if (oog != null) {
            oog.setPos(Z11FinaleKom.oog(s.slot).add(0, 10, 0));
        }
        speel(p, "het_oog", s, t -> {
            if (oog != null) {
                oog.zetNr(t < REGEL ? 2 : t < REGEL + 10 ? 1 : 3);   // closed, one blink, then pink for ever
            }
            if (t == REGEL + 10) {
                if (!s.opnieuw) {
                    vlaggen(p);   // the Oog turns pink everywhere for this player (kleur reads keizer_verslagen), the real Schaal is full
                }
                sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2f, 1.5f);
            }
        }, () -> kleinKatje(p, s, keizer, vahoegje));
    }

    static void kleinKatje(ServerPlayer p, Z11Finale.Sessie s, @Nullable Z11Figuur keizer, @Nullable Z11Figuur vahoegje) {
        ServerLevel sl = (ServerLevel) p.level();
        Vec3 eiland = Z11FinaleKom.lokaal(s.slot, 0, 0.3, 52);
        if (keizer != null) {
            sl.sendParticles(ParticleTypes.CHERRY_LEAVES, keizer.getX(), keizer.getY() + 2, keizer.getZ(), 60, 2, 1, 2, 0.02);
            keizer.discard();
        }
        Z11Figuur katje = Z11Figuur.zet(sl, Z11Figuur.KATJE, eiland, 180f, "zit");
        if (katje != null) {
            katje.eigenaar = p.getUUID();
            figuur(p, katje);
        }
        speel(p, "klein_katje", s, t -> {
            if (katje == null) {
                return;
            }
            if (t == 4 * REGEL) {
                katje.zetAnim("blij");
            }
            if (t == 6 * REGEL) {   // Mika's always run: off it goes with the koek, the stairs up, to the west
                katje.zetAnim("ren");
                katje.vaart = 0.35;
                katje.naar = Z11FinaleKom.lokaal(s.slot, 0, 0, -Z11FinaleKom.VLOER_R + 2);
            }
        }, () -> {
            for (UUID u : FIGUREN.getOrDefault(p.getUUID(), List.of())) {
                if (sl.getEntity(u) != null) {
                    sl.getEntity(u).discard();
                }
            }
            FIGUREN.remove(p.getUUID());
            Z11Finale.klaar(p, s);
        });
    }

    /** The flags of the finale (once; the first time): the Keizer satisfied, the Schaal full, Vahoegje grown (the mount). */
    static void vlaggen(ServerPlayer p) {
        if (!Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
            Z11Stand.zet(p, Z11Ids.VLAG_KEIZER, true);
        }
        if (!Questlog.vlag(p, Z11Ids.VLAG_SCHAAL_VOL)) {
            Z11Stand.zet(p, Z11Ids.VLAG_SCHAAL_VOL, true);
        }
        VahoegjeGroei.keizer(p);
    }

    /** Fase 4's second hint: Vahoegje comes and nudges your bag. */
    static void vahoegjeBij(ServerLevel sl, ServerPlayer p, Z11Finale.Sessie s) {
        Vec3 v = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(-2)).add(1.5, 0, 0);
        Z11Figuur f = Z11Figuur.zet(sl, Z11Figuur.VAHOEGJE, Z11FinaleKom.mand(s.slot), 0f, "hop");
        if (f != null) {
            f.eigenaar = p.getUUID();
            f.zetSchaal(0.55f);
            f.naar = new Vec3(v.x, p.getY(), v.z);
            f.vaart = 0.3;
            figuur(p, f);
        }
    }

    static void figuur(ServerPlayer p, Z11Figuur f) {
        FIGUREN.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(f.getUUID());
    }

    static void figuurDing(ServerPlayer p, Z11FinaleDing d) {
        FIGUREN.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(d.getUUID());
    }

    static void ruimOp(ServerLevel sl, UUID speler) {
        for (UUID u : FIGUREN.getOrDefault(speler, List.of())) {
            if (sl.getEntity(u) != null) {
                sl.getEntity(u).discard();
            }
        }
        FIGUREN.remove(speler);
        LOOPT.remove(speler);
    }

    // ---- after the finale, in the world: vahoegje_groot + vleugels, rit, bloeiwegen ------------------------------------------------

    /**
     * Once the Keizer is satisfied and you are out of the copy: Vahoegje grows in the full Schaal and Vahoegnir explains the wings, right after
     * (hq18 open; without a quest file a minute after the finale). {@code nu}: now (dev / the action), even if seen.
     */
    public static void naFinale(ServerPlayer p, boolean nu) {
        if (Z11Finale.in(p) || bezig(p) || RijkScenes.bezig(p) || !Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
            return;
        }
        if (!nu) {
            if (Z11FinaleData.gezien(p, "vleugels")) {
                return;
            }
            boolean hq18 = Questlog.actief(p, Z11Finale.HQ18);
            long sinds = Z11FinaleData.data(p).getLongOr("klaar_tijd", -1L);
            if (sinds < 0) {
                Z11FinaleData.data(p).putLong("klaar_tijd", p.level().getGameTime());
                return;
            }
            boolean geenQuest = nl.juiced.guhs.feature.vadsrijk.npc.Quests.van(Z11Finale.HQ18) == null;
            if (!hq18 && !(geenQuest && p.level().getGameTime() - sinds > 1200)) {
                return;
            }
        }
        ServerLevel sl = (ServerLevel) p.level();
        Z11Figuur f = Z11Figuur.zet(sl, Z11Figuur.VAHOEGJE, p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4)), p.getYRot() + 180, "idle");
        if (f != null) {
            f.eigenaar = p.getUUID();
            f.zetSchaal(0.3f);
            figuur(p, f);
        }
        speel(p, "vahoegje_groot", null, t -> {
            if (f != null) {
                f.zetSchaal(Math.min(1f, 0.3f + 0.7f * t / (2f * REGEL)));
                if (t % 10 == 0 && t < 2 * REGEL) {
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, f.getX(), f.getY() + 1.5, f.getZ(), 10, 1, 1, 1, 0.05);
                }
                if (t == 2 * REGEL + 20) {
                    sl.sendParticles(ParticleTypes.SPLASH, f.getX(), f.getY() + 1.5, f.getZ(), 80, 2.5, 1, 2.5, 0.2);   // shakes himself like a dog
                }
            }
        }, () -> {
            Z11FinaleData.zetGezien(p, "vahoegje_groot");
            NpcApi.meld(p, Z11Ids.MELD, "vahoegje");   // hq18 goal 0
            vleugels(p, f);
        });
    }

    static void vleugels(ServerPlayer p, @Nullable Z11Figuur vahoegje) {
        ServerLevel sl = (ServerLevel) p.level();
        Z11Figuur nir = Z11Figuur.zet(sl, Z11Figuur.VAHOEGNIR, p.position().add(-7, 6, 5), p.getYRot() + 160, "vlieg");
        if (nir != null) {
            nir.eigenaar = p.getUUID();
            nir.naar = p.position().add(-6, 0, 6);
            nir.vaart = 0.15;
            figuur(p, nir);
        }
        speel(p, "vleugels", null, t -> {
            if (nir != null && t == 40) {
                nir.zetAnim("idle");
            }
            if (vahoegje != null && t == 3 * REGEL + 20) {   // he spreads his wings, jumps, a metre, plops back
                vahoegje.zetAnim("sprong");
                vahoegje.naar = vahoegje.position().add(0, 1, 0);
            }
            if (vahoegje != null && t == 3 * REGEL + 50) {
                vahoegje.zetAnim("idle");
                vahoegje.naar = vahoegje.position().add(0, -1, 0);
            }
        }, () -> {
            Z11FinaleData.zetGezien(p, "vleugels");
            NpcApi.meld(p, Z11Ids.MELD, "vleugels");   // hq18 goal 1
            p.sendSystemMessage(Component.translatable(Z11Finale.T + "vleugels.samenvatting").withStyle(ChatFormatting.LIGHT_PURPLE));
            for (UUID u : FIGUREN.getOrDefault(p.getUUID(), List.of())) {
                if (sl.getEntity(u) != null) {
                    sl.sendParticles(ParticleTypes.CLOUD, sl.getEntity(u).getX(), sl.getEntity(u).getY() + 1, sl.getEntity(u).getZ(), 12, 1, 1, 1, 0.02);
                    sl.getEntity(u).discard();
                }
            }
            FIGUREN.remove(p.getUUID());
        });
    }

    /** {@code zone11_finale:vahoegje[_groot]} (verhaal, hq18): both scenes now; seen already = only the melds again (no second showing). */
    static void vahoegjeActie(ServerPlayer p) {
        if (Z11FinaleData.gezien(p, "vleugels")) {
            NpcApi.meld(p, Z11Ids.MELD, "vahoegje");
            NpcApi.meld(p, Z11Ids.MELD, "vleugels");
            return;
        }
        naFinale(p, true);
    }

    /** {@code zone11_finale:vleugels}: the wings scene (if vahoegje_groot was not seen, that one first). */
    static void vleugelsActie(ServerPlayer p) {
        if (bezig(p) || Z11Finale.in(p) || !Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
            return;
        }
        if (!Z11FinaleData.gezien(p, "vahoegje_groot")) {
            naFinale(p, true);
        } else if (Z11FinaleData.gezien(p, "vleugels")) {
            NpcApi.meld(p, Z11Ids.MELD, "vleugels");
        } else {
            vleugels(p, null);
        }
    }

    /** {@code zone11_finale:bloeiwegen}: Vahoegnir carries you west (meld at its end), once; seen = only the meld. */
    static void bloeiwegenActie(ServerPlayer p) {
        if (bezig(p) || Z11Finale.in(p) || !Questlog.vlag(p, Z11Ids.VLAG_KEIZER)) {
            return;
        }
        if (Z11FinaleData.gezien(p, "bloeiwegen")) {
            NpcApi.meld(p, Z11Ids.MELD, "bloeiwegen");
            return;
        }
        Z11FinaleData.zetGezien(p, "rit");
        bloeiwegen(p, false);
    }

    /** The wing rule as the Gids page Vleugels shows it: every zone a feather with its book's percentage (1-5 islands, 6-11 mainland). */
    static CompoundTag vleugelStand(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        ListTag l = new ListTag();
        int eilanden = 0, vasteland = 0, nVast = 0;
        for (int n = 1; n <= BoekIndeling.MAX_ZONE; n++) {
            CompoundTag z = new CompoundTag();
            z.putInt("nr", n);
            int pct = 0;
            String naam = "vadsrijk.voltooiing.zone.zone" + n;
            try {
                Voltooiing.ZoneBoek b = Voltooiing.zone("zone" + n);
                if (b != null) {
                    pct = Voltooiing.tel(p, b).procent();
                    naam = b.naamKey();
                }
            } catch (RuntimeException e) {
                // (a book that cannot count yet: 0)
            }
            z.putInt("pct", pct);
            z.putString("naam", naam);
            l.add(z);
            if (n <= BoekIndeling.EILANDEN) {
                eilanden += pct >= 100 ? 1 : 0;
            } else if (BoekIndeling.vleugelZone(n)) {
                nVast++;
                vasteland += pct >= 100 ? 1 : 0;
            }
        }
        t.put("zones", l);
        t.putInt("eilanden", eilanden);
        t.putInt("vasteland", vasteland);
        t.putInt("nVast", nVast);
        return t;
    }

    /** hq18 goal 2: riding Vahoegje into Kamp Laatste Tree after the wings; then Vahoegnir carries you west (bloeiwegen). */
    static void rit(ServerPlayer p) {
        if (!Z11FinaleData.gezien(p, "vleugels") || Z11FinaleData.gezien(p, "bloeiwegen") || bezig(p) || RijkScenes.bezig(p) || Z11Finale.in(p)) {
            return;
        }
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
        if (g == null || !g.id().equals("zone11_laatste_tree")) {
            return;
        }
        if (!Z11FinaleData.gezien(p, "rit")) {   // (on foot counts too: verhaal melds rit at the camp as well)
            Z11FinaleData.zetGezien(p, "rit");
            NpcApi.meld(p, Z11Ids.MELD, "rit");
            if (p.getVehicle() instanceof RijdierEntity r && r.soort() == RijdierSoort.VAHOEGJE) {
                p.sendSystemMessage(Component.translatable(Z11Finale.T + "rit").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        bloeiwegen(p, false);
    }

    static void bloeiwegen(ServerPlayer p, boolean herinnering) {
        speel(p, "bloeiwegen", null, t -> {
        }, () -> {
            if (herinnering) {
                return;
            }
            Z11FinaleData.zetGezien(p, "bloeiwegen");
            NpcApi.meld(p, Z11Ids.MELD, "bloeiwegen");   // hq18 goal 3
            BlockPos onderdak = nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.plek("zone10_onderdak");
            if (onderdak != null && p.level() instanceof ServerLevel sl) {
                Z11Finale.naar(p, sl, Vec3.atBottomCenterOf(onderdak), p.getYRot());   // set down at Onderdak (hq18 goal 4 is walking in)
            }
        });
    }

    // ---- the credits ------------------------------------------------------------------------------------------------------------

    /** {@code zone11_aftiteling}: the credits, then na_de_aftiteling at the campfire of Knuffelkamp. */
    static void aftiteling(ServerPlayer p, String arg) {
        if (bezig(p)) {
            return;
        }
        speel(p, "aftiteling", null, t -> {
        }, () -> naAftiteling(p, false));
    }

    static void naAftiteling(ServerPlayer p, boolean herinnering) {
        if (!herinnering) {
            Z11FinaleData.zetGezien(p, "aftiteling");
        }
        if (p.level() instanceof ServerLevel sl) {
            Z11FinaleWereld.katjeVoor(sl, p);
        }
        if (briefjes(p)) {
            EXTRA.put(p.getUUID(), 1);   // (the sixth line: the kitten reads the briefjes, VERHAAL11 4.7)
        }
        speel(p, "na_de_aftiteling", null, t -> {
        }, () -> {
            EXTRA.remove(p.getUUID());
            Z11FinaleData.zetGezien(p, "na_de_aftiteling");
        });
    }

    /** All 28 Kinderbriefjes found, or the quest that delivers them done. */
    static boolean briefjes(ServerPlayer p) {
        return Z11Stand.briefjes(p) >= Z11Ids.BRIEFJES || Questlog.klaar(p, "zone11_na_1_briefjes");
    }

    /** Extra lines of the next scene for this player (na_de_aftiteling: the briefjes line). */
    static final Map<UUID, Integer> EXTRA = new HashMap<>();

    /** {@code zone11_finale:scene:<id>}: a world scene again (the Gids' Herinneringen): no melds, no flags. */
    static void herinnering(ServerPlayer p, String id) {
        if (bezig(p) || Z11Finale.in(p) || !Questlog.vlag(p, Z11Ids.VLAG_KEIZER) || !HERINNERBAAR.contains(id)) {
            return;
        }
        switch (id) {
            case "vahoegje_groot", "vleugels" -> speel(p, id, null, () -> {
            });
            case "bloeiwegen" -> bloeiwegen(p, true);
            case "aftiteling" -> speel(p, "aftiteling", null, () -> {
            });
            default -> naAftiteling(p, true);
        }
    }
}
