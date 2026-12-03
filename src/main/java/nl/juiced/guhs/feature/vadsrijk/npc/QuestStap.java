package nl.juiced.guhs.feature.vadsrijk.npc;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;

/**
 * "What now?" (fix round 1): the current step of a quest, or of the whole main story, always with WHAT, WHO and WHERE and a
 * spot to point at. Used by the quest tracker (top right + the light beam), the questlog (J), the hand-in message and the
 * NPCs' "remember?" hint. Place texts: {@code vadsrijk.npc.plek.*} (tools/features/vadsrijk_npc.py, PLEK_*).
 *
 * @param wat   what to do ("Praat met Kapitein Wolkewiet", "Vrolijk klodders op (3/8)")
 * @param waar  where, a full phrase ("bij zijn luchtschip op de oostelijke steiger van Knuffelkamp")
 * @param doel  the spot the tracker/beam points at (null = nowhere in particular, e.g. "anywhere in the Vadsrijk")
 * @param extra an optional extra line (a recommended level)
 */
public record QuestStap(String quest, boolean hoofd, Component titel, Component wat, Component waar, @Nullable BlockPos doel, @Nullable Component extra) {
    public static final String P = "vadsrijk.npc.stap.";
    public static final String PLEK = "vadsrijk.npc.plek.";

    /** The current step of the main story; null when the main story of zone 1 is done. */
    @Nullable
    public static QuestStap hoofdlijn(ServerPlayer p) {
        for (Quest q : Quests.alle().values()) {
            if (!q.hoofd() || Questlog.klaar(p, q.id())) {
                continue;
            }
            if (nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtVerhaal.gemist(p, q.id())) {
                continue;   // 1.10.4: a craft step inserted behind this player (in the questlog; the zone gate asks for it)
            }
            QuestStap vervolgd = nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort.vervolgd(p, q);   // X-ZONE1: "Wordt vervolgd"
            return vervolgd != null ? vervolgd : van(p, q);
        }
        return null;
    }

