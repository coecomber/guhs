package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * What the tournament remembers for everyone (file guhs:vr_z8_spelen): per game the top of this week and of always (one line per
 * player, his best), everyone's own bests and stars (per account), the Gouden Knabbelbeker of this week and the podium.
 * <p>The cup: every point goes by itself to the order that is behind at that moment (Beer, Zwaan, Hert; level: in turns), so nobody
 * ever wins. Nobody sees a number. A new week (Monday 06:00) starts at nought; the order that caught up last says sorry for a week.
 */
public final class Z8SpelData extends SavedData {
    public static final int PLAATSEN = 5, BEWAAR = 10;
    public static final List<String> ORDES = List.of("beer", "zwaan", "hert");

    /** One line of a board. */
    public record Regel(UUID speler, String naam, int score) {
    }

    private final Map<String, List<Regel>> altijd = new HashMap<>(), dezeWeek = new HashMap<>();
    private final Map<UUID, CompoundTag> spelers = new HashMap<>();
    private final int[] beker = new int[3];
    /** Who gets the next point when all three are level; who got the last point. */
    private int beurt, laatst = -1;
    private String week = "", excuus = "";
    private UUID podium = new UUID(0, 0);
    private String podiumNaam = "";
    private long podiumTot;

    static final SavedDataType<Z8SpelData> TYPE = GuhSavedData.tagType("vr_z8_spelen", Z8SpelData::new, Z8SpelData::laad, Z8SpelData::bewaar);

    public static Z8SpelData get(MinecraftServer server) {
        Z8SpelData d = GuhSavedData.get(server.overworld(), TYPE, "guhs_vr_z8_spelen");
        d.kijkWeek();
        return d;
    }

    /** (tests) a data object of its own. */
    public static Z8SpelData los() {
        Z8SpelData d = new Z8SpelData();
        d.kijkWeek();
        return d;
    }

    /** The week may have changed since the last time anyone asked. */
    public void kijkWeek() {
        String nu = Z3Data.week();
        if (nu.equals(week)) {
            return;
        }
        if (!week.isEmpty()) {
            excuus = laatst >= 0 ? ORDES.get(laatst) : "";
        }
        week = nu;
        java.util.Arrays.fill(beker, 0);
        beurt = 0;
        laatst = -1;
        dezeWeek.clear();
        setDirty();
    }

    public String week() {
        return week;
    }

    // ---- the Gouden Knabbelbeker ---------------------------------------------------------------------------------------------------

    /** Points for the tournament: each one to whoever is behind. */
    public void beker(int punten) {
        kijkWeek();
        for (int i = 0; i < punten; i++) {
            int min = Math.min(beker[0], Math.min(beker[1], beker[2]));
            int wie = beurt;
            while (beker[wie] != min) {
                wie = (wie + 1) % 3;
            }
            beker[wie]++;
            beurt = (wie + 1) % 3;
            laatst = wie;
        }
        if (punten > 0) {
            setDirty();
        }
    }

    /** This week's points (only Uilke's board and the tests look; never shown as a number). */
    public int[] stand() {
        return beker.clone();
    }

    /** The order that caught up last in the previous week ("" = none): it says sorry all week. */
    public String excuus() {
        return excuus;
    }

    // ---- boards --------------------------------------------------------------------------------------------------------------------

    public List<Regel> top(String spel, boolean vanDeWeek) {
        kijkWeek();
        List<Regel> l = (vanDeWeek ? dezeWeek : altijd).getOrDefault(spel, List.of());
        return List.copyOf(l.subList(0, Math.min(PLAATSEN, l.size())));
    }

    public int beste(UUID id, String spel) {
        CompoundTag t = spelers.get(id);
        return t == null ? -1 : t.getCompoundOrEmpty("Beste").getIntOr(spel, -1);
    }

    /** The best stars of an account in a game. */
    public int ster(UUID id, String spel) {
        CompoundTag t = spelers.get(id);
        return t == null ? 0 : t.getCompoundOrEmpty("Ster").getIntOr(spel, 0);
    }

    public void ster(UUID id, String spel, int n) {
        if (n > ster(id, spel)) {
            zetIn(id, "Ster", spel, n);
        }
    }

    private void zetIn(UUID id, String vak, String spel, int n) {
        CompoundTag t = spelers.computeIfAbsent(id, k -> new CompoundTag());
        CompoundTag b = t.getCompoundOrEmpty(vak);
        b.putInt(spel, n);
        t.put(vak, b);
        setDirty();
    }

    /** Hands in a score; true = an own record (not the first time). */
    public boolean zet(ServerPlayer p, String spel, int score, boolean lager) {
        return zet(p.getUUID(), p.getGameProfile().name(), spel, score, lager);
    }

    public boolean zet(UUID id, String naam, String spel, int score, boolean lager) {
        kijkWeek();
        int oud = beste(id, spel);
        boolean beter = oud < 0 || (lager ? score < oud : score > oud);
        if (beter) {
            zetIn(id, "Beste", spel, score);
        }
        bord(altijd, id, naam, spel, score, lager);
        bord(dezeWeek, id, naam, spel, score, lager);
        setDirty();
        return beter && oud >= 0;
    }

