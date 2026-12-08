package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Recepten.Ingredient;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Recepten.Recept;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Kristallen;

/**
 * The server side of the Ambachten screens: the Ambachten book ({@code boek}, tabs overzicht / recepten / bestel / rang / plekken;
 * the key and the NPCs open it) and a workshop ({@code werkplaats}: only at its guh, or by the dev command). The client draws
 * what comes in the data; every action comes back through {@link #doe}.
 */
public final class AmbachtSchermen {
    public static final List<String> TABS = List.of("overzicht", "recepten", "bestel", "opdracht", "winkel", "rang", "plekken");
    /** The workshop a player may use now: ambacht + where its guh stands (null pos = the dev command: anywhere). */
    private record Open(Ambacht ambacht, @Nullable BlockPos bij, @Nullable String npc) {
    }

    private static final Map<UUID, Open> WERK = new ConcurrentHashMap<>();

    private AmbachtSchermen() {
    }

    static void vergeet(UUID id) {
        WERK.remove(id);
        Imkeren.vergeet(id);
    }

    /** The workshop a player has open now as {@code <ambacht>@<npc>} (gametests), or null. */
    @Nullable
    static String open(ServerPlayer p) {
        Open o = WERK.get(p.getUUID());
        return o == null ? null : o.ambacht().id + "@" + o.npc();
    }

    // ---- actions ---------------------------------------------------------------------------------------------------------------

    static void doe(ServerPlayer p, String actie, CompoundTag a) {
        if (!Vadsrijk.in(p)) {
            return;
        }
        switch (actie) {
            case "oogst" -> Verzamelen.oogst(p, a.getStringOr("spot", ""), a.getIntOr("score", 0), a.getBooleanOr("over", false));
            case "boek" -> boek(p, a.getStringOr("tab", "overzicht"), Ambacht.van(a.getStringOr("ambacht", "verzamelen")), a.getStringOr("lijst", ""), "");
            case "claim" -> boek(p, "bestel", null, "", Bestelbord.claim(p, a.getIntOr("slot", -1)));
            case "ruil" -> boek(p, "bestel", null, "", Bestelbord.ruil(p, a.getIntOr("slot", -1)));
            case "koop" -> boek(p, "winkel", null, "", Knutselwinkel.koop(p, a.getStringOr("id", "")));   // U-AMBACHT2
            case "opdracht_plaats" -> boek(p, "opdracht", null, "", Opdrachten.plaats(p, a.getStringOr("recept", ""), a.getIntOr("aantal", 1),
                    a.getLongOr("beloning", 0L)));
            case "opdracht_lever" -> boek(p, "opdracht", null, "", Opdrachten.lever(p, a.getLongOr("id", -1L)));
            case "opdracht_trek" -> boek(p, "opdracht", null, "", Opdrachten.trekIn(p, a.getLongOr("id", -1L)));
            case "opdracht_haal" -> boek(p, "opdracht", null, "", Opdrachten.haalOp(p));
            case "maak" -> {
                Open o = WERK.get(p.getUUID());
                Recept r = Recepten.van(a.getStringOr("recept", ""));
                String m;
                if (o == null || r == null || r.ambacht() != o.ambacht()) {
                    m = "vadsrijk.ambacht.werk.niet_hier";
                } else if (o.bij() != null && o.bij().distSqr(p.blockPosition()) > 12 * 12) {
                    m = "vadsrijk.ambacht.werk.te_ver";
                } else if (!Werkplaats.magHier(o.npc(), r)) {
                    m = Werkplaats.nietHier(r.tier());   // U-AMBACHT2 (1.10.4: T6 in Saffraanpoort)
                } else {
                    List<Stat> keuzes = new ArrayList<>();
                    for (String s : a.getStringOr("keuzes", "").split(",")) {
                        try {
                            if (!s.isBlank()) {
                                keuzes.add(Stat.van(s));
                            }
                        } catch (IllegalArgumentException e) {
                            // (ignored)
                        }
                    }
                    m = Werkplaats.maak(p, r.id(), keuzes, a.getStringOr("eigenschap", ""), a.getStringOr("kristal", ""), a.getIntOr("score", 0),
                            a.getIntOr("aantal", 1));
                }
                if (o != null) {
                    stuurWerk(p, o.ambacht(), m, r == null ? "" : r.id());
                }
            }
            case "korf_wissel" -> Imkeren.wissel(p, a.getStringOr("weg", ""), a.getStringOr("spot", ""));   // "Korf verplaatsen"
            case "wijs" -> {   // 1.11.6: a click on a spot row: the tracker points at it (again = off)
                PlekGids.wijs(p, a.getStringOr("groep", ""));
                if (a.getStringOr("terug", "").equals("boek")) {
                    nl.juiced.guhs.feature.vadsrijk.voltooiing.VoltooiingRegistry.open(p);
                } else {
                    boek(p, "plekken", null, "", "");
                }
            }
            case "dicht" -> Imkeren.vergeet(p.getUUID());   // (a closed swap window can no longer be confirmed)
            default -> {
            }
        }
    }

