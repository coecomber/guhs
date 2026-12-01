package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Eten;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;

/**
 * Plonsje, the shy creature of the lake (piep-wezens). One at a time: it hides under water, comes up at a random deep spot round
 * {@code pp_plonsjesrots}, and looks about. A player who runs (or rides) close by makes it dive; a player who stands still for a while,
 * or holds something tasty, gets a visit: it swims up to the shore, can be petted and eats from your hand
 * ({@code meld pp:plonsje_gevoerd}; the pet itself is {@code pp:geaaid_plonsje}). Sitting on the rock is calm enough.
 */
final class PpPlonsje {
    static final int ONDER = 0, OP = 1, BOVEN = 2, NADER = 3, DUIK = 4;
    /** How close it comes to a player. */
    static final double DICHT = 2.3;

    private PpPlonsje() {
    }

    static void begin(PpBewoners.Groep g) {
        for (PpBewoners.Lid l : g.leden) {
            l.toestand = ONDER;
            l.t = 60;
            l.d.anim("onder");
            l.d.setPos(l.pos.x, g.waterY, l.pos.z);
        }
    }

    /** Dives now (startled, or bored). */
    static void duik(PpBewoners.Groep g, PpBewoners.Lid l) {
        if (l.toestand == ONDER || l.toestand == DUIK) {
            return;
        }
        l.toestand = DUIK;
        l.t = 22;
        l.d.eenmalig("duik", 24, "onder");
        g.level.sendParticles(ParticleTypes.SPLASH, l.pos.x, g.waterY + 0.1, l.pos.z, 24, 0.5, 0.1, 0.5, 0.1);
        g.level.playSound(null, BlockPos.containing(l.pos), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.5f, 1.2f);
    }

    static void geaaid(PpBewoners.Lid l) {
        l.t = Math.max(l.t, 300);   // (stays a while longer)
    }

    static boolean lekkers(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        Consumable c = s.get(DataComponents.CONSUMABLE);
        return !id.contains("parelkoi") && (s.has(DataComponents.FOOD) || id.equals("kaas_knabbels") || id.equals("kelp") || id.equals("seagrass")
                || id.endsWith("piepkaasje") || id.endsWith("piepkers") || id.endsWith("paradijshoning")
                || s.getItem() instanceof Eten.EtenItem || c != null && c.animation() == ItemUseAnimation.EAT);   // (1.11.6: everything players cook)
    }

    /** How often it says what it likes (ticks). */
    private static final int LUST_PAUZE = 50;
    static final int LUST_REGELS = 3;
    private static final Map<UUID, Long> GEZEGD = new ConcurrentHashMap<>();

