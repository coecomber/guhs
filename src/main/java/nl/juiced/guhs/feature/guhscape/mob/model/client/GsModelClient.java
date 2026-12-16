package nl.juiced.guhs.feature.guhscape.mob.model.client;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.mob.GsRat;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelData;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster;
import nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters;
import nl.juiced.guhs.feature.guhscape.mob.model.GsStadDieren;

/**
 * Guhscape golf 4, agent monsters, client side: the renderers ({@link GsModelRenderer}) of every model monster, of Knabbelstede's
 * cow and sheep, and (two hooks: {@code GsGevechtClient.renderers}, {@code GsKernClient}) of the golf 3 placeholders: the test
 * area's rat ({@code rattenzwerm_ratje} without its cork hat), giant spider, wolf, Distelkobold (goblin without its helmet) and
 * the chicken.
 */
public final class GsModelClient {
    private GsModelClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(GsModelClient::renderers);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        GsModelMonsters.TYPES.forEach((model, type) -> e.registerEntityRenderer(type.get(), c -> new GsModelRenderer<GsModelMonster>(c, model, GsModelClient::blik)));
        e.registerEntityRenderer(GsModelMonsters.STAD_KOE.get(), c -> new GsModelRenderer<GsStadDieren.Koe>(c, "koe",
                k -> GsModelRenderer.Blik.van(GsModelData.variant("koe", ""))));
        e.registerEntityRenderer(GsModelMonsters.STAD_SCHAAP.get(), c -> new GsModelRenderer<GsStadDieren.Schaap>(c, "ram", s -> {
            GsModelData.Variant v = GsModelData.variant("ram", s.isSheared() ? "geschoren" : "");
            DyeColor d = s.getColor();
            int kleur = d == DyeColor.WHITE ? -1 : d == DyeColor.PINK ? 0xFFFFB4D2 : d.getTextureDiffuseColor();
            return new GsModelRenderer.Blik(v, v.verborgen, kleur);
        }));
    }

    /** GsGevechtClient hook: the golf 3 test monsters in the models' look. */
    public static void testMonsters(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(GsGevechtFeature.RAT.get(), c -> new GsModelRenderer<GsRat>(c, "rattenzwerm_ratje",
                r -> GsModelRenderer.Blik.van(GsModelData.variant("rattenzwerm_ratje", "rat"))));
        e.registerEntityRenderer(GsGevechtFeature.REUZENSPIN.get(), c -> new GsModelRenderer<>(c, "spin", GsModelClient::blik));
        e.registerEntityRenderer(GsGevechtFeature.WOLF.get(), c -> new GsModelRenderer<>(c, "wolf", GsModelClient::blik));
        e.registerEntityRenderer(GsGevechtFeature.DISTELKOBOLD.get(), c -> new GsModelRenderer<>(c, "goblin", GsModelClient::blik));
    }

    /** GsKernClient hook: the chicken. */
    public static void kip(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(GuhscapeFeature.KIP.get(), c -> new GsModelRenderer<GsKip>(c, "kip", GsModelClient::blik));
    }

    static GsModelRenderer.Blik blik(GsModelMonster m) {
        GsModelData.Variant v = m.uiterlijk();
        Set<String> extra = m.extraVerborgen();
        int kleur = wolkje(m) ? 0xFFFFB4D2 : -1;   // (golf 4 samenvoeg: Schaap Wolkje of Knabbelstede is pink)
        if (extra.isEmpty() && kleur == -1) {
            return GsModelRenderer.Blik.van(v);
        }
        Set<String> alle = new HashSet<>(v.verborgen);
        alle.addAll(extra);
        return new GsModelRenderer.Blik(v, alle, kleur);
    }

    /** The model ram named Wolkje (the name is synced; the tag is not). Not when shorn: then the pink wool is gone. */
    private static boolean wolkje(GsModelMonster m) {
        return "ram".equals(m.gsModel()) && !m.gsVariantKey().contains("geschoren") && m.getCustomName() != null
                && "Wolkje".equals(m.getCustomName().getString());
    }
}
