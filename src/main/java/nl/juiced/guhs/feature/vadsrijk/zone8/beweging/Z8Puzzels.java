package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Z8-BEWEGING: the three castle puzzles, on the talking screen like the ward puzzles of zone 7 (state per player, so two players can
 * do one at the same time; nothing is timed, a mistake explains itself and never locks anything):
 * <ul>
 *   <li><b>hert</b>: hang the five counterweights on the Lange Baan, from acorn to bear; a wrong one and they all swing down again;</li>
 *   <li><b>zwaan</b>: put the six pairs of swans in the ring in the order of Pirouet's rhyme (the colours of the rainbow);</li>
 *   <li><b>beer</b>: hoist the kettle: pulley 1 pulls one notch, 2 two, 3 three; the kettle tips when one rope is more than
 *   {@link #SCHEEF} ahead; all three on {@link #TOP} = up.</li>
 * </ul>
 * Solved: {@code NpcApi.meld(p, "z8", "puzzel_<id>")} every time. And the sandwiches in the pulleys (z8_be1_ketting).
 */
public final class Z8Puzzels {
    static final String SLEUTEL = "vr_z8beweging_puzzel";
    static final String K = Z8BewegingRegistry.K + "puzzel.";
    public static final List<String> PUZZELS = List.of("hert", "zwaan", "beer");
    static final int STOP = 99;
    /** The counterweights from light to heavy, and the order their buttons are shown in. */
    static final int GEWICHTEN = 5;
    static final int[] GEWICHT_KNOP = {3, 0, 4, 2, 1};
    /** The ribbons in rainbow order, and the order of the buttons. */
    static final int LINTEN = 6;
    static final int[] LINT_KNOP = {4, 1, 5, 0, 3, 2};
    static final int TOP = 6, SCHEEF = 3;
    static final String BE1 = "z8_be1_ketting", BE3 = "z8_be3_ketel";

    private static final class Open {
        final String id;
        final int[] s = new int[3];

        Open(String id) {
            this.id = id;
        }
    }

    private static final Map<UUID, Open> OPEN = new ConcurrentHashMap<>();

    private Z8Puzzels() {
    }

    static void init() {
        Praat.luister(SLEUTEL, Z8Puzzels::antwoord);
    }

    @Nullable
    static String open(ServerPlayer p) {
        Open o = OPEN.get(p.getUUID());
        return o == null ? null : o.id;
    }

    static void vergeet(ServerPlayer p) {
        OPEN.remove(p.getUUID());
    }

    public static void open(ServerPlayer p, String id) {
        if (!PUZZELS.contains(id)) {
            return;
        }
        Open o = new Open(id);
        OPEN.put(p.getUUID(), o);
        List<Praat.Regel> r = new ArrayList<>();
        r.add(regel(o, "intro"));
        if (BewegingData.opgelost(p, id)) {
            r.add(regel(o, "weer"));
        }
        toon(p, o, r);
    }

    private static Praat.Regel regel(Open o, String deel, Object... args) {
        return new Praat.Regel(null, K + o.id + ".titel", K + o.id + "." + deel, args);
    }

    private static void toon(ServerPlayer p, Open o, List<Praat.Regel> r) {
        List<Praat.Optie> opties = new ArrayList<>();
        switch (o.id) {
            case "hert" -> {
                r.add(regel(o, "stand", rij(o.s[0], GEWICHTEN), o.s[0], GEWICHTEN));
                for (int g : GEWICHT_KNOP) {
                    if (g >= o.s[0]) {
                        opties.add(new Praat.Optie(g, K + "hert.gewicht." + g));
                    }
                }
            }
            case "zwaan" -> {
                r.add(regel(o, "stand", rij(o.s[0], LINTEN), o.s[0], LINTEN));
                for (int g : LINT_KNOP) {
                    if (g >= o.s[0]) {
                        opties.add(new Praat.Optie(g, K + "zwaan.lint." + g));
                    }
                }
            }
            default -> {
                r.add(regel(o, "stand", touw(o.s[0]), touw(o.s[1]), touw(o.s[2])));
                for (int i = 0; i < 3; i++) {
                    opties.add(new Praat.Optie(i, K + "beer.trek." + (i + 1)));
                }
            }
        }
        opties.add(new Praat.Optie(STOP, K + "stop"));
        Praat.scene(p, SLEUTEL, r, opties.toArray(new Praat.Optie[0]));
    }

    private static Component rij(int vol, int n) {
        return Component.literal("●".repeat(vol) + "○".repeat(n - vol));
    }

    private static MutableComponent touw(int h) {
        return Component.literal("▲".repeat(h) + "·".repeat(TOP - h));
    }

    private static void antwoord(ServerPlayer p, @Nullable Entity spreker, int optie) {
        if (optie == STOP) {
            OPEN.remove(p.getUUID());
            Praat.sluit(p);
        } else if (optie >= 0) {
            kies(p, optie);
        } else {
            OPEN.remove(p.getUUID());
        }
    }

    /** One button (also the gametests and the dev command). */
    static void kies(ServerPlayer p, int k) {
        Open o = OPEN.get(p.getUUID());
        if (o == null) {
            return;
        }
        List<Praat.Regel> r = new ArrayList<>();
        if (o.id.equals("beer")) {
            if (k > 2) {
                return;
            }
            int nieuw = o.s[k] + k + 1;
            if (nieuw > TOP) {
                r.add(regel(o, "vol"));
            } else {
                o.s[k] = nieuw;
                int hi = Math.max(o.s[0], Math.max(o.s[1], o.s[2])), lo = Math.min(o.s[0], Math.min(o.s[1], o.s[2]));
                if (hi - lo > SCHEEF) {
                    java.util.Arrays.fill(o.s, 0);
                    geluid(p, SoundEvents.CHAIN_BREAK, 0.7f);
                    r.add(regel(o, "scheef"));
                } else if (lo == TOP) {
                    klaar(p, o);
                    return;
                } else {
                    geluid(p, SoundEvents.CHAIN_PLACE, 0.8f + 0.1f * nieuw);
                }
            }
        } else {
            int n = o.id.equals("hert") ? GEWICHTEN : LINTEN;
            if (k >= n) {
                return;
            }
            if (k == o.s[0]) {
                o.s[0]++;
                geluid(p, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f + 0.15f * k);
                if (o.s[0] == n) {
                    klaar(p, o);
                    return;
                }
                r.add(regel(o, "goed." + k));
            } else {
                o.s[0] = 0;
                geluid(p, SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                r.add(regel(o, "fout"));
            }
        }
        toon(p, o, r);
    }

    private static void klaar(ServerPlayer p, Open o) {
        OPEN.remove(p.getUUID());
        Praat.scene(p, SLEUTEL, List.of(regel(o, "klaar")));
        BewegingData.zetOpgelost(p, o.id);
        RijkScenes.titel(p, Component.translatable(K + o.id + ".titel").withStyle(ChatFormatting.GOLD), Component.translatable(K + o.id + ".onder"), 70, 0xF0C060);
        geluid(p, SoundEvents.PLAYER_LEVELUP, 1.3f);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, true, p.getX(), p.getY() + 1.2, p.getZ(), 24, 1.2, 0.8, 1.2, 0);
        }
        NpcApi.meld(p, Z8Ids.MELD, "puzzel_" + o.id);
    }

    /** Solves the open puzzle with its solution (gametests, dev). */
    static boolean losOp(ServerPlayer p) {
        Open o = OPEN.get(p.getUUID());
        if (o == null) {
            return false;
        }
        if (o.id.equals("beer")) {
            for (int k : new int[]{2, 1, 0, 0, 0, 1, 0, 2, 0, 1, 0}) {
                kies(p, k);
            }
        } else {
            int n = o.id.equals("hert") ? GEWICHTEN : LINTEN;
            for (int k = 0; k < n; k++) {
                kies(p, k);
            }
        }
        return OPEN.get(p.getUUID()) != o;
    }

    private static void geluid(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float toon) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.BLOCKS, 0.7f, toon);
    }

    // ---- the pulleys ---------------------------------------------------------------------------------------------------------------

    /** A click on pulley n (1..3): a sandwich during z8_be1_ketting (once per pulley), the kettle during z8_be3_ketel and after. */
    static void katrol(ServerPlayer p, int n) {
        CompoundTag m = BewegingData.map(p, "katrol");
        if (!Questlog.actief(p, BE1)) {
            m.remove("1");
            m.remove("2");
            m.remove("3");
        } else if (!m.getBooleanOr(String.valueOf(n), false)) {
            m.putBoolean(String.valueOf(n), true);
            geluid(p, SoundEvents.ITEM_PICKUP, 0.8f);
            Toestellen.zeg(p, Z8BewegingRegistry.K + "katrol.boterham." + n, ChatFormatting.GOLD);
            NpcApi.meld(p, Z8Ids.MELD, "katrol");
            return;
        } else {
            Toestellen.zeg(p, Z8BewegingRegistry.K + "katrol.leeg", ChatFormatting.GRAY);
            return;
        }
        if (Questlog.actief(p, BE3) || Questlog.klaar(p, BE3)) {
            open(p, "beer");
        } else {
            Toestellen.zeg(p, Z8BewegingRegistry.K + (Questlog.klaar(p, BE1) ? "katrol.soepel" : "katrol.hapert"), ChatFormatting.GRAY);
        }
    }
}
