package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhwinter.tekenen.TekenPixels;
import nl.juiced.guhs.feature.guhwinter.tekenen.Tekeningen;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;

/**
 * Zone 8, the coat of arms, server side (SPELEN 9): one per ACCOUNT ({@link Z8WapenData}), drawn in the Guhwinter editor on 32 x 32
 * (quest action {@code z8_wapen:teken}, later from the Garderobe). The server checks size, form and tempo (Guhwinter's: one save per 2 s,
 * 20 per 10 minutes). A first save gives the cloak {@code kaap:wapen}; every save melds {@code z8spel wapen:gemaakt}.
 * <ul>
 *   <li><b>Banners</b> ({@link WapenVaandelBlok}): by a castle gate yours flies once that order knighted you, in the halls once you hung it
 *   there yourself (click it, or crouch under it), on the field every knight of the server in order. All per viewer, client side.</li>
 *   <li><b>Per character</b> ({@code SpelerData.extra("z8wapen")}): {@code zalen} (bits of {@link #ORDES}: hung in this hall),
 *   {@code geteld} (counted for z8_s06_vaandel).</li>
 *   <li><b>Trompetje</b> announces whoever has arms, and is always wrong; a knight of all three orders gets trumpets at the gates.</li>
 * </ul>
 */
public final class Z8Wapens {
    private static final Logger LOG = LogUtils.getLogger();
    public static final String K = "vadsrijk.z8wapen.", DATA = "z8wapen", BRON = "wapen:eigen", QUEST_VAANDEL = "z8_s06_vaandel", TROMPETJE = "z8_trompetje";
    public static final Cosmetica.Ding KAAP = Cosmetica.registreer(new Cosmetica.Ding("kaap:wapen", Cosmetica.Soort.KAAP, BRON, null, 0, Z8Ids.ZONE));
    /** The bits of {@link #staat}. */
    public static final List<String> ORDES = List.of("hert", "zwaan", "beer");
    /** The bit of the moles: the ankle-high fifth banner. */
    public static final int MOL = 8, ALLE_DRIE = 7;
    /** How many different wrong things Trompetje calls. */
    public static final int ROEPEN = 20;
    private static final long GROET_PAUZE_MS = 5 * 60_000L, VRAAG_VENSTER_MS = 10_000;
    private static final int VRAAG_MAX = 120;

    /** Tests: these positions belong to this order. */
    static final Map<BlockPos, String> TEST_ORDE = new ConcurrentHashMap<>();

    private static final Map<UUID, Integer> SESSIES = new HashMap<>();
    private static final Map<UUID, long[]> VRAGEN = new HashMap<>();
    private static final Map<UUID, Z8WapenPayloads.Staat> GESTUURD = new HashMap<>();
    /** [0] last greeting at a gate, [1] last call of Trompetje (millis), [2] 1 = still at that gate. */
    private static final Map<UUID, long[]> GROETEN = new HashMap<>();
    private static int volgende = 1;

    private Z8Wapens() {
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------------------

    @Nullable
    public static Wapen van(MinecraftServer s, UUID account) {
        return Z8WapenData.van(s).get(account);
    }

    @Nullable
    public static Wapen van(ServerPlayer p) {
        return van(p.level().getServer(), p.getUUID());
    }

    /** Opens the editor: your own arms, or Verfje's sandwich to start with. */
    public static void open(ServerPlayer p) {
        Wapen w = van(p);
        int token = volgende++;
        SESSIES.put(p.getUUID(), token);
        Z8WapenPayloads.stuur(p, new Z8WapenPayloads.Open(token, (w == null ? WapenVorm.SCHILD : w.vorm()).ordinal(),
                TekenPixels.pak(w == null ? Boterham.teken() : w.pixels()), w == null || w.armschild()));
    }

    /** The token of this player's open editor, or 0. */
    static int token(ServerPlayer p) {
        return SESSIES.getOrDefault(p.getUUID(), 0);
    }

    /** True when it was saved. */
    static boolean opslaan(ServerPlayer p, int token, int vorm, byte[] pak) {
        if (token == 0 || token(p) != token) {
            return weiger(p, token, "guhwinter.tekenen.fout.sessie");
        }
        int[] px = Wapen.pakUit(pak);
        if (px == null || vorm < 0 || vorm >= WapenVorm.values().length) {
            return weiger(p, token, "guhwinter.tekenen.fout.kapot");
        }
        if (TekenPixels.isLeeg(px)) {
            return weiger(p, token, K + "fout.leeg");
        }
        if (!Tekeningen.magOpslaan(p.getUUID())) {
            return weiger(p, token, "guhwinter.tekenen.fout.rustig");
        }
        SESSIES.remove(p.getUUID());
        MinecraftServer server = p.level().getServer();
        Z8WapenData data = Z8WapenData.van(server);
        long nu = System.currentTimeMillis();
        Wapen oud = data.get(p.getUUID());
        String naam = p.getGameProfile().name();
        data.zet(oud == null ? new Wapen(p.getUUID(), naam, 1, nu, nu, WapenVorm.van(vorm), px, true, 0) : oud.opnieuw(naam, WapenVorm.van(vorm), px, nu));
        LOG.info("z8 wapen: {} ({}) drew version {}", naam, p.getUUID(), data.get(p.getUUID()).versie());
        ridder(p);
        verspreid(server, data.get(p.getUUID()).rij());
        Z8WapenPayloads.stuur(p, new Z8WapenPayloads.Antwoord(token, true, ""));
        p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8f, 1.2f);
        p.sendSystemMessage(Component.translatable(K + (oud == null ? "gemaakt" : "veranderd")).withStyle(ChatFormatting.LIGHT_PURPLE));
        Kledingkast.geefBron(p, BRON);
        NpcApi.meld(p, Z8Ids.MELD_SPEL, "wapen:gemaakt");
        return true;
    }

