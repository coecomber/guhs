package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.grotten.GrotData;
import nl.juiced.guhs.feature.vadsrijk.grotten.Grotten;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPayloads;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcVolg;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestStap;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * 1.11.6 "Vindbaar": finding the gathering spots. For every {@link Groep} the Verkenningsboek and the Plekken tab show ({@link #rij}),
 * once the player knows its area ({@link #dicht}): its name, the craft and level it needs, its state (not visited / been there, one
 * harvest to go / found) and a map point. A click on a row points at it ({@link #wijs}): a line of its own in the quest tracker with
 * the arrow and the beam ({@link #volgRegel}), gone again after the harvest ({@link #geoogst}).
 * <p>Per player ({@link AmbachtData}): the list {@code bezocht} (groups he stood at), the list {@code streken} ("niemandsland" once he
 * walked there) and {@code wijs} (the group pointed at). Nothing to migrate.
 */
public final class PlekGids {
    static final String BEZOCHT = "bezocht", STREKEN = "streken", NIEMANDSLAND = "niemandsland", WIJS = "wijs";
    public static final String T = "vadsrijk.ambacht.plek.";
    /** The spots that are a secret themselves: no name before you stood there. */
    public static final java.util.Set<String> GEHEIM = java.util.Set.of("z1_vis_druipmeer", "z2_mijn_ijsgrot");
    /** How far above or below its anchor you still are "at" a group (the secret ones: inside their cave). */
    static final int HOOGTE = 32, HOOGTE_GEHEIM = 8;
    /** A scanned group that lies further than this from its anchor gets its map point at its nearest real spot. */
    static final int ANKER_VER = 24;
    /** The states of a row. */
    public static final int NIET = 0, GEWEEST = 1, KLAAR = 2;

    private PlekGids() {
    }

    static void registreer() {
        NpcVolg.EXTRA.add(PlekGids::volgRegel);
        Voltooiing.RIJ_HAAK.put(AmbachtBoek.BOEK.id(), (p, c, d, rij) -> {
            Groep g = c.id().startsWith("plekken_") ? AmbachtPlekken.groep(d.id()) : null;
            if (g != null) {
                boekRij(p, g, rij);
            }
        });
        Voltooiing.CATEGORIE_ZICHTBAAR.put(AmbachtBoek.BOEK.id() + "/plekken_" + PiepHaken.ZONE, PiepHaken::kent);
        nl.juiced.guhs.world.TikWacht.post("PlekGids", e -> tik(e.getServer()));
    }

    // ---- what does this player know? -------------------------------------------------------------------------------------------------

    /**
     * Why this group is still hidden: "zone" (never been in that zone / in the no-man's-land), "grot" (its cave is not discovered),
     * "geheim" (a secret spot); "" = the player knows its area. The Paradise: {@link PiepHaken#kent}.
     */
    public static String dicht(ServerPlayer p, Groep g) {
        if (PiepHaken.is(g)) {
            return PiepHaken.kent(p) ? "" : "zone";
        }
        if (AmbachtData.heeft(p, "plekken", g.id()) || AmbachtData.heeft(p, BEZOCHT, g.id())) {
            return "";
        }
        if (g.poi().startsWith("nl_")) {
            return ZonePoort.hoogste(p) >= 7 || AmbachtData.heeft(p, STREKEN, NIEMANDSLAND) ? "" : "zone";
        }
        if (ZonePoort.hoogste(p) < g.zone()) {
            return "zone";
        }
        GrotData.Grot grot = grot(g);
        return grot != null && !Grotten.heeft(p, grot, "ontdekt") ? "grot" : GEHEIM.contains(g.id()) ? "geheim" : "";
    }

    @Nullable
    private static GrotData.Grot grot(Groep g) {
        if (g.poi().startsWith("grot_")) {
            for (GrotData.Grot x : GrotData.ALLE) {
                if (g.poi().startsWith("grot_" + x.id() + "_")) {
                    return x;
                }
            }
        }
        return null;
    }

    public static int staat(ServerPlayer p, Groep g) {
        return AmbachtData.heeft(p, "plekken", g.id()) ? KLAAR : AmbachtData.heeft(p, BEZOCHT, g.id()) ? GEWEEST : NIET;
    }

    static void tik(MinecraftServer server) {
        if (server.getTickCount() % 20 != 11) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator()) {
                bezoek(p);
            }
        }
    }

    /** Remembers the groups this player stands at now (and the no-man's-land). */
    static void bezoek(ServerPlayer p) {
        if (VastelandVorm.inGebied(p.getX(), p.getZ()) && VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) == null
                && !nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied.in(p.getX(), p.getY(), p.getZ())) {
            AmbachtData.voegToe(p, STREKEN, NIEMANDSLAND);
        }
        for (Groep g : AmbachtPlekken.GROEPEN) {
            if (bij(p, g) && staat(p, g) == NIET && (GEHEIM.contains(g.id()) || dicht(p, g).isEmpty())) {
                AmbachtData.voegToe(p, BEZOCHT, g.id());
            }
        }
    }

    /** Does this player stand at this group (in its radius)? */
    static boolean bij(ServerPlayer p, Groep g) {
        BlockPos a = g.anker();
        if (a == null) {
            return false;
        }
        double dx = a.getX() + 0.5 - p.getX(), dz = a.getZ() + 0.5 - p.getZ();
        return dx * dx + dz * dz <= g.straal() * g.straal() && Math.abs(a.getY() - p.getY()) <= (GEHEIM.contains(g.id()) ? HOOGTE_GEHEIM : HOOGTE);
    }

    // ---- where --------------------------------------------------------------------------------------------------------------------------

    /** The fixed map point of a group: its anchor, or (when its real spots lie far from it, the brook of Mosvoet) the spot nearest to it. */
    @Nullable
    public static BlockPos kaartpunt(@Nullable MinecraftServer server, Groep g) {
        BlockPos a = g.anker();
        List<Spot> l = server == null || a == null ? null : PlekWereld.get(server).bekend(g);
        BlockPos beste = null;
        if (l != null) {
            for (Spot s : l) {
                for (BlockPos b : s.posities()) {
                    if (beste == null || b.distSqr(a) < beste.distSqr(a)) {
                        beste = b;
                    }
                }
            }
        }
        return beste != null && beste.distSqr(a) > ANKER_VER * ANKER_VER ? beste : a;
    }

    /** Where the tracker points: {@code vol} = something can be harvested there now (or nothing is known about it yet). */
    public record Punt(BlockPos pos, boolean vol) {
    }

    /** The nearest full spot of this group (its real position), else its nearest spot, else (not scanned yet) its anchor. */
    @Nullable
    public static Punt punt(ServerPlayer p, Groep g) {
        MinecraftServer server = p.level().getServer();
        List<Spot> l = server == null ? null : PlekWereld.get(server).bekend(g);
        BlockPos beste = null;
        int besteRang = 9;
        if (l != null) {
            Grondstoffen gs = Grondstoffen.get(server);
            long nu = p.level().getGameTime();
            for (Spot s : l) {
                if (s.posities().isEmpty()) {
                    continue;
                }
                int rang;
                BlockPos b;
                if (g.soort() == NodeSoort.KORF) {
                    // (your own hive with honey, then your own hive, then a free stand: a second hive is never needed)
                    rang = Imkeren.eigen(p, s) ? Imkeren.raten(p, s) > 0 ? 0 : 1 : 2;
                    b = Verzamelen.positie(p, s);
                } else {
                    Grondstoffen.Node n = gs.bekend(s.id());
                    boolean vol = n == null || nu >= n.klaar();
                    rang = !vol ? 3 : n != null && n.pos() != null ? 0 : 1;
                    b = n != null && n.pos() != null ? n.pos() : Grondstoffen.blokPos(g.soort(), s.posities().get(0));
                }
                if (rang < besteRang || rang == besteRang && b.distToCenterSqr(p.position()) < beste.distToCenterSqr(p.position())) {
                    besteRang = rang;
                    beste = b;
                }
            }
        }
        if (beste != null) {
            return new Punt(beste, g.soort() == NodeSoort.KORF ? besteRang != 1 : besteRang < 3);
        }
        BlockPos a = g.anker();
        return a == null ? null : new Punt(a, true);
    }

    // ---- the rows ------------------------------------------------------------------------------------------------------------------------

    /**
     * One group as the screens draw it ({@code client/PlekRij}): {@code dicht} (a reason: nothing else is told) or id, name, kind,
     * craft, level + yours, state, map point and whether the tracker points at it.
     */
    public static CompoundTag rij(ServerPlayer p, Groep g) {
        CompoundTag t = new CompoundTag();
        String dicht = dicht(p, g);
        t.putString("dicht", dicht);
        t.putString("soort", g.soort().naamKey());
        if (!dicht.isEmpty()) {
            return t;
        }
        t.putString("id", g.id());
        t.putString("n", naamKey(g));
        t.putString("amb", g.ambacht().naamKey());
        t.putInt("lv", Verzamelen.nodig(g));
        t.putInt("jij", AmbachtData.level(p, g.ambacht()));
        t.putInt("st", staat(p, g));
        t.putBoolean("korf", g.soort() == NodeSoort.KORF);
        BlockPos b = kaartpunt(p.level().getServer(), g);
        if (b != null) {
            t.putLong("pos", b.asLong());
            t.putBoolean("wijs", g.id().equals(wijst(p)));
        }
        return t;
    }

    /** The row of a group in the Verkenningsboek: its name shows only (and always) when the player knows its area. */
    private static void boekRij(ServerPlayer p, Groep g, CompoundTag rij) {
        CompoundTag t = rij(p, g);
        boolean dicht = !t.getStringOr("dicht", "").isEmpty();
        rij.putBoolean("g", dicht);
        rij.remove("h");
        rij.remove("ha");
        if (dicht) {
            rij.remove("n");   // (not even the key goes to the client)
        }
        rij.put("plek", t);
    }

    public static String naamKey(Groep g) {
        return "vadsrijk.ambacht.groep." + g.id();
    }

    // ---- pointing at one ------------------------------------------------------------------------------------------------------------------

    /** The group the tracker points at ("" = none). */
    public static String wijst(ServerPlayer p) {
        return AmbachtData.tag(p).getStringOr(WIJS, "");
    }

    /** A click on a row: point at this group; the same one again = off. False: an unknown or still hidden group. */
    public static boolean wijs(ServerPlayer p, String id) {
        Groep g = AmbachtPlekken.groep(id);
        if (g == null || g.anker() == null || !dicht(p, g).isEmpty()) {
            return false;
        }
        boolean uit = id.equals(wijst(p));
        if (uit) {
            AmbachtData.tag(p).remove(WIJS);
        } else {
            AmbachtData.tag(p).putString(WIJS, id);
        }
        p.sendOverlayMessage((uit ? Component.translatable(T + "wijs.uit") : Component.translatable(T + "wijs.aan", Component.translatable(naamKey(g))))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** After a harvest (or a hive emptied) here: found, and the arrow is done. */
    static void geoogst(ServerPlayer p, Groep g) {
        if (g.id().equals(wijst(p))) {
            AmbachtData.tag(p).remove(WIJS);
        }
    }

    /** {@link NpcVolg#EXTRA}: the tracker line of the group pointed at (never breaks the tracker). */
    @Nullable
    static NpcPayloads.VolgRegel volgRegel(ServerPlayer p) {
        try {
            return maakRegel(p);
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("ambacht: aanwijzen {}", wijst(p), e);
            AmbachtData.tag(p).remove(WIJS);
            return null;
        }
    }

    @Nullable
    private static NpcPayloads.VolgRegel maakRegel(ServerPlayer p) {
        String id = wijst(p);
        Groep g = id.isEmpty() ? null : AmbachtPlekken.groep(id);
        Punt pt = g == null || !dicht(p, g).isEmpty() ? null : punt(p, g);
        if (pt == null) {
            return null;
        }
        int lv = AmbachtData.level(p, g.ambacht()), nodig = Verzamelen.nodig(g);
        Component ambacht = Component.translatable(g.ambacht().naamKey());
        Component extra = lv < nodig ? Component.translatable(T + "volg.laag", ambacht, nodig, lv).withStyle(ChatFormatting.RED)
                : pt.vol() ? null : Component.translatable(T + (g.soort() == NodeSoort.KORF ? "volg.wacht" : "volg.leeg")).withStyle(ChatFormatting.GRAY);
        Component zone = PiepHaken.is(g) ? Component.translatable("vadsrijk.pp_ambacht.naam") : ZonePoort.zoneNaam(g.zone());
        // (the id starts with pp_ in the Paradise: its route then goes through the tunnel)
        QuestStap s = QuestStap.reis(p, new QuestStap(PiepHaken.is(g) ? "pp_ambacht_plek" : "ambacht_plek", false, Component.translatable(naamKey(g)),
                Component.translatable(T + (g.soort() == NodeSoort.KORF ? "volg.wat.korf" : "volg.wat"), Component.translatable(g.soort().naamKey())),
                Component.translatable(T + "volg.waar", zone, pt.pos().getX(), pt.pos().getZ()), pt.pos(), extra));
        return new NpcPayloads.VolgRegel(s.quest(), false, s.titel(), s.wat(), s.waar(), Optional.ofNullable(s.extra()), Optional.ofNullable(s.doel()));
    }
}
