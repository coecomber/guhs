package nl.juiced.guhs.feature.guhscape.poppetje;

import java.util.UUID;

import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * The poppetje's data: saved and read back (by id), bad ids fall back to the default, the network round trip, and on a player.
 * Run: {@code runGameTestServer -Pgt=GsPoppetjeGameTests}.
 */
public class GsPoppetjeGameTests {
    private static final String BATCH = "guhscape_poppetje";

    @GuhTest(template = "empty", batch = BATCH)
    public static void dataRondje(GameTestHelper helper) {
        GsUiterlijk u = new GsUiterlijk(7, GsUiterlijk.MUIZENOREN, 3);
        GsPoppetjeData d = new GsPoppetjeData();
        d.uiterlijk = u;
        d.gemaakt = true;
        CompoundTag t = schrijf(helper, d);
        helper.assertTrue("honing".equals(t.getStringOr("vacht", "")) && "muizenoren".equals(t.getStringOr("oren", ""))
                && "tovenaartje".equals(t.getStringOr("outfit", "")), "saved by id: " + t);
        GsPoppetjeData terug = lees(helper, t);
        helper.assertTrue(terug.uiterlijk.equals(u) && terug.gemaakt, "read back: " + terug.uiterlijk + " " + terug.gemaakt);
        // nothing saved yet / unknown ids: the default, not made
        GsPoppetjeData leeg = lees(helper, new CompoundTag());
        helper.assertTrue(leeg.uiterlijk.equals(GsUiterlijk.STANDAARD) && !leeg.gemaakt, "empty = default");
        CompoundTag raar = new CompoundTag();
        raar.putString("vacht", "regenboogpaars");
        raar.putString("oren", "olifant");
        raar.putString("outfit", "pyjama");
        helper.assertTrue(lees(helper, raar).uiterlijk.equals(GsUiterlijk.STANDAARD), "unknown ids = default");
        // indices wrap (the arrows), and the network keeps it whole
        helper.assertTrue(new GsUiterlijk(-1, 4, GsUiterlijk.OUTFITS.size()).geldig()
                .equals(new GsUiterlijk(GsUiterlijk.VACHTEN.size() - 1, 0, 0)), "wraps around");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        UUID id = UUID.randomUUID();
        GsPoppetjePayloads.Uiterlijk.STREAM_CODEC.encode(buf, new GsPoppetjePayloads.Uiterlijk(id, u, true));
        GsPoppetjePayloads.Uiterlijk over = GsPoppetjePayloads.Uiterlijk.STREAM_CODEC.decode(buf);
        helper.assertTrue(over.speler().equals(id) && over.uiterlijk().equals(u) && over.gemaakt(), "network round trip");
        // on a player (the attachment), without telling clients
        ServerPlayer p = GuhMockPlayer.of(helper);
        helper.assertTrue(!GsPoppetjeData.van(p).gemaakt, "a new player has no poppetje yet");
        GsPoppetje.bewaar(p, u);
        helper.assertTrue(GsPoppetjeData.van(p).gemaakt && GsPoppetjeData.van(p).uiterlijk.equals(u), "saved on the player");
        helper.assertTrue(GsPoppetje.bericht(p).uiterlijk().equals(u) && GsPoppetje.bericht(p).gemaakt(), "what clients are told");
        helper.succeed();
    }

    private static CompoundTag schrijf(GameTestHelper helper, GsPoppetjeData d) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        d.serialize(out);
        return out.buildResult();
    }

    private static GsPoppetjeData lees(GameTestHelper helper, CompoundTag t) {
        GsPoppetjeData d = new GsPoppetjeData();
        d.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), t));
        return d;
    }
}
