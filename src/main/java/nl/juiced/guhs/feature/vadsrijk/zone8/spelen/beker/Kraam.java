package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.vadsrijk.economie.Post;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * De Lintjeskraam (Madam Lint): everything for ribbons, on the talking screen. Only looks: effects, deco for home (by post). Other slices
 * add theirs with {@link #voegToe} (rijden: coats and saddlecloths; wapen: frames). Text {@code vadsrijk.z8spelen.kraam.<id>} names the
 * price too (a gametest checks it).
 */
public final class Kraam {
    public static final String NPC = "z8_lint", SLEUTEL = "vr_z8_kraam";
    public static final int PER_BLAD = 5;
    private static final int MEER = 900, DICHT = 901;
    public static final String PLOF = "plof:slagroom", SPOOR = "spoor:lintjes";

    /** One thing for sale; {@code heeft} = already owned (once only), null = as often as you like. */
    public record Waar(String id, int prijs, @Nullable Predicate<ServerPlayer> heeft, Consumer<ServerPlayer> geef) {
        public String tekstKey() {
            return Z8SpelKern.K + "kraam." + id;
        }
    }

    private static final List<Waar> WAREN = new CopyOnWriteArrayList<>();
    private static final Map<UUID, Integer> BLAD = new ConcurrentHashMap<>();

    private Kraam() {
    }

    public static void voegToe(Waar w) {
        WAREN.add(w);
    }

    public static List<Waar> waren() {
        return List.copyOf(WAREN);
    }

    public static void init() {
        Cosmetica.registreer(new Cosmetica.Ding(PLOF, Cosmetica.Soort.PLOF, "geheim:z8_lintjes", null, 0, Garderobe.VERBORGEN));
        Cosmetica.registreer(new Cosmetica.Ding(SPOOR, Cosmetica.Soort.SPOOR, "geheim:z8_lintjes", null, 0, Garderobe.VERBORGEN));
        cosmetisch("plof_slagroom", 40, PLOF);
        cosmetisch("spoor_lintjes", 60, SPOOR);
        vacht("vacht_moorkop", 80, "vacht:ridderpaard:moorkop");   // (slice rijden's coats; not there = not for sale)
        vacht("vacht_goudvos", 80, "vacht:ridderpaard:goudvos");
        vacht("vacht_zuurstok", 60, "vacht:zeepkist:zuurstok");
        for (int i = 0; i < Z8SpelenRegistry.DECO.size(); i++) {
            var blok = Z8SpelenRegistry.DECO.get(i);
            voegToe(new Waar(blok.getId().getPath().replace("vr_z8_deco_", "deco_"), Z8SpelenRegistry.DECO_PRIJS[i], null, p -> {
                Post.stuur(p, new ItemStack(blok.get().asItem()));
                p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "kraam.post").withStyle(ChatFormatting.LIGHT_PURPLE));
            }));
        }
        QuestMotor.EXTRA.computeIfAbsent(NPC, k -> new CopyOnWriteArrayList<>())
                .add(new QuestMotor.ExtraOptie(Z8SpelKern.K + "optie.kraam", p -> true, p -> open(p, 0)));
        Praat.luister(SLEUTEL, Kraam::antwoord);
    }

    private static void cosmetisch(String id, int prijs, String ding) {
        voegToe(new Waar(id, prijs, p -> Kledingkast.heeft(p, ding), p -> Kledingkast.ontgrendel(p, ding, true)));
    }

    private static void vacht(String id, int prijs, String sleutel) {
        voegToe(new Waar(id, prijs, p -> {
            var v = Uiterlijk.vanSleutel(sleutel);
            return v == null || Aankleden.heeft(p, v);
        }, p -> Aankleden.geef(p, sleutel)));
    }

    /** What this player can still buy. */
    static List<Waar> voor(ServerPlayer p) {
        List<Waar> l = new ArrayList<>();
        for (Waar w : WAREN) {
            if (w.heeft() == null || !w.heeft().test(p)) {
                l.add(w);
            }
        }
        return l;
    }

    public static void open(ServerPlayer p, int blad) {
        List<Waar> l = voor(p);
        int bladen = Math.max(1, (l.size() + PER_BLAD - 1) / PER_BLAD);
        blad = Math.floorMod(blad, bladen);
        BLAD.put(p.getUUID(), blad);
        List<Praat.Optie> o = new ArrayList<>();
        for (int i = blad * PER_BLAD; i < Math.min(l.size(), (blad + 1) * PER_BLAD); i++) {
            o.add(new Praat.Optie(WAREN.indexOf(l.get(i)), l.get(i).tekstKey()));
        }
        if (bladen > 1) {
            o.add(new Praat.Optie(MEER, Z8SpelKern.K + "kraam.meer"));
        }
        o.add(new Praat.Optie(DICHT, Z8SpelKern.K + "kraam.dicht"));
        Praat.scene(p, SLEUTEL, List.of(BekerNpcs.regel(p, NPC, "kraam.open", Lintjes.aantal(p))), o.toArray(new Praat.Optie[0]));
    }

    private static void antwoord(ServerPlayer p, @Nullable Entity spreker, int optie) {
        if (optie == MEER) {
            open(p, BLAD.getOrDefault(p.getUUID(), 0) + 1);
        } else if (optie == DICHT) {
            Praat.sluit(p);
        } else if (optie >= 0 && optie < WAREN.size()) {
            koop(p, WAREN.get(optie));
            open(p, BLAD.getOrDefault(p.getUUID(), 0));
        }
    }

    /** True when it was bought. */
    public static boolean koop(ServerPlayer p, Waar w) {
        if (w.heeft() != null && w.heeft().test(p)) {
            return false;
        }
        if (!Lintjes.neem(p, w.prijs())) {
            p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "kraam.tekort", w.prijs(), Lintjes.aantal(p)).withStyle(ChatFormatting.RED));
            return false;
        }
        w.geef().accept(p);
        Potje.geluid(p, Holder.direct(SoundEvents.PLAYER_LEVELUP), 0.6f, 1.6f);
        return true;
    }
}
