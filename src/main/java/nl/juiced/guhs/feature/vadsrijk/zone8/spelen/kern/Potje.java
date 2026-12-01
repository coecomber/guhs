package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import nl.juiced.guhs.taal.Tekst;

/**
 * One match of a tournament game. A game = a subclass: {@link #klaarzetten} (things in the world), {@link #plaats} (a player to the
 * start, with loan items), {@link #tik} every tick of play, {@link #eind} when time is up. Everything else is the core's: sign-up,
 * 3-2-1, stopping for whatever reason, cleaning up (entities made with {@link #maak} go by themselves), the result.
 * Phases: INSCHRIJVEN (only with other players near) - AFTELLEN (3 s, held on the spot) - BEZIG - KLAAR.
 */
public abstract class Potje {
    public enum Fase {
        INSCHRIJVEN, AFTELLEN, BEZIG, KLAAR
    }

    public static final int INSCHRIJF_TICKS = 20 * 15, AFTEL_TICKS = 60;

    public final SpelSoort soort;
    public final ServerLevel level;
    public final long seed;
    final List<Deelnemer> deelnemers = new ArrayList<>();
    private final List<Entity> dingen = new ArrayList<>();
    private Fase fase = Fase.INSCHRIJVEN;
    private int tik;
    /** Started from a quest (three times without a star: Uilke helps). */
    public boolean verhaal;
    /** Part of a Grote Vierkamp: told when a player's part ends (his score, or -1). */
    @Nullable
    public Consumer<Uitslag> vierkamp;

    /** What came out for one player. */
    public record Uitslag(Deelnemer d, Stopreden reden, int score, int sterren, int lintjes) {
    }

    protected Potje(SpelSoort soort, ServerLevel level, long seed) {
        this.soort = soort;
        this.level = level;
        this.seed = seed;
    }

    // ---- what a game fills in ------------------------------------------------------------------------------------------------------

    /** Once, when the players are known, before the countdown: put the game's things in the world ({@link #maak}). */
    protected void klaarzetten() {
    }

    /** Puts a player on the start ({@link #naar}) and hands out loan items ({@link #leen}). False = it can't (the game says why). */
    protected abstract boolean plaats(Deelnemer d, ServerPlayer p);

    /** During the countdown: held on the start by default. */
    protected void aftellen(Deelnemer d, ServerPlayer p) {
        if (houdVast() && d.vorige != null && p.position().distanceToSqr(d.vorige) > 0.36 && !p.isPassenger()) {
            naar(d, p, d.vorige, p.getYRot(), p.getXRot());
        }
    }

    /** Held on the spot during the countdown? */
    protected boolean houdVast() {
        return true;
    }

    /** The whistle. */
    protected void start() {
    }

    /** One tick of play (t from 1). */
    protected abstract void tik(int t);

    /** How long it lasts (ticks; {@link #eind} then). */
    protected abstract int duur();

    /** Time is up: by default everyone still playing is done. */
    protected void eind() {
        klaar();
    }

    /** A player's part ends (p may be null: gone). Own cleanup; loan items and {@link #maak} things go by themselves. */
    protected void verlaat(Deelnemer d, @Nullable ServerPlayer p, Stopreden r) {
    }

    /** A click with a loan item / a held one let go after {@code ticks} / a click on nothing (0 left, 1 right). */
    protected void gebruik(Deelnemer d, ServerPlayer p, LeenItem item) {
    }

    protected void losgelaten(Deelnemer d, ServerPlayer p, LeenItem item, int ticks) {
    }

    protected void klik(Deelnemer d, ServerPlayer p, int knop) {
    }

    /** A click on one of the game's own {@link SpelProp}s. */
    protected void klikDing(Deelnemer d, ServerPlayer p, SpelProp ding) {
    }

    /** The HUD's lines ("Regels", list of components via {@link #regel}); score and time are there already. */
    protected void hud(Deelnemer d, CompoundTag tag) {
    }

