package nl.juiced.guhs.feature.vadsrijk.piepcape;

import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.bazen.BazenLoot;
import nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek;
import nl.juiced.guhs.feature.vadsrijk.economie.EcoUtil;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Sieraden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stats;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.VadsrijkCommando;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Slot;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3BazenApi;

/**
 * 1.11 De Piepcape: a JOKE cape of shed pieppiepmuisje coats (Graaf Piepvel's Pelszaal). No stats at all; while you wear it every
 * guh, Blub and (Poep)schilly recognises the mouse fur and gets ANGRY ({@link PiepBoos}).
 * <ul>
 *   <li><b>Two forms</b>: a real piece for the Vadsrijk cape slot ({@code guhs:vr_z3_baas_piepcape}, base type {@link #TYPE}: zero
 *   stats, bound, Rollen.GRAP keeps it at zero whatever the smid does), and a cosmetic cape {@link #KAAP} ("kaap:piepcape") for the
 *   Kledingkast / Garderobe, so it can be worn at home as a look. Worn = the look chosen, or the piece in the cape slot in the
 *   Vadsrijk ({@link #draagt}).</li>
 *   <li><b>Reward</b>: guaranteed the first time you beat Graaf Piepvel (z3-bazen moment "baas:piepvel"): the look for the account
 *   and the piece for this character (only handed out in the Vadsrijk: the inventories are separate). Catch-up for players who
 *   beat him before: at login and on entering the Vadsrijk ({@link #inhalen}).</li>
 *   <li>The look: tools/features/vadsrijk_piepcape.py (cape texture, item icon, the angry eyebrows, sounds, lang).</li>
 * </ul>
 * Dev (op 2): {@code /guhs vadsrijk piepcape geef|aan|uit|status|spawn <dier> <wild|tam>}.
 */
