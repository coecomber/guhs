package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.HuisdierEntity;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Tips;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRollen;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Aankleden;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.As;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Bron;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk.Variant;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;

/**
 * Het Piep Paradijs, slice WEZENS: the creatures of the basin ({@link PpBewoners}, {@link PpDier}), the Knuffelalbum ({@link PpAlbum}),
 * the four pets and the Pluiseenhoorn mount. Non-combat: no creature here can be hurt, is hostile or drops anything; and no hostile
 * creature can appear in the basin ({@link #weiger}).
 * <p>String contract (guhs_vw_tools/PIEP_IDS.md): actions {@code pp_huisdier:<naam>}, {@code pp_rijdier:eenhoorn}; melds
 * {@code pp:geaaid_<soort>}, {@code pp:album_vol}, {@code pp:plonsje_gevoerd}, {@code pp:bel_geplopt}. Dev: {@link PpCommando}.
 * Models, textures, texts: tools/features/vadsrijk_pp_wezens.py.
 */
public final class PpWezens {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<ParticleType<?>> DEELTJES = DeferredRegister.create(Registries.PARTICLE_TYPE, Guhs.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<PpDier>> BEWONER = dier("pp_bewoner", 0.5f, 0.5f, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<PpDier>> PLUISEENHOORNTJE = dier("pp_pluiseenhoorntje", 0.9f, 1.3f, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<PpDier>> BELLENDRAAKJE = dier("pp_bellendraakje", 0.8f, 1.2f, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<PpDier>> GLIMFEETJE = dier("pp_glimfeetje", 0.6f, 0.65f, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<PpDier>> PLONSJE = dier("pp_plonsje", 1.3f, 2.1f, 6);
    public static final DeferredHolder<EntityType<?>, EntityType<PpZeepbel>> ZEEPBEL = ENTITIES.register("pp_zeepbel",
            () -> EntityType.Builder.<PpZeepbel>of(PpZeepbel::new, MobCategory.MISC).sized(0.6f, 0.6f).noSave().fireImmune().clientTrackingRange(4)
                    .updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id("pp_zeepbel"))));
    /** The little flowers behind a unicorn: they grow, stand a few seconds and fade (a particle: never a block). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOEMETJE = DEELTJES.register("pp_bloemetje", () -> new SimpleParticleType(false));

    /** The pets (action argument -> pet id). */
    public static final Map<String, String> HUISDIEREN = new LinkedHashMap<>();
    public static final Huisdier PET_EENHOORNTJE = pet("baby_pluiseenhoorntje", "pp_eenhoorntje", "pluiseenhoorntje", "baby_eenhoorntje", "huisdier_eenhoorntje", 0.42f, null);
    public static final Huisdier PET_DRAAKJE = pet("baby_bellendraakje", "pp_draakje", "bellendraakje", "bellendraakje", "huisdier_draakje", 0.38f, null);
    public static final Huisdier PET_FEETJE = pet("glimfeetje", "pp_glimfeetje", "glimfeetje", "glimfeetje", "huisdier_glimfeetje", 0.62f, "glimfeetje_glowmask");
    public static final Huisdier PET_PLONSJE = pet("mini_plonsje", "pp_plonsje", "plonsje_kopje", "plonsje_kopje", "plonsje_kopje", 0.5f, null);
    /** The action argument of the mount; with {@code "!"} behind it: also without a full album (dev). */
    public static final String EENHOORN = "eenhoorn";
    private static boolean klaar;

    private PpWezens() {
    }

    private static DeferredHolder<EntityType<?>, EntityType<PpDier>> dier(String id, float b, float h, int zicht) {
        return ENTITIES.register(id, () -> EntityType.Builder.<PpDier>of(PpDier::new, MobCategory.MISC).sized(b, h).noSave().fireImmune()
                .clientTrackingRange(zicht).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    private static Huisdier pet(String actie, String id, String model, String tex, String anim, float schaal, @Nullable String gloed) {
        HUISDIEREN.put(actie, id);
        return Huisdieren.registreer(new Huisdier(id, "guhs:vr_pp_huisdier_" + id.substring(3), "vadsrijk/piep/" + model, "textures/vadsrijk/piep/" + tex + ".png",
                "vadsrijk/piep/" + anim, schaal, gloed == null ? null : "textures/vadsrijk/piep/" + gloed + ".png"));
    }

    /** The entity type that plays this kind. */
    static EntityType<PpDier> type(PpSoort s) {
        return switch (s) {
            case PLUISEENHOORNTJE, BABY_EENHOORNTJE -> PLUISEENHOORNTJE.get();
            case BELLENDRAAKJE -> BELLENDRAAKJE.get();
            case GLIMFEETJE -> GLIMFEETJE.get();
            case PLONSJE -> PLONSJE.get();
            default -> BEWONER.get();
        };
    }

    /** The kind that belongs to a type by itself (for /summon), null for the generic resident. */
    @Nullable
    static PpSoort eigen(EntityType<?> t) {
        if (t == PLUISEENHOORNTJE.get()) {
            return PpSoort.PLUISEENHOORNTJE;
        }
        return t == BELLENDRAAKJE.get() ? PpSoort.BELLENDRAAKJE : t == GLIMFEETJE.get() ? PpSoort.GLIMFEETJE : t == PLONSJE.get() ? PpSoort.PLONSJE : null;
    }

    /** From VadsrijkFeature (common). */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        DEELTJES.register(modBus);
        registreer();
        // 1.11.6 "Vindbaar": the tracker goes to the creature a quest asks for
        for (PpSoort s : List.of(PpSoort.WOLKENSCHAAPJE, PpSoort.PLUISEENHOORNTJE, PpSoort.BELLENDRAAKJE, PpSoort.GLIMFEETJE)) {
            boolean thuis = s == PpSoort.WOLKENSCHAAPJE || s == PpSoort.PLUISEENHOORNTJE;   // (the dragon's nest is for you to find; the fairies: at night)
            Vondsten.doelwit("pp:geaaid_" + s.id(), p -> PpBewoners.dichtst(p, s, thuis));
        }
        Vondsten.doelwit("pp:bel_geplopt", PpBewoners::dichtsteBel);
        QuestMotor.ACTIES.put("pp_huisdier", PpWezens::huisdier);
        NpcRollen.koppelMet("pp_huisdier", PpWezens::huisdier);
        QuestMotor.ACTIES.put("pp_rijdier", PpWezens::rijdier);
        NpcRollen.koppelMet("pp_rijdier", PpWezens::rijdier);
        nl.juiced.guhs.world.TikWacht.post("PpWezens:tick", e -> {
            ServerLevel sl = e.getServer().getLevel(Vadsrijk.DIM);
            if (sl != null) {
                PpBewoners.tick(sl);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> PpBewoners.alleWeg());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                PpBewoners.vergeet(p);
                PpAlbum.vergeet(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getLevel() instanceof ServerLevel sl && sl.dimension() == Vadsrijk.DIM && weiger(e.getEntity())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 13) {
                if (p.getVehicle() instanceof RijdierEntity r && r.soort() == RijdierSoort.PLUISEENHOORN) {
                    Tips.toon(p, "vadsrijk.pp_wezens.rijdier.tip");
                }
                HuisdierEntity h = p.tickCount % 60 == 13 ? Huisdieren.uit(p) : null;
                if (h != null && h.soortId().equals(PET_EENHOORNTJE.id()) && h.onGround()) {   // (a little flower now and then)
                    p.level().sendParticles(BLOEMETJE.get(), h.getX(), h.getY() + 0.02, h.getZ(), 1, 0.2, 0, 0.2, 0);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(PpCommando::register);
    }

    /** The mount's coats and where it comes from (idempotent; also from the tests). */
    public static void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        RijdierSoort s = RijdierSoort.PLUISEENHOORN;
        Uiterlijk.registreer(new Variant(As.VACHT, Uiterlijk.NATUREL, s, 0xFFFFF8FC, Bron.START));
        Uiterlijk.registreer(new Variant(As.VACHT, "bloesem", s, 0xFFFFCEE2, Bron.stal(1800)));
        Uiterlijk.registreer(new Variant(As.VACHT, "munt", s, 0xFFC8F2DE, Bron.prestatie("lv10_pluiseenhoorn")));
        Uiterlijk.registreer(new Variant(As.VACHT, "nachtparel", s, 0xFF968CCE, Bron.veren(8)));
        Aankleden.SOORT_BRON.put(s, Bron.api("pp_pluiseenhoorn"));
    }

    /** No hostile creature ever appears in the basin (the non-combat zone), whatever asks for it. */
    static boolean weiger(net.minecraft.world.entity.Entity e) {
        return (e instanceof VadsrijkMob || e instanceof Enemy) && e.getY() > 40 && PpPlaatsen.inBekken(e.getX(), e.getZ());
    }

    /** Action {@code pp_huisdier:<naam>}. */
    static void huisdier(ServerPlayer p, String arg) {
        String id = arg == null ? null : HUISDIEREN.get(arg.trim().toLowerCase(java.util.Locale.ROOT));
        if (id == null) {
            com.mojang.logging.LogUtils.getLogger().warn("pp_huisdier: unknown pet '{}' (known: {})", arg, HUISDIEREN.keySet());
            return;
        }
        Huisdieren.geef(p, id);
    }

    /** Action {@code pp_rijdier:eenhoorn}: the mount, for who has the whole album. */
    static void rijdier(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim().toLowerCase(java.util.Locale.ROOT);
        if (!a.equals(EENHOORN) && !a.equals(EENHOORN + "!")) {
            com.mojang.logging.LogUtils.getLogger().warn("pp_rijdier: unknown mount '{}'", arg);
            return;
        }
        if (!a.endsWith("!") && !PpAlbum.vol(p)) {
            p.sendSystemMessage(Component.translatable("vadsrijk.pp_wezens.rijdier.nog", PpAlbum.aantal(p), PpAlbum.TOTAAL).withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        if (!Rijdieren.geef(p, RijdierSoort.PLUISEENHOORN)) {
            EcoUtil.zeg(p, "vadsrijk.pp_wezens.rijdier.al");
        }
    }

    /** FTB coverage (slice leven merges it into its chapter): quest/advancement id -> done. Texts: FTB in vadsrijk_pp_wezens.py. */
    public static final Map<String, Predicate<ServerPlayer>> FTB = Map.of(
            "vr_ftb_pp_album", PpAlbum::vol,
            "vr_ftb_pp_zeldzaam", p -> PpAlbum.aantalZeldzaam(p) > 0,
            "vr_ftb_pp_huisdieren", p -> huisdieren().stream().allMatch(h -> Huisdieren.heeft(p, h.id())),
            "vr_ftb_pp_rijdier", p -> Rijdieren.heeft(p, RijdierSoort.PLUISEENHOORN));

    /** The four pets (tests, book). */
    public static List<Huisdier> huisdieren() {
        return List.of(PET_EENHOORNTJE, PET_DRAAKJE, PET_FEETJE, PET_PLONSJE);
    }
}
