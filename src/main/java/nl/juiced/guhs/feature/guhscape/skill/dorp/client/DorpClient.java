package nl.juiced.guhs.feature.guhscape.skill.dorp.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.geckolib.constant.DefaultAnimations;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiStaat;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.skill.dorp.Behendigheid;
import nl.juiced.guhs.feature.guhscape.skill.dorp.Dieverij;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpFeature;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpKraamGuh;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpMika;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpPayloads;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpPlekken;
import nl.juiced.guhs.feature.guhscape.skill.dorp.Landbouw;

/**
 * Client side of skills-dorp:
 * <ul>
 *   <li>the renderers: the louche Mika's (the Mika models with the guh animations, a look per kind) and the stall owners (GuhRenderer);</li>
 *   <li>the menu lines ({@link #regels}, one line in GsInvoer.regels): "Harken Moestuin", "Stelen-van Koekkraam", "Zakkenrollen
 *   Mika-kwajongen", "Balanceren-over Molenbalk", "Gebruik -&gt; ..." when an item is chosen, and "Onderzoeken" at the bottom;</li>
 *   <li>YOUR crops: the patches are yours alone, so the server only has bare soil with an invisible wall; this client draws farmland
 *   and your own weeds / crop / disease (and the fill of your compost bin) over it as client-only blocks, from {@link DorpPayloads.Vakken},
 *   put back every tick (a chunk reload would wipe them).</li>
 * </ul>
 */
public final class DorpClient {
    static final int CYAAN = 0xFF00FFFF, GEEL = 0xFFFFFF00;
    private static final Map<String, DorpPayloads.Toestand> STAAT = new HashMap<>();
    static final DataTicket<Integer> MIKA_SOORT = DataTicket.create("guhs_dorp_mika_soort", Integer.class);
    /** The Mika model per kind (models with their own texture in the repo). */
    static final String[] MIKA_MODEL = {"knabbeldief_mika", "campingmarkt_kraam_mika", "mika", "campingmarkt_kraam_mika"};

