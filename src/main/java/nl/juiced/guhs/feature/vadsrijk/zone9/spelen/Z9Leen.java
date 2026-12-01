package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.kleding.KledingPayloads;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Effect;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Stop;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * Borrowed looks: for a while everybody sees this player with other wings, cape, hat or dye (through the wardrobe's own packet). Nothing in the
 * wardrobe changes, no unlocks, no wing tricks: only what is drawn. Sent again every half second (the wardrobe may send the real look meanwhile).
 */
public class Z9Leen extends Z9Effect {
    /** Which cosmetics exist decides itself: of every list the first id the wardrobe knows. */
    private final List<List<String>> dingen;
    private final int verf;
    private final int seconden;
    /** Pieces of slice spullen on loan: {@code leen:<id>} in a list, through its quest action. */
    static final String LEEN = "leen:", ACTIE = "z9_leen";
    private static final java.util.Set<String> HOEDEN = java.util.Set.of("leen:snavel", "leen:guhbinhoed", "leen:slaapmuts", "leen:papierenkroon");

    /** @param verf an RGB for the clothes, -1 = none */
    public Z9Leen(String id, int duur, List<List<String>> dingen, int verf) {
        super(id, duur, true);
        this.dingen = dingen;
        this.verf = verf;
        this.seconden = duur / 20;
    }

    /** The look with the borrowed things over it. */
    static CompoundTag uiterlijk(ServerPlayer p, List<List<String>> dingen, int verf) {
        CompoundTag u = Kledingkast.uiterlijk(p).copy();
        for (List<String> kand : dingen) {
            for (String id : kand) {
                if (id.startsWith(LEEN)) {
                    if (QuestMotor.ACTIES.containsKey(ACTIE)) {
                        u.remove(id.equals("leen:zwanenvleugels") ? "rug" : HOEDEN.contains(id) ? "hoofd" : "");   // (not two hats)
                        break;
                    }
                    continue;
                }
                Cosmetica.Ding d = Cosmetica.van(id);
                if (d != null) {
                    u.putString(d.soort().keuze(), id);
                    break;
                }
            }
        }
        if (verf >= 0) {
            u.putInt("verf", verf);
        }
        return u;
    }

    @Override
    protected void aan(ServerPlayer p) {
        leen(p);
        stuur(p, uiterlijk(p, dingen, verf));
    }

    @Override
    protected void verlengd(ServerPlayer p) {
        leen(p);
    }

    private void leen(ServerPlayer p) {
        BiConsumer<ServerPlayer, String> leen = QuestMotor.ACTIES.get(ACTIE);
        if (leen != null) {
            for (List<String> kand : dingen) {
                if (kand.get(0).startsWith(LEEN)) {
                    leen.accept(p, kand.get(0).substring(LEEN.length()) + ":" + seconden);
                }
            }
        }
    }

    @Override
    protected boolean mag(ServerPlayer p) {
        if (!Z9Taak.inRijk(p.level())) {
            return false;
        }
        stuur(p, uiterlijk(p, dingen, verf));
        return true;
    }

    @Override
    protected void uit(ServerPlayer p, Z9Stop r) {
        BiConsumer<ServerPlayer, String> leen = QuestMotor.ACTIES.get(ACTIE);
        if (leen != null && dingen.stream().anyMatch(k -> k.get(0).startsWith(LEEN))) {
            leen.accept(p, "weg");
        }
        Kledingkast.stuurUiterlijk(p);
    }

    private static void stuur(ServerPlayer p, CompoundTag u) {
        if (p.level().getServer() == null) {
            return;
        }
        for (ServerPlayer x : p.level().getServer().getPlayerList().getPlayers()) {
            try {
                if (x.connection != null) {
                    PacketDistributor.sendToPlayer(x, new KledingPayloads.Uiterlijk(p.getUUID(), u));
                }
            } catch (RuntimeException ex) {
                // (a test player without a real connection)
            }
        }
    }
}
