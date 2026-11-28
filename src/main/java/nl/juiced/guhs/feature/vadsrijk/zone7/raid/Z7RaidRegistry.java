package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import java.util.List;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.karakter.KarakterRegistry;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Flauwvallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arena;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.Arenas;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;

/**
 * Zone 7 "Vadswatt", slice Z7-RAID: "De Wijstoren, raid van de stilte" (lv 70, 1-10 players, 3 floors). Entities
 * {@code vr_z7_baas_posterwand|omroep|wijsneus} + {@code vr_z7raid_*}, lang {@code vadsrijk.z7raid.*}, arenas
 * {@code z7raid:<baas>}, dev commands {@code /guhs vadsrijk z7raid ...} ({@link Z7RaidCommando}), the quest action
 * {@code z7_raid:open}. Resources: tools/features/vadsrijk_u_z7raid.py; the inside: tools/vadsrijk/zone7/raid/wijstoren_binnen.py.
 */
public final class Z7RaidRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Guhs.MODID);

    private static <T extends VadsrijkMob> DeferredHolder<EntityType<?>, EntityType<T>> type(String id, EntityType.EntityFactory<T> f, float w, float h, float oog) {
        return ENTITIES.register(id, () -> EntityType.Builder.<T>of(f, MobCategory.MONSTER).sized(w, h).eyeHeight(oog).clientTrackingRange(16)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Guhs.id(id))));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Posterwand>> POSTERWAND = type("vr_z7_baas_posterwand", Posterwand::new, 2.2f, 4.4f, 3.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Omroep>> OMROEP = type("vr_z7_baas_omroep", Omroep::new, 2.6f, 4.6f, 3.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Wijsneus>> WIJSNEUS = type("vr_z7_baas_wijsneus", Wijsneus::new, 0.9f, 2.5f, 2.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Plakposter>> PLAKPOSTER = type("vr_z7raid_poster", Plakposter::new, 0.9f, 1.6f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Dempertje>> DEMPERTJE = type("vr_z7raid_demper", Dempertje::new, 0.7f, 1.4f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> TOETER = type("vr_z7raid_toeter", Z3Doel::new, 1.2f, 1.4f, 0.8f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> KLEP = type("vr_z7raid_klep", Z3Doel::new, 1.0f, 1.4f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Z3Doel>> PLAKPAK = type("vr_z7raid_plakpak", Z3Doel::new, 1.0f, 2.0f, 1.6f);

    private Z7RaidRegistry() {
    }

    public static void register(IEventBus modBus) {
        Z7RaidLoot.SET_ITEMS.size();   // (the item holders exist before ITEMS is registered)
        // 113-kerkerfix (kerker agent, test client 3): the pocket lies under Vadswatt's town area: no town life (animals, ijscoguh) in it
        nl.juiced.guhs.feature.vadsrijk.stadsleven.StadsLeven.GEEN_LEVEN.add(v -> Z7RaidPlekken.inToren(v.x, v.y, v.z));
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            for (var t : List.of(POSTERWAND, OMROEP)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                        .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.STEP_HEIGHT, 1.2).build());
            }
            e.put(WIJSNEUS.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64)
                    .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.2).build());
            for (var t : List.of(PLAKPOSTER, DEMPERTJE)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 48)
                        .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.STEP_HEIGHT, 1.2).build());
            }
            for (var t : List.of(TOETER, KLEP, PLAKPAK)) {
                e.put(t.get(), VadsrijkMob.basisAttributen().add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
            }
        });
        modBus.addListener((RegisterPayloadHandlersEvent e) -> Z7RaidPayloads.register(e.registrar("1")));
        Z7RaidLoot.typen();
        arenas();
        haken();
        Z7RaidBouw.register();
        Z7RaidHeraut.init();
        QuestMotor.ACTIES.put("z7_raid", Z7Raid::actie);
        nl.juiced.guhs.world.TikWacht.post("Z7RaidRegistry", e -> Z7Raid.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener(Z7RaidCommando::register);
    }

    private static void arenas() {
        for (int k = 1; k <= Z7RaidPlekken.VERDIEPINGEN; k++) {
            int verd = k;
            Arena a = new Arena(Z7Raid.arenaId(k), Z7RaidPlekken.midden(k), Z7RaidPlekken.STRAAL, Z7RaidPlekken.landing(k), 5,
                    Z7RaidPlekken.landing(k).above(2), "vadsrijk.z7raid." + Z7Raid.BAZEN[k], 2, k == Z7RaidPlekken.VERDIEPINGEN ? 17 : 10);
            Arenas.registreer(a, sl -> Z7Raid.magSpawnen(verd) ? maak(sl, verd) : null);
        }
    }

    public static VadsrijkBaas maak(ServerLevel sl, int k) {
        EntityType<? extends Z7RaidBaas> t = switch (k) {
            case 1 -> POSTERWAND.get();
            case 2 -> OMROEP.get();
            default -> WIJSNEUS.get();
        };
        Z7RaidBaas b = t.create(sl, EntitySpawnReason.SPAWNER);
        if (b != null) {
            b.stelIn(Z7RaidBaas.LEVEL, Element.ROZE, false, Set.of());
        }
        return b;
    }

    private static void haken() {
        Flauwvallen.CHECKPOINT_KIEZER.add(Z7Raid::checkpoint);
        Haken.FLAUW.add(Z7Raid::flauw);
        KarakterRegistry.ZACHT_ALS.add(Z7Raid::zacht);
        Spelers.EXTRA_STATS.add(Z7RaidLoot::stats);
        Schade.VOOR_KLAP.add((k, n) -> {
            if (k.soort() != Schade.Soort.WAAR && k.bron() instanceof ServerPlayer p && k.doel() instanceof Z7RaidBaas) {
                if (Z7Raid.gedempt(p)) {
                    n *= Z7Raid.GEDEMPT_SCHADE;   // muted: your hits make no sound and barely land
                }
            }
            if (k.soort() != Schade.Soort.WAAR && k.bron() instanceof Player p && k.doel() instanceof VadsrijkBaas && Z7RaidLoot.stukken(p) >= 4) {
                n *= Z7RaidLoot.BAAS_FACTOR;
            }
            return n;
        });
        Titels.registreer(new Titels.Titel("z7raid_stiltebreker", "gui.guhs.titels.naam.z7raid_stiltebreker", ChatFormatting.LIGHT_PURPLE,
                "guhs:vr_z7raid_toeterreplica", p -> Z7RaidLoot.heeftTitel(p, "stiltebreker")));
        Titels.registreer(new Titels.Titel("z7raid_luidspreker", "gui.guhs.titels.naam.z7raid_luidspreker", ChatFormatting.GOLD, "guhs:vr_z7raid_omroepboog",
                p -> Z7RaidLoot.heeftTitel(p, "luidspreker")));
    }
}
