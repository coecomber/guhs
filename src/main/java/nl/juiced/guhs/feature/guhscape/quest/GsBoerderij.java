package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * The farm of Knabbelstede (and its proefveld copy), MECHANIEK-style: what clicking does (the actions in {@link GsQuestActies} walk
 * up and then call these), shared where OSRS shares it (an egg taken is gone for everyone until the hen lays again, a picked ear
 * of grain grows back, a shorn sheep is bald for a while), per player where OSRS keeps it per player (your grain in the hopper,
 * your flour in the bin). The quests only look at what you carry.
 * <ul>
 *   <li>eggs: "Ei rapen" at a nest (the first time ever, Kip Gerda sits on it for a few ticks), back after {@link #EI_TERUG};</li>
 *   <li>milk: "Melken" a cow with an empty bucket;</li>
 *   <li>flour: "Plukken" ripe grain, "Graan doen" in the hopper, "Overhalen" the lever, "Meel scheppen" from the bin with a pot;</li>
 *   <li>wool: the shears from the nail, "Scheren" a sheep (Schaap Wolkje gives three tufts), "Spinnen" at the wheel (Ambacht);</li>
 *   <li>the animals: they keep to their meadow by a home radius (the meadow gates stand open for the players), Dientje and
 *   Wolkje get their names.</li>
 * </ul>
 */
public final class GsBoerderij {
    /** Game ticks until a nest has eggs again / grain grows back / a sheep has wool again (if it did not graze it back). */
    static final int EI_TERUG = 40, GRAAN_TERUG = 50, WOL_TERUG = 100;
    /** Ticks Kip Gerda keeps sitting the first time. */
    static final int GERDA = 4;
    /** Ambacht XP per ball of wool (base, x RATE). */
    static final double SPIN_XP = 2.5;

    private static final Map<Long, Long> NEST_TERUG = new ConcurrentHashMap<>();
    private static final Map<Long, Long> GRAAN_TERUG_OP = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SCHAAP_TERUG = new ConcurrentHashMap<>();

    private GsBoerderij() {
    }

    static void zeg(ServerPlayer p, Component c) {
        GsBericht.stuur(p, c);
    }

    static boolean heeft(ServerPlayer p, Item i) {
        return GsInventaris.aantal(p, i) > 0;
    }

    /** Swaps one {@code van} for one {@code naar} in the same slot spot (or false when there is no {@code van}). */
    static boolean wissel(ServerPlayer p, Item van, Item naar) {
        for (int i = 0; i < GsInventaris.VAKKEN; i++) {
            if (GsInventaris.vak(p, i).is(van)) {
                GsInventaris.neemUit(p, i, 1);
                GsInventaris.voegToe(p, new ItemStack(naar));
                return true;
            }
        }
        return false;
    }

    static CompoundTag boer(ServerPlayer p) {
        return GsQuestData.van(p).boer();
    }

    // =====================================================================================================================
    // eggs
    // =====================================================================================================================

    public static boolean heeftEi(ServerLevel level, BlockPos nestVoet) {
        return level.getBlockState(nestVoet.above()).is(Blocks.TURTLE_EGG);
    }

    /** "Ei rapen". */
    public static void raapEi(ServerPlayer p, ServerLevel level, BlockPos nestVoet) {
        if (!heeftEi(level, nestVoet)) {
            zeg(p, T("ei.leeg", "Er ligt geen ei in dit nest. De kippen zijn even met pauze."));
            return;
        }
        long nu = GsTick.nu();
        CompoundTag b = boer(p);
        long gerda = b.getLongOr("gerda", 0L);
        if (gerda == 0L) {
            b.putLong("gerda", nu + GERDA);
            zeg(p, T("ei.gerda", "Kip Gerda zit erop. Gerda kijkt je aan. Je krijgt het ei niet. Je krijgt wel een gevoel."));
            level.playSound(null, nestVoet, SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1f, 0.6f);
            return;
        }
        if (nu < gerda) {
            zeg(p, T("ei.gerda_nog", "Gerda zit er nog. Ze heeft geen haast. Wacht een paar tikjes."));
            return;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return;
        }
        GsInventaris.voegToe(p, new ItemStack(GsQuestItems.EI.get()));
        level.setBlock(nestVoet.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        NEST_TERUG.put(nestVoet.asLong(), nu + EI_TERUG);
        level.playSound(null, nestVoet, SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1f, 1f);
        zeg(p, b.getBooleanOr("gerda_weg", false) ? T("ei.geraapt", "Je raapt een vers ei. Het is nog warm.")
                : T("ei.geraapt_gerda", "Gerda gaat scharrelen. Je raapt een vers ei. Het is nog warm. Gerda doet alsof het haar niks kan schelen."));
        b.putBoolean("gerda_weg", true);
    }

    /** "Onderzoeken" a nest: the clue for the kok-quest. */
    public static void onderzoekNest(ServerPlayer p, ServerLevel level, BlockPos nestVoet) {
        if (heeftEi(level, nestVoet)) {
            zeg(p, T("ei.onderzoek", "Een nest van stro met een ei erin. Ernaast staat een voetafdruk van een klomp in het stro. Een klompje met een lepel erop getekend."));
        } else {
            zeg(p, T("ei.onderzoek_leeg", "Een leeg nest. Hier lag vannacht ook een ei. Er staat een voetafdruk van een klomp in het stro, met een lepel erop getekend."));
        }
        if (GsQuests.status(p, KokQuest.ID) == GsQuestStatus.BEZIG) {
            GsQuests.zetTeller(p, KokQuest.ID, "klomp", 1);
        }
    }

    // =====================================================================================================================
    // milk
    // =====================================================================================================================

    public static void melk(ServerPlayer p, Entity koe) {
        if (!heeft(p, GsQuestItems.EMMER.get())) {
            zeg(p, T("melk.geen_emmer", "Met je pootjes alleen lukt dat niet. Je hebt een lege emmer nodig."));
            return;
        }
        wissel(p, GsQuestItems.EMMER.get(), GsQuestItems.EMMER_MELK.get());
        p.level().playSound(null, koe.blockPosition(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1f, 1f);
        if (isDientje(koe)) {
            zeg(p, T("melk.dientje", "Je melkt Dientje. Ze kijkt alsof ze vannacht al een keer gemolken is."));
        } else {
            zeg(p, T("melk.koe", "Je melkt de koe. Een emmer verse melk, nog lauw."));
        }
    }

    public static void onderzoekKoe(ServerPlayer p, Entity koe) {
        if (isDientje(koe)) {
            zeg(p, T("melk.dientje_onderzoek", "Dientje. Een tevreden koe. Op haar rug zit een vlekje deeg."));
            if (GsQuests.status(p, KokQuest.ID) == GsQuestStatus.BEZIG) {
                GsQuests.zetTeller(p, KokQuest.ID, "deeg", 1);
            }
        } else {
            zeg(p, T("melk.koe_onderzoek", "Een koe. Ze kauwt. Ze kauwt al sinds jaar één."));
        }
    }

    static boolean isDientje(Entity e) {
        return e.entityTags().contains(DIENTJE) || e.entityTags().contains("gs_stad_dier_0") || e.entityTags().contains("gs_q_dier") && e instanceof Cow;
    }

    static boolean isWolkje(Entity e) {
        return e.entityTags().contains(WOLKJE) || e instanceof Sheep s && s.getColor() == DyeColor.PINK;
    }

    // ---- golf 4 samenvoeg: the models' koe and ram of plekken.csv are the farm animals now (the town's own Cow/Sheep are gone) --

    /** Tags of the two named animals among the csv's model animals (the koe / ram of the first {@code monster,koe} / {@code monster,ram} plek). */
    public static final String DIENTJE = "gs_dientje", WOLKJE = "gs_wolkje";

    /** A cow that gives milk: a vanilla-based Cow (the proefveld, game tests) or a model koe (not a calf). */
    public static boolean isKoe(Entity e) {
        return e instanceof Cow || e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m && "koe".equals(m.gsModel())
                && !m.gsVariantKey().contains("kalf");
    }

    /** A sheep that can be shorn: a vanilla-based Sheep or a model ram. */
    public static boolean isSchaap(Entity e) {
        return e instanceof Sheep || e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m && "ram".equals(m.gsModel());
    }

    public static boolean geschoren(Entity e) {
        if (e instanceof Sheep s) {
            return s.isSheared();
        }
        return e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m && m.gsVariantKey().contains("geschoren");
    }

    static void zetGeschoren(Entity e, boolean kaal) {
        if (e instanceof Sheep s) {
            s.setSheared(kaal);
        } else if (e instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m && "ram".equals(m.gsModel()) && geschoren(m) != kaal) {
            m.zetVariant(kaal ? "geschoren" : "basis");
        }
    }

    /** The model koe / ram of the first csv plek of its kind gets Dientje's / Wolkje's name and tag (once per animal). */
    private static void noemDieren(ServerLevel level) {
        noem(level, "koe", DIENTJE, T("naam.dientje", "Dientje"));
        noem(level, "ram", WOLKJE, T("naam.wolkje", "Wolkje"));
    }

    private static void noem(ServerLevel level, String soort, String tag, Component naam) {
        nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek pl = null;
        for (nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlek x : nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.van("monster")) {
            if (x.id().equals(soort)) {
                pl = x;
                break;
            }
        }
        if (pl == null || !level.isLoaded(pl.voet())) {
            return;
        }
        String spawn = nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekkenWereld.PLEK + pl.id() + "@" + pl.x() + "," + pl.y() + "," + pl.z();
        AABB doos = new AABB(pl.voet()).inflate(24, 8, 24);
        java.util.List<nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster> l = level.getEntitiesOfClass(
                nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster.class, doos, m -> soort.equals(m.gsModel()) && m.isAlive());
        if (l.stream().anyMatch(m -> m.entityTags().contains(tag))) {
            return;
        }
        for (nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster m : l) {
            if (spawn.equals(m.gsBrein().spawnId)) {
                m.addTag(tag);
                m.setCustomName(naam);
                return;
            }
        }
    }

    // =====================================================================================================================
    // flour
    // =====================================================================================================================

    public static void pluk(ServerPlayer p, ServerLevel level, BlockPos b) {
        if (!GsQuestPlekken.isGraan(level, b)) {
            zeg(p, T("graan.niet_rijp", "Dit graan is nog niet rijp."));
            return;
        }
        oogst(p, level, b);
    }

    /** Picks a ripe ear of grain here (the field check is {@link #pluk}'s; the gametest calls this directly). */
    static void oogst(ServerPlayer p, ServerLevel level, BlockPos b) {
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return;
        }
        GsInventaris.voegToe(p, new ItemStack(GsQuestItems.GRAAN.get()));
        BlockState st = level.getBlockState(b);
        level.setBlock(b, st.setValue(CropBlock.AGE, 0), Block.UPDATE_CLIENTS);
        GRAAN_TERUG_OP.put(b.asLong(), GsTick.nu() + GRAAN_TERUG);
        level.playSound(null, b, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.8f, 1.1f);
        zeg(p, T("graan.geplukt", "Je plukt wat graan."));
    }

    public static boolean trechterVol(ServerPlayer p) {
        return boer(p).getBooleanOr("trechter", false);
    }

    public static int meelInBak(ServerPlayer p) {
        return boer(p).getIntOr("bak", 0);
    }

    public static void doeInTrechter(ServerPlayer p) {
        if (trechterVol(p)) {
            zeg(p, T("molen.trechter_vol", "Er zit al graan in de trechter. Haal eerst de hendel over."));
            return;
        }
        if (!GsInventaris.verwijder(p, GsQuestItems.GRAAN.get(), 1)) {
            zeg(p, T("molen.geen_graan", "Je hebt geen graan. Op het akkertje groeit genoeg."));
            return;
        }
        boer(p).putBoolean("trechter", true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1f, 0.9f);
        zeg(p, T("molen.in_trechter", "Je doet het graan in de trechter."));
    }

    public static void hendel(ServerPlayer p, ServerLevel level, BlockPos hendel) {
        BlockState st = level.getBlockState(hendel);
        if (st.getBlock() instanceof LeverBlock) {
            level.setBlock(hendel, st.cycle(LeverBlock.POWERED), Block.UPDATE_CLIENTS);
        }
        level.playSound(null, hendel, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, 0.8f);
        if (!trechterVol(p)) {
            zeg(p, T("molen.hendel_leeg", "Je haalt de hendel over. De molen kreunt, maar er zit niks in de trechter."));
            return;
        }
        CompoundTag b = boer(p);
        b.putBoolean("trechter", false);
        b.putInt("bak", Math.min(30, b.getIntOr("bak", 0) + 1));
        level.playSound(null, hendel, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
        zeg(p, T("molen.hendel", "Je haalt de hendel over. De molen kreunt gezellig. Er valt meel in de bak."));
    }

    public static void schep(ServerPlayer p) {
        if (meelInBak(p) <= 0) {
            zeg(p, T("molen.bak_leeg", "De meelbak is leeg. Eerst graan in de trechter, dan de hendel."));
            return;
        }
        if (!heeft(p, GsQuestItems.POT.get())) {
            zeg(p, T("molen.geen_pot", "Met je pootjes schep je alleen stof. Je hebt een lege pot nodig."));
            return;
        }
        wissel(p, GsQuestItems.POT.get(), GsQuestItems.POT_MEEL.get());
        boer(p).putInt("bak", meelInBak(p) - 1);
        zeg(p, T("molen.geschept", "Je schept fijn meel in je pot."));
    }

    // =====================================================================================================================
    // wool
    // =====================================================================================================================

    public static void pakSchaar(ServerPlayer p) {
        if (heeft(p, GsQuestItems.SCHAAR.get())) {
            zeg(p, T("wol.schaar_al", "Je hebt de schapenschaar al. De spijker is nu een beetje eenzaam."));
            return;
        }
        if (GsInventaris.voegToe(p, new ItemStack(GsQuestItems.SCHAAR.get()))) {
            zeg(p, T("wol.schaar", "Je pakt de schapenschaar van de spijker."));
        }
    }

    /** "Scheren": 3 in 4 times it works; Wolkje gives three tufts and runs a round. */
    public static void scheer(ServerPlayer p, Entity s) {
        if (!heeft(p, GsQuestItems.SCHAAR.get())) {
            zeg(p, T("wol.geen_schaar", "Met je pootjes trek je alleen plukjes gras. Je hebt de schapenschaar nodig."));
            return;
        }
        if (geschoren(s)) {
            zeg(p, T("wol.kaal", "Dit schaap is al kaal. Het heeft het al koud genoeg."));
            return;
        }
        if (!GsInventaris.heeftRuimte(p)) {
            GsBericht.stuur(p, "guhscape.bericht.inventaris_vol");
            return;
        }
        if (p.getRandom().nextInt(4) == 0) {
            zeg(p, T("wol.mis", "Het schaap glipt weg. Het neemt het je niet kwalijk. Een beetje wel."));
            p.level().playSound(null, s.blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 1f, 1.2f);
            return;
        }
        boolean wolkje = isWolkje(s);
        int n = wolkje ? Math.min(3, GsInventaris.vrijeVakken(p)) : 1;
        for (int i = 0; i < n; i++) {
            GsInventaris.voegToe(p, new ItemStack(GsQuestItems.WOLPLUK.get()));
        }
        zetGeschoren(s, true);
        SCHAAP_TERUG.put(s.getUUID(), GsTick.nu() + WOL_TERUG);
        p.level().playSound(null, s.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1f, 1f);
        if (wolkje) {
            zeg(p, T("wol.wolkje", "Je knipt Wolkje. Er komt een heel wolkje af. Daaronder zit een verrassend klein schaap."));
            if (s instanceof PathfinderMob pm && s instanceof Sheep) pm.getNavigation().moveTo(s.getX() + 4 - p.getRandom().nextInt(9), s.getY(), s.getZ() + 4 - p.getRandom().nextInt(9), 1.6);
        } else {
            zeg(p, T("wol.geknipt", "Je knipt het schaap. Het schaap kijkt opgelucht."));
        }
    }

    /** Flax (Landbouw's {@code gs_vlas}, by id) spins into a bowstring for Pijlmaken: Ambacht 10, 15 basis-XP. */
    static final String VLAS = "guhs:gs_vlas";
    static final int PEES_LEVEL = 10;
    static final double PEES_XP = 15;

    @javax.annotation.Nullable
    static Item vlas() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.parse(VLAS)).orElse(null);
    }

    /** Is there something to spin (wool, or flax with Ambacht 10)? */
    public static boolean kanSpinnen(ServerPlayer p) {
        Item v = vlas();
        return heeft(p, GsQuestItems.WOLPLUK.get())
                || v != null && heeft(p, v) && nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.AMBACHT) >= PEES_LEVEL;
    }

    /** One ball of wool (or one bowstring from flax) at the wheel (the action repeats while there is something to spin). */
    public static boolean spinEen(ServerPlayer p) {
        if (!GsInventaris.verwijder(p, GsQuestItems.WOLPLUK.get(), 1)) {
            Item v = vlas();
            if (v == null || nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts.effectief(p, GsSkill.AMBACHT) < PEES_LEVEL
                    || !GsInventaris.verwijder(p, v, 1)) {
                return false;
            }
            GsInventaris.voegToe(p, new ItemStack(GsQuestItems.BOOGPEES.get()));
            GsSkills.geefXp(p, GsSkill.AMBACHT, PEES_XP);
            p.level().playSound(null, p.blockPosition(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.7f, 1.2f);
            zeg(p, T("vlas.gesponnen", "Je spint het vlas tot een boogpees. Strak, sterk en een beetje kriebelig."));
            return true;
        }
        GsInventaris.voegToe(p, new ItemStack(GsQuestItems.BOL_WOL.get()));
        GsSkills.geefXp(p, GsSkill.AMBACHT, SPIN_XP);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.7f, 1.2f);
        zeg(p, T("wol.gesponnen", "Je spint de wol tot een bol. Het wiel snort als een tevreden kat."));
        return true;
    }

    // =====================================================================================================================
    // keeping it up
    // =====================================================================================================================

    /** Every 2 s with players in Guhscape: eggs and grain come back, sheep get their wool, the animals keep to their meadows. */
    static void tick(ServerLevel level) {
        long nu = GsTick.nu();
        for (Iterator<Map.Entry<Long, Long>> it = NEST_TERUG.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Long> e = it.next();
            BlockPos voet = BlockPos.of(e.getKey());
            if (nu >= e.getValue() && level.isLoaded(voet)) {
                if (level.getBlockState(voet).is(Blocks.HAY_BLOCK) && level.getBlockState(voet.above()).isAir()) {
                    level.setBlock(voet.above(), GsQuestBouw.eieren(), Block.UPDATE_CLIENTS);
                }
                it.remove();
            }
        }
        for (Iterator<Map.Entry<Long, Long>> it = GRAAN_TERUG_OP.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Long> e = it.next();
            BlockPos b = BlockPos.of(e.getKey());
            if (nu >= e.getValue() && level.isLoaded(b)) {
                BlockState st = level.getBlockState(b);
                if (st.is(Blocks.WHEAT)) {
                    level.setBlock(b, st.setValue(CropBlock.AGE, 7), Block.UPDATE_CLIENTS);
                }
                it.remove();
            }
        }
        // (a nest whose egg was never taken back by a restart: lay again)
        for (BlockPos voet : GsQuestPlekken.nesten()) {
            if (level.isLoaded(voet) && !NEST_TERUG.containsKey(voet.asLong()) && level.getBlockState(voet).is(Blocks.HAY_BLOCK)
                    && level.getBlockState(voet.above()).isAir()) {
                NEST_TERUG.put(voet.asLong(), nu + EI_TERUG);
            }
        }
        modelDieren(level, nu);   // (golf 4 samenvoeg)
        BlockPos o = GsStad.oorsprong();
        AABB stad = GsStad.doos(o).inflate(4);
        for (Entity e : level.getEntitiesOfClass(Entity.class, stad, x -> x.entityTags().contains(GsStad.TAG) && (x instanceof Cow || x instanceof Sheep))) {
            houdBinnen(e, e instanceof Cow ? GsQuestPlekken.KOEIEN : GsQuestPlekken.SCHAPEN, o);
        }
        int[] w = GsQuestPlekken.P_WEI;
        BlockPos proefWei = new BlockPos(GsQuestPlekken.PROEF_X + (w[0] + w[2]) / 2, GsQuestPlekken.PROEF_Y, GsQuestPlekken.PROEF_Z + (w[1] + w[3]) / 2);
        for (Entity e : level.getEntitiesOfClass(Entity.class, GsQuestPlekken.proefDoos(), x -> x.entityTags().contains("gs_q_dier"))) {
            if (e instanceof PathfinderMob m && (!m.hasHome() || !m.getHomePosition().equals(proefWei))) {
                m.setHomeTo(proefWei, 2);
            }
            terugWol(e, nu);
        }
    }

    private static void houdBinnen(Entity e, int[] wei, BlockPos o) {
        BlockPos midden = o.offset(wei[0], wei[1], wei[2]);
        if (e instanceof PathfinderMob m && (!m.hasHome() || !m.getHomePosition().equals(midden))) {
            m.setHomeTo(midden, wei[3]);
        }
        if (e.entityTags().contains("gs_stad_dier_0") && e.getCustomName() == null) {
            e.setCustomName(T("naam.dientje", "Dientje"));
        }
        if (isWolkje(e) && e.getCustomName() == null) {
            e.setCustomName(T("naam.wolkje", "Wolkje"));
        }
        terugWol(e, GsTick.nu());
    }

    private static void terugWol(Entity e, long nu) {
        if (isSchaap(e) && geschoren(e)) {
            Long t = SCHAAP_TERUG.get(e.getUUID());
            if (t == null) {
                SCHAAP_TERUG.put(e.getUUID(), nu + WOL_TERUG);
            } else if (nu >= t) {
                zetGeschoren(e, false);
                SCHAAP_TERUG.remove(e.getUUID());
            }
        }
    }

    /** The model rams (anywhere in Oud-Guhland) get their wool back; Dientje and Wolkje get their names. */
    private static void modelDieren(ServerLevel level, long nu) {
        for (Iterator<Map.Entry<UUID, Long>> it = SCHAAP_TERUG.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Long> e = it.next();
            Entity d = level.getEntity(e.getKey());
            if (d == null) {
                if (nu >= e.getValue() + 6000) {
                    it.remove();   // (gone for good: killed, or never came back)
                }
                continue;
            }
            if (d instanceof nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonster && nu >= e.getValue()) {
                zetGeschoren(d, false);
                it.remove();
            }
        }
        noemDieren(level);
    }
}