    /** The main quests already done, in story order (the questlog's history). */
    public static List<Quest> hoofdGedaan(ServerPlayer p) {
        List<Quest> l = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            if (q.hoofd() && Questlog.klaar(p, q.id())) {
                l.add(q);
            }
        }
        return l;
    }

    /** The step of one quest: active = its first open objective (or the hand-in), not taken yet = go to the giver. */
    public static QuestStap van(ServerPlayer p, Quest q) {
        Component titel = Component.translatable(q.titelKey());
        int lv = Questlog.lvVoor(p, q);   // (g-klassen: class quests by class level, the rest by generic level)
        if (Questlog.actief(p, q.id())) {
            Component extra = q.lv() <= lv ? null : Questlog.levelVrij(q) ? aanbevolen(p, q) : Component.translatable(P + "aanrader", q.lv(), lv);
            if (Questlog.allesKlaar(p, q)) {
                return reis(p, new QuestStap(q.id(), q.hoofd(), titel, Component.translatable(P + "inleveren", naam(q.inleveren())), npcPlek(q.inleveren()),
                        npcPos(p, q.inleveren()), extra));
            }
            for (int i = 0; i < q.doelen().size(); i++) {
                if (!Questlog.doelKlaar(p, q, i)) {
                    int k = nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.kies(p, q, i);   // (objectives in any order: the nearest)
                    Component nog = nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.nogGroep(p, q, k);
                    return reis(p, doel(p, q, k, titel, nog != null ? nog : extra));
                }
            }
        }
        if (Questlog.klaar(p, q.id())) {
            return new QuestStap(q.id(), q.hoofd(), titel, Component.translatable(P + "af"), Component.empty(), null, null);
        }
        // 1.12.3 (Luc): not taken yet and still waiting for an earlier quest (e.g. z8 step 3 waits for the mount quest of Haverbuik):
        // that quest's step first, else the giver only offers his game and you do not know why
        Quest eerder = Questlog.status(p, q.id()) == 0 ? openVoorganger(p, q) : null;
        if (eerder != null) {
            return van(p, eerder);
        }
        // not taken yet: go to the giver (first the level, when it is too low)
        if (lv < q.lv() && !Questlog.levelVrij(q)) {
            return reis(p, new QuestStap(q.id(), q.hoofd(), titel, Component.translatable(P + "level", q.lv(), lv),
                    Component.translatable(P + "daarna", naam(q.gever()), npcPlek(q.gever())), npcPos(p, q.gever()),
                    Component.translatable(P + "level.tip", levelPlek(q.lv()))));
        }
        return reis(p, new QuestStap(q.id(), q.hoofd(), titel, Component.translatable(P + "praat", naam(q.gever())), npcPlek(q.gever()),
                npcPos(p, q.gever()), aanbevolen(p, q)));
    }

    /**
     * 1.12.3: the first earlier side, mount or craft quest ({@link Quest#na()}) this quest still waits for, followed down to the one that comes first (a
     * chain of side quests); null = it waits for nothing. Gates like "@rijdier" are no quests and are skipped.
     */
    @Nullable
    static Quest openVoorganger(ServerPlayer p, Quest q) {
        Quest open = null;
        for (int diepte = 0; diepte < 16; diepte++) {   // (the na graph has no cycles; the bound is only a guard)
            Quest volgende = null;
            for (String na : q.na()) {
                Quest x = na.startsWith("@") ? null : Quests.van(na);
                if (x != null && !x.hoofd() && !Questlog.klaar(p, na)) {   // (main quests: the main line's own order already shows them)
                    volgende = x;
                    break;
                }
            }
            if (volgende == null || Questlog.status(p, volgende.id()) != 0) {
                return volgende != null ? volgende : open;
            }
            open = volgende;
            q = volgende;
        }
        return open;
    }

    /** 1.11.5: "Aanbevolen: level 69 (jij bent level 60)" for a quest of the continent, orange / red when you are far under it; else null. */
    @Nullable
    public static Component aanbevolen(ServerPlayer p, Quest q) {
        if (!Questlog.levelVrij(q) || q.lv() <= 1) {
            return null;
        }
        int lv = Questlog.lvVoor(p, q);
        net.minecraft.ChatFormatting k = nl.juiced.guhs.feature.vadsrijk.kern.LevelKloof.kleur(lv, q.lv());
        return Component.translatable(P + "aanbevolen", q.lv(), lv).withStyle(k == net.minecraft.ChatFormatting.YELLOW ? net.minecraft.ChatFormatting.GRAY : k);
    }

    /** T-DIALOOG: the first step of a quest you have not taken yet (the talking screen's "if you say yes" line). */
    public static QuestStap eerste(ServerPlayer p, Quest q) {
        if (q.doelen().isEmpty()) {
            return van(p, q);
        }
        return reis(p, doel(p, q, 0, Component.translatable(q.titelKey()), aanbevolen(p, q)));
    }

    /** 1.11.6 (the "what is still vague" check): the step of objective i, without the travel routes. */
    public static QuestStap van(ServerPlayer p, Quest q, int i) {
        return doel(p, q, i, Component.translatable(q.titelKey()), null);
    }

    /** V-INT: may swap an objective's explicit target for this player (add-only), e.g. the next refugee without soup (z6_s15). */
    public static final java.util.List<java.util.function.BiFunction<ServerPlayer, String, String>> PLEK_KIEZER =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    private static QuestStap doel(ServerPlayer p, Quest q, int i, Component titel, @Nullable Component extra) {
        Quest.Doel d = q.doelen().get(i);
        MutableComponent wat = Component.translatable(q.doelKey(i)).copy();
        if (d.n() > 1) {
            wat.append(Component.literal(" (" + Questlog.waarde(p, q, i) + "/" + d.n() + ")"));
        }
        Component waar;
        BlockPos pos;
        // 1.11.6: an objective with several spots: the nearest one you still miss, and which are left
        nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.Volgende vv = nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten.volgende(p, d);
        if (vv == null) {   // ... and creatures: the nearest living one, else the nearest place where they spawn
            vv = nl.juiced.guhs.feature.vadsrijk.vondst.VondstWezens.volgende(p, q, i);
        }
        if (vv != null) {
            return new QuestStap(q.id(), q.hoofd(), titel, wat, vv.waar(), vv.pos(), vv.nog() != null ? vv.nog() : extra);
        }
        // (integration, zone 2) an explicit target on the objective wins (QuestPlek: "npc:"/"poi:"/"gebied:"/"baas:")
        // 1.10.27 (Luc, z5_s07_kadet): NOT for an escort. Its target moves: first the NPC to pick up, then (a copy follows you) the
        // destination. The fixed "npc:z5_kadet_dons" kept the tracker and the beam on Kadet Dons' pier after the pick-up, so the
        // quest looked as if it had not noticed it (z3_s02 pointed at the destination before the pick-up). The ESCORTE case below.
        if (d.type() != Quest.Doel.Type.ESCORTE && d.plek() != null && !d.plek().isEmpty()) {
            String plek = d.plek();
            for (java.util.function.BiFunction<ServerPlayer, String, String> k : PLEK_KIEZER) {   // V-INT
                plek = k.apply(p, plek);
            }
            BlockPos b = QuestPlek.pos(p.level() instanceof ServerLevel sl ? sl : null, plek);
            if (b != null) {
                return new QuestStap(q.id(), q.hoofd(), titel, wat, Component.translatable(QuestPlek.tekstKey(plek)), b, extra);
            }
        }
        switch (d.type()) {
            case PRAAT -> {
                waar = npcPlek(d.doel());
                pos = npcPos(p, d.doel());
            }
            case ESCORTE -> {
                RijkGuh g = Escortes.kopieVan(p, d.doel());   // 1.10.1: your (party's) escort copy walks with you
                String poi = d.bron().startsWith("poi:") ? d.bron().substring(4) : d.bron();
                if (g != null) {
                    waar = poiPlek(poi);
                    pos = Escortes.bestemming(d);
                } else {
                    waar = Component.translatable(P + "escorte.ophalen", naam(d.doel()), npcPlek(d.doel()));
                    pos = npcPos(p, d.doel());
                }
            }
            case GEBIED, GEHEIM -> {
                if (d.doel().startsWith("poi:")) {
                    waar = poiPlek(d.doel().substring(4));
                    pos = NpcPlekken.poi(d.doel().substring(4));
                } else if (d.type() == Quest.Doel.Type.GEBIED) {
                    String g = d.doel().split("\\|")[0];
                    waar = gebiedPlek(g);
                    pos = NpcPlekken.GEBIED_DOEL.get(g);
                } else {
                    waar = Component.translatable(PLEK + "overal." + d.doel());
                    pos = null;
                }
            }
            case KAMPVUUR -> {
                waar = d.doel().equals("*") ? Component.translatable(PLEK + "overal") : Component.translatable(PLEK + "kampvuur." + d.doel());
                pos = NpcPlekken.KAMPVUUR.get(d.doel());
            }
            case OPVROLIJK, ELITE -> {
                String g = gebied(d.doel());
                waar = g == null ? Component.translatable(PLEK + "overal") : gebiedPlek(g);
                pos = g == null ? null : NpcPlekken.GEBIED_DOEL.get(g);
            }
            case VERZAMEL -> {
                String g = gebied(d.bron());
                waar = g == null ? Component.translatable(PLEK + "overal") : gebiedPlek(g);
                pos = g == null ? null : NpcPlekken.GEBIED_DOEL.get(g);
            }
            case BAAS -> {
                String b = d.doel().startsWith("gebied:") ? d.doel().substring(7) : d.doel().substring(d.doel().indexOf(':') + 1);
                waar = Component.translatable(PLEK + "baas." + b);
                pos = NpcPlekken.BAAS.get(b);
            }
            case KLASSE -> {
                waar = npcPlek("priesteres");
                pos = npcPos(p, "priesteres");
            }
            case POP -> {
                waar = Component.translatable(PLEK + "training");
                pos = NpcPlekken.TRAINING;
            }
            case LEVEL -> {
                waar = Component.translatable(P + "level.tip", levelPlek(d.n()));
                pos = null;
            }
            default -> {   // MELD
                if (d.doel().equals("spion:ontmaskerd")) {
                    waar = npcPlek("akim_kaasguh");
                    pos = npcPos(p, "akim_kaasguh");
                } else if (d.doel().startsWith("opruimen:")) {   // 1.10.1: sell at the camp shop (kok), salvage at the camp smithy (sergeant)
                    String wie = d.doel().equals("opruimen:verkocht") ? "kok" : "rekruteerder";
                    waar = npcPlek(wie);
                    pos = npcPos(p, wie);
                } else if (d.doel().startsWith("quiz:")) {   // (the element quiz: at the quest giver)
                    waar = npcPlek(q.gever());
                    pos = npcPos(p, q.gever());
                } else if (d.doel().equals("zwamtempel:deur")) {   // (fix round 2: the big temple door)
                    waar = poiPlek("tempelpoort");
                    pos = NpcPlekken.poi("tempelpoort");
                } else if (d.doel().equals("spion:gevangen")) {
                    waar = Component.translatable(PLEK + "daken");
                    pos = NpcPlekken.MIKA_KRAAM;
                } else {
                    waar = Component.translatable(PLEK + "overal");
                    pos = null;
                }
            }
        }
        return new QuestStap(q.id(), q.hoofd(), titel, wat, waar, pos, extra);
    }

    /** (gametests) Players the zone routes treat as being in the Vadsrijk: the gametest server has no Vadsrijk level. Empty in game. */
    public static final java.util.Set<java.util.UUID> TEST_IN_RIJK = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Is this player in the Vadsrijk (the zones' airship hops only apply there)? */
    public static boolean inRijk(ServerPlayer p) {
        return nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk.in(p) || !TEST_IN_RIJK.isEmpty() && TEST_IN_RIJK.contains(p.getUUID());
    }

    /** Routes other zones add (zone 2: out of the Kandijkom geode through a gate first); applied after the airship hop. */
    public static final List<java.util.function.BiFunction<ServerPlayer, QuestStap, QuestStap>> ROUTES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** The target is on the other side of the sea (camp island vs. mainland): first the airship. (1.11.6: public, for other tracker lines) */
    public static QuestStap reis(ServerPlayer p, QuestStap s) {
        QuestStap r = reis0(p, s);
        for (java.util.function.BiFunction<ServerPlayer, QuestStap, QuestStap> f : ROUTES) {
            r = f.apply(p, r);
        }
        return r;
    }

    private static QuestStap reis0(ServerPlayer p, QuestStap s) {
        if (s.doel() == null || !Questlog.klaar(p, "hq05_klodderreus")) {
            return s;
        }
        // (integration) zone 2 (De Splinterpieken, z < -1700): the airship line Haven <-> Kandijkom
        boolean ikZone2 = zone2(p.getX(), p.getZ()), doelZone2 = zone2(s.doel().getX(), s.doel().getZ());
        if (ikZone2 != doelZone2 && !(doelZone2 && eiland(p.getX(), p.getZ()))) {
            String piloot = ikZone2 ? "z2_kapitein" : "luchtschipper";
            Component waar = Component.translatable(P + "luchtschip", s.waar(), naam(piloot), npcPlek(piloot));
            return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), waar, npcPos(p, piloot), s.extra());
        }
        if (ikZone2 && doelZone2) {
            return s;
        }
        boolean ikEiland = eiland(p.getX(), p.getZ()), doelEiland = eiland(s.doel().getX(), s.doel().getZ());
        if (ikEiland == doelEiland) {
            return s;
        }
        String piloot = ikEiland ? "kapitein" : "luchtschipper";
        Component waar = Component.translatable(P + "luchtschip", s.waar(), naam(piloot), npcPlek(piloot));
        return new QuestStap(s.quest(), s.hoofd(), s.titel(), s.wat(), waar, npcPos(p, piloot), s.extra());
    }

    /** The camp island (with its east dock just outside the knuffelkamp area box): everything south of z 800. */
    static boolean eiland(double x, double z) {
        return nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inKamp(x, z) || z > 800;   // T-WERELD: the camp's tile box (everything south of z 800 is still the camp's sea)
    }

    /** Zone 2 (De Splinterpieken): its box starts at z -1800; the sea/cloud gap lies between. */
    /** T-WERELD: zone 2 by its tile box (the connected world: zone 2 lies NE of zone 1, x 384..1023, z -1472..-769). */
    public static boolean zone2(double x, double z) {
        return nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone2(x, z);
    }

    @Nullable
    private static String gebied(String doel) {
        return doel.startsWith("gebied:") ? doel.substring(7) : null;
    }

    public static Component naam(String npc) {
        NpcDef d = Npcs.van(npc);
        return d == null ? Component.literal(npc) : Component.translatable(d.naamKey());
    }

    public static Component npcPlek(String npc) {
        return Component.translatable(PLEK + "npc." + npc);
    }

    public static Component poiPlek(String poi) {
        return Component.translatable(PLEK + "poi." + poi);
    }

    public static Component gebiedPlek(String gebied) {
        return Component.translatable(PLEK + "gebied." + gebied);
    }

    /** Where to level up to n (the zone's level bands, CONTRACT §2). */
    static Component levelPlek(int n) {
        String g = n <= 6 ? "klodderweide" : n <= 12 ? "sporenwoud" : n <= 18 ? "druipgrotten" : n <= 20 ? "zwamtempel"
                : n <= 23 ? "z2_galmhellingen" : n <= 26 ? "z2_knuffelmeer" : "z2_splinterkloof";   // (g-z2: zone 2 = lv 20-30)
        return gebiedPlek(g);
    }

    /** Where an NPC is now: the live guh when it is loaded (an escort walks along), else its spot. */
    @Nullable
    public static BlockPos npcPos(ServerPlayer p, String npc) {
        RijkGuh g = p.level() instanceof ServerLevel sl ? Npcs.levend(sl, npc) : null;
        if (g != null) {
            return g.blockPosition();
        }
        BlockPos b = NpcPlekken.NPC.get(npc);
        if (b == null) {
            b = NpcPlekken.KAMPWACHT.get(npc);
        }
        if (b == null) {   // (zone 2 NPCs: their own spot)
            NpcDef d = Npcs.van(npc);
            b = d == null ? null : d.plek();
        }
        return b;
    }

    /** One line for chat: "Volgende stap: <wat>, <waar>." */
    public Component regel() {
        return Component.translatable(P + "regel", wat, waar);
    }
}
