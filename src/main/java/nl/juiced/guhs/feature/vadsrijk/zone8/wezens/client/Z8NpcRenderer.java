package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.zone5.wolkwal.client.WolkwachtGuhRenderer;

/**
 * The NPC guhs of Het Ridderrijk with a model of their own: Bolle Bram, Odette, Heer Loof, the Orde van de Mol, and the Das's Brie, Streng
 * and Nummer Elf. An NPC guh is known by its name key ({@code vadsrijk.npc.naam.<id>}, synced); {@link #LOOKS} says which model it gets.
 * The models carry the guh's core bones and their own animation file with every {@code animation.guh.*}, so the head look, the sitting
 * pose, the emotes, the quest markers and every {@link GuhRenderer} hook keep working; clothes are not drawn. Every other NPC is drawn
 * exactly as before (this renderer is the Wolkwacht renderer plus this).
 */
public class Z8NpcRenderer extends WolkwachtGuhRenderer {
    /** An NPC's look: the model/texture/animation name under vadsrijk/zone8/npc/ and its scale (1 = the concept size). */
    public record Look(String naam, float schaal) {
        Identifier model() {
            return Guhs.id("entity/vadsrijk/zone8/npc/" + naam);
        }

        Identifier textuur() {
            return Guhs.id("textures/vadsrijk/zone8/npc/" + naam + ".png");
        }
    }

    /** NPC id -> look (other zone-8 slices may add). Sizes: Bram 3.0 blocks, Odette 2.9, Loof 1.9, the moles 1.2 to 1.7, Brie 2.9. */
    public static final Map<String, Look> LOOKS = new ConcurrentHashMap<>();

    static {
        LOOKS.put("z8_bram", new Look("bram", 0.8f));
        LOOKS.put("z8_odette", new Look("odette", 0.8f));
        LOOKS.put("z8_loof", new Look("loof", 0.85f));
        LOOKS.put("z8_graafgraaf", new Look("graafgraaf", 0.85f));
        LOOKS.put("z8_rechtdoor", new Look("rechtdoor", 0.85f));
        LOOKS.put("z8_kluit", new Look("kluit", 0.85f));
        LOOKS.put("z8_donker", new Look("donker", 0.85f));
        LOOKS.put("z8_brie", new Look("brie", 0.75f));
        LOOKS.put("z8_brie_na", new Look("brie_na", 0.75f));   // (after the reveal: an NPC of its own, if the story makes one)
        LOOKS.put("z8_streng", new Look("streng", 0.8f));   // (a badger mask; his bare face = z8_streng_na)
        LOOKS.put("z8_streng_na", new Look("streng_na", 0.8f));
        LOOKS.put("z8_elf", new Look("elf", 0.85f));
    }

    private static final String NAAM = "vadsrijk.npc.naam.";
    /** "" = any other NPC, else its id in LOOKS. */
    static final DataTicket<String> LOOK = DataTicket.create("guhs_vr_z8_npclook", String.class);
    static final DataTicket<Float> EIGEN = DataTicket.create("guhs_vr_z8_npcschaal", Float.class);
    @Nullable
    private final GeoModel<GuhEntity> omhulsel;

    public Z8NpcRenderer(EntityRendererProvider.Context context) {
        super(context);
        GeoModel<GuhEntity> org = super.getGeoModel();
        this.omhulsel = new GeoModel<>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                Look l = look(state);
                return l == null ? org.getModelResource(state) : l.model();
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                Look l = look(state);
                return l == null ? org.getTextureResource(state) : l.textuur();
            }

            @Override
            public Identifier getAnimationResource(GuhEntity guh) {
                Look l = LOOKS.get(id(guh));
                return l == null ? org.getAnimationResource(guh) : l.model();
            }

            @Override
            public Identifier[] getAnimationResourceFallbacks(GuhEntity guh) {
                return org.getAnimationResourceFallbacks(guh);
            }

            @Override
            public void addAdditionalStateData(GuhEntity guh, Object related, GeoRenderState state) {
                org.addAdditionalStateData(guh, related, state);
            }

            @Override
            public BakedGeoModel getBakedModel(Identifier id) {
                return org.getBakedModel(id);
            }

            @Override
            public Animation getBakedAnimation(GuhEntity guh, String name) {
                return LOOKS.containsKey(id(guh)) ? super.getBakedAnimation(guh, name) : org.getBakedAnimation(guh, name);
            }
        };
    }

    /** The NPC id of a guh on the client (by its name key), "" when it is not one of ours. */
    public static String id(GuhEntity guh) {
        if (guh instanceof RijkGuh) {
            Component n = guh.getCustomName();
            if (n != null && n.getContents() instanceof TranslatableContents t && t.getKey().startsWith(NAAM + "z8_")) {
                return t.getKey().substring(NAAM.length());
            }
        }
        return "";
    }

    @Nullable
    static Look look(GeoRenderState state) {
        String id = state.getOrDefaultGeckolibData(LOOK, "");
        return id.isEmpty() ? null : LOOKS.get(id);
    }

    /** (During the parents' constructors the wrapper does not exist yet.) */
    @Override
    public GeoModel<GuhEntity> getGeoModel() {
        return omhulsel == null ? super.getGeoModel() : omhulsel;
    }

    @Override
    public void addRenderData(GuhEntity guh, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(guh, related, state, partialTick);
        String id = id(guh);
        Look l = id.isEmpty() ? null : LOOKS.get(id);
        GuhRenderFrame frame = GuhRenderer.frame(state);
        state.addGeckolibData(LOOK, l == null ? "" : id);
        // (the SCALE attribute is only the size of the click box here: the model has its own size)
        state.addGeckolibData(EIGEN, l == null ? 1f : l.schaal() / Math.max(0.1f, guh.getScale()));
        if (l != null && frame != null) {
            frame.clothes.clear();
        }
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float widthScale, float heightScale) {
        float f = info.getOrDefaultGeckolibData(EIGEN, 1f);
        super.scaleModelForRender(info, widthScale * f, heightScale * f);
    }
}
