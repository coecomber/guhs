package nl.juiced.guhs.feature.vadsrijk.piep.leven;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * The guh with the spyglass, about 30 blocks in front of the hidden west tunnel (no-man's-land side, beside the stepping stones): he
 * looks for the Paradijs everywhere but there. He scans slowly from side to side, now and then through his spyglass (the vanilla "using
 * an item" flag, drawn by client.PpLevenClient), once per round he stares straight at the waterfall... and turns away again. With a
 * player next to him he lowers it and looks at him. For everybody who gets here, no quest; a line of his own once you found the Paradijs.
 */
public class PpKijker extends RijkGuh {
    public static final String ID = "pp_verrekijker";
    /** Beside the stepping stones, on the grass (real tiles: grass y 65); the waterfall curtain hangs at x ~4445. */
    public static final BlockPos PLEK = new BlockPos(4415, 66, -1397);
    /** The rotating lines ({@code kijker.1..N}) and the ones for who has been there ({@code kijker.geweest.1..M}). */
    public static final int REGELS = 6, GEWEEST = 2;
    /** One round of looking (ticks); in this part of it he stares at the waterfall. */
    static final int RONDE = 520, STAAR_VAN = 400, STAAR_TOT = 470;
    /** West (the wrong way); he scans this far to both sides of it, so never past the waterfall (east). */
    static final float WEST = 90, OOST = -90, BOOG = 95;
    private static final Map<UUID, Integer> REGEL = new ConcurrentHashMap<>();

    public PpKijker(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        // (he stands and looks around himself, see kijk)
    }

    @Override
    public void stelIn(NpcDef d) {
        super.stelIn(d);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SPYGLASS));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            Player p = level().getNearestPlayer(this, 4);
            if (p != null) {
                double dx = p.getX() - getX(), dz = p.getZ() - getZ();
                kijk((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, 0, false);
            } else {
                int t = tickCount % RONDE;
                kijk(richting(t), t >= STAAR_VAN && t < STAAR_TOT ? -6 : -3 + 3 * Mth.sin(t * 0.03f), omhoog(t));
            }
        }
    }

    /** Where he looks at this tick of his round: to and fro round the west; then straight at the waterfall. */
    static float richting(int t) {
        return t >= STAAR_VAN && t < STAAR_TOT ? OOST : WEST + BOOG * Mth.sin(t * Mth.TWO_PI / STAAR_VAN * 2);
    }

    /** Spyglass up (through it) or just held? */
    static boolean omhoog(int t) {
        return t >= STAAR_VAN && t < STAAR_TOT || t < STAAR_VAN && t % 200 >= 60;
    }

    private void kijk(float yaw, float pitch, boolean omhoog) {
        float nu = Mth.approachDegrees(getYRot(), yaw, 6);
        setYRot(nu);
        setYBodyRot(nu);
        setYHeadRot(nu);
        setXRot(pitch);
        if (omhoog != isUsingItem()) {
            if (omhoog) {
                startUsingItem(InteractionHand.MAIN_HAND);
            } else {
                stopUsingItem();
            }
        }
    }

    /** The line for this player now (a lang key): his own lines in turn, or (having been there) the special ones. */
    static String regel(ServerPlayer p) {
        int n = REGEL.merge(p.getUUID(), 1, Integer::sum) - 1;
        return PpGebied.gevonden(p) ? PpHaken.Z + "kijker.geweest." + (1 + n % GEWEEST) : PpHaken.Z + "kijker." + (1 + n % REGELS);
    }

    /** QuestMotor.KLIK_VOOR. */
    static boolean klik(ServerPlayer p, RijkGuh g) {
        if (!g.npcId().equals(ID)) {
            return false;
        }
        Praat.scene(p, "vr_pp_kijker", java.util.List.of(new Praat.Regel(g, "", regel(p))));
        return true;
    }

    static void vergeet(UUID id) {
        REGEL.remove(id);
    }
}
