package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.BekerNpcs;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * Drakenpension "Bij Tante Schubje" ("pension"): the guest of the day (and the other dragons to pet in the yard), the guest book, the Egg
 * that must stay warm (a cuddle a day; it never hatches in zone 8, it only winks). Tante Schubje (slice verhaal) has the choices.
 */
public final class Pension {
    public static final String P = Z8SpelKern.K + "pension.", SLEUTEL = "vr_z8_pension", SLEUTEL_KEUZE = "vr_z8_pension_keuze", NPC = "z8_schubje";
    public static final String SPOOR = "spoor:drakenvonkjes";
    /** The yard's props are there while a player is within this distance. */
    private static final double ZICHT = 72;
    private static final int[][] ERF = {{-16, 18}, {-4, 27}, {16, 28}, {14, 14}, {-12, 11}, {22, 18}, {-20, 27}, {9, 32}};

    private static final Map<UUID, Integer> KEUZE = new ConcurrentHashMap<>();
    private static final SpelProp[] ERFDRAAK = new SpelProp[8];
    private static int tik;

    private Pension() {
    }

    public static void init() {
        Z8SpelKern.registreer(new SpelSoort("pension", (s, l, seed) -> new PensionPotje(s, l, seed, GastenBoek.vandaag()), 1, SpelPlekken::pension, 60,
                () -> plek("z8_schubje", 0, 0, -3).add(0, 0, 2), new int[] {1, 2, 3}, false, 100, 3, 1));
        Cosmetica.registreer(new Cosmetica.Ding(SPOOR, Cosmetica.Soort.SPOOR, "geheim:z8_draken", null, 0, Garderobe.VERBORGEN));
        List<QuestMotor.ExtraOptie> l = QuestMotor.EXTRA.computeIfAbsent(NPC, k -> new CopyOnWriteArrayList<>());
        l.add(new QuestMotor.ExtraOptie(Z8SpelKern.K + "optie.pension", p -> !Z8SpelKern.bezig(p), p -> begin(p, GastenBoek.vandaag(), false)));
        l.add(new QuestMotor.ExtraOptie(P + "optie.ander", p -> !Z8SpelKern.bezig(p) && GastenBoek.eersteGast(p), p -> kies(p)));
        l.add(new QuestMotor.ExtraOptie(P + "optie.boek", p -> true, Pension::boek));
        l.add(new QuestMotor.ExtraOptie(P + "optie.ei", p -> true, Pension::ei));
        Praat.luister(SLEUTEL, (p, e, o) -> {
            if (Z8SpelKern.potje(p) instanceof PensionPotje w) {
                w.antwoord(p, o);
            }
        });
        Praat.luister(SLEUTEL_KEUZE, Pension::gekozen);
        nl.juiced.guhs.world.TikWacht.post("Z8Pension", e -> tick(Vadsrijk.level(e.getServer())));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            java.util.Arrays.fill(ERFDRAAK, null);
            KEUZE.clear();
        });
    }

    /** A spot of the inn: the world's own, or the place relative to its middle. */
    public static Vec3 plek(String id, double dx, double dy, double dz) {
        Vec3 v = SpelPlekken.vind(id);
        return v != null ? v : SpelPlekken.pension().add(dx, dy, dz - 8);   // (z8_pension itself stands 8 south of the inn's middle)
    }

    static Vec3 snuffel(int k) {
        int[][] s = {{-23, 33}, {-2, 34}, {23, 35}, {25, 8}};
        return plek("z8_snuffel_" + (k + 1), s[k][0], 0, s[k][1]);
    }

    // ---- starting ------------------------------------------------------------------------------------------------------------------

    /** A round with this guest. */
    static boolean begin(ServerPlayer p, int gast, boolean verhaal) {
        SpelSoort s = Z8SpelKern.soort("pension");
        String nee = Z8SpelKern.magNiet(p, s);
        if (nee != null) {
            p.sendSystemMessage(Component.translatable(nee).withStyle(ChatFormatting.GOLD));
            return false;
        }
        SpelSoort eigen = new SpelSoort(s.id(), (x, l, seed) -> new PensionPotje(x, l, seed, gast), 1, s.midden(), s.straal(), s.veilig(), s.grenzen(), false, s.minTicks(),
                s.maxScore(), s.vrijeHanden());
        Potje w = Z8SpelKern.nieuw(eigen, (ServerLevel) p.level(), List.of(p), verhaal);
        if (w == null) {
            return false;
        }
        w.begin();
        return true;
    }

    private static void kies(ServerPlayer p) {
        List<Praat.Optie> o = new ArrayList<>();
        for (int i = 0; i < GastenBoek.GASTEN.size(); i++) {
            o.add(new Praat.Optie(i, GastenBoek.GASTEN.get(i).naamKey()));
        }
        Praat.scene(p, SLEUTEL_KEUZE, List.of(BekerNpcs.regel(p, NPC, "pension.kies")), o.toArray(new Praat.Optie[0]));
    }

    private static void gekozen(ServerPlayer p, @Nullable Entity spreker, int optie) {
        if (optie >= 0 && optie < GastenBoek.GASTEN.size() && GastenBoek.eersteGast(p)) {
            Praat.sluit(p);
            begin(p, optie, false);
        }
    }

    private static void boek(ServerPlayer p) {
        net.minecraft.network.chat.MutableComponent c = Component.empty();
        for (int i = 0; i < GastenBoek.GASTEN.size(); i++) {
            c.append(i > 0 ? "\n" : "").append(Component.translatable(GastenBoek.GASTEN.get(i).naamKey())).append(" ")
                    .append(Z8SpelKern.sterren(GastenBoek.sterren(p, i)));
        }
        Praat.scene(p, SLEUTEL_KEUZE, List.of(BekerNpcs.regel(p, NPC, "pension.gastenboek", c)));
    }

    /** All eight with a star: a trail of dragon sparks (the only thing it gives). */
    static void alleAcht(ServerPlayer p) {
        if (GastenBoek.alleGasten(p) && !Kledingkast.heeft(p, SPOOR)) {
            Kledingkast.ontgrendel(p, SPOOR, true);
            p.sendSystemMessage(Component.translatable(P + "alleacht").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** The Egg: a cuddle a day keeps it warm. */
    static void ei(ServerPlayer p) {
        String dag = Z3Data.dag();
        boolean vandaag = dag.equals(Lintjes.tag(p).getStringOr("eidag", ""));
        int n = Lintjes.tag(p).getIntOr("ei", 0);
        if (!vandaag) {
            n++;
            Lintjes.tag(p).putString("eidag", dag);
            Lintjes.tag(p).putInt("ei", n);
        }
        Potje.geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.7f, 0.8f);
        Praat.scene(p, SLEUTEL_KEUZE, List.of(BekerNpcs.regel(p, NPC, vandaag ? "pension.ei.al" : n % 5 == 0 ? "pension.ei.knipoog" : "pension.ei", n)));
    }

    // ---- the dragons in the yard ---------------------------------------------------------------------------------------------------

    static void tick(@Nullable ServerLevel sl) {
        if (sl == null || ++tik % 20 != 0) {
            return;
        }
        Vec3 m = SpelPlekken.pension();
        boolean bij = nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken.GEBOUWD && sl.players().stream().anyMatch(p -> p.distanceToSqr(m) < ZICHT * ZICHT);
        for (int i = 0; i < ERFDRAAK.length; i++) {
            SpelProp d = ERFDRAAK[i];
            if (!bij) {
                if (d != null) {
                    d.discard();
                    ERFDRAAK[i] = null;
                }
                continue;
            }
            if (d == null || d.isRemoved()) {
                ERFDRAAK[i] = maakErf(sl, i);
            } else if (sl.getRandom().nextInt(6) == 0) {
                d.setYRot(d.getYRot() + (sl.getRandom().nextFloat() - 0.5f) * 90);
            }
        }
    }

    private static Vec3 erf(int i) {
        return i == GastenBoek.vandaag() ? plek("z8_pension_erf", 2, 0, 18) : plek("z8_pension_erf_" + i, ERF[i][0], 0, ERF[i][1]);
    }

    @Nullable
    private static SpelProp maakErf(ServerLevel sl, int i) {
        GastenBoek.Gast g = GastenBoek.GASTEN.get(i);
        SpelProp d = SpelProp.nieuw(sl, erf(i), i * 45, "vr_z8_spel_draak_" + g.id(), "textures/vadsrijk/z8spelen/draak_" + g.id() + ".png", "idle", g.schaal());
        if (d == null) {
            return null;
        }
        d.maat(1.8f);
        d.setCustomName(Component.translatable(g.naamKey()));
        d.setCustomNameVisible(true);
        d.ziet = p -> !(Z8SpelKern.potje(p) instanceof PensionPotje w && w.gast == i);
        d.opKlik = (p, x) -> aai(p, x, i);
        return sl.addFreshEntity(d) ? d : null;
    }

    private static void aai(ServerPlayer p, SpelProp d, int i) {
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.HEART, d.getX(), d.getY() + 1.6, d.getZ(), 3, 0.4, 0.2, 0.4, 0);
        Potje.geluid(p, Holder.direct(SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM), 0.8f, 0.6f);
        p.sendOverlayMessage(Component.translatable(P + "aai." + GastenBoek.GASTEN.get(i).id()).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
