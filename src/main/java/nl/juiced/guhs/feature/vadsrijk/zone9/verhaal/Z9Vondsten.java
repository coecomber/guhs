package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootBundel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabel;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Zeldzaamheid;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Stand;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.quest.GuhAdvancements;

/**
 * What you find in the book: the finds of quests (only while they run), the 32 lost strips (VERHAAL9 7), the three treasures, the two
 * letters that lie somewhere, the secret spots. All per player, a little glitter only you can see.
 */
public final class Z9Vondsten {
    /** The strip you only find after a nap at the foot of the bed (its number; the game: slice spelen). */
    static final int STROOK_DUTJE = 9;
    /** The secret spots (Verkenningsboek; Doornguhsje and the dog-ear come from their flags). */
    static final List<String> GEHEIMEN = List.of("z9_duim", "z9_letter_e", "z9_rug");

    private Z9Vondsten() {
    }

    static void zoekAlles(ServerPlayer p, ServerLevel sl) {
        for (Map.Entry<String, Map<String, BlockPos>> e : Z9VerhaalPlekken.VONDST.entrySet()) {
            String quest = Z9VerhaalPlekken.VONDST_QUEST.get(e.getKey());
            if (quest == null || !Questlog.actief(p, quest)) {
                continue;
            }
            if (e.getKey().equals("z9_appel") && Questlog.map(p, "z9_appel").size() >= e.getValue().size() && Z9Haken.wil(p, "guhs:vr_z9_npc_appel")) {
                Questlog.data(p).remove("z9_appel");   // (lost on the way: they grow back)
            }
            zoek(p, sl, e.getValue(), e.getKey(), kleur(e.getKey()));
        }
        strookjes(p, sl);
        zoek(p, sl, Z9VerhaalPlekken.SCHAT, Z9Haken.SCHATTEN, ParticleTypes.WAX_ON);
        for (Map.Entry<String, BlockPos> e : Z9VerhaalPlekken.BRIEF.entrySet()) {
            if (!Z9Verhaal.heeftBrief(p, e.getKey())) {
                glinster(p, sl, e.getValue(), new DustParticleOptions(0x8A8A9A, 1.2f), 10);
                if (!Praat.bezig(p) && NpcHaken.bij(p, e.getValue(), 2.2, Z9VerhaalPlekken.VIND_HOOGTE)) {
                    Z9Verhaal.brief(p, e.getKey());
                    return;
                }
            }
        }
        for (String id : GEHEIMEN) {
            if (!Questlog.map(p, Z9Haken.GEHEIM).getBooleanOr(id, false) && Z9Haken.bij(p, id, id.equals("z9_duim") ? 9 : 4)) {
                Questlog.map(p, Z9Haken.GEHEIM).putBoolean(id, true);
                Z9Verhaal.zeg(p, "geheim.tekst." + id, ChatFormatting.AQUA);
                GuhAdvancements.grant(p, "vr_" + id);
            }
        }
    }

    private static ParticleOptions kleur(String soort) {
        return switch (soort) {
            case "z9_klit" -> ParticleTypes.HAPPY_VILLAGER;
            case "z9_bouwkoek", "z9_kruimel" -> new DustParticleOptions(0xFFD84A, 1.3f);
            case "z9_pompoen" -> new DustParticleOptions(0xFF8A1E, 1.3f);
            case "z9_appel" -> new DustParticleOptions(0xE0322A, 1.3f);
            default -> new DustParticleOptions(0xFFFFFF, 1.2f);
        };
    }

    private static void glinster(ServerPlayer p, ServerLevel sl, BlockPos b, ParticleOptions soort, double straal) {
        double dx = p.getX() - (b.getX() + 0.5), dz = p.getZ() - (b.getZ() + 0.5);
        if (dx * dx + dz * dz < straal * straal && Math.abs(p.getY() - b.getY()) < 10) {
            sl.sendParticles(p, soort, false, false, b.getX() + 0.5, b.getY() + 0.8, b.getZ() + 0.5, 2, 0.25, 0.3, 0.25, 0.01);
        }
    }

    private static void zoek(ServerPlayer p, ServerLevel sl, Map<String, BlockPos> plekken, String soort, ParticleOptions glinster) {
        CompoundTag gevonden = Questlog.map(p, soort);
        for (Map.Entry<String, BlockPos> e : plekken.entrySet()) {
            if (gevonden.getBooleanOr(e.getKey(), false)) {
                continue;
            }
            glinster(p, sl, e.getValue(), glinster, 14);
            if (NpcHaken.bij(p, e.getValue(), Z9VerhaalPlekken.VIND_STRAAL, Z9VerhaalPlekken.VIND_HOOGTE)) {
                vind(p, sl, soort, e.getKey(), e.getValue());
            }
        }
    }

