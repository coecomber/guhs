package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Sieraden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;

/**
 * The effects of the zone-7 named boss items (the "Effect:" line, lang {@code vadsrijk.bazen.effect.z7baas_*}):
 * <ul>
 *   <li>Walsknots: +20 % damage to automatons (and the Stoomwals).</li>
 *   <li>Stoomwalslaarzen: in Vadswatt you run 12 % faster (Snelpootjes).</li>
 *   <li>Fluitketeltje: in Vadswatt you take 8 % less damage.</li>
 *   <li>Vonkenkroon: every 12 s your next hit does +30 %.</li>
 *   <li>Bliksemboog: 12 % chance a spark jumps to a second foe within 5 blocks (40 % of the hit).</li>
 *   <li>Spoelscepter: your element hits do 8 % more.</li>
 * </ul>
 */
public final class Z7BazenEffecten {
    public static final String SPRONG = "z7_vonksprong";
    private static final Map<String, Long> AFKOEL = new ConcurrentHashMap<>();

    private Z7BazenEffecten() {
    }

    public static void register() {
        Schade.VOOR_KLAP.add(Z7BazenEffecten::voorKlap);
        Schade.NA_KLAP.add(Z7BazenEffecten::naKlap);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0 && Vadsrijk.in(p) && Z7WezensPlekken.inZone(p.getX(), p.getZ())
                    && "z7baas_stoomwalslaarzen".equals(gedragen(p, EquipmentSlot.FEET))) {
                Statussen.geef(p, Status.SNELPOOTJES, 30, 0.12, p);
            }
        });
    }

    @Nullable
    static String gedragen(ServerPlayer p, EquipmentSlot slot) {
        Uitrusting u = Rollen.van(p.getItemBySlot(slot));
        return u == null || u.verpluisd() || u.level() > Spelers.level(p) ? null : u.type();
    }

    @Nullable
    static String wapen(ServerPlayer p) {
        Uitrusting u = Spelers.wapen(p);
        return u == null || u.verpluisd() ? null : u.type();
    }

    @Nullable
    static String sieraad(ServerPlayer p, Slot s) {
        Uitrusting u = Rollen.van(Sieraden.get(p, s));
        return u == null || u.verpluisd() ? null : u.type();
    }

    /** An automaton (an unruly one, or the Stoomwals). */
    public static boolean automaat(VadsrijkMob m) {
        return m instanceof Z7Wezen w && w.afloop() == Z7Wezen.Afloop.AFSTELLEN || m instanceof Stoomwals;
    }

    private static boolean klaar(String key, long nu, long ticks) {
        if (nu < AFKOEL.getOrDefault(key, 0L)) {
            return false;
        }
        AFKOEL.put(key, nu + ticks);
        return true;
    }

    private static double voorKlap(Schade.Klap k, double n) {
        String skill = k.skillId() == null ? "" : k.skillId();
        if (skill.equals("status") || skill.equals(SPRONG)) {
            return n;
        }
        if (k.bron() instanceof ServerPlayer p && Vadsrijk.in(p) && k.doel() instanceof VadsrijkMob m && p.level() instanceof ServerLevel sl) {
            String w = wapen(p);
            if ("z7baas_walsknots".equals(w) && automaat(m)) {
                n *= 1.2;
            }
            if ("z7baas_spoelscepter".equals(w) && k.element() != null && k.element() != Element.GEEN) {
                n *= 1.08;
            }
            if ("z7baas_vonkenkroon".equals(gedragen(p, EquipmentSlot.HEAD)) && klaar(p.getUUID() + "kroon", sl.getGameTime(), 240)) {
                n *= 1.3;
            }
        }
        if (k.doel() instanceof ServerPlayer p && Vadsrijk.in(p) && Z7WezensPlekken.inZone(p.getX(), p.getZ()) && "z7baas_fluitketeltje".equals(sieraad(p, Slot.OORBEL))) {
            n *= 0.92;
        }
        return n;
    }

    private static void naKlap(Schade.Uitkomst u) {
        Schade.Klap k = u.klap();
        if (u.schade() <= 0 || SPRONG.equals(k.skillId()) || !(k.bron() instanceof ServerPlayer p) || !(k.doel() instanceof VadsrijkMob m)
                || !(p.level() instanceof ServerLevel sl) || !Vadsrijk.in(p) || !"z7baas_bliksemboog".equals(wapen(p)) || p.getRandom().nextDouble() >= 0.12) {
            return;
        }
        VadsrijkMob tweede = null;
        for (VadsrijkMob o : sl.getEntitiesOfClass(VadsrijkMob.class, m.getBoundingBox().inflate(5), o -> o != m && o.isAlive() && !o.geplofd())) {
            tweede = o;
            break;
        }
        if (tweede != null) {
            Z7Vfx.boog(sl, m.position().add(0, m.getBbHeight() * 0.6, 0), tweede.position().add(0, tweede.getBbHeight() * 0.6, 0), 5);
            Schade.doe(new Schade.Klap(p, tweede, u.schade() * 0.4, Element.ROZE, Schade.Soort.AFSTAND, false, SPRONG));
        }
    }
}