    // ---- the book --------------------------------------------------------------------------------------------------------------

    public static void boek(ServerPlayer p, String tab, @Nullable Ambacht a) {
        boek(p, tab, a, "", "");
    }

    static void boek(ServerPlayer p, String tab, @Nullable Ambacht a, String lijst, String melding) {
        if (!Vadsrijk.in(p)) {
            return;
        }
        if (a == null) {
            a = Ambacht.VERZAMELEN;
        }
        CompoundTag d = new CompoundTag();
        List<ItemStack> items = new ArrayList<>();
        d.putString("scherm", "boek");
        d.putString("tab", TABS.contains(tab) ? tab : "overzicht");
        d.putString("ambacht", a.id);
        d.putString("melding", melding);
        d.putLong("munten", Spelers.data(p).munten);
        d.putLong("uitgerust", AmbachtData.uitgerust(p));
        d.putInt("cap", AmbachtXp.CAP);
        d.putInt("penningen", Knutselwinkel.penningen(p));   // U-AMBACHT2
        ListTag tegels = new ListTag();
        for (Ambacht x : Ambacht.values()) {
            CompoundTag t = new CompoundTag();
            long xp = AmbachtData.xp(p, x);
            int lv = AmbachtXp.levelVan(xp);
            t.putString("id", x.id);
            t.putInt("level", lv);
            t.putLong("in", AmbachtXp.inLevel(xp));
            t.putLong("nodig", lv >= AmbachtXp.CAP ? 0 : AmbachtXp.xpVoor(lv));
            t.putInt("verhaal", AmbachtData.verhaal(p, x));
            t.putString("icoon", x.icoon);
            t.putInt("kleur", x.kleur);
            t.putBoolean("meester", lv >= Meesterschap.NIVEAU);   // U-AMBACHT2: the Meesterschort path
            Meesterproeven.scherm(p, x, t);   // 1.11: the star and the challenges at 80
            tegels.add(t);
        }
        d.put("tegels", tegels);
        Eten.hud(p, d);
        switch (d.getStringOr("tab", "")) {
            case "recepten" -> d.put("recepten", recepten(p, a, items, false));
            case "bestel" -> bestel(p, d);
            case "rang" -> rang(p, d, lijst.isEmpty() ? a.id : lijst);
            case "plekken" -> plekken(p, d);
            case "opdracht" -> Opdrachten.scherm(p, d, items);   // U-AMBACHT2
            case "winkel" -> Knutselwinkel.scherm(p, d, items);   // U-AMBACHT2
            default -> {
            }
        }
        AmbachtPayloads.stuur(p, d, items);
    }

    static ListTag recepten(ServerPlayer p, Ambacht a, List<ItemStack> items, boolean werk) {
        ListTag l = new ListTag();
        for (Recept r : opVolgorde(p, a)) {
            if (r.soort().equals("verhaal") && !AmbachtVerhaal.magMaken(p, r.id())) {
                continue;   // 1.10.4: a story item only shows (and can only be made) while its story step asks for it
            }
            if (PiepHaken.recept(r) && !PiepHaken.kent(p)) {
                continue;   // Het Piep Paradijs: its recipes show once you found it
            }
            CompoundTag e = new CompoundTag();
            e.putString("id", r.id());
            e.putString("naam", r.naamKey());
            e.putInt("level", r.level());
            e.putInt("tier", r.tier());
            e.putBoolean("kent", Werkplaats.kent(p, r));
            e.putString("soort", r.soort());
            e.putInt("keuzes", r.keuzes());
            e.putInt("item", items.size());
            items.add(Recepten.toon(r));
            ListTag in = new ListTag();
            for (Ingredient i : r.in()) {
                CompoundTag c = new CompoundTag();
                c.putString("naam", "item.guhs.vr_amb_" + kort(i.opties().get(0)));
                c.putBoolean("of", i.opties().size() > 1);
                c.putInt("nodig", i.aantal());
                c.putInt("heeft", MateriaalTas.tel(p, i.past()));
                c.putInt("item", items.size());
                items.add(Materialen.stack(i.opties().get(0), 0, i.aantal()));
                in.add(c);
            }
            if (r.soort().equals("slijp")) {
                CompoundTag c = new CompoundTag();
                c.putString("naam", "vadsrijk.ambacht.werk.kristal_in." + r.doel());
                c.putBoolean("of", true);
                c.putInt("nodig", 3);
                c.putInt("heeft", -1);
                c.putInt("item", items.size());
                items.add(Kristallen.stack("rozekwarts", Integer.parseInt(r.doel()), 3));
                in.add(c);
            }
            e.put("in", in);
            if (werk) {
                e.putInt("kan", Werkplaats.kan(p, r, null));
                Open o = WERK.get(p.getUUID());
                e.putBoolean("hier", o == null || Werkplaats.magHier(o.npc(), r));   // U-AMBACHT2: T4/T5 in Hoogvads' Ambachtsgilde
            }
            l.add(e);
        }
        return l;
    }

