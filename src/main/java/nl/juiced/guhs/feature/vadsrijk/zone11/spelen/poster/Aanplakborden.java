package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.poster;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11Potje;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone11.spelen.Z11SpelPlek;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;

/**
 * The ten posters of each poster square outside a game, per viewer (Z11_BRIEF rule 9: nothing changes for somebody else): for who finished
 * that square they are children's drawings, for everybody else MAGER IS MOOI. Two props per spot, each shown only to its own viewers
 * ({@code SpelProp.ziet}), the pole and het Oogje (asleep) once; made when a player comes within 64 blocks of the square, gone when nobody is
 * near (never saved). Hidden for who plays at that square right now (the match has its own). Click one and it says what it is.
 */
public final class Aanplakborden {
    public static final double NABIJ = 64;
    private static final List<Plein> PLEINEN = new ArrayList<>();
    /** (tests) any level counts, not only the Vadsrijk. */
    public static boolean TEST;
    private static boolean eenmaal;

    /** The props of one square. */
    static final class Plein {
        final int wijk;
        @Nullable
        ServerLevel level;
        Vec3 midden = Vec3.ZERO;
        final List<SpelProp> dingen = new ArrayList<>();

        Plein(int wijk) {
            this.wijk = wijk;
        }
    }

    private Aanplakborden() {
    }

    public static synchronized void init() {
        if (eenmaal) {
            return;
        }
        eenmaal = true;
        for (int w = 1; w <= Z11SpelPlek.WIJKEN; w++) {
            PLEINEN.add(new Plein(w));
        }
        nl.juiced.guhs.world.TikWacht.post("Z11Aanplakborden", e -> {
            MinecraftServer s = e.getServer();
            if (s.getTickCount() % 40 == 7) {
                bijwerken(s);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            for (Plein p : PLEINEN) {
                p.dingen.clear();
                p.level = null;
            }
        });
    }

    public static boolean klaar(ServerPlayer p, int wijk) {
        return Z11SpelData.ooit(p, "wijk_" + wijk);
    }

    public static void zetKlaar(ServerPlayer p, int wijk) {
        Z11SpelData.eenmaal(p, "wijk_" + wijk);
    }

    /** Is this player playing at this square right now? */
    static boolean speeltHier(ServerPlayer p, int wijk) {
        return Z8SpelKern.potje(p) instanceof Posterplakken pp && pp.wijk == wijk;
    }

    /** Every 2 s: make or drop the props of each square. */
    public static void bijwerken(MinecraftServer s) {
        for (Plein pl : PLEINEN) {
            Vec3 m = Z11SpelPlek.plein(pl.wijk);
            ServerLevel waar = null;
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                if ((TEST || Vadsrijk.in(p)) && !p.isSpectator() && p.position().distanceToSqr(m) < NABIJ * NABIJ) {
                    waar = (ServerLevel) p.level();
                    break;
                }
            }
            bijwerken(pl, waar, m);
        }
    }

    static void bijwerken(Plein pl, @Nullable ServerLevel waar, Vec3 m) {
        boolean weg = pl.dingen.stream().anyMatch(Entity::isRemoved);
        if (waar == null || waar != pl.level || weg || pl.midden.distanceToSqr(m) > 0.01) {
            ruim(pl);
        }
        if (waar == null || !pl.dingen.isEmpty()) {
            return;
        }
        pl.level = waar;
        pl.midden = m;
        int w = pl.wijk;
        for (int i = 0; i < Posterplakken.POSTERS; i++) {
            Vec3 v = Posterplakken.bordPlek(m, i);
            float yaw = Z11Potje.yaw(v, m);
            int n = i + 1;
            maak(pl, v, yaw, "vr_zone11_spel_bord", "bord_mager", 1.6f, p -> !klaar(p, w) && !speeltHier(p, w), (p, ding) -> p.sendSystemMessage(
                    Z11Potje.tekst("poster.bord.mager").withStyle(ChatFormatting.GRAY)));
            maak(pl, v, yaw, "vr_zone11_spel_bord", "bord_tekening_" + n, 1.6f, p -> klaar(p, w) && !speeltHier(p, w), (p, ding) -> p.sendSystemMessage(
                    Z11Potje.tekst("poster.bord.tekening." + n).withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        maak(pl, m, 0, "vr_zone11_spel_paal", "paal", 0.6f, p -> !speeltHier(p, w), null);
        maak(pl, m.add(0, 4.1, 0), 180, "vr_zone11_spel_oogje", "oogje_slaapt", 0.8f, p -> !speeltHier(p, w), null);
    }

    private static void maak(Plein pl, Vec3 v, float yaw, String model, String tex, float maat, java.util.function.Predicate<ServerPlayer> ziet,
            @Nullable java.util.function.BiConsumer<ServerPlayer, SpelProp> klik) {
        SpelProp s = SpelProp.nieuw(pl.level, v, yaw, model, "textures/vadsrijk/zone11spelen/" + tex + ".png", "", 1f);
        if (s == null) {
            return;
        }
        s.ziet = ziet;
        s.opKlik = klik != null ? klik : (p, d) -> {
        };
        if (pl.level.addFreshEntity(s)) {
            s.maat(maat);
            pl.dingen.add(s);
        }
    }

    private static void ruim(Plein pl) {
        for (SpelProp s : pl.dingen) {
            s.discard();
        }
        pl.dingen.clear();
        pl.level = null;
    }

    // ---- tests -------------------------------------------------------------------------------------------------------------------------

    /** (tests) the props of square w now. */
    public static List<SpelProp> dingen(int wijk) {
        return List.copyOf(PLEINEN.get(wijk - 1).dingen);
    }

    /** (tests) one update of square w as if a player stood near it in this level (null: nobody near). */
    public static void testBijwerken(int wijk, @Nullable ServerLevel level) {
        Plein pl = PLEINEN.get(wijk - 1);
        bijwerken(pl, level, Z11SpelPlek.plein(wijk));
    }

    /** (tests) drop everything. */
    public static void wis() {
        for (Plein p : PLEINEN) {
            ruim(p);
        }
    }
}
