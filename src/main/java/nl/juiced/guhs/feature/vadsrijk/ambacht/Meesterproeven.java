package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;

/**
 * 1.11 the Meesterproeven: per ambacht a few challenges at the top level of the continent (80, {@link AmbachtXp#CAP_ZONE7}). They only
 * count while zone 7 is open and the ambacht stands on 80. All of one ambacht done = a star behind its name in the Ambachtenboek, a
 * title ({@link #titelId}) and Knutselpenningen: never power. Progress: {@code AmbachtData "proeven"} {"&lt;ambacht&gt;_&lt;id&gt;": n}.
 * Texts: {@code vadsrijk.ambacht.proef.<ambacht>.<id>} (one %s: the goal).
 */
public final class Meesterproeven {
    /** A glittering spot of at least this level (the Meesterproef of Verzamelen). */
    public static final int GLINSTER_NIVEAU = 74;
    /** Perfect harvests count at continent spots from this level on. */
    public static final int PERFECT_NIVEAU = 64;
    /** Full hives count in meadows with at least this level of their own. */
    public static final int KORF_NIVEAU = 48;
    public static final int PENNINGEN = 30;

    /** One challenge: ambacht, id and how many times. */
    public record Proef(Ambacht ambacht, String id, int doel) {
        public String sleutel() {
            return ambacht.id + "_" + id;
        }

        public String key() {
            return "vadsrijk.ambacht.proef." + ambacht.id + "." + id;
        }
    }

    public static final List<Proef> ALLE = List.of(
            new Proef(Ambacht.VERZAMELEN, "glinster", 1),       // a glittering spot of level 74+
            new Proef(Ambacht.VERZAMELEN, "perfect", 25),       // perfect harvests at spots of level 64+
            new Proef(Ambacht.VERZAMELEN, "top", 10),           // top materials found
            new Proef(Ambacht.VERZAMELEN, "korf", 3),           // full hives on the continent emptied
            new Proef(Ambacht.VISSEN, "topvis", 3),             // the cogwheel carp (the rarest fish)
            new Proef(Ambacht.VISSEN, "soorten", 3),            // the common, the night and the rain fish of Vadswatt
            new Proef(Ambacht.VISSEN, "perfect", 20),           // perfect catches at spots of level 64+
            new Proef(Ambacht.SMEDEN, "perfect", 1),            // a Meesterwerk T7 with 100 % Vadsigheid
            new Proef(Ambacht.SMEDEN, "sieraden", 4),           // one of each T7 jewellery kind
            new Proef(Ambacht.SMEDEN, "top", 3),                // things from glow bronze
            new Proef(Ambacht.KOKEN, "feest", 1),               // a T7 feast with 100 % Vadsigheid
            new Proef(Ambacht.KOKEN, "menu", 8),                // different T7 dishes and drinks
            new Proef(Ambacht.KOKEN, "perfect", 15));           // perfect T7 cooking

    private Meesterproeven() {
    }

    static void registreer() {
        for (Ambacht a : Ambacht.values()) {
            String id = titelId(a);
            if (Titels.van(id) == null) {
                Titels.registreer(new Titels.Titel(id, "gui.guhs.titels.naam." + id, ChatFormatting.GOLD, a.icoon, p -> klaar(p, a)));
            }
        }
    }

    public static String titelId(Ambacht a) {
        return "vr_amb_" + a.id + "_proef";
    }

    public static List<Proef> van(Ambacht a) {
        List<Proef> l = new ArrayList<>();
        for (Proef pr : ALLE) {
            if (pr.ambacht() == a) {
                l.add(pr);
            }
        }
        return l;
    }

    @Nullable
    public static Proef van(Ambacht a, String id) {
        for (Proef pr : ALLE) {
            if (pr.ambacht() == a && pr.id().equals(id)) {
                return pr;
            }
        }
        return null;
    }

    /** Do the challenges of this ambacht count now (zone 7 open and the ambacht at the top level)? */
    public static boolean open(ServerPlayer p, Ambacht a) {
        return AmbachtXp.CAP >= AmbachtXp.CAP_ZONE7 && AmbachtData.level(p, a) >= AmbachtXp.CAP_ZONE7;
    }

    public static int stand(ServerPlayer p, Proef pr) {
        return Math.min(pr.doel(), AmbachtData.tag(p).getCompoundOrEmpty("proeven").getIntOr(pr.sleutel(), 0));
    }

    /** Every challenge of this ambacht done (the star; kept when the cap drops). */
    public static boolean klaar(ServerPlayer p, Ambacht a) {
        for (Proef pr : van(a)) {
            if (stand(p, pr) < pr.doel()) {
                return false;
            }
        }
        return true;
    }

