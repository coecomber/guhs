package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.RitmeSpel;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelProp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelSoort;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * A round with one dragon guest: three of the six chores ({@link Klus}), each with a generous time limit so it can never get stuck; a star
 * per chore done well. Everyone has his own copy of the dragon (only he sees it), so two players can pamper the same guest. Pure fun:
 * ribbons once a day, nothing on a board.
 */
public class PensionPotje extends Potje {
    public enum Klus {
        ETEN, POETSEN, MARSHMALLOW, BOERTJE, UITLATEN, VERHAALTJE
    }

    public static final int KLUSSEN = 3, MAX_KLUS = 90 * 20, PAUZE = 40;
    static final int VLEKKEN = 5, VLEK_TIJD = 110, MARSH = 3, BEATS = 12, BEATS_GOED = 8, SNUFFEL = 4, ZINNEN = 3;
    /** Marshmallow: ticks over the flame. */
    static final int GOUD_VAN = 36, GOUD_TOT = 62, ZWART_TOT = 100;
    private static final Vec3[] VLEK = {new Vec3(0.9, 0.5, 0), new Vec3(-0.9, 0.8, 0.2), new Vec3(0.2, 1.3, 0.8), new Vec3(0.5, 0.9, -0.8), new Vec3(-0.5, 0.4, -0.7)};

    final List<Klus> klussen = new ArrayList<>();
    final int gast;
    final boolean vanVandaag;
    int nu = -1, tijd, pauze, goed;
    @Nullable
    SpelProp draak;
    // per chore
    int stap, raak, poging, teller;
    @Nullable
    private SpelProp vlek;
    @Nullable
    RitmeSpel ritme;
    private final Random rnd;
    private boolean praatOpen;
    private int praatWacht;
    Vec3 thuis = Vec3.ZERO;
    private int achter;
    List<Integer> opties = new ArrayList<>();

    public PensionPotje(SpelSoort soort, ServerLevel level, long seed, int gast) {
        super(soort, level, seed);
        this.rnd = new Random(seed);
        this.gast = gast;
        this.vanVandaag = gast == GastenBoek.vandaag();
        klussen.addAll(List.of(Klus.values()));
        Collections.shuffle(klussen, rnd);
        klussen.subList(KLUSSEN, klussen.size()).clear();
    }

    GastenBoek.Gast gast() {
        return GastenBoek.GASTEN.get(gast);
    }

    @Override
    protected int duur() {
        return KLUSSEN * (MAX_KLUS + PAUZE) + 200;
    }

    @Override
    protected boolean houdVast() {
        return false;
    }

    @Override
    protected boolean plaats(Deelnemer d, ServerPlayer p) {
        thuis = Pension.plek("z8_pension_erf", 2, 0, 18);
        draak = maak(SpelProp.nieuw(level, thuis, 180, "vr_z8_spel_draak_" + gast().id(), "textures/vadsrijk/z8spelen/draak_" + gast().id() + ".png", "idle",
                gast().schaal()));
        if (draak != null) {
            var wie = d.id;
            draak.ziet = x -> x.getUUID().equals(wie);
            draak.maat(1.8f);
            draak.setCustomName(Component.translatable(gast().naamKey()).withStyle(ChatFormatting.GOLD));
            draak.setCustomNameVisible(true);
        }
        Vec3 s = thuis.add(0, 0, 4);
        if (p.position().distanceToSqr(thuis) > 14 * 14) {
            naar(d, p, s, 180, 0);
        }
        return true;
    }

    @Override
    protected void start() {
        elk((d, p) -> {
            d.invoer = false;
            p.sendSystemMessage(Component.translatable(Pension.P + "begin", Component.translatable(gast().naamKey())).withStyle(ChatFormatting.GOLD));
        });
        volgende();
    }

    Klus klus() {
        return nu >= 0 && nu < klussen.size() ? klussen.get(nu) : Klus.ETEN;
    }

