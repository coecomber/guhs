package nl.juiced.guhs.feature.guhscape.skill.bos;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.core.BlockPos;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import nl.juiced.guhs.feature.guhscape.gevecht.GsEten;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;

/**
 * Guhscape golf 3, agent skills-bos (guhscape/CONTRACT_GOLF3.md): Vissen, Koken, Vuurmaken, Pijlmaken and Jagen, level 1 to ~40.
 * One line each in Features (register, payloads) and FeaturesClient ({@code client.GsBosClient.init}); the other shared hooks are one
 * line in GsKlikken (world clicks {@code bos_*}), GsInvoer (menu lines), GsItemActie + GsInventaris ("Zetten" for traps).
 * Report: guhscape/rapporten/RAPPORT_g3_bos.md. Resources: tools/features/guhscape_bos.py.
 */
public final class GsBos {
    private GsBos() {
    }

    public static void register(IEventBus modBus) {
        GsBosItems.register(modBus);
        GsBosItemsStub.register(modBus);   // STUB golf3: the lead removes this line with GsBosItemsStub
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(GsBos::naRegistratie));
        nl.juiced.guhs.world.TikWacht.post("GsBos", e -> GsBosWereld.serverTick(e.getServer()));
        // item on item: ours first, then whatever was there (kern's dry "Daar gebeurt niks." stays the fallback)
        var vorige = GsInventaris.gebruikOpHaak;
        GsInventaris.gebruikOpHaak = (p, a, b) -> GsBosKlik.gebruikOp(p, a, b) || vorige.probeer(p, a, b);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl && GsKern.in(sl)) {
                GsJagen.eigenaarWeg(sl, p);
            }
            GsBosKlik.vergeet(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getFrom() == GsKern.DIM && e.getEntity() instanceof ServerPlayer p) {
                ServerLevel gs = GsKern.level(p.level().getServer());
                if (gs != null) {
                    GsJagen.eigenaarWeg(gs, p);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> commando(e));
    }

    public static void payloads(PayloadRegistrar registrar) {
        GsBosPayloads.register(registrar);
    }

    /** After the registries are done: stackables, and every dish as food for agent gevecht's eating. */
    static void naRegistratie() {
        GsInventaris.STAPELBAAR.add(GsBosItems.VEER.get());
        GsInventaris.STAPELBAAR.add(GsBosItems.AAS.get());
        GsInventaris.STAPELBAAR.add(GsBosItems.PIJLSCHACHT.get());
        GsInventaris.STAPELBAAR.add(GsBosItems.GEVEDERDE_SCHACHT.get());
        for (GsPijlmaken.Pijl p : GsPijlmaken.Pijl.values()) {
            for (String id : new String[] {p.pijlId(), p.puntId()}) {
                Item i = GsBosItems.item(id);
                if (i != null) {
                    GsInventaris.STAPELBAAR.add(i);
                }
            }
        }
        for (String g : GsBosItems.GERECHTEN.keySet()) {
            GsEten.registreerEten("guhs:gs_" + g, GsBosItems.heelt(g), false);
        }
    }

    // =====================================================================================================================
    // dev command: /guhs guhscape bos info | spullen
    // =====================================================================================================================

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> bos = Commands.literal("bos").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        bos.then(Commands.literal("info").executes(c -> {
            GsBosWereld.definieer();
            for (String r : GsBosWereld.info()) {
                c.getSource().sendSuccess(() -> Component.literal(r), false);
            }
            if (c.getSource().getLevel() instanceof ServerLevel sl) {
                GsBosData d = GsBosData.van(sl);
                c.getSource().sendSuccess(() -> Component.literal("vuren: " + d.vuren.size() + ", vallen: " + d.vallen.size()), false);
            }
            return 1;
        }));
        bos.then(Commands.literal("spullen").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            spullen(p);
            return 1;
        }));
        // dev: go to a spot ("tp <groep|fornuis|veld>") and do the skill there, as a click would
        bos.then(Commands.literal("tp").then(Commands.argument("plek", StringArgumentType.word()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            ServerLevel level = GsKern.level(c.getSource().getServer());
            BlockPos doel = level == null ? null : GsBosWereld.tpDoel(level, StringArgumentType.getString(c, "plek"));
            return doel != null && GsKern.zetOp(p, doel) ? 1 : 0;
        })));
        bos.then(Commands.literal("vis").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            GsVisplek v = dichtsteVisplek(p);
            if (v != null) {
                GsTick.vervang(p, new GsVissen.VisActie(v, v.soort().methodes.get(0)));
            }
            return v != null ? 1 : 0;
        }));
        bos.then(Commands.literal("kook").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            BlockPos b = dichtsteBron(p);
            if (b != null) {
                GsKoken.begin(p, b, null);
            }
            return b != null ? 1 : 0;
        }));
        bos.then(Commands.literal("gebruik").then(Commands.argument("a", IntegerArgumentType.integer(0, 27))
                .then(Commands.argument("b", IntegerArgumentType.integer(0, 27)).executes(c -> {
                    GsInventaris.gebruikOp(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "a"), IntegerArgumentType.getInteger(c, "b"));
                    return 1;
                }))));
        bos.then(Commands.literal("zet").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (int i = 0; i < GsInventaris.VAKKEN; i++) {
                if (GsJagen.ValSoort.van(GsInventaris.vak(p, i).getItem()) != null) {
                    GsJagen.zetVanuit(p, i);
                    return 1;
                }
            }
            return 0;
        }));
        bos.then(Commands.literal("val").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!(p.level() instanceof ServerLevel sl)) {
                return 0;
            }
            for (GsBosData.Val v : GsBosData.van(sl).vallen) {
                if (v.eigenaar.equals(p.getUUID())) {
                    if (v.vangst == null) {
                        GsJagen.vang(sl, GsBosData.van(sl), v, GsJagen.Beest.KWETTERPIEPER);
                    } else {
                        GsTick.vervang(p, new GsJagen.Haal(v.pos, false));
                    }
                    return 1;
                }
            }
            return 0;
        }));
        event.getDispatcher().register(Commands.literal("guhs").then(Commands.literal("guhscape").then(bos)));
    }

    @javax.annotation.Nullable
    static GsVisplek dichtsteVisplek(ServerPlayer p) {
        GsVisplek best = null;
        for (GsVisplek v : p.level().getEntitiesOfClass(GsVisplek.class, p.getBoundingBox().inflate(32))) {
            if (best == null || v.distanceToSqr(p) < best.distanceToSqr(p)) {
                best = v;
            }
        }
        return best;
    }

    @javax.annotation.Nullable
    static BlockPos dichtsteBron(ServerPlayer p) {
        BlockPos best = null;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-16, -3, -16), p.blockPosition().offset(16, 3, 16))) {
            if (GsKoken.bron(p.level().getBlockState(b)) != null && (best == null || b.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) {
                best = b.immutable();
            }
        }
        return best;
    }

    /** Dev/test: a bag with every tool and some material of skills-bos, and level 40 in its five skills. */
    public static void spullen(ServerPlayer p) {
        GsInventaris.leeg(p);
        Item[] gereedschap = {GsBosItems.KLEIN_NET.get(), GsBosItems.HENGEL.get(), GsBosItems.VLIEGVISHENGEL.get(), GsBosItems.KREEFTENKOOI.get(),
                GsBosItems.TONDELDOOS.get(), GsBosItems.MES.get(), GsBosItems.STRIK.get(), GsBosItems.KOOIVAL.get()};
        for (Item i : gereedschap) {
            GsInventaris.voegToe(p, new ItemStack(i));
        }
        GsInventaris.voegToe(p, new ItemStack(GsBosItems.AAS.get(), 100));
        GsInventaris.voegToe(p, new ItemStack(GsBosItems.VEER.get(), 200));
        GsInventaris.voegToe(p, new ItemStack(GsBoom.Soort.BOOM.hout, 4));
        GsInventaris.voegToe(p, new ItemStack(GsBoom.Soort.EIK.hout, 2));
        for (GsSkill s : new GsSkill[] {GsSkill.VISSEN, GsSkill.KOKEN, GsSkill.VUURMAKEN, GsSkill.PIJLMAKEN, GsSkill.JAGEN}) {
            if (GsSkills.level(p, s) < 40) {
                GsSkills.zetXp(p, s, nl.juiced.guhs.feature.guhscape.skill.GsXp.xpVoor(40));
            }
        }
    }
}
