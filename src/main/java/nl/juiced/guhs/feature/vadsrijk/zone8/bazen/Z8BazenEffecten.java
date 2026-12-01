package nl.juiced.guhs.feature.vadsrijk.zone8.bazen;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Sieraden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;

/**
 * The effects of the zone-8 named boss items (the "Effect:" line, lang {@code vadsrijk.bazen.effect.z8*}):
 * <ul>
 *   <li>De Stilstaander: stood still for 1.5 s = your hits do 18 % more. Ketelhoed van Stilstaan: 8 % less damage from bosses.
 *       Beurtnummer 1: every 15 s your next hit does +40 %.</li>
 *   <li>Heimweeboog: 15 % chance to set the foe warm (burning, 3 s). Herdersstaf: your element hits do 9 % more. Troostdekentje: in
 *       Het Ridderrijk 8 % less damage.</li>
 *   <li>Scheve Kroon: +7 % damage to bosses. Broodzaag: +20 % to foes below 30 % Vads. Tafelboog: every 10 s your next hit +35 %.
 *       Kandelaar: 12 % chance on a second flame (35 % of the hit). De Laatste Knabbelring: below 30 % Vads you get 25 % back, once a
 *       minute.</li>
 * </ul>
 */
public final class Z8BazenEffecten {
    public static final String VLAM = "z8_kandelaarvlam";
    private static final Map<String, Long> AFKOEL = new ConcurrentHashMap<>();
    /** Player -> where he stands, since when. */
    private static final Map<UUID, Vec3> PLEK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> STIL = new ConcurrentHashMap<>();

    private Z8BazenEffecten() {
    }

    public static void register() {
        Schade.VOOR_KLAP.add(Z8BazenEffecten::voorKlap);
        Schade.NA_KLAP.add(Z8BazenEffecten::naKlap);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 5 == 0 && Vadsrijk.in(p)) {
                Vec3 oud = PLEK.put(p.getUUID(), p.position());
                STIL.put(p.getUUID(), oud != null && oud.distanceToSqr(p.position()) < 0.01 ? STIL.getOrDefault(p.getUUID(), 0) + 5 : 0);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            PLEK.remove(e.getEntity().getUUID());
            STIL.remove(e.getEntity().getUUID());
        });
    }

    @Nullable
    private static String draagt(ServerPlayer p, EquipmentSlot slot) {
        Uitrusting u = Rollen.van(p.getItemBySlot(slot));
        return u == null || u.verpluisd() || u.level() > Spelers.level(p) ? null : u.type();
    }

    @Nullable
    private static String wapen(ServerPlayer p) {
        Uitrusting u = Spelers.wapen(p);
        return u == null || u.verpluisd() ? null : u.type();
    }

    private static boolean sieraad(ServerPlayer p, String type, Slot... slots) {
        for (Slot s : slots) {
            Uitrusting u = Rollen.van(Sieraden.get(p, s));
            if (u != null && !u.verpluisd() && type.equals(u.type())) {
                return true;
            }
        }
        return false;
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
        String skill = k.skillId() == null ? "" : k.skillId();
        if (skill.equals("status") || skill.equals(VLAM)) {
            return n;
        }
        if (k.bron() instanceof ServerPlayer p && Vadsrijk.in(p) && k.doel() instanceof VadsrijkMob m && p.level() instanceof ServerLevel sl) {
            String w = wapen(p);
            long nu = sl.getGameTime();
            if (w != null) {
                switch (w) {
                    case "z8baas_stilstaander" -> n *= STIL.getOrDefault(p.getUUID(), 0) >= 30 ? 1.18 : 1;
                    case "z8baas_herdersstaf" -> n *= k.element() != null && k.element() != Element.GEEN ? 1.09 : 1;
                    case "z8kerker_broodzaag" -> n *= m.vads() < m.maxVads() * 0.3 ? 1.2 : 1;
                    case "z8kerker_tafelboog" -> n *= klaar(p.getUUID() + "tafelboog", nu, 200) ? 1.35 : 1;
                    default -> {
                    }
                }
            }
            if (m instanceof VadsrijkBaas && "z8kerker_scheve_kroon".equals(draagt(p, EquipmentSlot.HEAD))) {
                n *= 1.07;
            }
            if (sieraad(p, "z8baas_beurtnummer", Slot.KETTING) && klaar(p.getUUID() + "beurtnummer", nu, 300)) {
                n *= 1.4;
            }
        }
        if (k.doel() instanceof ServerPlayer p && Vadsrijk.in(p)) {
            if (k.bron() instanceof VadsrijkBaas && "z8baas_ketelhoed".equals(draagt(p, EquipmentSlot.HEAD))) {
                n *= 0.92;
            }
            if (sieraad(p, "z8baas_troostdekentje", Slot.CAPE) && VadsrijkZones.zoneVan(p.getX(), p.getY(), p.getZ()) == VadsrijkZones.Zone.Z8) {
                n *= 0.92;
            }
        }
        return n;
    }

    private static void naKlap(Schade.Uitkomst u) {
        Schade.Klap k = u.klap();
        if (u.schade() <= 0 || VLAM.equals(k.skillId())) {
            return;
        }
        if (k.bron() instanceof ServerPlayer p && k.doel() instanceof VadsrijkMob m && p.level() instanceof ServerLevel sl && Vadsrijk.in(p) && !m.geplofd()) {
            String w = wapen(p);
            if ("z8baas_heimweeboog".equals(w) && p.getRandom().nextDouble() < 0.15) {
                Statussen.geef(m, Status.BRANDEND, 60, Math.max(1, u.schade() * 0.08), p);
            } else if ("z8kerker_kandelaar".equals(w) && p.getRandom().nextDouble() < 0.12) {
                sl.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 14, 0.3, 0.4, 0.3, 0.04);
                Schade.doe(new Schade.Klap(p, m, u.schade() * 0.35, Element.VUUR, Schade.Soort.MAGIE, false, VLAM));
            }
        }
        if (k.doel() instanceof ServerPlayer p && Vadsrijk.in(p) && p.level() instanceof ServerLevel sl) {
            double max = Spelers.maxVads(p), nu = Spelers.data(p).vads;
            if (nu > 0 && nu < max * 0.3 && sieraad(p, "z8kerker_knabbelring", Slot.RING, Slot.RING2) && klaar(p.getUUID() + "knabbelring", sl.getGameTime(), 1200)) {
                Schade.heal(null, p, max * 0.25);
                sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 6, 0.4, 0.3, 0.4, 0);
            }
        }
    }
}