    private void volgende() {
        nu++;
        tijd = 0;
        stap = raak = poging = teller = 0;
        praatOpen = false;
        praatWacht = 10;
        ritme = null;
        achter = 0;
        if (nu >= klussen.size()) {
            elk((d, p) -> d.score = sterren());
            elk((d, p) -> klaar(d));
            return;
        }
        elk((d, p) -> {
            p.sendSystemMessage(Component.translatable(Pension.P + "klus", nu + 1, KLUSSEN, Component.translatable(Pension.P + "klus." + klus().name().toLowerCase()))
                    .withStyle(ChatFormatting.YELLOW));
            geluid(p, SoundEvents.NOTE_BLOCK_CHIME, 0.8f, 1.2f);
        });
        switch (klus()) {
            case BOERTJE -> ritme = new RitmeSpel(new int[BEATS], 16, 4, 6, 3);
            case ETEN -> {
                opties = new ArrayList<>();
                for (int i = 0; i < GastenBoek.ETEN.size(); i++) {
                    if (i != gast().lekker()) {
                        opties.add(i);
                    }
                }
                Collections.shuffle(opties, rnd);
                opties = new ArrayList<>(opties.subList(0, 3));
                opties.add(rnd.nextInt(4), gast().lekker());
            }
            default -> {
            }
        }
        if (draak != null && klus() != Klus.UITLATEN) {
            draak.zet(thuis, false);
        }
    }

    /** A guest you chose yourself: one star less (never less than one when a chore went well). */
    int sterren() {
        return vanVandaag || goed == 0 ? goed : Math.max(1, goed - 1);
    }

