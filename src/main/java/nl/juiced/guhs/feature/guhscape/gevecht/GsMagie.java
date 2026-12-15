package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Guhscape combat: magic, the spell book "Het Mompelboekje" (SKILLS 6, MECHANIEK 5.11).
 * <ul>
 *   <li>Every spell costs runes (items of agent berg, by id string {@code guhs:gs_<soort>_rune}); an element staff counts as endless
 *   runes of its element.</li>
 *   <li>Combat spells in tiers (prik 1-13, klap 17-35, bui 41-59, storm 62-75): base max hit and base XP; the base XP comes at the
 *   cast (also on a splash), damage XP at landing (2 Magie per damage, or 1.33 Magie + 1 Verdediging when defensive). Lands after
 *   1 + floor((1 + d) / 3) ticks, cast speed 5.</li>
 *   <li>Autocast: with a staff, a spell chosen for the staff is cast by "Aanvallen" (styles Spreuk / Spreuk verdedigend).</li>
 *   <li>Bind spells (Kluwen 50: 16 ticks, Grote kluwen 79: 33 ticks): the monster can't move (it still hits what stands next to it).
 *   Verzwakken (3): the monster's Aanvallen -5 % for 100 ticks.</li>
 *   <li>Teleports: Thuisknabbel (free, 10 s casting, once per 30 min) and Teleport naar Knabbelstede (20) to the Hertogsburcht.</li>
 * </ul>
 */
public final class GsMagie {
    public enum Soort { AANVAL, BINDEN, VLOEK, TELEPORT }

    /** One spell: level, base XP, base max hit (0 = none), runes (rune kind -> count), kind, extra (bind ticks, element). */
    public record Spreuk(String id, int level, double xp, int max, Map<String, Integer> runen, Soort soort, int extra, String element) {
        public Component naam() {
            return Component.translatable("gui.guhs.guhscape.gevecht.spreuk." + id);
        }
    }

    public static final Map<String, Spreuk> SPREUKEN = new LinkedHashMap<>();
    /** Thuisknabbel: cast time and cooldown (game ticks). */
    public static final int THUIS_LADEN = 17, THUIS_WACHT = 3000;
    private static final Map<java.util.UUID, Long> THUIS_KLAAR = new java.util.HashMap<>();

    private static void s(String id, int lv, double xp, int max, Soort soort, int extra, String element, Object... runen) {
        Map<String, Integer> r = new LinkedHashMap<>();
        for (int i = 0; i + 1 < runen.length; i += 2) {
            r.put((String) runen[i], (Integer) runen[i + 1]);
        }
        SPREUKEN.put(id, new Spreuk(id, lv, xp, max, r, soort, extra, element));
    }

    static {
        s("thuisknabbel", 0, 0, 0, Soort.TELEPORT, 0, "");
        s("zuchtprik", 1, 5.5, 2, Soort.AANVAL, 0, "zucht", "zucht", 1, "pruttel", 1);
        s("verzwakken", 3, 13, 0, Soort.VLOEK, 100, "plens", "plens", 3, "kruimel", 2, "pruttel", 1);
        s("plensprik", 5, 7.5, 4, Soort.AANVAL, 0, "plens", "zucht", 1, "plens", 1, "pruttel", 1);
        s("kruimelprik", 9, 9.5, 6, Soort.AANVAL, 0, "kruimel", "zucht", 1, "kruimel", 2, "pruttel", 1);
        s("vonkprik", 13, 11.5, 8, Soort.AANVAL, 0, "vonk", "zucht", 2, "vonk", 3, "pruttel", 1);
        s("zuchtklap", 17, 13.5, 9, Soort.AANVAL, 0, "zucht", "zucht", 2, "pruttel", 1, "groei", 1);
        s("teleport_knabbelstede", 20, 35, 0, Soort.TELEPORT, 0, "", "zucht", 3, "kruimel", 1, "reis", 1);
        s("plensklap", 23, 16.5, 10, Soort.AANVAL, 0, "plens", "zucht", 2, "plens", 2, "groei", 1);
        s("kruimelklap", 29, 19.5, 11, Soort.AANVAL, 0, "kruimel", "zucht", 3, "kruimel", 3, "groei", 1);
        s("vonkklap", 35, 22.5, 12, Soort.AANVAL, 0, "vonk", "zucht", 3, "vonk", 4, "groei", 1);
        s("zuchtbui", 41, 25.5, 13, Soort.AANVAL, 0, "zucht", "zucht", 3, "nacht", 1);
        s("plensbui", 47, 28.5, 14, Soort.AANVAL, 0, "plens", "zucht", 3, "plens", 3, "nacht", 1);
        s("kluwen", 50, 60, 0, Soort.BINDEN, 16, "kruimel", "kruimel", 3, "plens", 3, "groei", 2);
        s("kruimelbui", 53, 31.5, 15, Soort.AANVAL, 0, "kruimel", "zucht", 3, "kruimel", 4, "nacht", 1);
        s("vonkbui", 59, 34.5, 16, Soort.AANVAL, 0, "vonk", "zucht", 4, "vonk", 5, "nacht", 1);
        s("zuchtstorm", 62, 36, 17, Soort.AANVAL, 0, "zucht", "zucht", 5, "hart", 1);
        s("plensstorm", 65, 37.5, 18, Soort.AANVAL, 0, "plens", "zucht", 5, "plens", 7, "hart", 1);
        s("kruimelstorm", 70, 40, 19, Soort.AANVAL, 0, "kruimel", "zucht", 5, "kruimel", 7, "hart", 1);
        s("vonkstorm", 75, 42.5, 20, Soort.AANVAL, 0, "vonk", "zucht", 5, "vonk", 7, "hart", 1);
        s("grote_kluwen", 79, 89, 0, Soort.BINDEN, 33, "kruimel", "kruimel", 5, "plens", 5, "groei", 4);
    }

