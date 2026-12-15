package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.ui.GsOrbs;

/**
 * Guhscape combat in the game tick (MECHANIEK 1.2):
 * <ol>
 *   <li>{@link #invoer} (one line in GsTick, before the player's actions): phase 1, the inputs since the last tick in the order they
 *   came (max 10: eat, drink, equip, prayers, style, special...), then phase 4a: prayer drain, boosts back, special energy, HP
 *   regen, the aggression tolerance anchor;</li>
 *   <li>the player's actions (kern's queue; an attack plans its hit);</li>
 *   <li>{@link #naSpeler} (GsTick's existing GsGevecht.tickSpeler): the state for the interface when something changed + the tick
 *   beat for the flick help;</li>
 *   <li>the monsters ({@link nl.juiced.guhs.feature.guhscape.mob.GsMonsters}), then {@link #naNpcs}: phase 5, the hits due land.</li>
 * </ol>
 * Outside Guhscape (the ui's dev test mode) item clicks work at once, without cooldowns.
 */
public final class GsGevechtTick {
    private static final int MAX_INVOER = 10;

    private GsGevechtTick() {
    }

    /** An input from the interface (payload or item click): into the buffer, or at once outside Guhscape. */
    public static void voegToe(ServerPlayer p, String soort, int a, int b) {
        GsGevechtData d = GsGevechtData.van(p);
        if (!GsKern.isInGuhscape(p)) {
            verwerk(p, d, new GsGevechtData.Invoer(soort, a, b), GsTick.nu(), true);
            stuurStaat(p, d);
            return;
        }
        if (d.invoer.size() < 32) {
            d.invoer.add(new GsGevechtData.Invoer(soort, a, b));
        }
    }

    /** An item action from the inventory (GsInventaris.klik): eat, drink, wield/wear, bury. */
    public static void itemActie(ServerPlayer p, int vak, String actie) {
        voegToe(p, actie, vak, 0);
    }

    // ---- phase 1 + 4a ---------------------------------------------------------------------------------------------------------

    public static void invoer(ServerPlayer p, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        if (!d.invoer.isEmpty()) {
            List<GsGevechtData.Invoer> l = new ArrayList<>(d.invoer);
            d.invoer.clear();
            for (int i = 0; i < Math.min(MAX_INVOER, l.size()); i++) {
                verwerk(p, d, l.get(i), nu, false);
            }
        }
        GsGebeden.drain(p, d, nu);
        GsBoosts.tick(p, d);
        GsSpec.tick(d);
        int periode = GsGebeden.actief(p, GsGebeden.Gebed.SNELLE_GENEZING) ? GsGevecht.HERSTEL_TICKS / 2 : GsGevecht.HERSTEL_TICKS;
        if (++d.lpTeller >= periode) {
            d.lpTeller = 0;
            int hp = GsGevecht.hp(p), max = GsGevecht.maxHp(p);
            if (hp < max) {
                GsSpelerData.van(p).hp = hp + 1;
            }
        }
        var tile = GsTick.loper(p).tile;
        if (d.tolAnker == null || GsPad.afstand(tile, d.tolAnker) > 10) {
            d.tolAnker = tile;
            d.tolSinds = nu;
        }
    }