    public static void vind(ServerPlayer p, ServerLevel sl, String soort, String id, BlockPos b) {
        CompoundTag gevonden = Questlog.map(p, soort);
        if (gevonden.getBooleanOr(id, false)) {
            return;
        }
        gevonden.putBoolean(id, true);
        int n = gevonden.size();
        Vec3 c = Vec3.atCenterOf(b);
        String Z = Z9Verhaal.Z;
        if (soort.equals(Z9Haken.SCHATTEN)) {
            p.level().playSound(null, b, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.3f);
            RijkScenes.titel(p, Component.translatable(Z + "schat.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z + "schat." + id), 60, 0xFFD24A);
            BasisType bt = stukVoor(p);
            List<ItemStack> buit = bt == null ? List.of() : List.of(Rollen.stack(Rollen.rol(bt, Math.max(1, Spelers.level(p)),
                    id.equals("ezelsoor") ? Zeldzaamheid.EPISCH : Zeldzaamheid.ZELDZAAM, p.getRandom())));
            LootBundel.laatVallen(p, c.add(0, 0.8, 0), new LootTabel.Resultaat(buit, 26000), 2);
            GuhAdvancements.grant(p, "vr_z9_schat_" + id);
        } else {   // a find of a quest
            Z9Verhaal.deeltjes(p, sl, kleur(soort), c.add(0, 0.8, 0), 14, 0.4, 0.05);
            p.level().playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
            if (soort.equals("z9_appel")) {
                Questlog.geef(p, new ItemStack(Z9VerhaalRegistry.item("appel")));
            }
            Map<String, BlockPos> m = Z9VerhaalPlekken.VONDST.get(soort);
            p.sendSystemMessage(Component.translatable(Z + "vondst." + soort, n, m == null ? n : m.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
            String key = Z + "vondst." + soort + "." + id.substring(id.lastIndexOf('_') + 1);
            if (Language.getInstance().has(key)) {
                p.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        }
        Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:" + soort), 1);
        Questlog.kijkLive(p);
    }

    /** A random piece the player can use (ZonePools falls back to a lower zone by itself until zone 9 has its own). */
    @Nullable
    static BasisType stukVoor(ServerPlayer p) {
        for (int z = Z9Ids.ZONE; z >= 7; z--) {
            BasisType bt = ZonePools.stuk(z, Spelers.data(p).klasse, p.getRandom());
            if (bt != null) {
                return bt;
            }
        }
        return null;
    }

    // ---- the 32 lost strips ------------------------------------------------------------------------------------------------------------

    private static void strookjes(ServerPlayer p, ServerLevel sl) {
        for (Map.Entry<String, BlockPos> e : Z9VerhaalPlekken.STROOK.entrySet()) {
            int k = Integer.parseInt(e.getKey());
            if (!strookOpen(p, k) || Z9Stand.strook(p, k)) {
                continue;
            }
            BlockPos b = e.getValue();
            glinster(p, sl, b, new DustParticleOptions(0xFFD24A, 1f), 12);
            if (NpcHaken.bij(p, b, 12, 6) && p.getRandom().nextInt(12) == 0) {
                Z9Verhaal.geluid(p, SoundEvents.BOOK_PAGE_TURN, 0.4f, 1.5f);
            }
            if (NpcHaken.bij(p, b, 2.5, 3)) {
                vindStrook(p, k);
            }
        }
    }

    static boolean strookOpen(ServerPlayer p, int k) {
        return k != STROOK_DUTJE || !Z9Verhaal.heeft(Z9Ids.ACTIE_SPEL) || Z9Haken.spel(p).getBooleanOr("dutje:gespeeld", false);
    }

    /** @param k 1..32 (the number of its sentence, not the order of finding) */
    static void vindStrook(ServerPlayer p, int k) {
        if (Z9Stand.strook(p, k)) {
            return;
        }
        Z9Stand.zetStrook(p, k, true);
        Questlog.map(p, Z9Haken.STROOK).putBoolean("strook_" + k, true);
        Z9Verhaal.geluid(p, SoundEvents.BOOK_PAGE_TURN, 1f, 1.2f);
        String Z = Z9Verhaal.Z;
        p.sendSystemMessage(Component.translatable(Z + "strook.gevonden", Z9Stand.strookjes(p), Z9Ids.STROOKJES).withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.translatable(Z + "strook." + k).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        Questlog.tel(p, Quest.Doel.Type.GEHEIM, d -> d.doel().equals("teller:" + Z9Haken.STROOK), 1);
        alleStrookjes(p);
    }

    /** All 32: the Boekenwurmpje and the title (once; also the net in Z9Haken.langzaam, for when the pet's slice came later). */
    static void alleStrookjes(ServerPlayer p) {
        if (Z9Stand.strookjes(p) < Z9Ids.STROOKJES) {
            return;
        }
        if (Z9Haken.eenmalig(p, "strookjes_alle")) {
            Cosmetica.geefTitel(p, "vr_lezer_van_kleine_lettertjes");
            GuhAdvancements.grant(p, "vr_z9_strookjes_alle");
            RijkScenes.titel(p, Component.translatable(Z9Verhaal.Z + "strook.titel").withStyle(ChatFormatting.GOLD), Component.translatable(Z9Verhaal.Z + "strook.onder"), 80, 0xFFD24A);
            Z9Verhaal.zeg(p, "strook.alle", ChatFormatting.GOLD);
        }
        if (Z9Verhaal.heeft(Z9Ids.ACTIE_HUISDIER) && Z9Haken.eenmalig(p, "wurmpje")) {
            Z9Verhaal.doe(p, Z9Ids.ACTIE_HUISDIER + ":boekenwurmpje");
        }
    }

    /** Kantlijn reads what you have so far: one page per run, the gaps in between. */
    static void leesVoor(ServerPlayer p) {
        List<Praat.Regel> l = new ArrayList<>();
        String Z = Z9Verhaal.Z;
        boolean gat = false;
        int mist = 0;
        for (int k = 1; k <= Z9Ids.STROOKJES; k++) {
            if (Z9Stand.strook(p, k)) {
                l.add(new Praat.Regel(null, Z + "strook.naam", Z + "strook." + k));
                gat = false;
            } else {
                mist++;
                if (!gat) {
                    l.add(new Praat.Regel(null, Z + "strook.naam", Z + "strook.gat"));
                }
                gat = true;
            }
        }
        l.add(new Praat.Regel(null, "vadsrijk.npc.naam.z9_kantlijn", mist == 0 ? Z + "strook.mist.geen" : Z + "strook.mist", mist));
        Praat.scene(p, Z9Verhaal.SLEUTEL, l);
    }
}