    /**
     * 1.10.15: the recipes of an ambacht in list order, the story recipe(s) its story step asks for FIRST (so the workshop screen
     * opens on it). They used to come last, 4 pages down the Koken list, while the plain "Kandijsoep" (same level 12) sat on page 1:
     * players cooked that one and the step "Warme kandijsoep" never counted.
     */
    static List<Recept> opVolgorde(ServerPlayer p, Ambacht a) {
        List<Recept> l = new ArrayList<>(Recepten.van(a));
        l.sort(java.util.Comparator.comparingInt(r -> r.soort().equals("verhaal") && AmbachtVerhaal.magMaken(p, r.id()) ? 0 : 1));   // (stable)
        return l;
    }

    private static String kort(String id) {
        return Materialen.KERN.containsKey(id) ? "kern_" + id : id;
    }

    private static void bestel(ServerPlayer p, CompoundTag d) {
        Bestelbord.vandaag(p);
        ListTag l = new ListTag();
        List<String> ids = Bestelbord.ids(p);
        for (int i = 0; i < ids.size(); i++) {
            Bestelbord.Bestelling b = Bestelbord.POOL.get(ids.get(i));
            if (b == null) {
                continue;
            }
            CompoundTag e = new CompoundTag();
            String[] t = Bestelbord.tekstDelen(p, i);
            e.putString("key", t[0]);
            e.putString("gever", t[1]);
            e.putString("ding", t[2]);
            e.putString("ambacht", b.ambacht().id);
            e.putInt("aantal", b.aantal());
            e.putInt("voortgang", b.soort().equals("breng") ? Math.min(b.aantal(), MateriaalTas.tel(p, Bestelbord.past(b))) : Bestelbord.voortgang(p, i));
            e.putBoolean("klaar", Bestelbord.klaar(p, i));
            e.putBoolean("geclaimd", Bestelbord.geclaimd(p, i));
            l.add(e);
        }
        d.put("bestel", l);
        CompoundTag t = Bestelbord.vandaag(p);
        d.putBoolean("geruild", t.getBooleanOr("geruild", false));
        d.putInt("weekN", t.getIntOr("weekN", 0));
        d.putInt("weekDoel", Bestelbord.WEEKDOEL);
        d.putBoolean("weekKist", t.getBooleanOr("weekKist", false));
        d.putLong("reset", nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data.secondenTotReset());
    }

    private static void rang(ServerPlayer p, CompoundTag d, String lijst) {
        Ranglijst.bij(p);
        List<Ranglijst.Plek> l = Ranglijst.get(p.level().getServer()).lijst(lijst);
        ListTag top = new ListTag();
        int eigen = -1;
        for (int i = 0; i < l.size(); i++) {
            Ranglijst.Plek x = l.get(i);
            if (x.uuid().equals(p.getUUID())) {
                eigen = i + 1;
            }
            if (i < 10) {
                CompoundTag e = new CompoundTag();
                e.putString("naam", x.naam());
                e.putInt("level", x.level());
                e.putLong("xp", x.xp());
                e.putBoolean("jij", x.uuid().equals(p.getUUID()));
                top.add(e);
            }
        }
        d.putString("lijst", lijst);
        d.put("top", top);
        d.putInt("eigen", eigen);
        d.putInt("aantal", l.size());
    }