    /** This chore is over. */
    private void af(boolean lukte) {
        if (pauze > 0) {
            return;
        }
        if (lukte) {
            goed++;
        }
        weg(vlek);
        vlek = null;
        pauze = PAUZE;
        elk((d, p) -> {
            LeenItem stok = Z8SpelenRegistry.STOK.get();
            p.stopUsingItem();
            p.getInventory().clearOrCountMatchingItems(s -> s.is(stok), -1, p.inventoryMenu.getCraftSlots());
            p.sendSystemMessage(Component.translatable(Pension.P + (lukte ? "gelukt." : "mislukt.") + klus().name().toLowerCase(), Component.translatable(gast().naamKey()))
                    .withStyle(lukte ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            if (lukte && draak != null) {
                level.sendParticles(p, ParticleTypes.HEART, true, true, draak.getX(), draak.getY() + 1.8, draak.getZ(), 5, 0.4, 0.3, 0.4, 0);
            }
        });
    }

    @Override
    protected void tik(int t) {
        List<Deelnemer> l = actief();
        ServerPlayer p = l.isEmpty() ? null : speler(l.get(0));
        if (p == null) {
            return;
        }
        Deelnemer d = l.get(0);
        if (pauze > 0) {
            if (--pauze == 0) {
                volgende();
            }
            return;
        }
        if (nu < 0 || nu >= klussen.size()) {
            return;
        }
        tijd++;
        if (draak != null && klus() != Klus.UITLATEN && tijd % 5 == 0) {
            kijkNaar(draak, p.position());
        }
        if (tijd > MAX_KLUS) {
            af(klus() == Klus.MARSHMALLOW && raak >= 2 || klus() == Klus.POETSEN && raak >= 4);
            return;
        }
        switch (klus()) {
            case ETEN, VERHAALTJE -> praat(p);
            case POETSEN -> poets(p);
            case MARSHMALLOW -> marshmallow(d, p);
            case BOERTJE -> boertje(p);
            case UITLATEN -> laatUit(p);
        }
    }

    private static void kijkNaar(SpelProp s, Vec3 v) {
        Vec3 d = v.subtract(s.position());
        if (d.horizontalDistanceSqr() > 0.2) {
            s.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
    }

    // ---- food, story (the talking screen) ------------------------------------------------------------------------------------------

    private void praat(ServerPlayer p) {
        if (praatOpen) {
            if (tijd % 40 == 0 && !Pension.SLEUTEL.equals(Praat.lopend(p))) {
                praatOpen = false;   // (clicked away: it opens again)
            }
            return;
        }
        if (--praatWacht > 0) {
            return;
        }
        praatOpen = true;
        List<Praat.Optie> o = new ArrayList<>();
        if (klus() == Klus.ETEN) {
            for (int i = 0; i < opties.size(); i++) {
                o.add(new Praat.Optie(i, Pension.P + "eten." + GastenBoek.ETEN.get(opties.get(i))));
            }
            Praat.scene(p, Pension.SLEUTEL, List.of(new Praat.Regel(null, gast().naamKey(), Pension.P + "rook." + gast().id())), o.toArray(new Praat.Optie[0]));
        } else {
            for (int i = 0; i < 3; i++) {
                o.add(new Praat.Optie(i, Pension.P + "verhaal." + stap + "." + volgorde(i)));
            }
            Praat.scene(p, Pension.SLEUTEL, List.of(new Praat.Regel(null, gast().naamKey(), Pension.P + "verhaal." + stap + ".vraag")), o.toArray(new Praat.Optie[0]));
        }
    }

    /** The story's options in another order each step (0 = exciting .. 2 = wonderfully dull). */
    int volgorde(int knop) {
        return (int) Math.floorMod(knop + (seed >> (stap * 2)), 3L);
    }

    /** An answer on the talking screen (-1 = closed). */
    void antwoord(ServerPlayer p, int optie) {
        praatOpen = false;
        praatWacht = 15;
        if (optie < 0 || pauze > 0 || fase() != Fase.BEZIG) {
            return;
        }
        Deelnemer d = deelnemer(p);
        if (d != null) {
            d.invoer = true;
        }
        if (klus() == Klus.ETEN && optie < opties.size()) {
            Praat.sluit(p);
            if (opties.get(optie) == gast().lekker()) {
                af(true);
            } else if (++poging >= 2) {
                af(false);
            } else {
                p.sendSystemMessage(Component.translatable(Pension.P + "eten.fout", Component.translatable(gast().naamKey())).withStyle(ChatFormatting.GRAY));
            }
        } else if (klus() == Klus.VERHAALTJE && optie < 3) {
            raak += volgorde(optie) + 1;
            Praat.sluit(p);
            p.sendOverlayMessage(Component.translatable(Pension.P + "verhaal.saai." + volgorde(optie)).withStyle(ChatFormatting.GRAY));
            if (++stap >= ZINNEN) {
                af(raak >= 7);
            }
        }
    }

    // ---- scrubbing scales ----------------------------------------------------------------------------------------------------------

    private void poets(ServerPlayer p) {
        if (stap >= VLEKKEN) {
            af(raak >= 4);
            return;
        }
        if (vlek == null) {
            teller = 0;
            Vec3 w = thuis.add(VLEK[stap].scale(0.9 + gast().schaal() * 0.5));
            vlek = maak(SpelProp.nieuw(level, w, 0, "vr_z8_spel_vlek", "textures/vadsrijk/z8spelen/vlek.png", "", 1f));
            if (vlek != null) {
                var id = p.getUUID();
                vlek.ziet = x -> x.getUUID().equals(id);
                vlek.maat(0.7f);
                vlek.naam = "vlek";
            }
            return;
        }
        if (teller % 4 == 0) {
            level.sendParticles(p, ParticleTypes.WAX_ON, true, true, vlek.getX(), vlek.getY() + 0.3, vlek.getZ(), 2, 0.15, 0.15, 0.15, 0.02);
        }
        if (++teller > VLEK_TIJD) {
            weg(vlek);
            vlek = null;
            stap++;
        }
    }

    @Override
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
        if (pauze > 0) {
            return;
        }
        if (ding == vlek && klus() == Klus.POETSEN) {
            geluid(p, net.minecraft.core.Holder.direct(SoundEvents.HONEYCOMB_WAX_ON), 0.9f, 1.2f + 0.1f * raak);
            level.sendParticles(p, ParticleTypes.SCRAPE, true, true, ding.getX(), ding.getY() + 0.3, ding.getZ(), 10, 0.25, 0.25, 0.25, 0.1);
            raak++;
            stap++;
            weg(vlek);
            vlek = null;
        } else if (ding == draak) {
            if (klus() == Klus.BOERTJE) {
                klop(p);
            } else if (tijd % 10 == 0) {
                level.sendParticles(p, ParticleTypes.HEART, true, true, ding.getX(), ding.getY() + 1.5, ding.getZ(), 1, 0.3, 0.2, 0.3, 0);
            }
        }
    }

    @Override
    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
        if (klus() == Klus.BOERTJE && pauze == 0) {
            klop(p);
        }
    }

    /** (tests) clicks the dull spot of now. */
    void vlekVoorTest(Deelnemer d, ServerPlayer p) {
        if (vlek != null) {
            d.invoer = true;
            klikDing(d, p, vlek);
        }
    }

    // ---- burping (rhythm) ----------------------------------------------------------------------------------------------------------

    private void boertje(ServerPlayer p) {
        if (ritme == null || draak == null) {
            af(true);
            return;
        }
        RitmeSpel.Oordeel o = ritme.stap();
        if (ritme.telt()) {
            if (ritme.aftelTel() > 0) {
                geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.9f, 1.4f);
                p.sendOverlayMessage(Component.translatable(Pension.P + "boertje.tel", ritme.aftelTel()).withStyle(ChatFormatting.GOLD));
            }
            return;
        }
        if (ritme.open(ritme.komend()) && tijd % 3 == 0) {
            level.sendParticles(p, new DustParticleOptions(0xFFD37A, 1.5f), true, true, draak.getX(), draak.getY() + 1.9, draak.getZ(), 4, 0.3, 0.1, 0.3, 0);
        }
        if (ritme.beat() >= 0) {
            geluid(p, SoundEvents.NOTE_BLOCK_BASEDRUM, 0.9f, 0.9f);
            p.sendOverlayMessage(Component.translatable(Pension.P + "boertje.hud", ritme.beat() + 1, BEATS, ritme.geraakt()).withStyle(ChatFormatting.YELLOW));
        }
        if (o == RitmeSpel.Oordeel.GEMIST) {
            geluid(p, SoundEvents.NOTE_BLOCK_BASS, 0.4f, 0.6f);
        }
        if (ritme.voorbij()) {
            boolean lukt = ritme.geraakt() >= BEATS_GOED;
            if (lukt) {
                level.sendParticles(p, ParticleTypes.FLAME, true, true, draak.getX(), draak.getY() + 1.6, draak.getZ(), 14, 0.2, 0.2, 0.2, 0.06);
                geluid(p, net.minecraft.core.Holder.direct(SoundEvents.PLAYER_BURP), 1f, 0.6f);
            }
            af(lukt);
        }
    }

