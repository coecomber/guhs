package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.SpelBlok;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Effect;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/** De Kleren van de Guheizer: the seven fitting mirrors (wear that outfit five minutes) and the climbing course in the wardrobe (on time). */
public final class Z9Kast {
    public static final int PAKTIJD = 20 * 60 * 5, KLIMTIJD = 20 * 60 * 4;
    /** Name of the outfit (lang {@code pak.<naam>}), what it is made of (first known id of every list), the dye. */
    record Pak(String naam, List<List<String>> dingen, int verf) {
    }

    /** In the order of the mirrors. "leen:" = a piece of slice spullen on loan; without that slice the older look behind it is used. */
    static final List<Pak> PAKKEN = List.of(
            new Pak("keizerlijk", List.of(List.of("kaap:knuffelorde"), List.of("accessoire:kristaltiara")), 0xC83A4A),
            new Pak("kwakkend", List.of(List.of("leen:snavel", "accessoire:oortjes"), List.of("leen:zwanenvleugels", "vleugel:pluis")), 0xF4E06A),
            new Pak("zwierig", List.of(List.of("kaap:sterren"), List.of("leen:guhbinhoed", "accessoire:feestmuts"), List.of("leen:linkerlaarzen")), 0x3F6FD0),
            new Pak("eerlijk", List.of(List.of("leen:onderbroek", "accessoire:strikje"), List.of("leen:naamkaartje")), 0xFFC8D8),
            new Pak("belegen", List.of(List.of("kaap:honingraat"), List.of("accessoire:honingkroon")), 0xF2C04A),
            new Pak("geleerd", List.of(List.of("kaap:reis"), List.of("leen:slaapmuts", "accessoire:lampionspeld")), 0x5A4636),
            new Pak("kikkerlijk", List.of(List.of("leen:papierenkroon", "accessoire:paddenhoedje"), List.of("kaap:mos")), 0x6CC85A));

    private Z9Kast() {
    }

    static void init() {
        SpelBlok.KLIKS.put(SpelBlok.Soort.PASKAART, (p, pos, st) -> spiegel(p, pos));
        SpelBlok.KLIKS.put(SpelBlok.Soort.KLIMVLAG, (p, pos, st) -> klim(p));
    }

    static void spiegel(ServerPlayer p, BlockPos pos) {
        List<String> ids = new ArrayList<>();
        for (int k = 1; k <= PAKKEN.size(); k++) {
            ids.add("z9_10_spiegel_" + k);
        }
        String id = Z9Plek.dichtst(Vec3.atBottomCenterOf(pos), 6, ids);
        if (id != null) {
            draag(p, ids.indexOf(id));
        }
    }

    /** Put on outfit {@code i}; the same one again = take it off. */
    public static boolean draag(ServerPlayer p, int i) {
        if (!Z9Dag.na(p, "z9_gh1_niets")) {
            Z9Taak.balk(p, "pak.nog");
            return false;
        }
        Pak k = PAKKEN.get(i);
        if (Z9Effect.heeft(p, "pak") && Z9Dag.data(p).getIntOr("pak", -1) == i) {
            Z9Effect.stop(p, "pak", Z9Stop.ZELF);
            return true;
        }
        Z9Dag.data(p).putInt("pak", i);
        Z9Effect.stop(p, "zwaan", Z9Stop.ZELF);
        Z9Effect.start(p, new Z9Leen("pak", PAKTIJD, k.dingen(), k.verf()) {
            @Override
            protected void uit(ServerPlayer x, Z9Stop r) {
                super.uit(x, r);
                Z9Taak.balk(x, "pak.uit");
            }
        });
        Z9Dag.gespeeld(p, "passpiegel");
        Z9Taak.geluid(p, SoundEvents.ARMOR_EQUIP_LEATHER, 1f, 1.2f);
        Z9Taak.zeg(p, "pak.aan", net.minecraft.network.chat.Component.translatable(Z9Taak.K + "pak." + k.naam()));
        Z9Taak.balk(p, "pak.zin." + k.naam());
        return true;
    }

    // ---- the climb -----------------------------------------------------------------------------------------------------------------------------

    public static boolean klim(ServerPlayer p) {
        return Z9Taak.start(p, new Klim());
    }

    /** From the foot of the tape, over the top hat box, to the end of the ribbon. */
    static final class Klim extends Z9Taak {
        private boolean doos;

        Klim() {
            super("klim", Z9Plek.nodig("z9_10_klim_start"), 45);
        }

        @Override
        protected void begin(ServerPlayer p) {
            zeg(p, "klim.uitleg");
        }

        @Override
        protected boolean stap(ServerPlayer p) {
            if (tik % 20 == 0) {
                balk(p, doos ? "klim.lint" : "klim.doos", tijd(tik));
            }
            if (!doos && Z9Plek.bij(p.position(), "z9_10_klim_doos", 2.6)) {
                doos = true;
                geluid(p, SoundEvents.NOTE_BLOCK_BELL, 0.8f, 1.2f);
            }
            if (doos && Z9Plek.bij(p.position(), "z9_10_klim_top", 2.4)) {
                return true;
            }
            if (tik > KLIMTIJD) {
                balk(p, "klim.tijd");
                Z9Taak.stop(p, Z9Stop.ZELF);
            }
            return false;
        }

        @Override
        protected void klaar(ServerPlayer p, Z9Stop r) {
            if (r == Z9Stop.KLAAR) {
                nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Borden.zet(p, "klim", tik);
                boolean best = Z9Dag.record(p, "klim", tik, true);
                zeg(p, best ? "klim.best" : "klim.klaar", tijd(tik), tijd(Z9Dag.best(p, "klim")));
                geluid(p, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
            }
        }
    }
}
