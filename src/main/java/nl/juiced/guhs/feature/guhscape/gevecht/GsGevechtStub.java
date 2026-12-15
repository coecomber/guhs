// STUB golf3: de lead verwijdert dit bij het samenvoegen
package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * STUB golf 3 (for this slice's own tests only): items of other agents, registered here under their real ids so gevecht can be
 * tested alone. Called by reflection from {@link GsGevechtFeature}, so deleting this file breaks nothing.
 * <ul>
 *   <li>agent quests: {@code gs_pijlenpikker}</li>
 *   <li>agent berg: the runes {@code gs_<soort>_rune}</li>
 *   <li>agent dorp (Kruidenkunde): {@code gs_<aanval|kracht|verdediging|gebed>_drankje_<1..4>}, {@code gs_flesje}, with their effects
 *   registered through {@link GsEten#registreerDrank} (the real owner does the same)</li>
 * </ul>
 */
public final class GsGevechtStub {
    // STUB golf3: de lead verwijdert dit bij het samenvoegen
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final String[] RUNEN = {"zucht", "plens", "kruimel", "vonk", "pruttel", "ster", "groei", "reis", "nacht", "hart", "vads"};
    public static final String[] DRANKJES = {"aanval", "kracht", "verdediging", "gebed"};
    private static final java.util.List<DeferredItem<Item>> RUNE_ITEMS = new java.util.ArrayList<>();

    static {
        ITEMS.registerSimpleItem("gs_pijlenpikker", () -> new Item.Properties().stacksTo(1));
        for (String r : RUNEN) {
            RUNE_ITEMS.add(ITEMS.registerSimpleItem("gs_" + r + "_rune", () -> new Item.Properties().stacksTo(99)));
        }
        for (String d : DRANKJES) {
            for (int i = 1; i <= 4; i++) {
                ITEMS.registerSimpleItem("gs_" + d + "_drankje_" + i, () -> new Item.Properties().stacksTo(1));
            }
        }
        ITEMS.registerSimpleItem("gs_flesje", () -> new Item.Properties().stacksTo(1));
    }

    private GsGevechtStub() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    public static void naRegistratie() {
        for (DeferredItem<Item> d : RUNE_ITEMS) {
            GsInventaris.STAPELBAAR.add(d.get());
        }
        for (String d : DRANKJES) {
            for (int i = 1; i <= 4; i++) {
                String leeg = i > 1 ? "guhs:gs_" + d + "_drankje_" + (i - 1) : "guhs:gs_flesje";
                GsEten.registreerDrank("guhs:gs_" + d + "_drankje_" + i, p -> {
                    switch (d) {
                    case "aanval" -> GsBoosts.boost(p, GsSkill.AANVALLEN, 3 + GsSkills.level(p, GsSkill.AANVALLEN) / 10, 3 + GsSkills.level(p, GsSkill.AANVALLEN) / 10);
                    case "kracht" -> GsBoosts.boost(p, GsSkill.KRACHT, 3 + GsSkills.level(p, GsSkill.KRACHT) / 10, 3 + GsSkills.level(p, GsSkill.KRACHT) / 10);
                    case "verdediging" -> GsBoosts.boost(p, GsSkill.VERDEDIGING, 3 + GsSkills.level(p, GsSkill.VERDEDIGING) / 10,
                            3 + GsSkills.level(p, GsSkill.VERDEDIGING) / 10);
                    default -> GsGebeden.herstel(p, 7 + GsSkills.level(p, GsSkill.GEBED) / 4);
                    }
                }, leeg);
            }
        }
    }
}
