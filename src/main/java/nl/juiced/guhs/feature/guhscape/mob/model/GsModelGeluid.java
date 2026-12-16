package nl.juiced.guhs.feature.guhscape.mob.model;

import java.util.Map;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Guhscape golf 4: vanilla sounds that fit a model (attack, hit, death); anything else sounds like a generic monster. */
final class GsModelGeluid {
    private record G(SoundEvent aanval, SoundEvent geraakt, SoundEvent dood) {
    }

    private static final G STANDAARD = new G(SoundEvents.PLAYER_ATTACK_WEAK, SoundEvents.HOSTILE_HURT, SoundEvents.HOSTILE_DEATH);
    private static final G VOGEL = new G(SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_HURT, SoundEvents.PARROT_DEATH);
    private static final G RUND = new G(SoundEvents.GOAT_RAM_IMPACT, SoundEvents.GOAT_HURT, SoundEvents.GOAT_DEATH);
    private static final G BEER = new G(SoundEvents.POLAR_BEAR_AMBIENT, SoundEvents.POLAR_BEAR_HURT, SoundEvents.POLAR_BEAR_DEATH);
    private static final G GROOT = new G(SoundEvents.RAVAGER_ATTACK, SoundEvents.RAVAGER_HURT, SoundEvents.RAVAGER_DEATH);
    private static final G KOBOLD = new G(SoundEvents.PLAYER_ATTACK_WEAK, SoundEvents.PIGLIN_HURT, SoundEvents.PIGLIN_DEATH);
    private static final G MIKA = new G(SoundEvents.PLAYER_ATTACK_WEAK, SoundEvents.PILLAGER_HURT, SoundEvents.PILLAGER_DEATH);

    private static final Map<String, G> PER_MODEL = Map.ofEntries(
            Map.entry("rattenzwerm_ratje", new G(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH)),
            Map.entry("kip", VOGEL), Map.entry("eend", VOGEL), Map.entry("meeuw", VOGEL),
            Map.entry("koe", RUND), Map.entry("ram", new G(SoundEvents.GOAT_RAM_IMPACT, SoundEvents.SHEEP_HURT, SoundEvents.SHEEP_DEATH)),
            Map.entry("slaapbuffel", RUND), Map.entry("minotaurus", RUND),
            Map.entry("kikker", new G(SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH)),
            Map.entry("everzwijn", new G(SoundEvents.HOGLIN_ATTACK, SoundEvents.HOGLIN_HURT, SoundEvents.HOGLIN_DEATH)),
            Map.entry("beer", BEER), Map.entry("aap", BEER),
            Map.entry("wolf", new G(SoundEvents.FOX_BITE, SoundEvents.FOX_HURT, SoundEvents.FOX_DEATH)),
            Map.entry("eenhoorn", new G(SoundEvents.HORSE_ANGRY, SoundEvents.HORSE_HURT, SoundEvents.HORSE_DEATH)),
            Map.entry("mammoet", GROOT), Map.entry("heuvelreus", GROOT), Map.entry("ogress", GROOT), Map.entry("ent", GROOT),
            Map.entry("krokodil", new G(SoundEvents.PHANTOM_BITE, SoundEvents.DROWNED_HURT, SoundEvents.DROWNED_DEATH)),
            Map.entry("schorpioen", new G(SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH)),
            Map.entry("spin", new G(SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH)),
            Map.entry("goblin", KOBOLD), Map.entry("hobgoblin", KOBOLD), Map.entry("dwerg", KOBOLD),
            Map.entry("imp", new G(SoundEvents.VEX_CHARGE, SoundEvents.VEX_HURT, SoundEvents.VEX_DEATH)),
            Map.entry("ijskrijger", new G(SoundEvents.PLAYER_ATTACK_WEAK, SoundEvents.STRAY_HURT, SoundEvents.STRAY_DEATH)),
            Map.entry("golem", new G(SoundEvents.IRON_GOLEM_ATTACK, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH)),
            Map.entry("bobbelkruiper", new G(SoundEvents.ZOGLIN_ATTACK, SoundEvents.ZOGLIN_HURT, SoundEvents.ZOGLIN_DEATH)),
            Map.entry("demon", new G(SoundEvents.BLAZE_SHOOT, SoundEvents.BLAZE_HURT, SoundEvents.BLAZE_DEATH)),
            Map.entry("draak", new G(SoundEvents.ENDER_DRAGON_FLAP, SoundEvents.ENDER_DRAGON_HURT, SoundEvents.RAVAGER_DEATH)),
            Map.entry("skelet", new G(SoundEvents.SKELETON_STEP, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH)),
            Map.entry("zombie", new G(SoundEvents.PLAYER_ATTACK_WEAK, SoundEvents.HUSK_HURT, SoundEvents.HUSK_DEATH)),
            Map.entry("spook", new G(SoundEvents.VEX_CHARGE, SoundEvents.VEX_HURT, SoundEvents.VEX_DEATH)),
            Map.entry("ankou", new G(SoundEvents.WARDEN_ATTACK_IMPACT, SoundEvents.STRAY_HURT, SoundEvents.STRAY_DEATH)),
            Map.entry("bandiet_mika", MIKA), Map.entry("mika_schurk", MIKA));

    private GsModelGeluid() {
    }

    static SoundEvent aanval(String model) {
        return PER_MODEL.getOrDefault(model, STANDAARD).aanval();
    }

    static SoundEvent geraakt(String model) {
        return PER_MODEL.getOrDefault(model, STANDAARD).geraakt();
    }

    static SoundEvent dood(String model) {
        return PER_MODEL.getOrDefault(model, STANDAARD).dood();
    }
}