    /** May the player sit on this during the game? (Mounting anything else is refused, and getting off too.) */
    protected boolean magOp(Entity voertuig) {
        return false;
    }

    /** The stars of this player (default: by the score). */
    protected int sterren(Deelnemer d) {
        return soort.sterren(d.score);
    }

    /** The result line's argument: points by default. */
    protected Component uitslagTekst(Deelnemer d) {
        return Component.translatable(Z8SpelKern.K + (soort.lagerIsBeter() ? "tijd" : "punten"),
                soort.lagerIsBeter() ? Z8SpelKern.tijd(d.score) : String.valueOf(d.score));
    }

    /** The ribbons for this match (default: {@link Lintjes#verdien}). */
    protected int lintjes(Deelnemer d, ServerPlayer p, int sterren) {
        return Lintjes.verdien(p, soort.id(), sterren);
    }

    /** Does the score go on a board? */
    protected boolean opBord() {
        return true;
    }

    /** The quest melds (default: gespeeld / ster1 / ster3). */
    protected void meld(Deelnemer d, ServerPlayer p, int sterren) {
        Z8SpelKern.meld(p, soort.id(), sterren);
    }

    /** Where this player ends up afterwards. */
    protected Vec3 veilig(Deelnemer d) {
        return soort.veilig().get();
    }

    // ---- what a game may use -------------------------------------------------------------------------------------------------------

    public Fase fase() {
        return fase;
    }

    /** Ticks in this phase. */
    public int tikken() {
        return tik;
    }

    public List<Deelnemer> deelnemers() {
        return List.copyOf(deelnemers);
    }

    /** Everyone still in. */
    public List<Deelnemer> actief() {
        List<Deelnemer> l = new ArrayList<>();
        for (Deelnemer d : deelnemers) {
            if (!d.weg) {
                l.add(d);
            }
        }
        return l;
    }

    @Nullable
    public Deelnemer deelnemer(ServerPlayer p) {
        for (Deelnemer d : deelnemers) {
            if (!d.weg && d.id.equals(p.getUUID())) {
                return d;
            }
        }
        return null;
    }

    @Nullable
    public ServerPlayer speler(Deelnemer d) {
        return d.weg ? null : d.speler(level.getServer());
    }

    protected void elk(java.util.function.BiConsumer<Deelnemer, ServerPlayer> doe) {
        for (Deelnemer d : actief()) {
            ServerPlayer p = speler(d);
            if (p != null) {
                doe.accept(d, p);
            }
        }
    }

    /** Adds a thing to the world that goes away with the match. Null when the world refused it. */
    @Nullable
    protected <E extends Entity> E maak(@Nullable E e) {
        if (e == null) {
            return null;
        }
        if (e instanceof SpelProp s) {
            s.potje = this;
        }
        dingen.add(e);
        if (!level.addFreshEntity(e)) {
            dingen.remove(e);
            return null;
        }
        return e;
    }

    /** One of this match's things goes now. */
    protected void weg(@Nullable Entity e) {
        if (e != null) {
            dingen.remove(e);
            e.discard();
        }
    }

    /** How many things of this match are in the world (tests). */
    public int dingen() {
        dingen.removeIf(Entity::isRemoved);
        return dingen.size();
    }

    /** Moves a player (the only way: otherwise the core takes it for a teleport and stops the game). */
    public void naar(Deelnemer d, ServerPlayer p, Vec3 waar, float yaw, float pitch) {
        d.verplaatst = true;
        d.vorige = waar;
        zet(p, level, waar, yaw, pitch);
    }

    /** The game moved the player by itself (riding): no "teleport" stop this tick. */
    public void verplaatst(Deelnemer d) {
        d.verplaatst = true;
    }