    /** Is feeding Plonsje an open objective of one of this player's quests? */
    static boolean moetVoeren(ServerPlayer p) {
        for (Quest q : Questlog.actieve(p)) {
            for (int i = 0; i < q.doelen().size(); i++) {
                if (q.doelen().get(i).doel().equals("pp:plonsje_gevoerd") && !Questlog.doelKlaar(p, q, i)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Right-clicked with something it does not eat while you should feed it: a line with what it does like. True when it said so. */
    static boolean lustNiet(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        long nu = p.level().getGameTime();
        Long vorige = GEZEGD.get(p.getUUID());
        if (s.isEmpty() || lekkers(s) || !moetVoeren(p) || vorige != null && nu >= vorige && nu - vorige < LUST_PAUZE) {
            return false;
        }
        GEZEGD.put(p.getUUID(), nu);
        p.sendSystemMessage(Component.translatable("vadsrijk.pp_wezens.plonsje.bah." + (1 + p.getRandom().nextInt(LUST_REGELS)), s.getHoverName())
                .withStyle(ChatFormatting.AQUA));
        return true;
    }

    static void vergeet(ServerPlayer p) {
        GEZEGD.remove(p.getUUID());
    }

    /** Right-click with something tasty: one bite. */
    static boolean voer(ServerPlayer p, PpBewoners.Lid l) {
        ItemStack s = p.getMainHandItem();
        if (!lekkers(s) || l.d.bezig() || l.d.verstopt()) {
            return false;
        }
        s.consume(1, p);
        l.d.kijk(p.position());
        l.d.eenmalig("eet", 34, "idle");
        l.t = Math.max(l.t, 400);
        ServerLevel sl = p.level();
        sl.playSound(null, l.d.blockPosition(), SoundEvents.DOLPHIN_EAT, SoundSource.NEUTRAL, 0.7f, 1.4f);
        sl.sendParticles(ParticleTypes.HEART, l.d.getX(), l.d.getY() + 1.9, l.d.getZ(), 4, 0.3, 0.2, 0.3, 0.01);
        p.sendOverlayMessage(Component.translatable("vadsrijk.pp_wezens.plonsje.lust").withStyle(ChatFormatting.AQUA));
        NpcApi.meld(p, "pp", "plonsje_gevoerd");
        return true;
    }

    /** A deep spot to surface at: not right next to a player, not too far from one either. */
    @Nullable
    private static Vec3 plek(ServerLevel sl, PpBewoners.Groep g, RandomSource r) {
        for (int i = 0; i < 12; i++) {
            Vec3 v = PpBewoners.waterDoel(sl, g, r, g.straal, 3);
            if (v == null) {
                v = PpBewoners.waterDoel(sl, g, r, g.straal, 2);
            }
            if (v == null) {
                return null;
            }
            ServerPlayer p = PpBewoners.dichtbij(sl, v, 64);
            double d = p == null ? 30 : Math.sqrt(p.distanceToSqr(v));
            if (d > 8 && d < 44) {
                return v;
            }
        }
        return null;
    }

    static void tik(ServerLevel sl, PpBewoners.Groep g, RandomSource r) {
        PpBewoners.Lid l = g.leden.get(0);
        ServerPlayer p = PpBewoners.dichtbij(sl, l.pos, 26);
        double afstand = p == null ? 99 : Math.sqrt(p.distanceToSqr(l.pos));
        double v = p == null ? 0 : PpBewoners.snelheid(p);
        boolean lekker = p != null && lekkers(p.getMainHandItem());
        switch (l.toestand) {
            case ONDER -> {
                l.d.anim("onder");
                if (l.t % 30 == 7) {
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, l.pos.x, g.waterY + 0.1, l.pos.z, 3, 0.3, 0.02, 0.3, 0.01);
                }
                if (--l.t <= 0) {
                    Vec3 n = plek(sl, g, r);
                    if (n == null) {
                        l.t = 60;
                        return;
                    }
                    l.pos = n;
                    l.d.setPos(n.x, g.waterY, n.z);
                    l.toestand = OP;
                    l.t = 30;
                    l.d.eenmalig("op", 28, "idle");
                    sl.sendParticles(ParticleTypes.SPLASH, n.x, g.waterY + 0.1, n.z, 20, 0.5, 0.1, 0.5, 0.1);
                    sl.playSound(null, BlockPos.containing(n), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.35f, 1.4f);
                }
            }
            case OP -> {
                if (--l.t <= 0) {
                    l.toestand = BOVEN;
                    l.t = 500 + r.nextInt(400);
                    l.doel = l.pos;
                    l.pauze = 40;
                }
            }
            case DUIK -> {
                if (--l.t <= 0) {
                    l.toestand = ONDER;
                    l.t = 160 + r.nextInt(240);
                    l.d.anim("onder");
                }
            }
            default -> {
                if (p != null && v > 0.24 && afstand < 9) {
                    duik(g, l);
                    p.sendOverlayMessage(Component.translatable("vadsrijk.pp_wezens.plonsje.duik").withStyle(ChatFormatting.AQUA));
                    return;
                }
                if (--l.t <= 0) {
                    duik(g, l);
                    return;
                }
                if (l.d.bezig()) {
                    return;
                }
                boolean komt = p != null && afstand < 24 && afstand > DICHT && (lekker && v < 0.13 || PpBewoners.kalm(p) > 100);
                if (komt) {
                    l.toestand = NADER;
                    l.doel = new Vec3(p.getX(), g.waterY, p.getZ());
                    if (PpBewoners.zwem(sl, g, l, lekker ? 0.07 : 0.045, 1, g.waterY)) {
                        l.toestand = BOVEN;   // (at the bank: it waits there, looking at you)
                        l.d.kijk(p.position());
                        l.d.anim("idle");
                    } else {
                        l.d.anim("zwem");
                        l.d.zet(l.pos);
                        l.t = Math.max(l.t, 200);
                        return;
                    }
                } else if (p != null && afstand < 8) {
                    l.toestand = BOVEN;
                    l.d.kijk(p.position());
                    l.d.anim(v > 0.1 ? "verlegen" : "idle");
                } else {   // paddling about by itself
                    l.toestand = BOVEN;
                    if (l.pauze > 0) {
                        l.pauze--;
                        l.d.anim("idle");
                    } else if (PpBewoners.zwem(sl, g, l, 0.03, 2, g.waterY)) {
                        Vec3 n = PpBewoners.waterDoel(sl, g, r, g.straal, 2);
                        l.doel = n == null || n.distanceToSqr(l.pos) > 18 * 18 ? l.pos.lerp(n == null ? g.thuis : n, 0.3) : n;
                        l.pauze = 60 + r.nextInt(120);
                    } else {
                        l.d.anim("zwem");
                        l.d.zet(l.pos);
                        return;
                    }
                }
                if (l.d.position().distanceToSqr(l.pos) > 1e-4) {
                    l.d.setPos(l.pos);
                }
            }
        }
    }
}