public final class Piepcape {
    public static final String TYPE = "z3baas_piepcape";
    public static final String ITEM_ID = "vr_z3_baas_piepcape";
    /** The per-character flag (SpelerData extra "piepcape"): the piece was handed out. */
    static final String DATA = "piepcape", GEKREGEN = "gekregen";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Guhs.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Guhs.MODID);

    public static final DeferredItem<Item> ITEM = ITEMS.registerItem(ITEM_ID, p -> new BazenLoot.BaasItem(p, TYPE),
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    /** The first guh that sees a cape wearer: the peacock warning call ("danger, warn the others"). */
    public static final DeferredHolder<SoundEvent, SoundEvent> PAUW_ALARM = geluid("piepcape.pauw_alarm");
    /** The guhs around answer the call (two other peacock calls). */
    public static final DeferredHolder<SoundEvent, SoundEvent> PAUW_ANTWOORD = geluid("piepcape.pauw_antwoord");
    /** A headbutt / a BOOS answer: the mouse squeak and the guh hurt sound, pitched angry. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BOZE_PIEP = geluid("piepcape.boze_piep");

    /** The look for the Kledingkast / Garderobe (back slot, zone 3: listed once zone 3 is open). */
    public static final Cosmetica.Ding KAAP = Cosmetica.registreer(new Cosmetica.Ding("kaap:piepcape", Cosmetica.Soort.KAAP, "baas:piepvel", null, 0, 3));

    private Piepcape() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> geluid(String naam) {
        return SOUNDS.register(naam, () -> SoundEvent.createVariableRangeEvent(Guhs.id(naam)));
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        SOUNDS.register(modBus);
        BasisTypes.registreer(new BasisType(TYPE, "guhs:" + ITEM_ID, Slot.CAPE, "cape", null, Element.GEEN, 0, 0, new Stats(), new Stats(), 1));
        Rollen.GRAP.add(TYPE);
        Z3BazenApi.MOMENT.add((p, moment) -> {
            if (moment.equals("baas:piepvel")) {
                beloon(p);
            }
        });
        Haken.BINNEN.add((p, binnen) -> {
            if (binnen) {
                inhalen(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                inhalen(p);
            }
        });
        Bazenboek.EERSTE_DROPS.add(new Bazenboek.EersteDrop("piepvel", Component.translatable("vadsrijk.bazenboek.drop.cape",
                Component.translatable("item.guhs." + ITEM_ID)), p -> heeftGekregen(p) || Kledingkast.heeft(p, KAAP.id())));
        PiepBoos.register();
        NeoForge.EVENT_BUS.addListener(Piepcape::commando);
    }

    public static void payloads(PayloadRegistrar r) {
        PiepcapePayloads.register(r);
    }

    // ---- what is worn --------------------------------------------------------------------------------------------------------------

    public static boolean isPiepcape(ItemStack s) {
        Uitrusting u = Rollen.van(s);
        return u != null && TYPE.equals(u.type());
    }

    /** The joke cape is on: the look chosen in the Kledingkast/Garderobe (anywhere), or the piece in the cape slot in the Vadsrijk. */
    public static boolean draagt(ServerPlayer p) {
        if (p.isSpectator()) {
            return false;
        }
        if (KAAP.id().equals(Kledingkast.keuze(p, "rug")) && Kledingkast.heeft(p, KAAP.id())) {
            return true;
        }
        return Vadsrijk.in(p) && isPiepcape(Sieraden.get(p, Slot.CAPE));
    }

    /** A fresh piece: level 1, bound, no bonuses, no stats (a joke). */
    public static ItemStack maakItem() {
        return Rollen.stack(new Uitrusting(TYPE, Zeldzaamheid.LEGENDARISCH, 1, List.of(), Element.GEEN, 0, 0, false, true, 0L));
    }

    // ---- the reward ----------------------------------------------------------------------------------------------------------------

    /** Graaf Piepvel beaten: the look (account) and, in the Vadsrijk, the piece (this character). Each only once. */
    static void beloon(ServerPlayer p) {
        Kledingkast.ontgrendel(p, KAAP.id(), true);
        geefItem(p, Vadsrijk.in(p));
    }

    /** Hands out the piece once per character (only {@code binnen}: the Vadsrijk inventory). True when it was given now. */
    public static boolean geefItem(ServerPlayer p, boolean binnen) {
        if (!binnen) {
            return false;
        }
        CompoundTag d = Spelers.data(p).extra(DATA);
        if (d.getBooleanOr(GEKREGEN, false)) {
            return false;
        }
        d.putBoolean(GEKREGEN, true);
        EcoUtil.geefOfBewaar(p, maakItem());
        p.sendSystemMessage(Component.translatable("vadsrijk.piepcape.gekregen").withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    static boolean heeftGekregen(ServerPlayer p) {
        return Spelers.data(p).extra(DATA).getBooleanOr(GEKREGEN, false);
    }

    /** Did this player (character) ever beat Graaf Piepvel? (the boss statistics, the old first-kill key, the first chest) */
    public static boolean piepvelVerslagen(ServerPlayer p) {
        try {
            Bazenboek.Baas b = Bazenboek.van("piepvel");
            if (b != null && Bazenboek.verslagen(p, b)) {
                return true;
            }
        } catch (RuntimeException e) {
            // (the boss book not ready: the first-chest key below)
        }
        return Spelers.data(p).extra("z3bazen").getBooleanOr("eerste_piepvel", false);
    }

    /** Catch-up (login, entering the Vadsrijk): beaten him before the Piepcape existed? Then the look, and in the Vadsrijk the piece. */
    static void inhalen(ServerPlayer p) {
        try {
            if (!piepvelVerslagen(p)) {
                return;
            }
            if (!Kledingkast.heeft(p, KAAP.id())) {
                Kledingkast.ontgrendel(p, KAAP.id(), true);
            }
            geefItem(p, Vadsrijk.in(p));
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("guhs/piepcape").warn("piepcape catch-up failed for {}", p.getName().getString(), e);
        }
    }

    // ---- dev commands --------------------------------------------------------------------------------------------------------------

    static final List<String> DIEREN = List.of("guh", "blub", "schilly", "poepschilly");

    private static void commando(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> k = Commands.literal("piepcape").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        k.then(Commands.literal("geef").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Kledingkast.ontgrendel(p, KAAP.id(), true);
            boolean binnen = Vadsrijk.in(p);
            if (binnen) {
                EcoUtil.geefOfBewaar(p, maakItem());
                Spelers.data(p).extra(DATA).putBoolean(GEKREGEN, true);
            }
            c.getSource().sendSuccess(() -> Component.literal(binnen ? "Piepcape: de look in je Kledingkast + het stuk in je tas (doe het in je cape-vak)."
                    : "Piepcape: de look staat in je Garderobe (het stuk zelf krijg je alleen in het Vadsrijk). Aandoen: /guhs vadsrijk piepcape aan"), false);
            return 1;
        }));
        k.then(Commands.literal("aan").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Kledingkast.ontgrendel(p, KAAP.id(), false);
            boolean ok = Kledingkast.kies(p, Cosmetica.Soort.KAAP, KAAP.id());
            c.getSource().sendSuccess(() -> Component.literal(ok ? "Piepcape aan (als look). Pas op voor guhs..." : "kon de Piepcape niet aandoen"), false);
            return 1;
        }));
        k.then(Commands.literal("uit").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (KAAP.id().equals(Kledingkast.keuze(p, "rug"))) {
                Kledingkast.kies(p, Cosmetica.Soort.KAAP, "");
            }
            c.getSource().sendSuccess(() -> Component.literal("Piepcape-look uit (zit hij nog in je cape-vak in het Vadsrijk? Klik het vakje om hem af te doen)."), false);
            return 1;
        }));
        k.then(Commands.literal("status").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            c.getSource().sendSuccess(() -> Component.literal("draagt Piepcape: " + draagt(p) + ", look ontgrendeld: " + Kledingkast.heeft(p, KAAP.id())
                    + ", stuk gekregen (dit karakter): " + heeftGekregen(p) + ", Piepvel verslagen: " + piepvelVerslagen(p) + ", boze dieren nu: "
                    + PiepBoos.aantalBoos()), false);
            return 1;
        }));
        k.then(Commands.literal("spawn").then(Commands.argument("dier", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(DIEREN, b))
                .executes(c -> spawn(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "dier"), false))
                .then(Commands.argument("soort", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("wild", "tam"), b))
                        .executes(c -> spawn(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "dier"),
                                StringArgumentType.getString(c, "soort").equals("tam"))))));
        event.getDispatcher().register(VadsrijkCommando.wortel(k));
    }

    /** Dev: a guh / Blub / Schilly / Poepschilly 5 blocks in front of you, wild or tamed by you. */
    static int spawn(ServerPlayer p, String dier, boolean tam) {
        var type = switch (dier) {
            case "blub" -> nl.juiced.guhs.feature.blub.BlubFeature.BLUBGUH.get();
            case "schilly" -> nl.juiced.guhs.feature.piep.PiepFeature.SCHILLY.get();
            case "poepschilly" -> nl.juiced.guhs.feature.piep.PiepFeature.POEPSCHILLY.get();
            default -> nl.juiced.guhs.registry.ModEntities.GUH.get();
        };
        ServerLevel sl = p.level();
        Mob m = (Mob) type.create(sl, EntitySpawnReason.COMMAND);
        if (m == null) {
            return 0;
        }
        Vec3 kijk = p.getLookAngle().multiply(1, 0, 1).normalize();
        m.snapTo(p.getX() + kijk.x * 5, p.getY(), p.getZ() + kijk.z * 5, p.getYRot() + 180, 0);
        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), EntitySpawnReason.COMMAND, null);
        if (tam && m instanceof TamableAnimal t) {
            t.tame(p);
        }
        m.setPersistenceRequired();
        sl.addFreshEntity(m);
        p.sendSystemMessage(Component.literal((tam ? "Tamme " : "Wilde ") + dier + " gespawnd.").withStyle(ChatFormatting.GRAY));
        return 1;
    }
}