    private static void bord(Map<String, List<Regel>> borden, UUID id, String naam, String spel, int score, boolean lager) {
        List<Regel> l = borden.computeIfAbsent(spel, k -> new ArrayList<>());
        Regel eigen = l.stream().filter(r -> r.speler().equals(id)).findFirst().orElse(null);
        if (eigen == null || (lager ? score < eigen.score() : score > eigen.score())) {
            l.remove(eigen);
            l.add(new Regel(id, naam, score));
            l.sort((a, c) -> lager ? Integer.compare(a.score(), c.score()) : Integer.compare(c.score(), a.score()));
            while (l.size() > BEWAAR) {
                l.remove(l.size() - 1);
            }
        }
    }

    /** (dev) empties everything. */
    public void wis() {
        altijd.clear();
        dezeWeek.clear();
        spelers.clear();
        java.util.Arrays.fill(beker, 0);
        beurt = 0;
        laatst = -1;
        excuus = "";
        podiumTot = 0;
        setDirty();
    }

    // ---- the podium of the Grote Vierkamp ------------------------------------------------------------------------------------------

    /** This player's banner is on the podium for an hour (cosmetic; slice wapen can draw it by {@link #podium()}). */
    public void podium(ServerPlayer p) {
        podium = p.getUUID();
        podiumNaam = p.getGameProfile().name();
        podiumTot = System.currentTimeMillis() + 3600_000L;
        setDirty();
    }

    /** Whose banner is on the podium now, or null. */
    @Nullable
    public UUID podium() {
        return System.currentTimeMillis() < podiumTot ? podium : null;
    }

    public String podiumNaam() {
        return podium() == null ? "" : podiumNaam;
    }

    // ---- saving --------------------------------------------------------------------------------------------------------------------

    public CompoundTag bewaar() {
        CompoundTag tag = new CompoundTag();
        tag.put("Altijd", lijst(altijd));
        tag.put("Week", lijst(dezeWeek));
        CompoundTag s = new CompoundTag();
        spelers.forEach((id, t) -> s.put(id.toString(), t.copy()));
        tag.put("Spelers", s);
        tag.putIntArray("Beker", beker.clone());
        tag.putInt("Beurt", beurt);
        tag.putInt("Laatst", laatst);
        tag.putString("WeekNr", week);
        tag.putString("Excuus", excuus);
        tag.store("Podium", UUIDUtil.CODEC, podium);
        tag.putString("PodiumNaam", podiumNaam);
        tag.putLong("PodiumTot", podiumTot);
        return tag;
    }

    private static CompoundTag lijst(Map<String, List<Regel>> borden) {
        CompoundTag b = new CompoundTag();
        borden.forEach((bord, lijst) -> {
            ListTag l = new ListTag();
            for (Regel r : lijst) {
                CompoundTag t = new CompoundTag();
                t.store("Speler", UUIDUtil.CODEC, r.speler());
                t.putString("Naam", r.naam());
                t.putInt("Score", r.score());
                l.add(t);
            }
            b.put(bord, l);
        });
        return b;
    }

    private static void leesLijst(CompoundTag b, Map<String, List<Regel>> naar) {
        for (String bord : b.keySet()) {
            List<Regel> l = new ArrayList<>();
            for (Tag t : b.getListOrEmpty(bord)) {
                if (t instanceof CompoundTag c) {
                    c.read("Speler", UUIDUtil.CODEC).ifPresent(id -> l.add(new Regel(id, c.getStringOr("Naam", "?"), c.getIntOr("Score", 0))));
                }
            }
            naar.put(bord, l);
        }
    }

    public static Z8SpelData laad(CompoundTag tag) {
        Z8SpelData d = new Z8SpelData();
        leesLijst(tag.getCompoundOrEmpty("Altijd"), d.altijd);
        leesLijst(tag.getCompoundOrEmpty("Week"), d.dezeWeek);
        CompoundTag s = tag.getCompoundOrEmpty("Spelers");
        for (String k : s.keySet()) {
            try {
                d.spelers.put(UUID.fromString(k), s.getCompoundOrEmpty(k).copy());
            } catch (IllegalArgumentException ignored) {
                // (not a player id)
            }
        }
        int[] b = tag.getIntArray("Beker").orElse(new int[0]);
        System.arraycopy(b, 0, d.beker, 0, Math.min(3, b.length));
        d.beurt = Math.floorMod(tag.getIntOr("Beurt", 0), 3);
        d.laatst = tag.getIntOr("Laatst", -1);
        d.week = tag.getStringOr("WeekNr", "");
        d.excuus = tag.getStringOr("Excuus", "");
        d.podium = tag.read("Podium", UUIDUtil.CODEC).orElse(new UUID(0, 0));
        d.podiumNaam = tag.getStringOr("PodiumNaam", "");
        d.podiumTot = tag.getLongOr("PodiumTot", 0);
        return d;
    }
}
