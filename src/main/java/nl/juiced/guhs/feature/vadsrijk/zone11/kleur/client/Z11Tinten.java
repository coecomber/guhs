package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11KleurRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Palet;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11TintBlok;

/**
 * Zone 11 kleur, client: the block tints of layer A. Each layer of each tint block asks {@link Z11Kleur.Client#vrijOp} (the viewer's flag for
 * the block's ring, and a running wave's front) and takes {@link Z11Palet}. In the world the tint is computed when a chunk section is meshed,
 * so changing a flag costs one rebuild of the sections that hold that ring's blocks ({@link Z11GolfClient}); nothing per frame.
 */
final class Z11Tinten {
    private Z11Tinten() {
    }

    static void registreer(RegisterColorHandlersEvent.BlockTintSources event) {
        for (var d : Z11KleurRegistry.TINT) {
            Block b = d.get();
            Z11TintBlok.Soort s = ((Z11TintBlok.Tint) b).soort();
            List<BlockTintSource> lagen = new ArrayList<>();
            Set<Property<?>> props = new java.util.HashSet<>();
            for (Property<?> pr : List.of(Z11TintBlok.RING, Z11TintBlok.KLEUR, Z11TintBlok.DAKKLEUR, Z11TintBlok.VORM)) {
                if (b.defaultBlockState().hasProperty(pr)) {
                    props.add(pr);
                }
            }
            for (int i = 0; i < Z11Palet.lagen(s); i++) {
                lagen.add(new Laag(s, i, Set.copyOf(props)));
            }
            event.register(lagen, b);
        }
    }

    /** The extra (kleur / vorm) of a state, 0 when it has none. */
    static int extra(BlockState st) {
        if (st.hasProperty(Z11TintBlok.KLEUR)) {
            return st.getValue(Z11TintBlok.KLEUR);
        }
        if (st.hasProperty(Z11TintBlok.DAKKLEUR)) {
            return st.getValue(Z11TintBlok.DAKKLEUR);
        }
        return st.hasProperty(Z11TintBlok.VORM) ? st.getValue(Z11TintBlok.VORM) : 0;
    }

    private record Laag(Z11TintBlok.Soort soort, int laag, Set<Property<?>> props) implements BlockTintSource {
        @Override
        public int color(BlockState st) {
            int ring = Z11TintBlok.ring(st);
            return Z11Palet.kleur(soort, ring, extra(st), laag, Z11Kleur.Client.vrij(ring));
        }

        @Override
        public int colorInWorld(BlockState st, BlockAndTintGetter level, BlockPos pos) {
            int ring = Z11TintBlok.ring(st);
            return Z11Palet.kleur(soort, ring, extra(st), laag, Z11Kleur.Client.vrijOp(ring, pos.getX() + 0.5, pos.getZ() + 0.5));
        }

        @Override
        public int colorAsTerrainParticle(BlockState st, BlockAndTintGetter level, BlockPos pos) {
            return colorInWorld(st, level, pos) | 0xFF000000;
        }

        @Override
        public Set<Property<?>> relevantProperties() {
            return props;
        }
    }
}
