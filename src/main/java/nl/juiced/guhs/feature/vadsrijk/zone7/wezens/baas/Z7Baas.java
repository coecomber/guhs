package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.Levels;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Baas;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensApi;

/**
 * The base of the zone-7 field bosses: zone 3's fight engine ({@link Z3Baas}: rotation, fraction-of-max-Vads mechanics capped at 60 %,
 * immune/floor while a mechanic waits, per-tick tasks, enrage, the bouwdoos of the VFX kit) with the Vadswatt identity:
 * <ul>
 *   <li>texts under {@code vadsrijk.z7wezens.baas.<id>} (title + {@code .onder}); phase cards {@code vadsrijk.z7wezens.<kort>.fase<n>};</li>
 *   <li>zone 7 for the balance ([bazen] leven_vanaf_zone4: x5 HP; x1.4 damage is in the engine);</li>
 *   <li>its own music theme id ({@link #THEMA}; a related rendered theme until the ambacht slice renders it);</li>
 *   <li>chests from {@link Z7BazenLoot}; beaten = "afgesteld": pink steam and brass confetti.</li>
 * </ul>
 */
public abstract class Z7Baas extends Z3Baas {
    /** baasId -> (own theme, stand-in). */
    public static final Map<String, String[]> THEMA = new LinkedHashMap<>();

    static {
        THEMA.put("stoomwals", new String[] {"stoomwals", "brokkel"});
        THEMA.put("vonkenkoningin", new String[] {"vonkenkoningin", "spiegelzucht"});
    }

    protected Z7Baas(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public String titelKey() {
        return "vadsrijk.z7wezens.baas." + baasId();
    }

    @Override
    public int baasZone() {
        return 7;
    }

    @Override
    public void intro(ServerPlayer p, boolean eersteKeer) {
        super.intro(p, eersteKeer);
        Tips.toon(p, "vadsrijk.z7wezens.tip.baas_" + baasId());
    }

    @Override
    public int xp() {
        int l = Math.max(1, Math.min(Levels.MAX - 1, mobLevel()));
        return (int) Math.max(1, Math.round(Levels.beloningXp(l) * 0.35));
    }

    @Override
    protected int enrageTicks() {
        return 20 * 60 * 9;
    }

    /** The theme this boss plays now: its own when rendered, else the stand-in. */
    public static String thema(String baasId) {
        String[] t = THEMA.getOrDefault(baasId, new String[] {"algemeen", "algemeen"});
        if (GeluidPlan.BAAS_THEMAS.contains(t[0])) {
            return t[0];
        }
        return GeluidPlan.BAAS_THEMAS.contains(t[1]) ? t[1] : "algemeen";
    }

    @Nullable
    @Override
    public Identifier muziek() {
        return Guhs.id(GeluidPlan.baasId(thema(baasId())));
    }

    @Override
    protected LootTabel.Resultaat kistInhoud(ServerPlayer p, boolean eersteKill) {
        return Z7BazenLoot.kist(baasId(), p, mobLevel(), getRandom());
    }

    public void praat(String key, Object... args) {
        spreek("vadsrijk.z7wezens." + key, args);
    }

    @Override
    public void verslagen(@Nullable LivingEntity laatste) {
        boolean was = geplofd();
        super.verslagen(laatste);
        if (!was && geplofd() && level() instanceof ServerLevel sl) {
            for (ServerPlayer p : sl.players()) {
                if (bijdragen().spelers().contains(p.getUUID())) {
                    Z7WezensApi.baas(p, baasId());
                }
            }
        }
    }

    @Override
    public void registerControllers(com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        nl.juiced.guhs.feature.vadsrijk.vfx.BaasAnims.controllers(controllers);
    }

    @Override
    protected void opPlof() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        Z7Vfx.feest(sl, position().add(0, getBbHeight() / 2, 0), Math.max(1.5, getBbWidth()));
        sl.playSound(null, blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.NEUTRAL, 2f, 0.8f);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1f, 1.4f);
    }
}