    private void klop(ServerPlayer p) {
        if (ritme == null) {
            return;
        }
        RitmeSpel.Oordeel o = ritme.raak(0);
        if (o == RitmeSpel.Oordeel.GOED || o == RitmeSpel.Oordeel.PERFECT) {
            geluid(p, SoundEvents.NOTE_BLOCK_BELL, 0.8f, o == RitmeSpel.Oordeel.PERFECT ? 1.5f : 1.2f);
            Deelnemer d = deelnemer(p);
            if (d != null) {
                d.invoer = true;
            }
        }
    }

    // ---- marshmallows --------------------------------------------------------------------------------------------------------------

    private void marshmallow(Deelnemer d, ServerPlayer p) {
        if (stap >= MARSH) {
            af(raak >= 2);
            return;
        }
        if (tijd % 20 == 1) {
            leen(d, p, Z8SpelenRegistry.STOK.get());
        }
        if (p.isUsingItem() && p.getUseItem().is(Z8SpelenRegistry.STOK.get()) && tijd % 4 == 0) {
            int n = p.getTicksUsingItem();
            String s = n < GOUD_VAN ? "wit" : n <= GOUD_TOT ? "goud" : n <= ZWART_TOT ? "bruin" : "zwart";
            p.sendOverlayMessage(Component.translatable(Pension.P + "marsh." + s).withStyle(n < GOUD_VAN ? ChatFormatting.WHITE : n <= GOUD_TOT ? ChatFormatting.GOLD
                    : ChatFormatting.DARK_GRAY));
            if (draak != null) {
                Vec3 v = draak.position().add(0, 1.2, 0), r = p.getEyePosition().subtract(v).normalize();
                level.sendParticles(p, ParticleTypes.SMALL_FLAME, true, true, v.x + r.x, v.y + r.y, v.z + r.z, 3, 0.1, 0.1, 0.1, 0.02);
            }
        }
    }

    @Override
    protected void losgelaten(Deelnemer d, ServerPlayer p, LeenItem item, int ticks) {
        if (klus() != Klus.MARSHMALLOW || pauze > 0 || ticks < 10 || stap >= MARSH) {
            return;
        }
        stap++;
        String s;
        if (ticks < GOUD_VAN) {
            s = "rauw";
        } else {
            raak++;   // (black is fine too: "pittig")
            s = ticks <= GOUD_TOT ? "perfect" : "pittig";
        }
        p.sendSystemMessage(Component.translatable(Pension.P + "marsh." + s, stap, MARSH).withStyle(s.equals("rauw") ? ChatFormatting.GRAY : ChatFormatting.GOLD));
        geluid(p, SoundEvents.GENERIC_EAT, 0.8f, 1.1f);
    }

    // ---- walkies -------------------------------------------------------------------------------------------------------------------

