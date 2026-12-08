package nl.juiced.guhs.feature.vadsrijk.zone11.land3.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import nl.juiced.guhs.feature.vadsrijk.zone11.land3.Z11Land3Registry;
import nl.juiced.guhs.feature.vadsrijk.zone11.land3.Z11Potjes;

/** Zone 11, slice land3, client: the colours of De Kleurkelder's jars (tint index n = jar n, a colour per jar and position). */
public final class Z11Land3Client {
    private Z11Land3Client() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterColorHandlersEvent.BlockTintSources e) -> {
            List<BlockTintSource> jars = new ArrayList<>();
            for (int n = 0; n < 5; n++) {
                jars.add(new Pot(n));
            }
            e.register(jars, Z11Land3Registry.POTJES.get());
        });
    }

    private record Pot(int n) implements BlockTintSource {
        @Override
        public int color(BlockState st) {
            return Z11Potjes.KLEUREN[n] | 0xFF000000;
        }

        @Override
        public int colorInWorld(BlockState st, BlockAndTintGetter level, BlockPos pos) {
            return Z11Potjes.kleur(pos.getX(), pos.getY(), pos.getZ(), n) | 0xFF000000;
        }

        @Override
        public Set<Property<?>> relevantProperties() {
            return Set.of();
        }
    }
}