    static void zet(ServerPlayer p, ServerLevel level, Vec3 waar, float yaw, float pitch) {
        if (p instanceof FakePlayer || p.connection == null || p.level() != level) {
            p.snapTo(waar.x, waar.y, waar.z, yaw, pitch);
        } else {
            try {
                p.teleportTo(level, waar.x, waar.y, waar.z, java.util.Set.of(), yaw, pitch, true);
            } catch (RuntimeException ex) {
                p.snapTo(waar.x, waar.y, waar.z, yaw, pitch);
            }
        }
    }

    /** A loan item in the player's hand (again when it was lost). */
    protected boolean leen(Deelnemer d, ServerPlayer p, LeenItem item) {
        return LeenItem.heeft(p, item) || LeenItem.geef(p, d, new ItemStack(item));
    }

    /** One more line on the HUD. */
    protected static void regel(CompoundTag hud, Component tekst) {
        net.minecraft.nbt.ListTag l = hud.getListOrEmpty("Regels");
        CompoundTag t = new CompoundTag();
        Tekst.put(t, "T", tekst);
        l.add(t);
        hud.put("Regels", l);
    }

    protected void zeg(Component tekst) {
        elk((d, p) -> p.sendSystemMessage(tekst));
    }

    protected void balk(Deelnemer d, Component tekst) {
        ServerPlayer p = speler(d);
        if (p != null) {
            p.sendOverlayMessage(tekst);
        }
    }

    public static void geluid(ServerPlayer p, Holder<SoundEvent> s, float volume, float toon) {
        try {
            if (p.connection != null) {
                p.connection.send(new ClientboundSoundPacket(s, SoundSource.RECORDS, p.getX(), p.getY(), p.getZ(), volume, toon, p.getRandom().nextLong()));
            }
        } catch (RuntimeException ex) {
            // (a test player without a real connection)
        }
    }

    /** This player is done (races); when everyone is, the match ends. */
    protected void klaar(Deelnemer d) {
        d.klaar = true;
        if (actief().stream().allMatch(x -> x.klaar)) {
            klaar();
        }
    }

    /** The match is over: results for everyone still in. */
    protected final void klaar() {
        if (fase == Fase.KLAAR) {
            return;
        }
        int duur = tik;
        fase = Fase.KLAAR;
        for (Deelnemer d : new ArrayList<>(actief())) {
            Uitslag u = null;
            ServerPlayer p = speler(d);
            try {
                u = p == null ? null : Z8SpelKern.uitslag(this, d, p, duur);
            } catch (RuntimeException ex) {
                Z8SpelKern.LOG.error("z8 spelen: result of {} failed", soort.id(), ex);
            }
            naUitslag(d, p, u);
            stop(d, Stopreden.KLAAR, u);
        }
        ruim();
    }

    /** After the result was counted, before the player leaves the field (a last line, confetti). */
    protected void naUitslag(Deelnemer d, @Nullable ServerPlayer p, @Nullable Uitslag u) {
    }

    // ---- the core ------------------------------------------------------------------------------------------------------------------

    boolean voegToe(ServerPlayer p) {
        if (fase != Fase.INSCHRIJVEN || deelnemers.size() >= soort.max()) {
            return false;
        }
        deelnemers.add(new Deelnemer(p, deelnemers.size()));
        return true;
    }

    /** Closes the sign-up now. */
    public void begin() {
        if (fase != Fase.INSCHRIJVEN) {
            return;
        }
        fase = Fase.AFTELLEN;
        tik = 0;
        deelnemers.removeIf(d -> d.weg);
        for (int i = 0; i < deelnemers.size(); i++) {
            deelnemers.get(i).baan = i;
        }
        klaarzetten();
        for (Deelnemer d : new ArrayList<>(actief())) {
            ServerPlayer p = speler(d);
            if (p == null) {
                stop(d, Stopreden.UITGELOGD, null);
                continue;
            }
            if (p.isPassenger()) {
                p.stopRiding();
            }
            if (!plaats(d, p)) {
                p.sendSystemMessage(Component.translatable(Z8SpelKern.K + "vol").withStyle(ChatFormatting.GOLD));
                stop(d, Stopreden.ZELF, null);
                continue;
            }
            if (d.vorige == null) {
                d.vorige = p.position();
            }
            d.verplaatst = true;
        }
        if (actief().isEmpty()) {
            fase = Fase.KLAAR;
            ruim();
        }
    }