    private void laatUit(ServerPlayer p) {
        if (draak == null || stap >= SNUFFEL) {
            af(draak != null);
            return;
        }
        Vec3 doel = Pension.snuffel(stap);
        if (tijd % 10 == 0) {
            level.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, true, doel.x, doel.y + 0.8, doel.z, 5, 0.3, 0.6, 0.3, 0);
        }
        double ver = draak.position().distanceTo(p.position());
        Vec3 naar = p.position();
        boolean bij = p.position().distanceToSqr(doel) < 5 * 5;
        if (bij) {
            naar = doel;
        }
        Vec3 dv = naar.subtract(draak.position());
        double stil = bij ? 0.8 : 2.4;
        if (dv.length() > stil) {
            Vec3 s = dv.normalize().scale(Math.min(0.26, dv.length() - stil));
            draak.zet(draak.position().add(s), true);
            draak.anim("loop");
        } else {
            draak.anim("idle");
        }
        achter = ver > 8 ? achter + 1 : 0;
        if (achter > 200 || ver > 24) {   // (he hops to you: walking him can never get stuck)
            achter = 0;
            draak.zet(p.position().add(p.getLookAngle().multiply(1, 0, 1).scale(-1.5)), false);
            level.sendParticles(p, ParticleTypes.POOF, true, true, draak.getX(), draak.getY() + 0.5, draak.getZ(), 10, 0.4, 0.3, 0.4, 0.02);
        }
        if (bij && draak.position().distanceToSqr(doel) < 2.2) {
            if (++teller % 10 == 0) {
                level.sendParticles(p, ParticleTypes.CLOUD, true, true, draak.getX(), draak.getY() + 0.6, draak.getZ(), 1, 0.2, 0.1, 0.2, 0.01);
            }
            if (teller >= 40) {
                teller = 0;
                p.sendOverlayMessage(Component.translatable(Pension.P + "snuffel." + stap).withStyle(ChatFormatting.YELLOW));
                geluid(p, net.minecraft.core.Holder.direct(SoundEvents.FOX_SNIFF), 0.9f, 0.8f);
                stap++;
                Deelnemer d = deelnemer(p);
                if (d != null) {
                    d.invoer = true;
                }
            }
        } else {
            teller = 0;
        }
    }

    // ---- result --------------------------------------------------------------------------------------------------------------------

    @Override
    protected void hud(Deelnemer d, CompoundTag tag) {
        tag.putInt("Tijd", pauze > 0 ? -1 : MAX_KLUS - tijd);
        tag.putInt("Duur", MAX_KLUS);
        tag.putInt("Score", goed);
        regel(tag, Component.translatable(gast().naamKey()).withStyle(ChatFormatting.GOLD));
        if (nu >= 0 && nu < klussen.size()) {
            regel(tag, Component.translatable(Pension.P + "hud." + klus().name().toLowerCase(), Math.max(0, nu + 1), KLUSSEN));
        }
    }

    @Override
    protected int lintjes(Deelnemer d, ServerPlayer p, int sterren) {
        Z8SpelData data = Z8SpelData.get(p.level().getServer());
        GastenBoek.schrijf(data, p.getUUID(), gast, sterren);
        Lintjes.zetSter(p, "pension", sterren);
        String dag = Z3Data.dag();
        if (dag.equals(Lintjes.tag(p).getStringOr("pensiondag", ""))) {
            return 0;   // (one round a day for ribbons; after that just for fun)
        }
        Lintjes.tag(p).putString("pensiondag", dag);
        return Lintjes.verdien(p, "pension", sterren);
    }

    @Override
    protected boolean opBord() {
        return false;
    }

    @Override
    protected Component uitslagTekst(Deelnemer d) {
        return Component.translatable(Pension.P + "uitslag", Component.translatable(gast().naamKey()), goed, KLUSSEN);
    }

    @Override
    protected void meld(Deelnemer d, ServerPlayer p, int sterren) {
        if (sterren > 0) {
            NpcApi.meld(p, Z8Ids.MELD_SPEL, "pension:gast");
            Pension.alleAcht(p);
        }
    }

    @Override
    protected void naUitslag(Deelnemer d, @Nullable ServerPlayer p, @Nullable Uitslag u) {
        if (p != null && goed > 0) {
            Praat.scene(p, Pension.SLEUTEL, List.of(new Praat.Regel(null, gast().naamKey(), Pension.P + "dank." + gast().id()),
                    new Praat.Regel(null, gast().naamKey(), Pension.P + "thuis." + gast().id())));
        }
    }

    @Override
    protected Vec3 veilig(Deelnemer d) {
        return Pension.plek("z8_schubje", 0, 0, -3).add(0, 0, 2);
    }

    @Override
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden r) {
        if (p != null && r != Stopreden.KLAAR && Pension.SLEUTEL.equals(Praat.lopend(p))) {
            Praat.sluit(p);
        }
    }
}
