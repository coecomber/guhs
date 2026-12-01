package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import nl.juiced.guhs.feature.guhwinter.tekenen.TekenPixels;

/**
 * One self-drawn coat of arms: one per account, so the maker's UUID IS its id. The whole 32 x 32 drawing (ARGB, alpha 0 = paper) and the
 * cut-out it is shown in ({@link WapenVorm}); {@code versie} goes up with every save (clients fetch it again then); {@code armschild} =
 * the little shield on the arm is on; {@code ridder} = since when this account has been knighted (epoch millis, 0 = not yet): the row of
 * honour on the tournament field.
 */
public record Wapen(UUID maker, String naam, int versie, long gemaakt, long bijgewerkt, WapenVorm vorm, int[] pixels, boolean armschild, long ridder) {
    public static final int N = 32;

    private static final Codec<int[]> PIXELS = Codec.BYTE_BUFFER.comapFlatMap(buf -> {
        ByteBuffer b = buf.duplicate();
        byte[] data = new byte[b.remaining()];
        b.get(data);
        int[] px = pakUit(data);
        return px == null ? DataResult.error(() -> "z8 wapen: broken pixels") : DataResult.success(px);
    }, px -> ByteBuffer.wrap(TekenPixels.pak(px)));

    public static final Codec<Wapen> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.STRING_CODEC.fieldOf("maker").forGetter(Wapen::maker),
            Codec.STRING.optionalFieldOf("naam", "?").forGetter(Wapen::naam),
            Codec.INT.optionalFieldOf("versie", 1).forGetter(Wapen::versie),
            Codec.LONG.optionalFieldOf("gemaakt", 0L).forGetter(Wapen::gemaakt),
            Codec.LONG.optionalFieldOf("bijgewerkt", 0L).forGetter(Wapen::bijgewerkt),
            Codec.STRING.xmap(WapenVorm::van, WapenVorm::id).optionalFieldOf("vorm", WapenVorm.SCHILD).forGetter(Wapen::vorm),
            PIXELS.fieldOf("pixels").forGetter(Wapen::pixels),
            Codec.BOOL.optionalFieldOf("armschild", true).forGetter(Wapen::armschild),
            Codec.LONG.optionalFieldOf("ridder", 0L).forGetter(Wapen::ridder)
    ).apply(i, Wapen::new));

    /** Exactly one 32 x 32 drawing, or null. */
    public static int[] pakUit(byte[] data) {
        return TekenPixels.pakUit(data, N * N);
    }

    /** The same arms, drawn over: one version further. */
    Wapen opnieuw(String nieuweNaam, WapenVorm nieuweVorm, int[] px, long nu) {
        return new Wapen(maker, nieuweNaam, versie + 1, gemaakt, nu, nieuweVorm, px.clone(), armschild, ridder);
    }

    Wapen metArmschild(boolean aan) {
        return new Wapen(maker, naam, versie, gemaakt, bijgewerkt, vorm, pixels, aan, ridder);
    }

    Wapen metRidder(long sinds) {
        return new Wapen(maker, naam, versie, gemaakt, bijgewerkt, vorm, pixels, armschild, sinds);
    }

    Z8WapenPayloads.Rij rij() {
        return new Z8WapenPayloads.Rij(maker, naam, versie, armschild, ridder);
    }

    /** Same content (records compare arrays by reference). */
    public boolean zelfde(Wapen o) {
        return rij().equals(o.rij()) && gemaakt == o.gemaakt && bijgewerkt == o.bijgewerkt && vorm == o.vorm && Arrays.equals(pixels, o.pixels);
    }
}
