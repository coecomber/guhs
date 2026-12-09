package nl.juiced.guhs.feature.vadsrijk.huisdieren;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;

/**
 * Ronde 19: every pet has a small ALWAYS-ON bonus of its own while it is your active pet in the Vadsrijk (on top of its ability and the
 * ability's passive, {@code rijdier.Maatjes}). Small on purpose: you pick the pet you like, not the strongest. ONE table
 * ({@link #TABEL}: pet id -> {@link Bonus}); texts {@code vadsrijk.huisdier.<id>.altijd} (shown in the Huisdieren tab and the pet
 * tooltip). The kinds:
 * <ul>
 *   <li>{@link Soort#STAT}: a stat through kern's {@code Spelers.EXTRA_STATS} (a map lookup per stat calculation);</li>
 *   <li>{@link Soort#VAL}: less fall damage ({@code LivingFallEvent});</li>
 *   <li>{@link Soort#ZWEM}: swimming a little faster (a water-movement modifier while in water, checked once a second);</li>
 *   <li>{@link Soort#NACHT}: a little night vision underground (in a cave: no sky above and below the surface; checked once a second);</li>
 *   <li>{@link Soort#DROP}: a small chance on an extra loot roll of a beaten creature ({@code Haken.VERSLAGEN}).</li>
 * </ul>
 * A pet without a row has no always-bonus (the gametest checks that every registered pet has one).
 */
public final class AltijdBonus {
    public enum Soort {
        STAT, VAL, ZWEM, NACHT, DROP
    }

    /** One always-bonus: kind, value (STAT: the stat's points; VAL/ZWEM/DROP: a fraction), stat (STAT only). */
    public record Bonus(Soort soort, double waarde, @Nullable Stat stat) {
    }

    public static final Map<String, Bonus> TABEL = new LinkedHashMap<>();
    /** piep-wezens: the Paradise pets with something extra. */
    public static final String FEETJE = "pp_glimfeetje", PLONSJE = "pp_plonsje";
    private static final Identifier ADEM_ID = Guhs.id("huisdier_altijd_adem");
    private static final Identifier ZWEM_ID = Guhs.id("huisdier_altijd_zwem");
    private static boolean geregistreerd;

    private static void stat(String pet, Stat s, double v) {
        TABEL.put(pet, new Bonus(Soort.STAT, v, s));
    }

    private static void zet(String pet, Soort s, double v) {
        TABEL.put(pet, new Bonus(s, v, null));
    }

    static {
        // zone 1-2 + the cave pets
        stat("klodderreus", Stat.VADS, 40);
        stat("koning_klodder", Stat.HEALKRACHT, 2);
        stat("galmwolf", Stat.KRITIEK, 1.5);
        stat("zoempje", Stat.AANVALSSNELHEID, 2);
        zet("glimhoedje", Soort.NACHT, 1);
        stat("tinkeltje", Stat.KRITIEKSCHADE, 4);
        stat("knoestje", Stat.VERDEDIGING, 5);
        stat("zeurtje", Stat.ELEMENTWEERSTAND, 2);
        zet("pluisje", Soort.VAL, 0.2);
        stat("galmpje", Stat.COOLDOWNREDUCTIE, 1.5);
        // zone 3
        zet("kruinroofvogel", Soort.VAL, 0.25);
        zet("piepje", Soort.DROP, 0.02);
        stat("vahoegje", Stat.ELEMENTSCHADE, 2);
        // zone 4
        zet("zeeslurfje", Soort.ZWEM, 0.08);
        stat("vliegertje", Stat.LOOPSNELHEID, 2);
        // zone 5
        stat("droomwalvisje", Stat.WIJSHEID, 4);
        stat("donderbuikje", Stat.VERDEDIGING, 6);
        stat("warmpje", Stat.HEALKRACHT, 3);
        stat("lokpopje", Stat.KRITIEKSCHADE, 5);
        // zone 6
        stat("fennekje", Stat.BEHENDIGHEID, 4);
        zet("springpiepje", Soort.VAL, 0.2);
        zet("sterretje", Soort.NACHT, 1);
        zet("dadelaapje", Soort.DROP, 0.03);
        stat("bobbeltje", Stat.VADS, 50);
        stat("wormelientje", Stat.VERDEDIGING, 5);
        stat("zoutklontje", Stat.ELEMENTWEERSTAND, 2);
        stat("sterrenguhtje", Stat.WIJSHEID, 4);
        stat("sterrenpluisje", Stat.ELEMENTSCHADE, 2);
        // zone 7
        stat("tandwielslakje", Stat.VERDEDIGING, 5);
        zet("koperen_uiltje", Soort.NACHT, 1);
        stat("opwindmuisje", Stat.LOOPSNELHEID, 3);
        stat("stoomkikker", Stat.KRACHT, 4);
        zet("dakduif", Soort.VAL, 0.25);
        zet("roetkatje", Soort.DROP, 0.03);
        zet("kanaaleend", Soort.ZWEM, 0.08);
        stat("schoorsteenrat", Stat.KRITIEK, 1.5);
        // zone 8 (z8-wezens; texts in vadsrijk_z8wezens.py)
        stat("schildknaapje", Stat.VERDEDIGING, 6);
        zet("zwaankuiken", Soort.ZWEM, 0.08);
        stat("berenwelpje", Stat.VADS, 50);
        zet("hertenkalfje", Soort.NACHT, 1);
        zet("dassenjong", Soort.DROP, 0.03);
        // zone 10 De Holle Berg (z10-wezens; texts in vadsrijk_zone10_wezens.py): the canary sings you quicker, the glow worm lights the caves,
        // the crystal snail's house shields, the little bat breaks a fall, the salamander keeps you warm
        stat("mijnkanarie", Stat.COOLDOWNREDUCTIE, 1.5);
        zet("lichtpitje", Soort.NACHT, 1);
        stat("kristalslakje", Stat.ELEMENTWEERSTAND, 3);
        zet("grotvleermuisje", Soort.VAL, 0.2);
        stat("salamandertje", Stat.HEALKRACHT, 3);
        // zone 11 Het Keizerrijk (z11-wezens; texts in vadsrijk_zone11_wezens.py): the lamb keeps you fresh, the pump mouse makes you quick, the
        // stamp paw stands in front of you, the colour spot colours your spells, the pink moon lights the night
        stat("bloeilammetje", Stat.VADS, 50);   // (pet bonuses stay small: at most 50, VadsrijkBeestjesGameTests.altijdBonus)
        stat("pompmuisje", Stat.LOOPSNELHEID, 3);
        stat("stempelpootje", Stat.VERDEDIGING, 6);
        stat("kleurvlekje", Stat.ELEMENTSCHADE, 2);
        zet("roze_maantje", Soort.NACHT, 1);
        // Het Piep Paradijs (piep-wezens): small support bonuses; the fairy also lights a little outside at night, Plonsje holds your breath
        stat("pp_eenhoorntje", Stat.HEALKRACHT, 2);
        stat("pp_draakje", Stat.ELEMENTWEERSTAND, 3);
        zet(FEETJE, Soort.NACHT, 1);
        zet(PLONSJE, Soort.ZWEM, 0.08);
    }