    private static boolean weiger(ServerPlayer p, int token, String sleutel) {
        Z8WapenPayloads.stuur(p, new Z8WapenPayloads.Antwoord(token, false, sleutel));
        return false;
    }

    static void annuleer(ServerPlayer p, int token) {
        if (token(p) == token) {
            SESSIES.remove(p.getUUID());
        }
    }

    /** From the Garderobe: only who already has arms (the first time is with Verfje). */
    static void doe(ServerPlayer p, String wat) {
        if (van(p) == null) {
            return;
        }
        switch (wat) {
            case "teken" -> open(p);
            case "aan", "uit" -> zetArmschild(p, wat.equals("aan"));
            default -> {
            }
        }
    }

    public static void zetArmschild(ServerPlayer p, boolean aan) {
        MinecraftServer s = p.level().getServer();
        Wapen w = van(p);
        if (w != null && w.armschild() != aan) {
            Wapen n = w.metArmschild(aan);
            Z8WapenData.van(s).zet(n);
            verspreid(s, n.rij());
        }
    }

    static void vraag(ServerPlayer p, UUID maker) {
        long nu = System.currentTimeMillis();
        long[] v = VRAGEN.computeIfAbsent(p.getUUID(), k -> new long[]{nu, 0});
        if (nu - v[0] > VRAAG_VENSTER_MS) {
            v[0] = nu;
            v[1] = 0;
        }
        if (++v[1] <= VRAAG_MAX) {   // (else the client asks again in a little while)
            Z8WapenPayloads.stuur(p, data(p.level().getServer(), maker));
        }
    }

    static Z8WapenPayloads.Data data(MinecraftServer s, UUID maker) {
        Wapen w = van(s, maker);
        return w == null ? new Z8WapenPayloads.Data(maker, 0, 0, new byte[0])
                : new Z8WapenPayloads.Data(maker, w.versie(), w.vorm().ordinal(), TekenPixels.pak(w.pixels()));
    }

    static Z8WapenPayloads.Lijst lijst(MinecraftServer s) {
        return new Z8WapenPayloads.Lijst(true, Z8WapenData.van(s).alle().stream().map(Wapen::rij).toList());
    }

    private static void verspreid(MinecraftServer s, Z8WapenPayloads.Rij r) {
        Z8WapenPayloads.Lijst l = new Z8WapenPayloads.Lijst(false, List.of(r));
        s.getPlayerList().getPlayers().forEach(p -> Z8WapenPayloads.stuur(p, l));
    }

    /** OP: these arms are gone (the account may draw new ones). */
    static boolean wis(MinecraftServer s, UUID account) {
        Wapen w = van(s, account);
        if (w == null) {
            return false;
        }
        Z8WapenData.van(s).wis(account);
        verspreid(s, new Z8WapenPayloads.Rij(account, w.naam(), 0, false, 0));
        ServerPlayer p = s.getPlayerList().getPlayer(account);
        if (p != null) {
            Kledingkast.vergeet(p, KAAP.id());
        }
        return true;
    }

    static void login(ServerPlayer p) {
        Z8WapenPayloads.stuur(p, lijst(p.level().getServer()));
        GESTUURD.remove(p.getUUID());
        stuurStaat(p);
        if (van(p) != null) {
            Kledingkast.geefBron(p, BRON);
        }
    }

    static void uitgelogd(UUID u) {
        SESSIES.remove(u);
        VRAGEN.remove(u);
        GESTUURD.remove(u);
        GROETEN.remove(u);
    }

    static void wisAlles() {
        SESSIES.clear();
        VRAGEN.clear();
        GESTUURD.clear();
        GROETEN.clear();
    }

