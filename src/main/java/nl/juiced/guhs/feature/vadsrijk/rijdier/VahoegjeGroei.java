package nl.juiced.guhs.feature.vadsrijk.rijdier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Vahoegje groeit (2026-11-28): the moment the dragon grows, the catch-up at login and the Keizer hook.
 * <ul>
 *   <li><b>The growth moment</b>: every second the server compares {@link Vahoegje#stadium} with the last stage this character
 *       saw ({@code extra("huisdieren").vahoegje_gezien}). A new stage (a first raid clear, zone 5, the Keizer) waits
 *       {@link #WACHT} ticks (the raid chest drops and is opened first: the Kistceremonie is never interrupted, BRIEF_Z7 update 2)
 *       and then Vahoegje grows: pink sparkles and hearts round the pet (or you), a happy roar, a title card and a chat line
 *       with the vahoegheid sentence.</li>
 *   <li><b>Catch-up</b> at login: a character that already cleared raids has the stage at once (computed); it gets one quiet
 *       chat line, no big moment.</li>
 *   <li><b>The Keizer form</b>: the quest action {@code vahoegje:keizer} (or the Questlog flag {@value Vahoegje#VLAG_KEIZER} the
 *       future Keizer raid sets) = the final stage + the mount {@link RijdierSoort#VAHOEGJE} (rideable, flies in zones 1 to the
 *       Keizerrijk; the barriers and the zone gate still apply). Caught up at login too.</li>
 *   <li><b>The end form</b> (z11-finale, ronde 13): the mount is the new grown model (A, {@code vr_eco_vahoegje}, from the approved
 *       {@code renders-keizerrijk/wezens/blad1_rijdieren.png}) and its earned look B, {@value #AVONDROZE} (Avondroze Vahoegje: a coat with its
 *       own model, {@code vr_eco_vahoegje_avondroze_vahoegje}), given when the Verkenningsboek of zone 11 is at 100 % ({@link #avondroze}).
 *       Speed and the wing rule ({@code Vahoegje.magVliegen}) are slice rijden's; the flag {@code keizer_verslagen} is set by the finale
 *       (zone11.finale), never by a raid.</li>
 * </ul>
 */
public final class VahoegjeGroei {
    public static final int WACHT = 160;
    public static final String ACTIE = "vahoegje";
    /** z11-finale: the earned look (Z11Ids.VAHOEGJE_B) and the seat of the new model {height, z} (the saddle bone of blad1: y 30,7..36,5 px). */
    public static final String AVONDROZE = "avondroze_vahoegje";
    public static final double ZIT_Y = 2.05, ZIT_Z = -0.12;
    static final Map<UUID, Long> DUE = new ConcurrentHashMap<>();
    /** Gametests: moments shown. */
    public static int momenten;

    private VahoegjeGroei() {
    }

    static void register() {
        QuestMotor.ACTIES.put(ACTIE, VahoegjeGroei::actie);
        Aankleden.SOORT_BRON.put(RijdierSoort.VAHOEGJE, Uiterlijk.Bron.api("vahoegje_keizer"));
        Uiterlijk.zonderGarderobe(RijdierSoort.VAHOEGJE);   // (the dragon wears its own saddle: no patterns or tack)   // text: vadsrijk.rijdier.bron.api.vahoegje_keizer
        eindvorm();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                inhalen(p);
            }
        });
    }

    private static boolean eindvorm;

    /** z11-finale: the end form's looks: A (naturel) and B Avondroze, both their own model, the same seat (idempotent; also from the tests). */
    public static void eindvorm() {
        if (eindvorm) {
            return;
        }
        eindvorm = true;
        Uiterlijk.registreer(new Uiterlijk.Variant(Uiterlijk.As.VACHT, Uiterlijk.NATUREL, RijdierSoort.VAHOEGJE, 0xFFF0A8D8, Uiterlijk.Bron.START));
        Uiterlijk.registreer(new Uiterlijk.Variant(Uiterlijk.As.VACHT, AVONDROZE, RijdierSoort.VAHOEGJE, 0xFFC86AB4, Uiterlijk.Bron.api("zone11_avondroze")));
        Uiterlijk.eigenModel(RijdierSoort.VAHOEGJE, "", ZIT_Y, ZIT_Z);
        Uiterlijk.eigenModel(RijdierSoort.VAHOEGJE, AVONDROZE, ZIT_Y, ZIT_Z);
    }

    /** z11-finale: Avondroze Vahoegje for who has the Keizer form and the Verkenningsboek of zone 11 at 100 % (SPELEN11 4). True = new now. */
    public static boolean avondroze(ServerPlayer p) {
        if (!Vahoegje.keizer(p) || heeftAvondroze(p)) {
            return false;
        }
        nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.ZoneBoek b = nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.zone("zone11");
        if (b == null || !nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing.tel(p, b).vol()) {
            return false;
        }
        return geefAvondroze(p);
    }

    public static boolean geefAvondroze(ServerPlayer p) {
        boolean nieuw = Aankleden.geef(p, "vacht:" + RijdierSoort.VAHOEGJE.id() + ":" + AVONDROZE);
        if (nieuw) {
            p.sendSystemMessage(Component.translatable("vadsrijk.vahoegje.avondroze").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return nieuw;
    }

    public static boolean heeftAvondroze(ServerPlayer p) {
        Uiterlijk.Variant v = Uiterlijk.van(RijdierSoort.VAHOEGJE, Uiterlijk.As.VACHT, AVONDROZE);
        return v != null && Aankleden.heeft(p, v);
    }

    /** The quest action {@code vahoegje:<arg>}: "keizer" = the final form (+ the mount). */
    static void actie(ServerPlayer p, String arg) {
        if ("keizer".equals(arg == null ? "" : arg.trim())) {
            keizer(p);
        }
    }

    /** The Keizer hook: flag + mount (the moment follows from the tick). Idempotent. */
    public static void keizer(ServerPlayer p) {
        Spelers.data(p).gezien.add("vahoegje:keizer");
        Questlog.zetVlag(p, Vahoegje.VLAG_KEIZER, true);
        geefRijdier(p);
    }

    static boolean geefRijdier(ServerPlayer p) {
        if (!Vahoegje.keizer(p) || Rijdieren.heeft(p, RijdierSoort.VAHOEGJE)) {
            return false;
        }
        return Rijdieren.geef(p, RijdierSoort.VAHOEGJE);
    }

    static CompoundTag data(ServerPlayer p) {
        return Spelers.data(p).extra("huisdieren");
    }

    public static int gezien(ServerPlayer p) {
        return data(p).getIntOr("vahoegje_gezien", -1);
    }

    /** Login: the stage is there already; one quiet line when it grew while you were away, and the Keizer mount when due. */
    static void inhalen(ServerPlayer p) {
        geefRijdier(p);
        if (!Huisdieren.heeft(p, Vahoegje.ID)) {
            return;
        }
        int s = Vahoegje.stadium(p), g = gezien(p);
        if (g < 0) {
            data(p).putInt("vahoegje_gezien", s);   // (first time: no news)
            return;
        }
        if (s > g) {
            data(p).putInt("vahoegje_gezien", s);
            p.sendSystemMessage(Component.translatable("vadsrijk.vahoegje.groei.inhaal", s, Vahoegje.keizerStadium()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Every second (RijdierExtraRegistry's tick): a new stage = schedule the moment; due = show it. */
    static void tick(ServerPlayer p, long nu) {
        if ((nu / 20) % 10 == 0) {
            try {
                avondroze(p);   // z11-finale: the earned look, once the zone-11 book is full
            } catch (RuntimeException e) {
                // (a book that cannot count yet)
            }
        }
        if (!Huisdieren.heeft(p, Vahoegje.ID)) {
            return;
        }
        geefRijdier(p);
        int s = Vahoegje.stadium(p), g = gezien(p);
        if (g < 0) {
            data(p).putInt("vahoegje_gezien", s);
            return;
        }
        if (s <= g) {
            DUE.remove(p.getUUID());
            return;
        }
        Long wanneer = DUE.get(p.getUUID());
        if (wanneer == null) {
            DUE.put(p.getUUID(), nu + WACHT);
            return;
        }
        if (nu >= wanneer && !RijkScenes.bezig(p)) {
            DUE.remove(p.getUUID());
            data(p).putInt("vahoegje_gezien", s);
            moment(p, s);
        }
    }

    /** The growth moment (also the dev command). */
    public static void moment(ServerPlayer p, int s) {
        momenten++;
        ServerLevel sl = (ServerLevel) p.level();
        Entity pet = Huisdieren.uit(p);
        Vec3 v = pet != null && pet.isAlive() ? pet.position().add(0, 0.6, 0) : p.position().add(0, 1, 0);
        boolean keizer = s >= Vahoegje.keizerStadium();
        Vfx.deeltjes(sl, Deeltje.STER, v, 40, 0xFFB0E0, 1.2, 0.12);
        Vfx.deeltjes(sl, Deeltje.HART, v.add(0, 0.6, 0), 10, 0xFF6AB0, 0.8, 0.05);
        Vfx.zuil(sl, v.add(0, -0.6, 0), keizer ? 12 : 6, 0xFF8AD0, 60);
        sl.sendParticles(ParticleTypes.FLAME, v.x, v.y, v.z, 16, 0.5, 0.4, 0.5, 0.02);
        sl.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.NEUTRAL, 0.35f, keizer ? 1.3f : 1.9f);
        sl.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.8f, 1.2f);
        String k = keizer ? "vadsrijk.vahoegje.groei.keizer" : "vadsrijk.vahoegje.groei";
        RijkScenes.titel(p, Component.translatable(k + ".titel").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                Component.translatable(k + ".onder", s, Vahoegje.keizerStadium()), 70, 0xFF8AD0);
        p.sendSystemMessage(Component.translatable(k + ".chat").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (!keizer) {
            p.sendSystemMessage(Component.translatable("vadsrijk.vahoegje.groei.sterker", Math.round((Vahoegje.groei(s) - 1) * 100)).withStyle(ChatFormatting.GRAY));
        }
    }

    static boolean inVadsrijk(ServerPlayer p) {
        return Vadsrijk.in(p);
    }
}
