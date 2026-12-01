package nl.juiced.guhs.feature.vadsrijk.zone9.bazen;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Sieraden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;

/**
 * The effects of the wolf's named items (the "Effect:" line, lang {@code vadsrijk.bazen.effect.z9baas_*}): Reuzenbreinaald: every 12 s your
 * next hit +38 %; Hatsjoeboog: 15 % chance on a sneeze (30 % of the hit once more); Kluwenstaf: your element hits +9 %; Slaapmuts van Oma:
 * 8 % less damage from bosses; Vergeten Sjaal: 8 % less damage in Het Opengeslagen Boek.
 */
public final class Z9BazenEffecten {
    public static final String NIES = "z9_niesje";
    private static final Map<String, Long> AFKOEL = new ConcurrentHashMap<>();

    private Z9BazenEffecten() {
    }

    public static void register() {
        Schade.VOOR_KLAP.add(Z9BazenEffecten::voorKlap);
        Schade.NA_KLAP.add(Z9BazenEffecten::naKlap);
    }

    private static String wapen(ServerPlayer p) {
        Uitrusting u = Spelers.wapen(p);
        return u == null || u.verpluisd() ? "" : u.type();
    }

    private static boolean klaar(String key, long nu, long ticks) {
        long tot = AFKOEL.getOrDefault(key, 0L);
        if (nu < tot && tot - nu <= ticks) {
            return false;
        }
        AFKOEL.put(key, nu + ticks);
        return true;
    }

    private static double voorKlap(Schade.Klap k, double n) {
        if ("status".equals(k.skillId()) || NIES.equals(k.skillId())) {
            return n;
        }
        if (k.bron() instanceof ServerPlayer p && Vadsrijk.in(p) && k.doel() instanceof VadsrijkMob && p.level() instanceof ServerLevel sl) {
            switch (wapen(p)) {
                case "z9baas_breinaald" -> n *= klaar(p.getUUID() + "breinaald", sl.getGameTime(), 240) ? 1.38 : 1;
                case "z9baas_kluwenstaf" -> n *= k.element() != null && k.element() != Element.GEEN ? 1.09 : 1;
                default -> {
                }
            }
        }
        if (k.doel() instanceof ServerPlayer p && Vadsrijk.in(p)) {
            if (k.bron() instanceof VadsrijkBaas) {
                Uitrusting u = Rollen.van(p.getItemBySlot(EquipmentSlot.HEAD));
                if (u != null && !u.verpluisd() && u.level() <= Spelers.level(p) && "z9baas_slaapmuts".equals(u.type())) {
                    n *= 0.92;
                }
            }
            Uitrusting s = Rollen.van(Sieraden.get(p, Slot.CAPE));
            if (s != null && !s.verpluisd() && "z9baas_sjaal".equals(s.type()) && VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) == VadsrijkZones.Zone.Z9) {
                n *= 0.92;
            }
        }
        return n;
    }

    private static void naKlap(Schade.Uitkomst u) {
        Schade.Klap k = u.klap();
        if (u.schade() > 0 && !NIES.equals(k.skillId()) && !"status".equals(k.skillId()) && k.bron() instanceof ServerPlayer p && k.doel() instanceof VadsrijkMob m
                && p.level() instanceof ServerLevel sl && Vadsrijk.in(p) && !m.geplofd() && "z9baas_niesboog".equals(wapen(p)) && p.getRandom().nextDouble() < 0.15) {
            sl.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + m.getBbHeight() * 0.7, m.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
            Schade.doe(new Schade.Klap(p, m, u.schade() * 0.3, k.element(), Schade.Soort.AFSTAND, false, NIES));
        }
    }
}