    // ---- the banners ------------------------------------------------------------------------------------------------------------------

    private static CompoundTag extra(ServerPlayer p) {
        return Spelers.data(p).extra(DATA);
    }

    /** Where this character's banners fly: poorten = the orders that knighted you (+ {@link #MOL}), zalen = the halls you hung it in. */
    public static Z8WapenPayloads.Staat staat(ServerPlayer p) {
        int poorten = 0;
        for (int i = 0; i < ORDES.size(); i++) {
            if (Questlog.vlag(p, "z8_" + ORDES.get(i))) {
                poorten |= 1 << i;
            }
        }
        if (Questlog.vlag(p, Z8Ids.VLAG_MOL_BOVEN)) {
            poorten |= MOL;
        }
        return new Z8WapenPayloads.Staat(poorten, extra(p).getIntOr("zalen", 0));
    }

    static void stuurStaat(ServerPlayer p) {
        Z8WapenPayloads.Staat st = staat(p);
        if (!st.equals(GESTUURD.put(p.getUUID(), st))) {
            Z8WapenPayloads.stuur(p, st);
        }
    }

    /** Knighted and with arms: in the row of honour from now on. */
    static void ridder(ServerPlayer p) {
        Wapen w = van(p);
        if (w != null && w.ridder() == 0 && (staat(p).poorten() & ALLE_DRIE) != 0) {
            Wapen n = w.metRidder(System.currentTimeMillis());
            Z8WapenData.van(p.level().getServer()).zet(n);
            verspreid(p.level().getServer(), n.rij());
        }
    }

    /** The order whose castle this is (the nearest {@code z8_vaandel_<orde>_n} spot); both sides. */
    public static String orde(BlockPos pos) {
        String test = TEST_ORDE.get(pos);
        if (test != null) {
            return test;
        }
        String beste = ORDES.get(0);
        double d = Double.MAX_VALUE;
        for (Map.Entry<String, BlockPos> e : Z8WereldPlekken.ALLE.entrySet()) {
            String[] t = e.getKey().split("_");
            if (t.length == 4 && t[1].equals("vaandel") && ORDES.contains(t[2])) {
                double dx = e.getValue().getX() - pos.getX(), dz = e.getValue().getZ() - pos.getZ(), n = dx * dx + dz * dz;
                if (n < d) {
                    d = n;
                    beste = t[2];
                }
            }
        }
        return beste;
    }

    /** Hangs your banner in the hall of this order. True = it hangs (now or already). */
    public static boolean hang(ServerPlayer p, String orde) {
        int i = ORDES.indexOf(orde);
        if (i < 0) {
            return false;
        }
        int bit = 1 << i;
        Component burcht = Component.translatable("vadsrijk.kern.gebied.z8_" + (i == 0 ? "hertenburcht" : i == 1 ? "zwanenburcht" : "berenburcht"));
        if (van(p) == null) {
            p.sendOverlayMessage(Component.translatable(K + "vaandel.geen_wapen").withStyle(ChatFormatting.GOLD));
            return false;
        }
        if ((staat(p).poorten() & bit) == 0) {
            p.sendOverlayMessage(Component.translatable(K + "vaandel.geen_ridder", burcht).withStyle(ChatFormatting.GOLD));
            return false;
        }
        CompoundTag e = extra(p);
        boolean nieuw = (e.getIntOr("zalen", 0) & bit) == 0;
        if (nieuw) {
            e.putInt("zalen", e.getIntOr("zalen", 0) | bit);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1f, 0.8f);
            stuurStaat(p);
        }
        p.sendOverlayMessage(Component.translatable(K + (nieuw ? "vaandel.hangt" : "vaandel.hangt_al"), burcht).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (NpcApi.questActief(p, QUEST_VAANDEL)) {
            int geteld = e.getIntOr("geteld", 0);
            if (geteld == ALLE_DRIE) {
                geteld = 0;   // (counted all three and the quest still runs: it was started over)
            }
            if ((geteld & bit) == 0) {   // (a hall where it already hung before the quest counts as well: click it once)
                e.putInt("geteld", geteld | bit);
                NpcApi.meld(p, Z8Ids.MELD_SPEL, "wapen:vaandel");
            }
        } else {
            e.remove("geteld");
        }
        return true;
    }