    static void plekken(ServerPlayer p, CompoundTag d) {
        ListTag l = new ListTag();
        for (int zone : AmbachtPlekken.zones()) {   // U-AMBACHT2: zones 4 and 5 too (the zone-4 fishing spots were missing)
            if (zone == PiepHaken.ZONE && !PiepHaken.kent(p)) {
                continue;   // (the Paradise only once you found it)
            }
            if (Zone9Haken.verborgen(zone) || Zone10Haken.verborgen(zone) || Zone11Haken.verborgen(zone)) {
                continue;   // z9: the closed book
            }
            for (NodeSoort a : NodeSoort.values()) {   // 1.10.4: per spot kind (dives count with the fishing spots)
                if (a == NodeSoort.DUIK) {
                    continue;
                }
                int tot = 0, gev = 0;
                for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
                    if (g.zone() == zone && (g.soort() == a || (a == NodeSoort.VIS && g.soort() == NodeSoort.DUIK))) {
                        tot++;
                        if (AmbachtData.heeft(p, "plekken", g.id())) {
                            gev++;
                        }
                    }
                }
                if (tot > 0) {
                    CompoundTag e = new CompoundTag();
                    e.putInt("zone", zone);
                    e.putString("soort", a.id);
                    e.putString("ambacht", a.ambacht.id);
                    e.putInt("gevonden", gev);
                    e.putInt("totaal", tot);
                    l.add(e);
                }
            }
        }
        d.put("plekken", l);
        ListTag groepen = new ListTag();   // 1.11.6: every group as a row (a hidden one only says why)
        for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
            if (!PiepHaken.is(g) || PiepHaken.kent(p)) {
                CompoundTag e = PlekGids.rij(p, g);
                e.putInt("zone", g.zone());
                groepen.add(e);
            }
        }
        d.put("groepen", groepen);
        d.putInt("hier", nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied.in(p.getX(), p.getY(), p.getZ()) && PiepHaken.kent(p) ? PiepHaken.ZONE
                : nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.zoneOp(p.getX(), p.getY(), p.getZ()));
        int vis = 0, visTot = 0;
        for (Materialen.Materiaal m : Materialen.ALLE.values()) {
            if (m.vis() && (!m.paradijs() || AmbachtData.heeft(p, "vissen", m.id()))) {   // (a Paradise fish counts once you caught it)
                visTot++;
                if (AmbachtData.heeft(p, "vissen", m.id())) {
                    vis++;
                }
            }
        }
        d.putInt("vissen", vis);
        d.putInt("vissenTot", visTot);
        d.putInt("honing", AmbachtData.lijst(p, "honing").size());
        d.putInt("honingTot", (int) AmbachtPlekken.honingSoorten().stream()
                .filter(h -> !Materialen.ALLE.get(h).paradijs() || AmbachtData.heeft(p, "honing", h)).count());
        d.putInt("recepten", AmbachtData.lijst(p, "gemaakt").size());
        d.putInt("receptenTot", (int) Recepten.ALLE.values().stream()
                .filter(r -> !PiepHaken.recept(r) || AmbachtData.heeft(p, "gemaakt", r.id())).count());
    }

    // ---- a workshop ---------------------------------------------------------------------------------------------------------------

    /** Opens the workshop of this ambacht (from its guh: {@code npc} is its id, the player must stay near; null = dev, anywhere). */
    public static void werkplaats(ServerPlayer p, Ambacht a, @Nullable String npc) {
        BlockPos bij = npc == null ? null : AmbachtNpcs.waar(npc);
        WERK.put(p.getUUID(), new Open(a, npc == null ? null : bij != null ? bij : p.blockPosition(), npc));
        stuurWerk(p, a, "", "");
    }

    static void stuurWerk(ServerPlayer p, Ambacht a, String melding, String gekozen) {
        CompoundTag d = new CompoundTag();
        List<ItemStack> items = new ArrayList<>();
        d.putString("scherm", "werkplaats");
        d.putString("ambacht", a.id);
        d.putString("melding", melding);
        d.putString("gekozen", gekozen);
        d.putLong("munten", Spelers.data(p).munten);
        d.putInt("level", AmbachtData.level(p, a));
        d.put("recepten", recepten(p, a, items, true));
        ListTag stats = new ListTag();
        for (Stat s : Maatwerk.keuzes()) {
            stats.add(StringTag.valueOf(s.name().toLowerCase(java.util.Locale.ROOT)));
        }
        d.put("stats", stats);
        ListTag eig = new ListTag();
        for (Maatwerk.Eigenschap e : Maatwerk.Eigenschap.values()) {
            CompoundTag c = new CompoundTag();
            c.putString("id", e.id);
            c.putString("key", e.key());
            c.putInt("procent", e.procent);
            eig.add(c);
        }
        d.put("eigenschappen", eig);
        ListTag kr = new ListTag();
        for (Kristallen.Soort s : Kristallen.SOORTEN.values()) {
            CompoundTag c = new CompoundTag();
            c.putString("id", s.id());
            c.putInt("ruw", MateriaalTas.tel(p, Werkplaats.kristalVan(s.id(), 0)));
            c.putInt("geslepen", MateriaalTas.tel(p, Werkplaats.kristalVan(s.id(), 1)));
            c.putInt("item", items.size());
            items.add(Kristallen.stack(s.id(), 0, 1));
            kr.add(c);
        }
        d.put("kristallen", kr);
        AmbachtPayloads.stuur(p, d, items);
    }
}