    private GsMagie() {
    }

    public static List<Spreuk> lijst() {
        return new ArrayList<>(SPREUKEN.values());
    }

    @Nullable
    public static Spreuk spreuk(String id) {
        return SPREUKEN.get(id);
    }

    public static String runeId(String soort) {
        return "guhs:gs_" + soort + "_rune";
    }

    @Nullable
    static Item item(String id) {
        Identifier i = Identifier.tryParse(id);
        return i == null ? null : BuiltInRegistries.ITEM.getOptional(i).orElse(null);
    }

    /** The element the staff in the hand gives endlessly ("" = none). */
    public static String stafElement(ServerPlayer p) {
        String id = BuiltInRegistries.ITEM.getKey(GsUitrusting.wapenStapel(p).getItem()).getPath();
        for (String e : new String[] {"zucht", "plens", "kruimel", "vonk"}) {
            if (id.equals("gs_" + e + "staf")) {
                return e;
            }
        }
        return "";
    }

    /** Has the player the runes (the staff's element free)? */
    static boolean heeftRunen(ServerPlayer p, Spreuk s) {
        String gratis = stafElement(p);
        for (Map.Entry<String, Integer> e : s.runen().entrySet()) {
            if (e.getKey().equals(gratis)) {
                continue;
            }
            Item it = item(runeId(e.getKey()));
            if (it == null || GsInventaris.aantal(p, it) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    private static void neemRunen(ServerPlayer p, Spreuk s) {
        String gratis = stafElement(p);
        for (Map.Entry<String, Integer> e : s.runen().entrySet()) {
            Item it = e.getKey().equals(gratis) ? null : item(runeId(e.getKey()));
            if (it != null) {
                GsInventaris.verwijder(p, it, e.getValue());
            }
        }
    }

    /** Why this spell can't be cast now, or null. */
    @Nullable
    static String weigering(ServerPlayer p, Spreuk s) {
        if (GsSkills.level(p, GsSkill.MAGIE) < s.level()) {
            return "spreuk_te_laag";
        }
        if (!heeftRunen(p, s)) {
            return "geen_runen";
        }
        return null;
    }

    /** The autocast spell of the staff in the hand, when a spell style is chosen. */
    @Nullable
    public static String autocast(ServerPlayer p) {
        GsGevechtData d = GsGevechtData.van(p);
        GsWapenSoort.StijlSoort st = GsUitrusting.stijl(p).soort();
        if (GsUitrusting.wapen(p) != GsWapenSoort.STAF || d.autocast.isEmpty()
                || (st != GsWapenSoort.StijlSoort.SPREUK && st != GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND)) {
            return null;
        }
        return d.autocast;
    }

    /** One cast at a monster. Returns the cast speed (ticks), -1 = could not (message sent). */
    static int werp(ServerPlayer p, Entity doel, String id, long nu) {
        Spreuk s = spreuk(id);
        if (s == null || !(doel instanceof GsVechter v) || s.soort() == Soort.TELEPORT) {
            return -1;
        }
        String nee = weigering(p, s);
        if (nee != null) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht." + nee, s.naam(), s.level()));
            return -1;
        }
        neemRunen(p, s);
        GsSkills.geefXp(p, GsSkill.MAGIE, s.xp());
        GsSpelerAanval.Rol r = GsSpelerAanval.magie(p, v, s.max());
        if (s.max() == 0) {
            r = new GsSpelerAanval.Rol(r.raak(), 0, 0, r.kans());
        }
        int d = GsPad.afstand(GsTick.loper(p).tile, GsSpelerAanval.tile(doel));
        GsWapenSoort.StijlSoort soort = GsUitrusting.stijl(p).soort() == GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND && id.equals(autocast(p))
                ? GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND : GsWapenSoort.StijlSoort.SPREUK;
        boolean raak = r.raak();
        GsSpelerAanval.plan(p, doel, nu, GsFormules.vertragingMagie(d), r, soort, (speler, schade) -> {
            if (!raak || !(doel instanceof GsMonsterEntity m)) {
                return;
            }
            if (s.soort() == Soort.BINDEN) {
                m.gsBrein().bevrorenTot = Math.max(m.gsBrein().bevrorenTot, GsTick.nu() + s.extra());
                GsBericht.stuur(speler, "gui.guhs.guhscape.gevecht.vast");
            } else if (s.soort() == Soort.VLOEK) {
                m.gsBrein().verzwaktTot = GsTick.nu() + s.extra();
            }
        });
        p.swing(InteractionHand.MAIN_HAND, true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.5f, 1.4f);
        GsBoog.spoor((ServerLevel) p.level(), p.position().add(0, 1.2, 0), doel.position().add(0, doel.getBbHeight() * 0.6, 0), deeltje(s));
        return 5;
    }

    static ParticleOptions deeltje(Spreuk s) {
        return switch (s.element()) {
            case "plens" -> ParticleTypes.SPLASH;
            case "kruimel" -> ParticleTypes.MYCELIUM;
            case "vonk" -> ParticleTypes.FLAME;
            default -> s.soort() == Soort.BINDEN ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.CLOUD;
        };
    }

    /** A click on a spell in the book (phase 1): a teleport goes now; a combat spell waits for a monster to be clicked. */
    static void klik(ServerPlayer p, String id, long nu) {
        Spreuk s = spreuk(id);
        if (s == null) {
            return;
        }
        if (s.soort() != Soort.TELEPORT) {
            return;   // (the client keeps it chosen; the next click on a monster sends "werp")
        }
        if (id.equals("thuisknabbel")) {
            long klaar = THUIS_KLAAR.getOrDefault(p.getUUID(), 0L);
            if (nu < klaar) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.thuis_wacht", (klaar - nu + 99) / 100));
                return;
            }
            THUIS_KLAAR.put(p.getUUID(), nu + THUIS_WACHT);
            GsTick.vervang(p, new Teleport(s, THUIS_LADEN));
            return;
        }
        String nee = weigering(p, s);
        if (nee != null) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht." + nee, s.naam(), s.level()));
            return;
        }
        neemRunen(p, s);
        GsSkills.geefXp(p, GsSkill.MAGIE, s.xp());
        GsTick.vervang(p, new Teleport(s, 4));
    }

