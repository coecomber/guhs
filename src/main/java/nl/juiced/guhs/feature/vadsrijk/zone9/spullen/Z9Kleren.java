package nl.juiced.guhs.feature.vadsrijk.zone9.spullen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.KledingData;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 9: the clothes of the tales, looks only (no stats). The six hats ({@link #HOOFD}) are ordinary {@link Cosmetica} head accessories;
 * what is worn elsewhere has its own three places here ({@link Plek}: feet, legs, chest, all at once), in the same account store
 * ({@link KledingData}: "z9heeft", "z9keuze"), and shows everywhere, like the wardrobe's other cosmetics.
 * <p><b>On loan</b> ({@link #leen}): any piece, or the swan's wings of the Spiegelwater, for a number of seconds (not stored; gone on logout and
 * when you leave the Vadsrijk). Quest action {@code z9_leen:<id>:<seconds>} ({@code z9_leen:weg} takes everything back).
 */
public final class Z9Kleren {
    public static final String P = "vadsrijk.z9spullen.";
    public static final String VLEUGELS = "zwanenvleugels";

    public enum Plek {
        VOETEN, BENEN, BORST,
        /** Only on loan. */
        RUG;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** @param sprookje the tale whose closing line gives it ("" = only on loan) */
    public record Stuk(String id, Plek plek, String sprookje) {
        public String naamKey() {
            return P + "kleren." + id;
        }
    }

    public static final Map<String, Stuk> STUKKEN = new LinkedHashMap<>();
    /** The hats: id -> tale. Cosmetic id: {@link #hoofdId}. */
    public static final Map<String, String> HOOFD = new LinkedHashMap<>();
    /** The hidden tale: its hat stays "???" in the list. */
    private static final String GEHEIM = "geheim:z9_doorn";

    static {
        for (Stuk s : List.of(new Stuk("muiltje", Plek.VOETEN, "balzaal"), new Stuk("linkerlaarzen", Plek.VOETEN, "laars"), new Stuk("onderbroek", Plek.BENEN, "guheizer"),
                new Stuk("naamkaartje", Plek.BORST, "repel"), new Stuk(VLEUGELS, Plek.RUG, ""))) {
            STUKKEN.put(s.id(), s);
        }
        HOOFD.put("staartlint", "toren");
        HOOFD.put("slaapmuts", "doorn");
        HOOFD.put("guhbinhoed", "guhbin");
        HOOFD.put("rodekap", "oma");
        HOOFD.put("papierenkroon", "kikker");
        HOOFD.put("snavel", "lelijk");
    }

    private static final Map<UUID, Map<String, Long>> LENING = new ConcurrentHashMap<>();

    private Z9Kleren() {
    }

    public static String hoofdId(String naam) {
        return "accessoire:z9_" + naam;
    }

    /** The hats in the wardrobe's catalogue (source: the closing line's flag; the hidden one is a secret). */
    static void registreerHoofd() {
        HOOFD.forEach((naam, tale) -> Cosmetica.registreer(new Cosmetica.Ding(hoofdId(naam), Cosmetica.Soort.ACCESSOIRE,
                tale.equals("doorn") ? GEHEIM : "vlag:" + Z9Ids.slotVlag(tale), null, 0, Z9Ids.ZONE)));
    }

    // ---- unlocks ---------------------------------------------------------------------------------------------------------------------
    public static boolean heeft(ServerPlayer p, String id) {
        return KledingData.deel(p, "z9heeft").getBooleanOr(id, false);
    }

    /** Unlocks a piece for this account (with a chat line and a chime). False: no such piece, or it was there. */
    public static boolean ontgrendel(ServerPlayer p, String id, boolean melding) {
        Stuk s = STUKKEN.get(id);
        if (s == null || s.plek() == Plek.RUG || heeft(p, id)) {
            return false;
        }
        KledingData.deel(p, "z9heeft").putBoolean(id, true);
        KledingData.bewaard(p);
        if (melding) {
            p.sendSystemMessage(Component.translatable(P + "kleren.nieuw", Component.translatable(s.naamKey()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
        }
        stuurKast(p);
        return true;
    }

    /** What is worn at a place ("" = nothing). */
    public static String keuze(ServerPlayer p, Plek plek) {
        return KledingData.deel(p, "z9keuze").getStringOr(plek.id(), "");
    }

    /** Puts a piece on, or ("") takes off what is there. Only your own pieces, at their own place. */
    public static boolean kies(ServerPlayer p, String plek, String id) {
        Plek pl = null;
        for (Plek q : Plek.values()) {
            if (q.id().equals(plek) && q != Plek.RUG) {
                pl = q;
            }
        }
        if (pl == null) {
            return false;
        }
        CompoundTag k = KledingData.deel(p, "z9keuze");
        if (id.isEmpty()) {
            k.remove(pl.id());
        } else {
            Stuk s = STUKKEN.get(id);
            if (s == null || s.plek() != pl || !heeft(p, id)) {
                return false;
            }
            k.putString(pl.id(), id);
        }
        KledingData.bewaard(p);
        stuurRond(p);
        return true;
    }

    // ---- on loan ---------------------------------------------------------------------------------------------------------------------
    /** Lends a piece ({@link #STUKKEN} or a hat of {@link #HOOFD}) for some seconds (again = the time starts over). */
    public static boolean leen(ServerPlayer p, String id, int seconden) {
        if (!STUKKEN.containsKey(id) && !HOOFD.containsKey(id) || seconden < 1) {
            return false;
        }
        LENING.computeIfAbsent(p.getUUID(), u -> new ConcurrentHashMap<>()).put(id, tik(p) + seconden * 20L);
        stuurRond(p);
        return true;
    }

    public static boolean leent(ServerPlayer p, String id) {
        Map<String, Long> l = LENING.get(p.getUUID());
        return l != null && l.containsKey(id);
    }

    /** Everything on loan goes back. */
    public static void geefTerug(ServerPlayer p) {
        if (LENING.remove(p.getUUID()) != null) {
            stuurRond(p);
        }
    }

    /** Takes back what is due ({@code nu}: server ticks). */
    static void verloop(ServerPlayer p, long nu) {
        Map<String, Long> l = LENING.get(p.getUUID());
        if (l != null && l.values().removeIf(t -> t <= nu)) {
            if (l.isEmpty()) {
                LENING.remove(p.getUUID());
            }
            stuurRond(p);
        }
    }

    static long tik(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        return s == null ? 0 : s.getTickCount();
    }

    static void seconde(MinecraftServer server) {
        for (UUID u : List.copyOf(LENING.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null) {
                continue;
            }
            if (!Vadsrijk.in(p)) {
                geefTerug(p);
            } else {
                verloop(p, server.getTickCount());
            }
        }
    }

    static void uitgelogd(UUID u) {
        LENING.remove(u);
    }

    /** The quest action {@code z9_leen}: "&lt;id&gt;:&lt;seconds&gt;", "&lt;id&gt;" (a minute) or "weg". */
    static void actie(ServerPlayer p, @Nullable String arg) {
        if (arg == null || arg.isEmpty()) {
            return;
        }
        if (arg.equals("weg")) {
            geefTerug(p);
            return;
        }
        String[] a = arg.split(":");
        int sec = 60;
        try {
            sec = a.length > 1 ? Integer.parseInt(a[1]) : 60;
        } catch (NumberFormatException e) {
            // (a minute)
        }
        leen(p, a[0], sec);
    }

    // ---- what others see -------------------------------------------------------------------------------------------------------------
    /** The worn pieces: per place its id, and "leen" = what is on loan (comma separated). */
    public static CompoundTag uiterlijk(ServerPlayer p) {
        CompoundTag u = new CompoundTag();
        for (Plek pl : Plek.values()) {
            String id = keuze(p, pl);
            if (!id.isEmpty() && heeft(p, id)) {
                u.putString(pl.id(), id);
            }
        }
        Map<String, Long> l = LENING.get(p.getUUID());
        if (l != null && !l.isEmpty()) {
            List<String> ids = new ArrayList<>(l.keySet());
            ids.sort(String::compareTo);
            u.putString("leen", String.join(",", ids));
        }
        return u;
    }

    /** Own client: what this account has, and whether zone 9 is open (a closed zone's pieces stay unseen). */
    public static CompoundTag kast(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.put("heeft", KledingData.deel(p, "z9heeft").copy());
        t.putBoolean("open", ZonePoort.open() >= Z9Ids.ZONE);
        return t;
    }

    static void stuurKast(ServerPlayer p) {
        Z9KlerenPayloads.stuur(p, new Z9KlerenPayloads.Kast(kast(p)));
    }

    /** Tells every online player (this one too) what this player wears now. */
    static void stuurRond(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        if (s == null) {
            return;
        }
        Z9KlerenPayloads.Uiterlijk u = new Z9KlerenPayloads.Uiterlijk(p.getUUID(), uiterlijk(p));
        for (ServerPlayer ander : s.getPlayerList().getPlayers()) {
            Z9KlerenPayloads.stuur(ander, u);
        }
    }

    static void login(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        if (s == null) {
            return;
        }
        for (ServerPlayer ander : s.getPlayerList().getPlayers()) {
            if (ander != p) {
                Z9KlerenPayloads.stuur(p, new Z9KlerenPayloads.Uiterlijk(ander.getUUID(), uiterlijk(ander)));
            }
        }
        stuurRond(p);
        stuurKast(p);
    }

    /** Unlocks a hat in the wardrobe (the hidden one only comes this way: the wardrobe never checks a secret by itself). */
    static boolean hoofd(ServerPlayer p, String naam) {
        return Kledingkast.ontgrendel(p, hoofdId(naam), true);
    }
}