    private DorpClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(DorpFeature.MIKA.get(), MikaRenderer::new);
            e.registerEntityRenderer(DorpFeature.KRAAM_GUH.get(), GuhRenderer::new);
        });
        DorpPayloads.vakkenOntvanger = v -> {
            STAAT.clear();
            for (DorpPayloads.Toestand t : v.lijst()) {
                STAAT.put(t.plek(), t);
            }
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tekenVakken());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> STAAT.clear());
    }

    /** The Mika's: their kind's model, the guh animations, the head follows where it looks. */
    public static class MikaRenderer extends GeoEntityRenderer<DorpMika, LivingEntityRenderState> {
        public MikaRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<DorpMika>(Guhs.id("mika")) {
                @Override
                public void addAdditionalStateData(DorpMika m, @Nullable Object related, GeoRenderState state) {
                    state.addGeckolibData(MIKA_SOORT, m.soort().ordinal());
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/" + model(state));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Guhs.id("textures/entity/" + model(state) + ".png");
                }
            }.withAltAnimations(Guhs.id("guh")));
            this.shadowRadius = 0.45f;
        }

        static String model(GeoRenderState state) {
            Integer i = state.getGeckolibData(MIKA_SOORT);
            return MIKA_MODEL[Math.floorMod(i == null ? 0 : i, MIKA_MODEL.length)];
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            DefaultAnimations.hardcodedHeadRotation(info, bones, "head");
        }
    }

    // =====================================================================================================================
    // your own crops (client-only blocks)
    // =====================================================================================================================

    static void tekenVakken() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !GsKern.isInGuhscape(mc.player)) {
            return;
        }
        BlockPos speler = mc.player.blockPosition();
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (!pl.anker.closerThan(speler, 96) || !level.isLoaded(pl.anker)) {
                continue;
            }
            DorpPayloads.Toestand t = STAAT.get(pl.id);
            if (pl.soort.isVak()) {
                BlockState grond = Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
                BlockState plant = plant(t);
                for (BlockPos g : pl.grond()) {
                    zet(level, g, grond);
                    zet(level, g.above(), plant);
                    zet(level, g.above(2), Blocks.AIR.defaultBlockState());   // (the upper invisible wall: not in the way of your clicks)
                }
            } else if (pl.soort == DorpPlekken.Soort.COMPOSTBAK) {
                int n = 0;
                if (t != null) {
                    n = t.fase() == DorpPayloads.BAK_KLAAR ? 8 : t.fase() == DorpPayloads.BAK_ROT ? 7 : Math.min(7, t.extra() * 7 / Landbouw.BAK_VOL);
                }
                zet(level, pl.anker, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, n));
            }
        }
    }

    private static void zet(ClientLevel level, BlockPos b, BlockState s) {
        if (level.getBlockState(b) != s) {
            level.setBlock(b, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** What stands on a patch in this state (null state: still overgrown). */
    static BlockState plant(@Nullable DorpPayloads.Toestand t) {
        if (t == null) {
            return Blocks.BUSH.defaultBlockState();
        }
        Landbouw.Gewas g = t.gewas() >= 0 && t.gewas() < Landbouw.Gewas.values().length ? Landbouw.Gewas.values()[t.gewas()] : null;
        switch (t.fase()) {
            case DorpPayloads.LEEG -> {
                return switch (t.onkruid()) {
                    case 3 -> Blocks.BUSH.defaultBlockState();
                    case 2 -> Blocks.FERN.defaultBlockState();
                    case 1 -> Blocks.SHORT_GRASS.defaultBlockState();
                    default -> Blocks.AIR.defaultBlockState();
                };
            }
            case DorpPayloads.ZIEK -> {
                return Blocks.SHORT_DRY_GRASS.defaultBlockState();
            }
            case DorpPayloads.DOOD -> {
                return Blocks.DEAD_BUSH.defaultBlockState();
            }
            default -> {
            }
        }
        if (g == null) {
            return Blocks.AIR.defaultBlockState();
        }
        boolean klaar = t.fase() == DorpPayloads.KLAAR;
        int s = klaar ? 7 : t.stadium();
        return switch (g) {
            case AARDAPPEL -> leeftijd(Blocks.POTATOES, s, 7);
            case UI -> leeftijd(Blocks.BEETROOTS, s, 7);
            case KOOL -> leeftijd(Blocks.CARROTS, s, 7);
            case MAIS -> leeftijd(Blocks.WHEAT, s, 7);
            case VLAS -> klaar ? Blocks.CORNFLOWER.defaultBlockState() : s < 3 ? Blocks.SHORT_GRASS.defaultBlockState() : Blocks.FERN.defaultBlockState();
            case TOMAAT, AARDBEI -> leeftijd(Blocks.SWEET_BERRY_BUSH, s, 7);
            case GOUDSBLOEM -> klaar ? Blocks.ORANGE_TULIP.defaultBlockState() : leeftijd(Blocks.TORCHFLOWER_CROP, s, 7);
            default -> klaar ? kruid(g) : leeftijd(Blocks.SWEET_BERRY_BUSH, Math.min(s, 3), 7);
        };
    }

    private static BlockState kruid(Landbouw.Gewas g) {
        return switch (g) {
            case BERMKRUID -> Blocks.DANDELION.defaultBlockState();
            case KNABBELBLAD -> Blocks.AZURE_BLUET.defaultBlockState();
            case MOERASMUNT -> Blocks.BLUE_ORCHID.defaultBlockState();
            case VADSBLAD -> Blocks.PINK_TULIP.defaultBlockState();
            case ROZENKRUID -> Blocks.POPPY.defaultBlockState();
            default -> Blocks.LILY_OF_THE_VALLEY.defaultBlockState();
        };
    }

    /** The block at a growth fraction s/van of its own "age" property. */
    static BlockState leeftijd(Block b, int s, int van) {
        BlockState st = b.defaultBlockState();
        for (Property<?> p : st.getProperties()) {
            if (p instanceof IntegerProperty ip && "age".equals(p.getName())) {
                int max = ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                return st.setValue(ip, Math.min(max, s * max / Math.max(1, van)));
            }
        }
        return st;
    }

    // =====================================================================================================================
    // the menu
    // =====================================================================================================================

    /** Adds the skills-dorp lines for what is under this GUI point to the kern's list (ours on top, "Onderzoeken" at the bottom). */
    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        double bereik = 90;
        Vec3 van = s[0], naar = van.add(s[1].scale(bereik));
        BlockHitResult blok = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level, van, naar);
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? bereik : blok.getLocation().distanceTo(van);
        List<GsMenuRegel> boven = new ArrayList<>();
        List<GsMenuRegel> onder = new ArrayList<>();
        int gekozen = GsUiStaat.gekozenVak();
        // a Mika or a stall owner in front of the block
        Entity e = entiteit(level, van, naar, blokAfstand);
        if (e instanceof DorpMika m) {
            Component naam = Component.translatable(m.soort().naamSleutel()).withColor(GEEL);
            boven.add(lijn("zakkenrollen", naam, "dorp:mika:zakkenrollen", m.getId(), m.blockPosition()));
            onder.add(onderzoek(naam, "dorp:mika:onderzoek", m.getId(), m.blockPosition()));
        } else if (e instanceof DorpKraamGuh g) {
            Component naam = (g.getCustomName() != null ? g.getCustomName().copy() : Component.literal("?")).withColor(GEEL);
            boven.add(lijn("praten", naam, "dorp:guh:praten", g.getId(), g.blockPosition()));
            onder.add(onderzoek(naam, "dorp:guh:onderzoek", g.getId(), g.blockPosition()));
        } else if (blok.getType() == HitResult.Type.BLOCK) {
            DorpPlekken.Plek pl = DorpPlekken.op(blok.getBlockPos());
            if (pl != null) {
                Component naam = Component.translatable(pl.naamSleutel()).withColor(CYAAN);
                String pre = "dorp:" + pl.id + ":";
                if (gekozen >= 0) {
                    boven.add(gebruik(naam, pre + "gebruik:" + gekozen, pl.anker));
                }
                for (String[] o : opties(pl)) {
                    boven.add(lijn(o[0], naam, pre + o[1], -1, pl.anker));
                }
                onder.add(onderzoek(naam, pre + "onderzoek", -1, pl.anker));
            }
        }
        // an item chosen + water under the cursor (fill flasks anywhere: the channel, the well, the river)
        if (gekozen >= 0 && boven.isEmpty()) {
            BlockHitResult nat = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level, van, naar, ClipContext.Fluid.SOURCE_ONLY);
            if (nat.getType() == HitResult.Type.BLOCK && !level.getFluidState(nat.getBlockPos()).isEmpty()
                    && nat.getLocation().distanceTo(van) <= blokAfstand + 0.01) {
                boven.add(gebruik(Component.translatable("gui.guhs.guhscape.dorp.plek.water").withColor(CYAAN), "dorp:water:gebruik:" + gekozen,
                        nat.getBlockPos()));
            }
        }
        uit.addAll(0, boven);
        uit.addAll(onder);
    }

    /** The options of a plek, in menu order: {verb key, option sent}. */
    static List<String[]> opties(DorpPlekken.Plek pl) {
        List<String[]> l = new ArrayList<>();
        switch (pl.soort) {
            case MOESTUIN, BLOEM, KRUID -> {
                DorpPayloads.Toestand t = STAAT.get(pl.id);
                int fase = t == null ? DorpPayloads.LEEG : t.fase();
                int onkruid = t == null ? Landbouw.MAX_ONKRUID : t.onkruid();
                if (fase == DorpPayloads.LEEG && onkruid > 0) {
                    l.add(new String[] {"harken", "harken"});
                } else if (fase == DorpPayloads.LEEG) {
                    l.add(new String[] {"planten", "planten"});
                    l.add(new String[] {"bemesten", "bemesten"});
                } else if (fase == DorpPayloads.GROEIT) {
                    if (pl.soort != DorpPlekken.Soort.KRUID) {
                        l.add(new String[] {"water_geven", "water"});
                    }
                    if (t.extra() == 0) {
                        l.add(new String[] {"bemesten", "bemesten"});
                    }
                } else if (fase == DorpPayloads.ZIEK) {
                    l.add(new String[] {"snoeien", "snoeien"});
                } else if (fase == DorpPayloads.KLAAR) {
                    l.add(new String[] {pl.soort == DorpPlekken.Soort.BLOEM ? "plukken" : "oogsten", "oogsten"});
                } else if (fase == DorpPayloads.DOOD) {
                    l.add(new String[] {"opruimen", "opruimen"});
                }
                l.add(new String[] {"bekijken", "bekijken"});
            }
            case COMPOSTBAK -> {
                DorpPayloads.Toestand t = STAAT.get(pl.id);
                if (t != null && t.fase() == DorpPayloads.BAK_KLAAR) {
                    l.add(new String[] {"leeghalen", "leeghalen"});
                } else if (t == null || t.fase() == DorpPayloads.BAK_OPEN) {
                    l.add(new String[] {"vullen", "vullen"});
                }
                l.add(new String[] {"bekijken", "bekijken"});
            }
            case GEREEDSCHAP -> l.add(new String[] {"pakken", "pakken"});
            case KRUIDENTAFEL -> {
                l.add(new String[] {"flesjes_pakken", "flesjes"});
                l.add(new String[] {"boekje_lezen", "boekje"});
            }
            case WATERBAK -> l.add(new String[] {"vullen_flesjes", "vullen"});
            case KIKKERDRIL -> l.add(new String[] {"scheppen", "rapen"});
            case BRANDNETEL -> l.add(new String[] {"plukken", "plukken"});
            case KRAAM -> l.add(new String[] {"stelen_van", "stelen"});
            case KIST -> l.add(new String[] {"openpeuteren", "peuteren"});
            case OBSTAKEL -> {
                Behendigheid.Obstakel o = Behendigheid.van(pl.type);
                if (o != null) {
                    l.add(new String[] {o.werkwoord, "over"});
                }
            }
        }
        return l;
    }

    private static GsMenuRegel lijn(String werkwoord, Component naam, String actie, int entity, BlockPos pos) {
        return new GsMenuRegel(Component.translatable("gui.guhs.guhscape.dorp.actie." + werkwoord), naam, () -> stuur(actie, entity, pos));
    }

    private static GsMenuRegel onderzoek(Component naam, String actie, int entity, BlockPos pos) {
        return new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), naam, () -> stuur(actie, entity, pos));
    }

    private static GsMenuRegel gebruik(Component naam, String actie, BlockPos pos) {
        MutableComponent a = Component.translatable("gui.guhs.guhscape.dorp.actie.gebruik");
        return new GsMenuRegel(a, naam, () -> {
            stuur(actie, -1, pos);
            GsUiStaat.wisGekozen();
        });
    }

    private static void stuur(String actie, int entity, BlockPos pos) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, entity, pos));
    }

    /** The Mika or stall owner the ray hits first (not behind a block), or null. */
    @Nullable
    static Entity entiteit(ClientLevel level, Vec3 van, Vec3 naar, double blokAfstand) {
        AABB zoek = new AABB(van, naar).inflate(1.5);
        Entity best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (Entity e : level.getEntities((Entity) null, zoek, x -> (x instanceof DorpMika || x instanceof DorpKraamGuh) && !x.isRemoved() && nl.juiced.guhs.feature.guhscape.client.GsPicker.zichtbaar(x))) {
            Optional<Vec3> raak = e.getBoundingBox().inflate(0.2).clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.8 && a < bestAfstand) {
                    best = e;
                    bestAfstand = a;
                }
            }
        }
        return best;
    }

    /** For other agents (e.g. the tooltip): the kind of a Mika entity under the cursor, or null. */
    @Nullable
    public static Dieverij.MikaSoort mikaSoort(@Nullable Entity e) {
        return e instanceof DorpMika m ? m.soort() : null;
    }
}
