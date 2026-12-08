package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * Zone 11 finale: who is in which copy of the Lege Schaal, and the flow around the fight (SPELEN11 6, VERHAAL11 4.6, BOUWPLAN11 7):
 * <ol>
 *   <li><b>In</b>: the quest action {@code zone11_finale:start} (verhaal), or standing at the troondeur ({@code zone11_finale_ingang}) with hq17
 *       open and Krabbel spoken; {@code zone11_finale:opnieuw} / the command {@code opnieuw} = a replay after you finished (the Gids'
 *       Herinneringen: no flags, no melds, no loot). Every player gets a free slot of {@link Z11FinalePlekken} (built once,
 *       {@link Z11FinaleKom}) and arrives on the balcony; down the spiral, the floor counts as area {@code zone11_schaal} (hq17 goal 1).</li>
 *   <li><b>Fight</b>: {@link Z11FinaleKeizer}; a faint ({@link #flauw}) wakes you on the rim and the phase starts again; three in one phase =
 *       Vahoegje's steuntje (can be switched off). A logout ends the copy (you come back at Kamp Laatste Tree: Terugkeer; the phase stays).</li>
 *   <li><b>The gift</b> ({@link #gegeven}): the Keizer counts as cheered up (hq17 goal 2), meld {@code zone11:koek}, then the scenes
 *       ({@link Z11FinaleScenes#naGave}); at their end ({@link #klaar}) the flags and meld {@code finale_klaar}, and you stand on the real throne
 *       balcony.</li>
 * </ol>
 */
public final class Z11Finale {
    public static final String HQ17 = Z11Ids.HOOFD.get(16), HQ18 = Z11Ids.HOOFD.get(17);
    public static final String T = "vadsrijk.zone11finale.";

    enum Stand {
        BOUW, AANKOMST, GEVECHT, SCENES, KLAAR
    }

    static final class Sessie {
        final UUID speler;
        final int slot;
        final boolean opnieuw;
        Stand stand = Stand.BOUW;
        @Nullable
        UUID keizer;
        @Nullable
        Z11FinaleKom.Bouwer bouwer;
        long sinds;
        int hint;

        Sessie(UUID speler, int slot, boolean opnieuw) {
            this.speler = speler;
            this.slot = slot;
            this.opnieuw = opnieuw;
        }
    }

    static final Map<UUID, Sessie> SESSIES = new HashMap<>();
    /** Gametests: a test slot (100+) has its middle at a spot next to the test (nothing is built); the test's player gets that slot. */
    public static final Map<Integer, BlockPos> TEST_ANKER = new java.util.concurrent.ConcurrentHashMap<>();
    static final Map<UUID, Integer> TEST_SLOT = new java.util.concurrent.ConcurrentHashMap<>();

    /** Gametests: this player's finale will be at spot a (a slot of its own). */
    public static int testPlek(ServerPlayer p, BlockPos a) {
        int slot = 100;
        while (TEST_ANKER.containsKey(slot)) {
            slot++;
        }
        TEST_ANKER.put(slot, a);
        TEST_SLOT.put(p.getUUID(), slot);
        return slot;
    }

    public static void testWeg(ServerPlayer p) {
        Integer slot = TEST_SLOT.remove(p.getUUID());
        if (slot != null) {
            TEST_ANKER.remove(slot);
        }
    }

    static boolean test(int slot) {
        return TEST_ANKER.containsKey(slot);
    }
    /** Gametests: how many finales were started / finished since the start. */
    public static int gestart, afgerond;

    private Z11Finale() {
    }

    @Nullable
    static Sessie sessie(ServerPlayer p) {
        return SESSIES.get(p.getUUID());
    }

    public static boolean in(ServerPlayer p) {
        return SESSIES.containsKey(p.getUUID());
    }

    @Nullable
    static Z11FinaleKeizer keizer(ServerLevel sl, @Nullable Sessie s) {
        return s != null && s.keizer != null && sl.getEntity(s.keizer) instanceof Z11FinaleKeizer k ? k : null;
    }

    @Nullable
    public static Z11FinaleKeizer keizer(ServerPlayer p) {
        return p.level() instanceof ServerLevel sl ? keizer(sl, sessie(p)) : null;
    }

    // ---- the action, the door -----------------------------------------------------------------------------------------------------

    /** {@code zone11_finale:<start|opnieuw|vahoegje|vleugels|scene:<id>>}. */
    static void actie(ServerPlayer p, String arg) {
        String a = arg == null ? "" : arg.trim();
        if (a.startsWith("scene:")) {
            Z11FinaleScenes.herinnering(p, a.substring(6));
            return;
        }
        switch (a) {
            case "start", "" -> start(p, false);
            case "opnieuw" -> start(p, true);
            case "vahoegje", "vahoegje_groot" -> Z11FinaleScenes.vahoegjeActie(p);
            case "vleugels" -> Z11FinaleScenes.vleugelsActie(p);
            case "bloeiwegen" -> Z11FinaleScenes.bloeiwegenActie(p);
            default -> com.mojang.logging.LogUtils.getLogger().warn("zone11_finale: unknown argument '{}'", arg);
        }
    }

    /** May this player go down now (the story)? hq17 open and Krabbel spoken (verhaal: goal 0 raid_klaar, goal 1 Krabbel with the pluiskoek, goal 2
     *  our meld finale_klaar); without the quest file: the raid cleared. */
    public static boolean magNaarBeneden(ServerPlayer p) {
        if (Z11FinaleData.klaar(p)) {
            return false;
        }
        Quest q = Quests.van(HQ17);
        if (q == null) {
            return Questlog.vlag(p, Z11Ids.VLAG_RAID);
        }
        int krabbel = Math.min(1, q.doelen().size() - 1);
        return Questlog.actief(p, HQ17) && (q.doelen().isEmpty() || Questlog.doelKlaar(p, q, krabbel));
    }

    /** Starts a finale for this player (false = not now: already in one, no slot free, or a replay before the first). */
    public static boolean start(ServerPlayer p, boolean opnieuw) {
        if (in(p)) {
            return false;
        }
        if (opnieuw && !Z11FinaleData.klaar(p)) {
            p.sendSystemMessage(Component.translatable(T + "opnieuw.nog_niet").withStyle(ChatFormatting.GRAY));
            return false;
        }
        int slot = vrijSlot(p);
        if (slot < 0) {
            p.sendSystemMessage(Component.translatable(T + "vol").withStyle(ChatFormatting.GRAY));
            return false;
        }
        Sessie s = new Sessie(p.getUUID(), slot, opnieuw);
        s.sinds = p.level().getGameTime();
        SESSIES.put(p.getUUID(), s);
        gestart++;
        MinecraftServer server = p.level().getServer();
        if (test(slot) || Z11FinaleOpslag.get(server).staat(slot)) {
            binnen(p, s);
        } else {
            s.bouwer = new Z11FinaleKom.Bouwer(slot);
            p.sendSystemMessage(Component.translatable(T + "bouw").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        return true;
    }

    static int vrijSlot(ServerPlayer p) {
        Integer t = TEST_SLOT.get(p.getUUID());
        if (t != null) {
            return SESSIES.values().stream().anyMatch(s -> s.slot == t) ? -1 : t;
        }
        for (int i = 0; i < Z11FinalePlekken.SLOTS; i++) {
            final int n = i;
            if (SESSIES.values().stream().noneMatch(s -> s.slot == n)) {
                return i;
            }
        }
        return -1;
    }

    /** The copy stands: in you go, onto the balcony; the Keizer lies ready (not fighting until you are on the floor). */
    static void binnen(ServerPlayer p, Sessie s) {
        ServerLevel sl = rijk(p);
        if (sl == null) {
            return;
        }
        s.stand = Stand.AANKOMST;
        naar(p, sl, Z11FinaleKom.balkon(s.slot), 0);
        Z11FinaleKeizer k = Z11FinaleRegistry.KEIZER.get().create(sl, EntitySpawnReason.SPAWNER);
        if (k != null) {
            k.eigenaar = p.getUUID();
            k.slot = s.slot;
            k.stelIn(Math.max(90, Math.min(100, Spelers.level(p))), Element.GEEN, false, Set.of());   // BESLOTEN S2: no level penalty in the finale
            Vec3 v = Z11FinaleKom.kop(s.slot);
            k.snapTo(v.x, v.y, v.z, 180f, 0);
            k.setYBodyRot(180f);
            k.setYHeadRot(180f);
            k.zetThuis(v);
            sl.addFreshEntity(k);
            s.keizer = k.getUUID();
            k.bereid(sl, Math.max(1, Z11FinaleData.fase(p)));
        }
        RijkScenes.titel(p, Component.translatable(T + "titel").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD), Component.translatable(T + "titel.onder"), 80,
                0xB8B0C0);
        p.sendSystemMessage(Component.translatable(T + (s.opnieuw ? "binnen.opnieuw" : "binnen")).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        opties(p);
    }

    /** One chat line with the accessibility switches and the way out (clickable; SPELEN11 6.6). */
    static void opties(ServerPlayer p) {
        MutableComponent c = Component.translatable(T + "opties").withStyle(ChatFormatting.GRAY);
        for (String o : Z11FinaleData.OPTIES) {
            boolean aan = Z11FinaleData.optie(p, o);
            c.append(" ").append(Component.translatable(T + "optie." + o + (aan ? ".aan" : ".uit"))
                    .withStyle(s -> s.withColor(aan ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY)
                            .withClickEvent(new ClickEvent.RunCommand("/guhs vadsrijk zone11finale optie " + o))));
        }
        c.append(" ").append(Component.translatable(T + "verlaat.knop").withStyle(s -> s.withColor(ChatFormatting.GOLD)
                .withClickEvent(new ClickEvent.RunCommand("/guhs vadsrijk zone11finale verlaat"))));
        p.sendSystemMessage(c);
    }

    // ---- the tick -----------------------------------------------------------------------------------------------------------------

    static void tick(MinecraftServer server) {
        ServerLevel sl = Vadsrijk.level(server);
        if (sl == null) {
            return;
        }
        long nu = sl.getGameTime();
        for (Sessie s : List.copyOf(SESSIES.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(s.speler);
            if (p == null) {
                stop(sl, s);
                continue;
            }
            switch (s.stand) {
                case BOUW -> {
                    if (s.bouwer != null && s.bouwer.verder(sl, 3)) {
                        Z11FinaleOpslag d = Z11FinaleOpslag.get(server);
                        d.zet(() -> {
                            if (d.versie != Z11FinaleKom.VERSIE) {
                                d.versie = Z11FinaleKom.VERSIE;
                                d.gebouwd = 0;
                            }
                            d.gebouwd |= 1 << s.slot;
                        });
                        s.bouwer = null;
                        binnen(p, s);
                    }
                }
                case AANKOMST -> {
                    if (p.level() == sl && Z11FinaleKom.inArena(s.slot, p.getX(), p.getZ()) && p.getY() < Z11FinaleKom.midden(s.slot).getY() + 2.5) {
                        aankomst(p, s);
                    }
                }
                default -> {
                }
            }
            if (s.stand != Stand.BOUW && !Z11FinalePlekken.in(p.getX(), p.getY(), p.getZ()) && !test(s.slot) && nu - s.sinds > 100) {
                stop(sl, s);   // (gone by another way: a portal, a dev teleport)
                continue;
            }
            if (nu % 10 == 0) {
                hud(sl, p, s);
            }
        }
    }

    /** Down at the bottom: hq17 goal 1 (area zone11_schaal), the head comes over the rim (scene), then the fight. */
    static void aankomst(ServerPlayer p, Sessie s) {
        s.stand = Stand.SCENES;
        if (!s.opnieuw) {
            Haken.GEBIED_BETREDEN.forEach(h -> h.accept(p, Z11Ids.SCHAAL));   // hq17 goal 1: down at the bottom of the Lege Schaal
        }
        Z11FinaleScenes.speel(p, "binnenkomst", s, () -> vechten(p, s));
    }

    static void vechten(ServerPlayer p, Sessie s) {
        s.stand = Stand.GEVECHT;
        if (p.level() instanceof ServerLevel sl) {
            Z11FinaleKeizer k = keizer(sl, s);
            if (k != null) {
                k.actief = true;
                faseBereikt(p, k, k.faseNu());
            }
        }
    }

    /** A phase begins (also the first): the Keizer speaks (VERHAAL11 4.6), a card with the phase; fase 4: the pluiskoek in your hand. */
    static void faseBereikt(ServerPlayer p, Z11FinaleKeizer k, int fase) {
        String f = Z11Ids.FINALE_FASEN.get(fase - 1);
        RijkScenes.titel(p, Component.translatable(T + "fase." + f).withStyle(ChatFormatting.BOLD), Component.translatable(T + "fase." + f + ".onder"), 60,
                fase == 4 ? 0xFFB0D8 : 0xB0A8B8);
        k.spreek(T + "keizer.zegt." + fase);
        if (Z11FinaleData.steuntje(p, fase)) {
            p.sendSystemMessage(Component.translatable(T + "steuntje").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (fase == 4) {
            koekInHand(p);
        }
    }

    /** The pluiskoek (verhaal's silent quest thing) into the selected hotbar slot, if you have it (SPELEN11 6.4). */
    static void koekInHand(ServerPlayer p) {
        Item koek = BuiltInRegistries.ITEM.getValue(Guhs.id(Z11Ids.PLUISKOEK));
        if (koek == Items.AIR || p.getMainHandItem().is(koek)) {
            return;
        }
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(koek)) {
                int hand = inv.getSelectedSlot();
                ItemStack nu = inv.getItem(hand);
                inv.setItem(hand, st);
                inv.setItem(i, nu);
                inv.setChanged();
                return;
            }
        }
    }

    /** The pluiskoek is given: one out of the bag (verhaal's silent quest thing; Kok Knapperkorst bakes a new one in hq18). */
    static void koekWeg(ServerPlayer p) {
        Item koek = BuiltInRegistries.ITEM.getValue(Guhs.id(Z11Ids.PLUISKOEK));
        if (koek == Items.AIR) {
            return;
        }
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(koek)) {
                inv.getItem(i).shrink(1);
                inv.setChanged();
                return;
            }
        }
    }

    /** The hint stairs of fase 4: 8 s (the Keizer does it), 20 s Vahoegje nudges your bag, 40 s the plain words. */
    static void hint(ServerPlayer p, int n) {
        Sessie s = sessie(p);
        if (s == null) {
            return;
        }
        s.hint = n;
        if (n == 2 && p.level() instanceof ServerLevel sl) {
            Z11FinaleScenes.vahoegjeBij(sl, p, s);
            p.sendSystemMessage(Component.translatable(T + "pootje.hint.2").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        } else if (n == 3) {
            p.sendSystemMessage(Component.translatable(T + "pootje.hint.3").withStyle(ChatFormatting.GOLD));
        }
    }

    /** Right mouse on the open paw: a weapon in your hand helps nothing; an empty hand or the koek gives. */
    static void probeerGeven(ServerPlayer p, Z11FinaleKeizer k) {
        ItemStack hand = p.getMainHandItem();
        Item koek = BuiltInRegistries.ITEM.getValue(Guhs.id(Z11Ids.PLUISKOEK));
        if (!hand.isEmpty() && !(koek != Items.AIR && hand.is(koek))) {
            p.sendOverlayMessage(Component.translatable(T + "pootje.wapen").withStyle(ChatFormatting.GRAY));
            return;
        }
        gegeven(p, k);
    }

    /** The koek is given: the fight is over. */
    public static void gegeven(ServerPlayer p, Z11FinaleKeizer k) {
        Sessie s = sessie(p);
        if (s == null || s.stand != Stand.GEVECHT || !(p.level() instanceof ServerLevel sl)) {
            return;
        }
        s.stand = Stand.SCENES;
        Vec3 v = k.position();
        float yaw = k.getYRot();
        UUID oog = k.oog;
        k.dingen.remove(oog);
        k.ruimOp(sl);
        if (!s.opnieuw) {
            k.verslagen(p);   // the Keizer counts as cheered up (an "opvrolijk vr_zone11_finale_keizer" goal, Bazen tab)
            NpcApi.meld(p, Z11Ids.MELD, "koek");
            koekWeg(p);   // verhaal: the koek leaves your bag (he runs off with it)
        }
        k.discard();
        Z11Figuur f = Z11Figuur.zet(sl, Z11Figuur.KEIZER, v, yaw, "hapje");
        if (f != null) {
            f.eigenaar = p.getUUID();
        }
        Z11FinaleScenes.naGave(p, s, f, oog);
    }

    /** The scenes after the koek are over: flags (if not set already), meld finale_klaar, out onto the real throne balcony. */
    static void klaar(ServerPlayer p, Sessie s) {
        s.stand = Stand.KLAAR;
        afgerond++;
        if (!s.opnieuw) {
            Z11FinaleScenes.vlaggen(p);
            Z11FinaleData.zetKlaar(p);
            NpcApi.meld(p, Z11Ids.MELD, "finale_klaar");
        }
        ServerLevel sl = rijk(p);
        if (sl != null) {
            MinecraftServer server = sl.getServer();
            if (!test(s.slot)) {
                Z11FinaleOpslag d = Z11FinaleOpslag.get(server);
                d.zet(() -> d.klaar++);
            }
            BlockPos terug = test(s.slot) ? Z11FinaleKom.midden(s.slot) : terug(true);
            stop(sl, s);
            naar(p, sl, Vec3.atBottomCenterOf(terug), 0);
        }
    }

    /** Where you come out: after the finale the throne balcony (open for you now), before it the troondeur. */
    static BlockPos terug(boolean klaar) {
        BlockPos b = Z11WereldPlekken.plek(klaar ? "zone11_finale_terug" : "zone11_finale_ingang");
        if (b == null) {
            b = Z11WereldPlekken.plek(klaar ? "zone11_troonbalkon" : "zone11_poortkamer");
        }
        return b != null ? b : Z11WereldPlekken.LAATSTE_TREE;
    }

    // ---- faint, out, logout --------------------------------------------------------------------------------------------------------

    /** Haken.FLAUW: in the fight, a faint is "plat" (SPELEN11 6.5): the phase starts again, Vahoegje may help. */
    static void flauw(ServerPlayer p) {
        Sessie s = sessie(p);
        if (s == null || s.stand != Stand.GEVECHT || !(p.level() instanceof ServerLevel sl)) {
            return;
        }
        Z11FinaleKeizer k = keizer(sl, s);
        if (k == null) {
            return;
        }
        int fase = k.faseNu();
        int n = Z11FinaleData.platErbij(p, fase);
        p.sendSystemMessage(Component.translatable(T + "plat").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        if (n == Z11FinaleData.STEUNTJE_NA && Z11FinaleData.optie(p, "steuntje")) {
            p.sendSystemMessage(Component.translatable(T + "steuntje").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        k.herstart(sl);
        sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.4f);
    }

    /** Flauwvallen.CHECKPOINT_KIEZER: a faint in the copy wakes you on the rim of the floor. */
    @Nullable
    static BlockPos checkpoint(ServerPlayer p) {
        Sessie s = sessie(p);
        return s == null || s.stand == Stand.BOUW ? null : BlockPos.containing(Z11FinaleKom.rand(s.slot));
    }

    /** The button / command: out of the Schaal (the phase you reached stays). */
    public static boolean verlaat(ServerPlayer p) {
        Sessie s = sessie(p);
        ServerLevel sl = rijk(p);
        if (s == null || sl == null || s.stand == Stand.SCENES) {
            return false;
        }
        stop(sl, s);
        naar(p, sl, Vec3.atBottomCenterOf(terug(Z11FinaleData.klaar(p))), 0);
        p.sendSystemMessage(Component.translatable(T + "verlaten").withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** Logout: the copy is freed (Terugkeer brings you to Kamp Laatste Tree next time). */
    static void uit(ServerPlayer p) {
        Sessie s = sessie(p);
        ServerLevel sl = rijk(p);
        if (s != null && sl != null) {
            stop(sl, s);
        } else {
            SESSIES.remove(p.getUUID());
        }
    }

    /** Ends a copy: the Keizer and his things go, the slot is free. */
    static void stop(ServerLevel sl, Sessie s) {
        SESSIES.remove(s.speler);
        Z11FinaleKeizer k = keizer(sl, s);
        if (k != null) {
            k.ruimOp(sl);
            k.discard();
        }
        Z11FinaleScenes.ruimOp(sl, s.speler);
        ServerPlayer p = sl.getServer().getPlayerList().getPlayer(s.speler);
        if (p != null) {
            Z11FinalePayloads.stuur(p, new CompoundTag());
        }
    }

    // ---- the things: clicks ------------------------------------------------------------------------------------------------------

    /** A click on a thing of the Schaal (valves are held: the Keizer reads the holding himself). */
    static void gebruik(ServerLevel sl, Z11FinaleDing d, ServerPlayer p) {
        Sessie s = sessie(p);
        Z11FinaleKeizer k = keizer(sl, s);
        if (k == null || s.stand != Stand.GEVECHT || !p.getUUID().equals(d.eigenaar)) {
            return;
        }
        switch (d.soort()) {
            case Z11FinaleDing.LANTAARN, Z11FinaleDing.SPIEGEL -> k.klikOog(sl, d, p);
            case Z11FinaleDing.WARMTE, Z11FinaleDing.MAND -> k.klikMaag(sl, d, p);
            case Z11FinaleDing.KRAAN -> {
                if (k.faseNu() != 1) {
                    p.sendOverlayMessage(Component.translatable(T + "kraan.al").withStyle(ChatFormatting.GRAY));
                }
            }
            default -> {
            }
        }
    }

    // ---- HUD ---------------------------------------------------------------------------------------------------------------------

    static void hud(ServerLevel sl, ServerPlayer p, Sessie s) {
        CompoundTag t = new CompoundTag();
        t.putString("t", "hud");
        t.putString("stand", s.stand.name());
        Z11FinaleKeizer k = keizer(sl, s);
        if (k != null && s.stand == Stand.GEVECHT) {
            int f = k.faseNu();
            t.putInt("fase", f);
            t.putInt("kranen", Z11FinaleKeizer.aantal(k.dicht));
            t.putInt("treffers", k.treffers);
            t.putInt("gaven", k.gaven);
            t.putBoolean("steun", Z11FinaleData.steuntje(p, f));
            t.putInt("plat", Z11FinaleData.plat(p, f));
            t.putBoolean("adem", "inadem".equals(k.houding()));
            t.putBoolean("licht", k.inLicht());
            t.putInt("hint", s.hint);
        }
        for (String o : Z11FinaleData.OPTIES) {
            t.putBoolean("opt_" + o, Z11FinaleData.optie(p, o));
        }
        Z11FinalePayloads.stuur(p, t);
    }

    // ---- helpers -----------------------------------------------------------------------------------------------------------------

    @Nullable
    static ServerLevel rijk(ServerPlayer p) {
        if (TEST_SLOT.containsKey(p.getUUID()) && p.level() instanceof ServerLevel sl) {
            return sl;
        }
        return Vadsrijk.level(p.level().getServer());
    }

    static void naar(ServerPlayer p, ServerLevel sl, Vec3 v, float yaw) {
        if (p.isPassenger()) {
            p.stopRiding();
        }
        sl.getChunk(BlockPos.containing(v));
        p.teleport(new TeleportTransition(sl, v, Vec3.ZERO, yaw, 0f, Set.<Relative>of(), TeleportTransition.DO_NOTHING));
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    /** Standing at the troondeur with hq17 open: down you go (once per 10 s per player). */
    static void deur(ServerPlayer p) {
        if (in(p) || RijkScenes.bezig(p) || TEST_SLOT.containsKey(p.getUUID())) {
            return;
        }
        BlockPos b = Z11WereldPlekken.plek("zone11_finale_ingang");
        if (b == null || p.blockPosition().distSqr(b) > 2.5 * 2.5 || Math.abs(p.getY() - b.getY()) > 2) {
            return;
        }
        long nu = p.level().getGameTime();
        CompoundTag d = Z11FinaleData.data(p);
        if (nu - d.getLongOr("deur", -1000L) < 200 && nu >= d.getLongOr("deur", -1000L)) {
            return;
        }
        d.putLong("deur", nu);
        if (magNaarBeneden(p)) {
            start(p, false);
        } else if (Questlog.actief(p, HQ17)) {
            p.sendOverlayMessage(Component.translatable(T + "deur.krabbel").withStyle(ChatFormatting.GRAY));
        } else if (Z11FinaleData.klaar(p)) {
            p.sendOverlayMessage(Component.translatable(T + "deur.klaar").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