    /** Choose / unchoose the autocast spell of the staff (sets the style to Spreuk). */
    static void kiesAutocast(ServerPlayer p, String id) {
        GsGevechtData d = GsGevechtData.van(p);
        Spreuk s = spreuk(id);
        if (GsUitrusting.wapen(p) != GsWapenSoort.STAF) {
            GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.geen_staf");
            return;
        }
        if (s == null || s.soort() == Soort.TELEPORT || id.equals(d.autocast)) {
            d.autocast = "";
            if (GsUitrusting.stijl(p).soort() == GsWapenSoort.StijlSoort.SPREUK || GsUitrusting.stijl(p).soort() == GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND) {
                d.stijl = 0;
            }
        } else if (GsSkills.level(p, GsSkill.MAGIE) < s.level()) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.spreuk_te_laag", s.naam(), s.level()));
        } else {
            d.autocast = id;
            GsWapenSoort.StijlSoort st = GsUitrusting.stijl(p).soort();
            if (st != GsWapenSoort.StijlSoort.SPREUK && st != GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND) {
                d.stijl = 3;
            }
        }
        d.vuil = true;
    }

    /** A teleport: busy for its casting time (STERK: clicks are ignored), then to the Hertogsburcht's courtyard. */
    static final class Teleport implements GsActie {
        private final Spreuk spreuk;
        private final int laden;
        private int t;

        Teleport(Spreuk spreuk, int laden) {
            this.spreuk = spreuk;
            this.laden = laden;
        }

        @Override
        public Stand tick(ServerPlayer p, long nu) {
            if (t == 0) {
                GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.gevecht.teleport_begin", spreuk.naam()));
            }
            if (p.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 6, 0.3, 0.6, 0.3, 0.3);
                if (t % 4 == 0) {
                    sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 0.8f + t * 0.05f);
                }
            }
            if (++t < laden) {
                return Stand.BEZIG;
            }
            ServerLevel level = GsKern.level(p.level().getServer());
            if (level != null) {
                BlockPos doel = nl.juiced.guhs.feature.guhscape.stad.GsStad.respawn(level);
                GsKern.zetOp(p, doel);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 1.2f);
            }
            return Stand.KLAAR;
        }
    }
}