    /** One tick; false = this match is over. */
    boolean stap() {
        if (fase == Fase.KLAAR) {
            return false;
        }
        try {
            for (Deelnemer d : new ArrayList<>(actief())) {
                Stopreden r = kijk(d);
                if (r != null) {
                    stop(d, r, null);
                }
            }
            if (fase == Fase.KLAAR) {
                return false;
            }
            if (actief().isEmpty()) {
                fase = Fase.KLAAR;
                ruim();
                return false;
            }
            tik++;
            switch (fase) {
                case INSCHRIJVEN -> inschrijven();
                case AFTELLEN -> aftellen();
                case BEZIG -> {
                    for (Deelnemer d : actief()) {
                        ServerPlayer p = speler(d);
                        if (p != null && Spelinvoer.iets(p)) {
                            d.invoer = true;
                        }
                    }
                    tik(tik);
                    if (fase == Fase.BEZIG && tik >= duur()) {
                        eind();
                    }
                }
                default -> {
                }
            }
            if (fase != Fase.KLAAR && tik % 4 == 0) {
                stuurHud();
            }
        } catch (RuntimeException ex) {
            Z8SpelKern.LOG.error("z8 spelen: {} broke, the match is dropped", soort.id(), ex);
            stopAlles(Stopreden.FOUT);
        }
        return fase != Fase.KLAAR;
    }

    private void inschrijven() {
        if (tik % 20 == 0) {
            int s = (INSCHRIJF_TICKS - tik) / 20;
            for (Deelnemer d : actief()) {
                balk(d, Component.translatable(Z8SpelKern.K + "wacht", s, actief().size(), soort.max()).withStyle(ChatFormatting.GOLD));
            }
        }
        if (tik >= INSCHRIJF_TICKS || actief().size() >= soort.max()) {
            begin();
        }
    }