    /** A click on a banner. */
    static void klik(ServerPlayer p, BlockPos pos, WapenVaandelBlok.Soort soort, int nummer) {
        switch (soort) {
            case ZAAL -> hang(p, orde(pos));
            case EER -> {
                List<Wapen> l = Z8WapenData.van(p.level().getServer()).ridders();
                p.sendOverlayMessage(nummer < l.size() ? Component.translatable(K + "eer.van", l.get(nummer).naam()) : Component.translatable(K + "eer.leeg"));
            }
            case POORT -> {
                boolean jij = van(p) != null && (staat(p).poorten() & 1 << ORDES.indexOf(orde(pos))) != 0;
                int bit = 1 << ORDES.indexOf(orde(pos));
                if (jij && NpcApi.questActief(p, QUEST_VAANDEL) && (extra(p).getIntOr("geteld", 0) & bit) == 0) {   // 1.12.4 (Luc)
                    p.sendOverlayMessage(Component.translatable(K + "poort.naar_zaal").withStyle(ChatFormatting.GOLD));
                } else {
                    p.sendOverlayMessage(Component.translatable(K + (jij ? "poort.jij" : "poort.leeg")));
                }
            }
            case MOL -> p.sendOverlayMessage(Component.translatable(K + (van(p) != null && (staat(p).poorten() & MOL) != 0 ? "mol.jij" : "mol.leeg")));
        }
    }

    /** Crouching under a hall banner hangs yours too (they hang high). */
    private static void hurk(ServerPlayer p) {
        for (Map.Entry<String, BlockPos> e : Z8WereldPlekken.ALLE.entrySet()) {
            BlockPos b = e.getValue();
            if (!e.getKey().startsWith("z8_vaandel_") || Math.abs(b.getX() + 0.5 - p.getX()) > 4 || Math.abs(b.getZ() + 0.5 - p.getZ()) > 4
                    || Math.abs(b.getY() - p.getY()) > 10) {
                continue;
            }
            BlockState s = p.level().getBlockState(b);
            if (s.getBlock() instanceof WapenVaandelBlok && s.getValue(WapenVaandelBlok.SOORT) == WapenVaandelBlok.Soort.ZAAL) {
                String o = orde(b);
                int bit = 1 << ORDES.indexOf(o);
                boolean telt = NpcApi.questActief(p, QUEST_VAANDEL) && (extra(p).getIntOr("geteld", 0) & bit) == 0;
                if ((staat(p).zalen() & bit) == 0 || telt) {
                    hang(p, o);
                }
                return;
            }
        }
    }

    // ---- Trompetje and the trumpets -----------------------------------------------------------------------------------------------------

    /** What Trompetje thinks is on your arms (1..{@link #ROEPEN}): never right, he can't see it. */
    public static Component roep(int n) {
        return Component.translatable(K + "roep", Component.translatable(K + "roep." + n));
    }

    private static void roepOm(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable(K + "trompetje", roep(1 + p.getRandom().nextInt(ROEPEN))).withStyle(ChatFormatting.GOLD));
    }

    /** Trumpets now? A knight of all three, once per visit and not within five minutes of the last time. */
    static boolean groet(ServerPlayer p, boolean bijPoort, long nu) {
        long[] g = GROETEN.computeIfAbsent(p.getUUID(), k -> new long[3]);
        if (!bijPoort) {
            g[2] = 0;
            return false;
        }
        if (g[2] == 1 || (staat(p).poorten() & ALLE_DRIE) != ALLE_DRIE) {
            return false;
        }
        g[2] = 1;
        if (nu - g[0] < GROET_PAUZE_MS) {
            return false;
        }
        g[0] = nu;
        return true;
    }

    private static void tickSpeler(ServerPlayer p) {
        stuurStaat(p);
        ridder(p);
        if (VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) != VadsrijkZones.Zone.Z8) {
            return;
        }
        if (p.isShiftKeyDown()) {
            hurk(p);
        }
        long[] g = GROETEN.computeIfAbsent(p.getUUID(), k -> new long[3]);
        double straal = g[2] == 1 ? 60 : 14;   // (a visit ends 60 blocks away)
        boolean poort = false;
        for (String o : ORDES) {
            BlockPos b = Z8WereldPlekken.plek("z8_" + o + "_poort");
            poort |= b != null && b.closerToCenterThan(p.position(), straal);
        }
        long nu = System.currentTimeMillis();
        if (groet(p, poort, nu)) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(), SoundSource.NEUTRAL, 0.7f, 1.3f);
            p.sendSystemMessage(Component.translatable(K + "groet").withStyle(ChatFormatting.LIGHT_PURPLE));
            roepOm(p);
        } else if (nu - g[1] > GROET_PAUZE_MS && van(p) != null
                && !p.level().getEntitiesOfClass(RijkGuh.class, p.getBoundingBox().inflate(9), r -> r.npcId().equals(TROMPETJE)).isEmpty()) {
            g[1] = nu;
            roepOm(p);
        }
    }

    static void tick(MinecraftServer s) {
        if (s.getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (Vadsrijk.in(p)) {
                tickSpeler(p);
            }
        }
    }
}