    /** Dev/tests: set a challenge. */
    public static void zet(ServerPlayer p, Proef pr, int n) {
        CompoundTag t = AmbachtData.tag(p);
        CompoundTag c = t.getCompoundOrEmpty("proeven").copy();
        c.putInt(pr.sleutel(), Math.max(0, Math.min(pr.doel(), n)));
        t.put("proeven", c);
    }

    /** One more towards a challenge (says it when it is done; all of the ambacht: the star). */
    static void tel(ServerPlayer p, Ambacht a, String id, int n) {
        Proef pr = van(a, id);
        if (pr == null || n <= 0 || !open(p, a)) {
            return;
        }
        int was = stand(p, pr);
        if (was >= pr.doel()) {
            return;
        }
        zet(p, pr, was + n);
        if (stand(p, pr) < pr.doel()) {
            return;
        }
        p.sendSystemMessage(Component.translatable("vadsrijk.ambacht.proef.gehaald", Component.translatable(pr.key(), pr.doel())).withStyle(ChatFormatting.GOLD));
        if (klaar(p, a) && AmbachtData.voegToe(p, "proeven_klaar", a.id)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.ambacht.proef.alles", Component.translatable(a.naamKey()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            EcoUtil.geluid(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            Knutselwinkel.geef(p, PENNINGEN);
        }
    }

    /** A challenge with "different things": counts {@code wat} once. */
    private static void telEens(ServerPlayer p, Ambacht a, String id, String wat) {
        if (open(p, a) && AmbachtData.voegToe(p, "proef_" + a.id + "_" + id, wat)) {
            tel(p, a, id, 1);
        }
    }

    // ---- the hooks -------------------------------------------------------------------------------------------------------------------

    /** A harvest ({@link Verzamelen#doeOogst}): the spot's level, the quality, glittering, what it gave. */
    static void oogst(ServerPlayer p, AmbachtPlekken.Groep g, int plekLevel, int q, boolean zeldzaam, @Nullable Materialen.Materiaal m) {
        Ambacht a = g.ambacht();
        if (!g.eigenLevel()) {
            return;
        }
        if (zeldzaam && plekLevel >= GLINSTER_NIVEAU) {
            tel(p, a, "glinster", 1);
        }
        if (q == 2 && plekLevel >= PERFECT_NIVEAU) {
            tel(p, a, "perfect", 1);
        }
        if (a == Ambacht.VISSEN && m != null && m.vis() && m.tier() == 7) {
            telEens(p, a, "soorten", m.id());
        }
    }

    /** A top material ({@link Materialen.Materiaal#top}) found. */
    static void top(ServerPlayer p, Ambacht a) {
        tel(p, a, a == Ambacht.VISSEN ? "topvis" : "top", 1);
    }

    /** A hive emptied with this many combs. */
    static void korf(ServerPlayer p, AmbachtPlekken.Groep g, int raten) {
        if (g.eigenLevel() && g.level() >= KORF_NIVEAU && raten >= Imkeren.MAX_RATEN) {
            tel(p, Ambacht.VERZAMELEN, "korf", 1);
        }
    }

    /** A recipe made ({@link Werkplaats#maak}): its Vadsigheid and the minigame step (0-2). */
    static void gemaakt(ServerPlayer p, Recepten.Recept r, int vads, int q) {
        if (r.tier() < 7) {
            return;
        }
        Ambacht a = r.ambacht();
        if (a == Ambacht.SMEDEN) {
            if (r.soort().equals("meester") && vads >= 100) {
                tel(p, a, "perfect", 1);
            }
            if (r.kiest()) {
                telEens(p, a, "sieraden", r.doel());
            }
            if (r.in().stream().anyMatch(i -> i.opties().contains("gloeibrons"))) {
                tel(p, a, "top", 1);
            }
        } else if (a == Ambacht.KOKEN && (r.soort().equals("eten") || r.soort().equals("drank"))) {
            Eten.Gerecht g = r.soort().equals("eten") ? Eten.GERECHTEN.get(r.doel()) : null;
            if (g != null && g.feest() && vads >= 100) {
                tel(p, a, "feest", 1);
            }
            telEens(p, a, "menu", r.id());
            if (q == 2) {
                tel(p, a, "perfect", 1);
            }
        }
    }

    // ---- the book ---------------------------------------------------------------------------------------------------------------------

    /** For the book's tile: the star and, while they count, the challenges with their progress. */
    static void scherm(ServerPlayer p, Ambacht a, CompoundTag t) {
        t.putBoolean("ster", klaar(p, a));
        if (!open(p, a)) {
            return;
        }
        ListTag l = new ListTag();
        for (Proef pr : van(a)) {
            CompoundTag e = new CompoundTag();
            e.putString("key", pr.key());
            e.putInt("doel", pr.doel());
            e.putInt("stand", stand(p, pr));
            l.add(e);
        }
        t.put("proeven", l);
    }
}