    static void verwerk(ServerPlayer p, GsGevechtData d, GsGevechtData.Invoer i, long nu, boolean meteen) {
        switch (i.soort()) {
            case "eet" -> {
                if (meteen) {
                    d.eetKlaar = 0;
                    d.comboKlaar = 0;
                }
                GsEten.eet(p, i.a(), nu);
            }
            case "drink" -> {
                if (meteen) {
                    d.drinkKlaar = 0;
                }
                GsEten.drink(p, i.a(), nu);
            }
            case "hanteer", "draag" -> GsUitrusting.trekAan(p, i.a());
            case "uit" -> GsUitrusting.trekUit(p, i.a());
            case "begraaf" -> {
                if (meteen) {
                    d.begraafKlaar = 0;
                }
                begraaf(p, d, i.a(), nu);
            }
            case "gebed" -> {
                GsGebeden.Gebed g = GsGebeden.Gebed.van(i.a());
                if (g != null) {
                    GsGebeden.wissel(p, g, nu);
                }
            }
            case "snel" -> GsGebeden.snel(p, nu);
            case "snel_kies" -> {
                GsGebeden.Gebed g = GsGebeden.Gebed.van(i.a());
                if (g != null) {
                    GsGebeden.kiesSnel(p, g);
                }
            }
            case "stijl" -> {
                GsWapenSoort w = GsUitrusting.wapen(p);
                if (i.a() >= 0 && i.a() < w.stijlen.size()) {
                    GsWapenSoort.StijlSoort s = w.stijl(i.a()).soort();
                    if ((s == GsWapenSoort.StijlSoort.SPREUK || s == GsWapenSoort.StijlSoort.SPREUK_VERDEDIGEND) && d.autocast.isEmpty()) {
                        GsBericht.stuur(p, "gui.guhs.guhscape.gevecht.kies_autocast");
                    } else {
                        d.stijl = i.a();
                    }
                    d.vuil = true;
                }
            }
            case "terugslaan" -> {
                d.terugslaan = !d.terugslaan;
                d.vuil = true;
            }
            case "spec" -> GsSpec.wissel(p, nu);
            case "spreuk" -> {
                List<GsMagie.Spreuk> l = GsMagie.lijst();
                if (i.a() >= 0 && i.a() < l.size()) {
                    GsMagie.klik(p, l.get(i.a()).id(), nu);
                }
            }
            case "autocast" -> {
                List<GsMagie.Spreuk> l = GsMagie.lijst();
                GsMagie.kiesAutocast(p, i.a() >= 0 && i.a() < l.size() ? l.get(i.a()).id() : "");
            }
            case "werp" -> {
                List<GsMagie.Spreuk> l = GsMagie.lijst();
                Entity e = p.level().getEntity(i.a());
                if (e instanceof GsVechter && i.b() >= 0 && i.b() < l.size() && e.distanceToSqr(p) < 64 * 64) {
                    GsTick.vervang(p, new GsSpelerAanval.Vecht(e, l.get(i.b()).id()));
                }
            }
            default -> {
            }
        }
    }

    /** Bury bones: 2 ticks per bone, Gebed XP by kind (SKILLS 7). */
    private static void begraaf(ServerPlayer p, GsGevechtData d, int vak, long nu) {
        ItemStack st = GsInventaris.vak(p, vak);
        double xp = GsGevechtItems.botXp(st);
        if (xp <= 0) {
            return;
        }
        if (nu < d.begraafKlaar) {
            return;
        }
        d.begraafKlaar = nu + 2;
        GsInventaris.neemUit(p, vak, 1);
        GsBericht.stuur(p, "guhscape.bericht.begraaf");
        GsSkills.geefXp(p, GsSkill.GEBED, xp);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 0.7f, 0.9f);
    }

    // ---- after the player's actions -------------------------------------------------------------------------------------------

    public static void naSpeler(ServerPlayer p, long nu) {
        GsGevechtData d = GsGevechtData.van(p);
        if (d.vuil) {
            stuurStaat(p, d);
        }
        GsGevechtPayloads.stuur(p, new GsGevechtPayloads.Tik(nu, d.actief, GsGebeden.punten(p)));
    }

    /** The whole combat state to the client (and the prayer points onto the ui's orb). */
    public static void stuurStaat(ServerPlayer p, GsGevechtData d) {
        d.vuil = false;
        GsGevechtPayloads.stuur(p, GsGevechtPayloads.Staat.van(p, d));
        GsOrbs.zet(p, GsGevecht.hp(p), GsGebeden.punten(p), 10000);
    }

    // ---- phase 5 --------------------------------------------------------------------------------------------------------------

    public static void naNpcs(ServerLevel level, long nu) {
        GsTreffers.landen(level, nu);
    }

    /** A monster's projectile (rolled already) that lands at {@code tick}. */
    public static void planNpcTreffer(long tick, Entity bron, ServerPlayer p, int schade, GsAanvalType type) {
        GsTreffers.plan(new GsTreffers.NpcTreffer(tick, bron, p.getUUID(), schade, type));
    }

    /** For tests and commands: the id of an item. */
    static String id(ItemStack st) {
        return BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
    }

    static Component naam(GsSkill s) {
        return s.naam();
    }
}
