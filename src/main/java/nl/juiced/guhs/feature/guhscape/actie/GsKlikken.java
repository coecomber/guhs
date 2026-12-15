package nl.juiced.guhs.feature.guhscape.actie;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsKip;
import nl.juiced.guhs.feature.guhscape.wereld.GsBomen;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied;

/**
 * A menu choice from the client ({@link GsPayloads.Klik}) becomes an action: a new click replaces whatever the player was doing
 * (as in the old game), except "Onderzoeken", which only tells what something is.
 */
public final class GsKlikken {
    /** Clicks further away than this (blocks) are ignored. */
    public static final double BEREIK = 64;

    private GsKlikken() {
    }

    public static void klik(ServerPlayer p, GsPayloads.Klik k) {
        if (!GsKern.isInGuhscape(p) || !(p.level() instanceof ServerLevel level)) {
            return;
        }
        if (p.blockPosition().distSqr(k.pos()) > BEREIK * BEREIK) {
            return;
        }
        Entity e = k.entity() >= 0 ? level.getEntity(k.entity()) : null;
        if (e != null && e.distanceToSqr(p) > BEREIK * BEREIK) {
            e = null;
        }
        switch (k.actie()) {
            case "loop" -> {
                BlockPos t = GsPad.grond(level, k.pos().getX(), k.pos().getY(), k.pos().getZ());
                GsTick.vervang(p, new GsActies.Loop(t != null ? t : k.pos()));
            }
            case "hak" -> {
                GsBoom b = GsBomen.bij(level, k.pos());
                if (b != null && b.staat()) {
                    GsTick.vervang(p, new GsActies.Hak(b));
                } else if (b != null) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.boom.stronk");
                }
            }
            case "aanval" -> {
                nl.juiced.guhs.feature.guhscape.gevecht.GsSpelerAanval.klik(p, e);   // (gevecht: every GsVechter)
            }
            case "pak" -> {
                if (e instanceof ItemEntity it && !it.isRemoved()) {
                    GsTick.vervang(p, new GsActies.Pak(it));
                }
            }
            case "bank" -> {
                if (GsTestgebied.isLoket(level, k.pos())) {
                    int x = Math.max(GsTestgebied.LOKET_X0, Math.min(GsTestgebied.LOKET_X1, k.pos().getX()));
                    GsTick.vervang(p, new GsActies.Bank(new BlockPos(x, GsTestgebied.GROND + 1, GsTestgebied.LOKET_Z)));
                }
            }
            case "onderzoek" -> onderzoek(p, level, e, k.pos());
            case "praat", "stad_onderzoek" -> nl.juiced.guhs.feature.guhscape.stad.GsStadNpcs.klik(p, k.actie(), e);   // (slice stad: townsguhs)
            case "riool_trap", "riool_pak", "riool_onderzoek" -> nl.juiced.guhs.feature.guhscape.riool.KaasActie.klik(p, k.actie(), e);   // (riool: cheese)
            default -> {
            }
        }
    }

    private static void onderzoek(ServerPlayer p, ServerLevel level, Entity e, BlockPos pos) {
        if (e instanceof nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity m) {
            GsBericht.stuur(p, m.gsBrein().soort.onderzoek());   // (gevecht: every monster's own examine text)
        } else if (e instanceof nl.juiced.guhs.feature.guhscape.gevecht.GsVechter v) {   // (other fighters, e.g. bosses: by their name key)
            GsBericht.stuur(p, "gui.guhs.guhscape.onderzoek." + v.gsStats().naamSleutel().replace("entity.guhs.", ""));
        } else if (e instanceof ItemEntity it) {
            GsBericht.stuur(p, "gui.guhs.guhscape.onderzoek.item." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it.getItem().getItem()).getPath());
        } else {
            GsBoom b = GsBomen.bij(level, pos);
            if (b != null) {
                GsBericht.stuur(p, b.staat() ? "gui.guhs.guhscape.onderzoek." + b.soort.id : "gui.guhs.guhscape.onderzoek.stronk");
            } else if (GsTestgebied.isLoket(level, pos)) {
                GsBericht.stuur(p, "gui.guhs.guhscape.onderzoek.loket");
            }
        }
    }
}
