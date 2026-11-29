package nl.juiced.guhs.feature.vadsrijk.piep.leven.client;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.DefaultAnimations;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderFrame;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.entity.GuhVariant;

/**
 * The mouse and Blub NPCs of Het Piep Paradijs: the NPC guh renderer ({@link GuhRenderer}, so the quest markers and every hook keep
 * working) with the model {@code pp_npc_muis} / {@code pp_npc_blub} (tools/features/vadsrijk_pp_leven.py: the existing muisje and Blub
 * models, the muisje with little accessories) and a texture per fur colour. The guh clothes are not drawn: they choose the accessory.
 */
public class PpNpcRenderer extends GuhRenderer {
    /** The accessories to show (bone names), null = not ours. */
    @SuppressWarnings("unchecked")
    static final DataTicket<Set<String>> ACC_AAN = DataTicket.create("guhs_pp_npc_acc", (Class<Set<String>>) (Class<?>) Set.class);
    static final DataTicket<String> VACHT = DataTicket.create("guhs_pp_npc_vacht", String.class);
    /** Every accessory bone of the mouse model, and which guh clothes put it on. */
    static final Map<GuhClothes, String> ACC = Map.ofEntries(Map.entry(GuhClothes.THEEMUTSJE, "acc_theemuts"), Map.entry(GuhClothes.BIEB_LEESBRIL, "acc_bril"),
            Map.entry(GuhClothes.KNUS_SJAALTJE, "acc_sjaal"), Map.entry(GuhClothes.MONOCLE, "acc_monocle"), Map.entry(GuhClothes.BURGEMEESTERSSJERP, "acc_sjerp"),
            Map.entry(GuhClothes.STRAW_HAT, "acc_strohoed"), Map.entry(GuhClothes.BAKKERSMUTSJE, "acc_koksmuts"), Map.entry(GuhClothes.BAKKERSSCHORTJE, "acc_schort"),
            Map.entry(GuhClothes.OORSTRIKJE_ROZE, "acc_strik"), Map.entry(GuhClothes.OORSTRIKJE_MINT, "acc_strik"), Map.entry(GuhClothes.OORSTRIKJE_GEEL, "acc_strik"));
    static final List<String> ALLE_ACC = List.of("acc_theemuts", "acc_bril", "acc_sjaal", "acc_monocle", "acc_sjerp", "acc_strohoed", "acc_koksmuts", "acc_schort",
            "acc_strik");

    private final boolean blub;
    private final GeoModel<GuhEntity> model;

    public PpNpcRenderer(EntityRendererProvider.Context context, boolean blub) {
        super(context);
        this.blub = blub;
        this.shadowRadius = 0.3f;
        withScale(blub ? 1.05f : 1.9f);
        String naam = blub ? "pp_npc_blub" : "pp_npc_muis";
        DefaultedEntityGeoModel<GuhEntity> eigen = new DefaultedEntityGeoModel<>(Guhs.id(naam));
        this.model = new GeoModel<>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return eigen.getModelResource(state);
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return Guhs.id("textures/entity/" + naam + "_" + state.getOrDefaultGeckolibData(VACHT, "normal") + ".png");
            }

            @Override
            public Identifier getAnimationResource(GuhEntity guh) {
                return eigen.getAnimationResource(guh);
            }

            @Override
            public Identifier[] getAnimationResourceFallbacks(GuhEntity guh) {
                return eigen.getAnimationResourceFallbacks(guh);
            }

            @Override
            public void addAdditionalStateData(GuhEntity guh, Object related, GeoRenderState state) {
                eigen.addAdditionalStateData(guh, related, state);
            }

            @Override
            public BakedGeoModel getBakedModel(Identifier id) {
                return eigen.getBakedModel(id);
            }

            @Override
            public Animation getBakedAnimation(GuhEntity guh, String name) {
                return eigen.getBakedAnimation(guh, name);
            }
        };
    }

    /** (During GuhRenderer's own constructor ours does not exist yet: then the plain guh model.) */
    @Override
    public GeoModel<GuhEntity> getGeoModel() {
        return model == null ? super.getGeoModel() : model;
    }

    /** The fur colours that have a texture. */
    static String vacht(GuhVariant v) {
        return switch (v) {
            case SNOW, CHOCO, MINT, GOLDEN -> v.name().toLowerCase(Locale.ROOT);
            default -> "normal";
        };
    }

    @Override
    public void addRenderData(GuhEntity guh, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(guh, related, state, partialTick);
        GuhRenderFrame frame = GuhRenderer.frame(state);
        Set<String> aan = new HashSet<>();
        if (frame != null) {
            for (GuhClothes c : frame.clothes.values()) {
                String b = ACC.get(c);
                if (b != null) {
                    aan.add(b);
                }
            }
            frame.clothes.clear();   // (the guh's clothes have no place on a mouse)
            state.addGeckolibData(VACHT, vacht(frame.variant));
        }
        state.addGeckolibData(ACC_AAN, aan);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
        if (blub) {
            return;   // (its extra bones are not in the model at all)
        }
        DefaultAnimations.hardcodedHeadRotation(info, bones, "head");
        Set<String> aan = info.renderState().getGeckolibData(ACC_AAN);
        for (String b : ALLE_ACC) {
            boolean toon = aan != null && aan.contains(b);
            bones.ifPresent(b, x -> x.skipRender(!toon).skipChildrenRender(!toon));
        }
    }
}
