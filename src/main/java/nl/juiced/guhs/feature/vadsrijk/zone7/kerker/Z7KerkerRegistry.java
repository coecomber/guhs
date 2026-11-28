package nl.juiced.guhs.feature.vadsrijk.zone7.kerker;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Boorkop;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.GroteDemper;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Ketelsmoor;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Opperdemper;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas.Z7Baas;

/**
 * Zone 7 "Vadswatt", the KERKER slice (Z7_CONTRACT, Z7_IDS "kerker"; VASTELAND_REVAMP Ronde 8, 12, 14-15, 18):
 * <ul>
 *   <li>the story dungeon <b>Het Hart van de Centrale</b> (main step 4, lv 66-68; {@link Hart}): the hatch in the Asput, the
 *       Ketelzaal with <b>Ketelsmoor</b>, the Drukkamer's valve order, the Tandwielgang's timed gears, the Raderkamer with
 *       <b>Opperdemper Sus</b>, the Kernhal with <b>De Grote Demper</b> and the blanket over the core, the Kernlift back up;</li>
 *   <li>the cave run <b>De Kopermijn</b> (lv 66-68; {@link Kopermijn}): the lift shaft DOWN (a wave per stop, the cage only moves
 *       on with everyone aboard), <b>De Ontspoorde Boorkop</b> at the bottom, the secret old shaft with the first Guhrad;</li>
 *   <li>the GEDEMPT effect of the Dempers' zones (no sound, no boss bar on the client), the quest actions {@code z7_kerker},
 *       {@code z7_grot} and the dev commands {@code /guhs vadsrijk z7kerker|z7grot ...}.</li>
 * </ul>
 * Ids {@code guhs:vr_z7_baas_*}, {@code guhs:vr_z7kerker_*}, arenas {@code z7kerker:*}, lang {@code vadsrijk.z7kerker.*} /
 * {@code vadsrijk.z7grot.*}; resources tools/features/vadsrijk_z7kerker.py.
 */
public final class Z7KerkerRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Guhs.MODID);

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> baas(String id, EntityType.EntityFactory<T> f, float b, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(b, h).eyeHeight(h * 0.8f).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Ketelsmoor>> KETELSMOOR = baas("vr_z7_baas_ketelsmoor", Ketelsmoor::new, 2.4f, 2.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Opperdemper>> OPPERDEMPER = baas("vr_z7_baas_opperdemper", Opperdemper::new, 0.9f, 2.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<GroteDemper>> GROTE_DEMPER = baas("vr_z7_baas_grote_demper", GroteDemper::new, 1.5f, 3.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Boorkop>> BOORKOP = baas("vr_z7_baas_boorkop", Boorkop::new, 2.8f, 2.6f);
    /** The mechanic objects (zone 3's Z3Doel with our models): the Ketelzaal's valves and the blanket's hooks. */
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KLEP = baas("vr_z7kerker_klep", Z3Doel::new, 0.9f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> HAAK = baas("vr_z7kerker_dekenhaak", Z3Doel::new, 0.9f, 1.8f);

    /** Gedempt: in a Demper's "sst" zone (the client mutes the sounds and hides the boss bar, the hints and the effect icons). */
    public static final DeferredHolder<MobEffect, MobEffect> GEDEMPT_EFFECT = EFFECTS.register("vr_z7_gedempt",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8A8894) {
            });
    public static final Holder<MobEffect> GEDEMPT = GEDEMPT_EFFECT;

    /** Command name -> boss type (dev command, gametests). */
    public static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<? extends Z7Baas>>> BAZEN = new LinkedHashMap<>();
    public static final String ARENA_KETEL = "z7kerker:ketelsmoor", ARENA_RADER = "z7kerker:opperdemper", ARENA_KERN = "z7kerker:grote_demper";
    public static final int LV_KETELSMOOR = 66, LV_OPPERDEMPER = 67, LV_GROTE_DEMPER = 68, LV_BOORKOP = 68;

    static {
        BAZEN.put("ketelsmoor", KETELSMOOR);
        BAZEN.put("opperdemper", OPPERDEMPER);
        BAZEN.put("grote_demper", GROTE_DEMPER);
        BAZEN.put("boorkop", BOORKOP);
    }

    private Z7KerkerRegistry() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            for (var t : List.of(KETELSMOOR, OPPERDEMPER, GROTE_DEMPER, BOORKOP)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48)
                        .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.2).build());
            }
            for (var t : List.of(KLEP, HAAK)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        Z7Toegang.registreer();
        arenas();
        Hart.registreer();
        Kopermijn.registreer();
        // 113-kerkerfix: the Hart and the mine lie under Vadswatt's town area: no town life (guhs, Blubs, town animals) in them
        nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.GEEN_LEVEN.add(v -> Z7KerkerPlekken.inKerker(v.x, v.y, v.z) || Z7KerkerPlekken.inMijn(v.x, v.y, v.z));
        NeoForge.EVENT_BUS.addListener(Z7KerkerCommando::register);
    }

    private static void arena(Arena a, int lv, Element e, java.util.function.Function<ServerLevel, ? extends Z7Baas> maak) {
        Arenas.registreer(a, sl -> {
            Z7Baas b = maak.apply(sl);
            if (b != null) {
                b.stelIn(lv, e, false, Set.of());
            }
            return b;
        });
    }

    /** The three arenas of Het Hart van de Centrale (respawn 5 min, like zone 6's dungeon). */
    static void arenas() {
        if (Arenas.van(ARENA_KETEL) != null) {
            return;
        }
        var k = Z7KerkerPlekken.KETELZAAL;
        arena(new Arena(ARENA_KETEL, k, Z7KerkerPlekken.KETEL_STRAAL + 2, k.offset(Z7KerkerPlekken.KETEL_STRAAL + 4, 0, 0), 300, k.offset(15, 2, 3),
                "vadsrijk.z7kerker.baas.ketelsmoor").met(Z7KerkerPlekken.KETEL_STRAAL + 2, 2, 8), LV_KETELSMOOR, Element.VUUR,
                sl -> KETELSMOOR.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.SPAWNER));
        var r = Z7KerkerPlekken.RADERKAMER;
        arena(new Arena(ARENA_RADER, r, Z7KerkerPlekken.RADER_STRAAL, r.offset(0, 0, Z7KerkerPlekken.RADER_STRAAL - 1), 300, r.offset(-6, 2, 5),
                "vadsrijk.z7kerker.baas.opperdemper").met(Z7KerkerPlekken.RADER_STRAAL, 2, 8), LV_OPPERDEMPER, Element.ROZE,
                sl -> OPPERDEMPER.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.SPAWNER));
        var c = Z7KerkerPlekken.KERN;
        arena(new Arena(ARENA_KERN, c, Z7KerkerPlekken.KERN_STRAAL + 1, c.offset(-14, 0, 6), 300, c.offset(-13, 2, 9),
                "vadsrijk.z7kerker.baas.grote_demper").met(Z7KerkerPlekken.KERN_STRAAL + 1, 2, 14), LV_GROTE_DEMPER, Element.ROZE,
                sl -> GROTE_DEMPER.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.SPAWNER));
    }

    /** The Vadsrijk level (null outside a running server). */
    static ServerLevel wereld(net.minecraft.server.MinecraftServer s) {
        return Vadsrijk.level(s);
    }
}