    private AltijdBonus() {
    }

    @Nullable
    public static Bonus van(@Nullable String pet) {
        return pet == null ? null : TABEL.get(pet);
    }

    public static String tekstKey(String pet) {
        return "vadsrijk.huisdier." + pet + ".altijd";
    }

    /** The bonus that counts for this player now: their active pet's, only in the Vadsrijk. */
    @Nullable
    public static Bonus actief(ServerPlayer p) {
        if (!Vadsrijk.in(p)) {
            return null;
        }
        Huisdier h = Huisdieren.actief(p);
        return h == null ? null : TABEL.get(h.id());
    }

    /** The stats an always-bonus gives (empty for the other kinds). */
    public static Stats stats(@Nullable Bonus b) {
        return b != null && b.soort() == Soort.STAT && b.stat() != null ? Stats.van(b.stat(), b.waarde()) : new Stats();
    }

    /** The fall damage factor (1 = none). */
    public static double valFactor(@Nullable Bonus b) {
        return b != null && b.soort() == Soort.VAL ? 1 - b.waarde() : 1;
    }

    /** From Z7WezensRegistry.register (common setup). */
    public static void register() {
        if (geregistreerd) {
            return;
        }
        geregistreerd = true;
        Spelers.EXTRA_STATS.add(p -> stats(actief(p)));
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                double f = valFactor(actief(p));
                if (f < 1) {
                    e.setDamageMultiplier((float) (e.getDamageMultiplier() * f));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 3) {
                elkeSeconde(p);
            }
        });
        Haken.VERSLAGEN.add(v -> {
            VadsrijkMob m = v.mob();
            String tabel = m.lootTabel();
            if (tabel == null || LootTabellen.van(tabel) == null) {
                return;
            }
            for (ServerPlayer p : v.helpers()) {
                Bonus b = actief(p);
                if (b != null && b.soort() == Soort.DROP && p.getRandom().nextDouble() < b.waarde()) {
                    LootTabel.Resultaat r = LootTabellen.van(tabel).rol(m.mobLevel(), p.getRandom());
                    if (!r.items().isEmpty()) {
                        LootBundel.laatVallen(p, m.position().add(0, 0.5, 0), new LootTabel.Resultaat(List.<ItemStack>copyOf(r.items()), 0), 0);
                    }
                }
            }
        });
    }

    /** Once a second per player: the swimming modifier on/off, the night vision underground. */
    static void elkeSeconde(ServerPlayer p) {
        Bonus b = actief(p);
        AttributeInstance a = p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
        boolean zwem = b != null && b.soort() == Soort.ZWEM && p.isInWater();
        if (a != null) {
            boolean heeft = a.getModifier(ZWEM_ID) != null;
            if (zwem && !heeft) {
                a.addTransientModifier(new AttributeModifier(ZWEM_ID, b.waarde(), AttributeModifier.Operation.ADD_VALUE));
            } else if (!zwem && heeft) {
                a.removeModifier(ZWEM_ID);
            }
        }
        Huisdier h = b == null ? null : Huisdieren.actief(p);
        AttributeInstance adem = p.getAttribute(Attributes.OXYGEN_BONUS);
        boolean langer = h != null && h.id().equals(PLONSJE);
        if (adem != null && langer != (adem.getModifier(ADEM_ID) != null)) {
            if (langer) {
                adem.addTransientModifier(new AttributeModifier(ADEM_ID, 1, AttributeModifier.Operation.ADD_VALUE));
            } else {
                adem.removeModifier(ADEM_ID);
            }
        }
        boolean buiten = h != null && h.id().equals(FEETJE) && nl.juiced.guhs.feature.vadsrijk.ritme.Rooster.nacht(p.level());
        if (b != null && b.soort() == Soort.NACHT && (inGrot(p) || buiten)) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
    }

    /** Underground: no sky straight above and well below the surface. */
    static boolean inGrot(ServerPlayer p) {
        BlockPos b = p.blockPosition();
        return !p.level().canSeeSky(b) && b.getY() < p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()) - 4;
    }
}