    private void aftellen() {
        elk(this::aftellen);
        if (tik % 20 == 1 && tik < AFTEL_TICKS) {
            int s = 3 - tik / 20;
            elk((d, p) -> {
                p.sendOverlayMessage(Component.literal(String.valueOf(s)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                geluid(p, SoundEvents.NOTE_BLOCK_HAT, 0.9f, 1.2f);
            });
        }
        if (tik >= AFTEL_TICKS) {
            fase = Fase.BEZIG;
            tik = 0;
            elk((d, p) -> {
                p.sendOverlayMessage(Component.translatable(Z8SpelKern.K + "los").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                geluid(p, SoundEvents.NOTE_BLOCK_BELL, 1f, 1.4f);
            });
            start();
        }
    }

    /** Does this player have to stop now? */
    @Nullable
    private Stopreden kijk(Deelnemer d) {
        ServerPlayer p = d.speler(level.getServer());
        if (p == null || p.hasDisconnected()) {
            return Stopreden.UITGELOGD;
        }
        if (p.level() != level) {
            return Stopreden.DIMENSIE;
        }
        if (!p.isAlive()) {
            return Stopreden.FLAUW;
        }
        if (nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes.bezig(p)) {
            return Stopreden.SCENE;
        }
        Vec3 nu = p.position();
        if (fase == Fase.AFTELLEN || fase == Fase.BEZIG) {
            boolean zelf = d.verplaatst;
            d.verplaatst = false;
            if (!zelf && d.vorige != null && fase == Fase.BEZIG && nu.distanceToSqr(d.vorige) > 12 * 12) {
                return Stopreden.TELEPORT;
            }
            if (!zelf && ver(nu)) {
                return Stopreden.WEGGELOPEN;
            }
            if (fase == Fase.BEZIG) {
                d.vorige = nu;
            }
        }
        return null;
    }

    private boolean ver(Vec3 nu) {
        Vec3 m = soort.midden().get();
        double dx = nu.x - m.x, dz = nu.z - m.z;
        return dx * dx + dz * dz > soort.straal() * soort.straal() || Math.abs(nu.y - m.y) > 80;
    }

    /** A player leaves the match (whatever the reason): always the same cleanup. */
    void stop(Deelnemer d, Stopreden r, @Nullable Uitslag u) {
        if (d.weg) {
            return;
        }
        ServerPlayer p = d.speler(level.getServer());
        boolean speelde = fase != Fase.INSCHRIJVEN;
        try {
            verlaat(d, p, r);
        } catch (RuntimeException ex) {
            Z8SpelKern.LOG.error("z8 spelen: leaving {} failed", soort.id(), ex);
        }
        d.weg = true;
        Z8SpelKern.einde(d.id);
        Spelinvoer.vergeet(d.id);
        if (p != null) {
            LeenItem.terug(p, d);
            SpelPayloads.stuur(p, new SpelPayloads.Hud(new CompoundTag()));
            if (p.isPassenger() && magOp(p.getVehicle())) {
                p.stopRiding();
            }
            if (speelde && r.terugzetten() && p.level() == level && p.isAlive()) {
                zet(p, level, veilig(d), p.getYRot(), 0);
            }
            if (r != Stopreden.KLAAR && r != Stopreden.UITGELOGD && r != Stopreden.SERVER) {
                p.sendSystemMessage(Component.translatable(r.sleutel(), Component.translatable(soort.naamKey())).withStyle(ChatFormatting.GRAY));
            }
        }
        if (vierkamp != null) {
            vierkamp.accept(u != null ? u : new Uitslag(d, r, -1, 0, 0));
        }
    }

    void stopAlles(Stopreden r) {
        fase = Fase.KLAAR;
        for (Deelnemer d : new ArrayList<>(actief())) {
            stop(d, r, null);
        }
        ruim();
    }

    private void ruim() {
        for (Entity e : dingen) {
            e.ejectPassengers();
            e.discard();
        }
        dingen.clear();
        Z8SpelKern.vergeet(this);
        try {
            opgeruimd();
        } catch (RuntimeException ex) {
            Z8SpelKern.LOG.error("z8 spelen: cleaning up {} failed", soort.id(), ex);
        }
    }

    /** After the cleanup of the whole match (a game's own loose things: shots). */
    protected void opgeruimd() {
    }

    private void stuurHud() {
        elk((d, p) -> {
            CompoundTag t = new CompoundTag();
            t.putString("Spel", soort.id());
            t.putString("Fase", fase.name());
            t.putInt("Tijd", fase == Fase.BEZIG ? Math.max(0, duur() - tik) : -1);
            t.putInt("Duur", duur());
            t.putInt("Score", d.score);
            t.putBoolean("Klok", soort.lagerIsBeter());
            t.putInt("Tik", fase == Fase.BEZIG ? tik : 0);
            hud(d, t);
            SpelPayloads.stuur(p, new SpelPayloads.Hud(t));
        });
    }

    /** (tests) one tick, also when the server's own tick does it too. */
    public boolean stapVoorTest() {
        return stap();
    }

    /** (tests, dev command) skips the sign-up and the countdown. */
    public void meteen() {
        begin();
        if (fase == Fase.AFTELLEN) {
            tik = AFTEL_TICKS;
            fase = Fase.BEZIG;
            tik = 0;
            start();
        }
    }

    /** (dev command) sets every player's score and ends the match. */
    public void winVoorTest(int score) {
        for (Deelnemer d : actief()) {
            d.score = score;
            d.invoer = true;
        }
        tik = Math.max(tik, soort.minTicks());
        fase = Fase.BEZIG;
        klaar();
    }
}
