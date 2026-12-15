package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGebeden;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;

/**
 * The practice kit of the ritme arena (user decision, golf 3 round 2): inside the arena everybody fights with the same set, about
 * 70 in all combat skills and Gebed, steel melee armour with a longsword, a willow shortbow with steel arrows, a staff with runes,
 * salmon and potions. On the way in, your own skills (all XP), inventory and equipment, prayer points, boosts, style and autocast
 * are kept in a saved attachment ({@code guhs:gs_ritme_oefen}); on the way out (leaving, the fight over, leaving Guhscape, logging
 * out) they come back exactly. XP earned in the arena goes into the practice levels and is thrown away with them: no XP.
 * <p>
 * Crash and logout safe: the backup is saved with the player. Logging in with a backup and no running fight puts your own things back
 * ({@link RitmeArena#naLogin}).
 */
public final class RitmeOefenset {
    public static final int LEVEL = 70;
    static final GsSkill[] SKILLS = {GsSkill.AANVALLEN, GsSkill.KRACHT, GsSkill.VERDEDIGING, GsSkill.LEVENSPUNTEN, GsSkill.BOOGSCHIETEN,
            GsSkill.MAGIE, GsSkill.GEBED};

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Guhs.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Bewaard>> BEWAARD = ATTACHMENTS.register("gs_ritme_oefen",
            () -> AttachmentType.serializable(Bewaard::new).copyOnDeath().build());

    private RitmeOefenset() {
    }

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    // ---- the saved own things ---------------------------------------------------------------------------------------------------

    /** The player's own things while the practice kit is on ({@code actief}). */
    public static final class Bewaard implements ValueIOSerializable {
        private static final Codec<List<ItemStack>> STAPELS = ItemStack.OPTIONAL_CODEC.listOf();
        public boolean actief;
        CompoundTag skills = new CompoundTag();
        final List<ItemStack> inventaris = new ArrayList<>();
        final List<ItemStack> uitrusting = new ArrayList<>();
        int gebed = -1, spec = 1000, stijl;
        int[] boost = new int[0];
        String autocast = "";

        @Override
        public void serialize(ValueOutput out) {
            out.putBoolean("actief", actief);
            if (!actief) {
                return;
            }
            out.store("skills", CompoundTag.CODEC, skills);
            schrijf(out, "inv", inventaris);
            schrijf(out, "uit", uitrusting);
            out.putInt("gebed", gebed);
            out.putInt("spec", spec);
            out.putInt("stijl", stijl);
            out.putIntArray("boost", boost.clone());
            out.putString("autocast", autocast);
        }

        @Override
        public void deserialize(ValueInput in) {
            actief = in.getBooleanOr("actief", false);
            inventaris.clear();
            uitrusting.clear();
            if (!actief) {
                return;
            }
            skills = in.read("skills", CompoundTag.CODEC).orElse(new CompoundTag());
            inventaris.addAll(lees(in, "inv"));
            uitrusting.addAll(lees(in, "uit"));
            gebed = in.getIntOr("gebed", -1);
            spec = in.getIntOr("spec", 1000);
            stijl = in.getIntOr("stijl", 0);
            boost = in.getIntArray("boost").orElse(new int[0]);
            autocast = in.getStringOr("autocast", "");
        }

        /** Stacks can hold more than an item's own maximum (runes, arrows): items with count 1, the counts apart. */
        private static void schrijf(ValueOutput out, String naam, List<ItemStack> l) {
            List<ItemStack> een = new ArrayList<>();
            int[] n = new int[l.size()];
            for (int i = 0; i < l.size(); i++) {
                ItemStack st = l.get(i);
                een.add(st.isEmpty() ? ItemStack.EMPTY : st.copyWithCount(1));
                n[i] = st.isEmpty() ? 0 : st.getCount();
            }
            out.store(naam, STAPELS, een);
            out.putIntArray(naam + "_n", n);
        }

        private static List<ItemStack> lees(ValueInput in, String naam) {
            List<ItemStack> l = new ArrayList<>(in.read(naam, STAPELS).orElse(List.of()));
            int[] n = in.getIntArray(naam + "_n").orElse(new int[0]);
            for (int i = 0; i < l.size(); i++) {
                if (!l.get(i).isEmpty() && i < n.length && n[i] > 0) {
                    l.set(i, l.get(i).copyWithCount(n[i]));
                }
            }
            return l;
        }
    }

    public static Bewaard van(ServerPlayer p) {
        return p.getData(BEWAARD);
    }

    public static boolean actief(ServerPlayer p) {
        return van(p).actief;
    }

    // ---- in and out -------------------------------------------------------------------------------------------------------------

    /** Into the arena: keep the own things (once; a restart or another level keeps the first backup), then hand out the kit. */
    static void aan(ServerPlayer p) {
        Bewaard b = van(p);
        if (!b.actief) {
            GsGevechtData d = GsGevechtData.van(p);
            b.skills = GsSpelerData.van(p).skillsTag().copy();
            b.inventaris.clear();
            for (ItemStack st : GsInventaris.vakken(p)) {
                b.inventaris.add(st.copy());
            }
            b.uitrusting.clear();
            for (ItemStack st : d.uitrusting) {
                b.uitrusting.add(st.copy());
            }
            b.gebed = d.gebedPunten;
            b.spec = d.spec;
            b.stijl = d.stijl;
            b.boost = d.boost.clone();
            b.autocast = d.autocast;
            b.actief = true;
            p.setData(BEWAARD, b);
        }
        vul(p);
    }

    /** The kit (again): practice levels, the set in the slots and the bag, full prayer and special attack, no boosts. */
    static void vul(ServerPlayer p) {
        if (!van(p).actief) {
            return;
        }
        for (GsSkill s : SKILLS) {
            GsSkills.zetXp(p, s, GsXp.xpVoor(LEVEL));
        }
        GsGevechtData d = GsGevechtData.van(p);
        GsGebeden.allesUit(p);
        d.invoer.clear();
        java.util.Arrays.fill(d.boost, 0);
        for (GsVak v : GsVak.values()) {
            d.zet(v, ItemStack.EMPTY);
        }
        d.zet(GsVak.WAPEN, st("gs_staal_langzwaard", 1));
        d.zet(GsVak.HOOFD, st("gs_staal_helm", 1));
        d.zet(GsVak.LIJF, st("gs_staal_borstplaat", 1));
        d.zet(GsVak.BENEN, st("gs_staal_beenplaten", 1));
        d.zet(GsVak.SCHILD, st("gs_staal_vierkant_schild", 1));
        d.zet(GsVak.HANDEN, st("gs_leren_handschoenen", 1));
        d.zet(GsVak.VOETEN, st("gs_leren_laarsjes", 1));
        d.zet(GsVak.MUNITIE, st("gs_staal_pijl", 300));
        d.zet(GsVak.CAPE, st("gs_pijlenpikker", 1));
        d.stijl = 0;
        d.autocast = "";
        d.spec = 1000;
        d.gebedPunten = GsGebeden.max(p);
        d.vuil = true;
        GsInventaris.leeg(p);
        int vak = 0;
        String[][] tas = {{"gs_wilgen_kortboog", "1"}, {"gs_zuchtstaf", "1"}, {"gs_staal_dolk", "1"}, {"gs_hart_rune", "200"},
                {"gs_vonk_rune", "1000"}, {"gs_nacht_rune", "200"}, {"gs_aanval_drankje_4", "1"}, {"gs_kracht_drankje_4", "1"},
                {"gs_verdediging_drankje_4", "1"}, {"gs_gebed_drankje_4", "1"}, {"gs_gebed_drankje_4", "1"}};
        for (String[] t : tas) {
            ItemStack s = st(t[0], Integer.parseInt(t[1]));
            if (!s.isEmpty()) {
                GsInventaris.zet(p, vak++, s);
            }
        }
        while (vak < GsInventaris.VAKKEN - 2) {   // (two free slots: room to swap weapons)
            ItemStack s = st("gs_zalm", 1);
            if (s.isEmpty()) {
                break;
            }
            GsInventaris.zet(p, vak++, s);
        }
    }

    /** Out of the arena: everything of your own back exactly; the backup is cleared. False: there was none. */
    public static boolean terug(ServerPlayer p) {
        Bewaard b = van(p);
        if (!b.actief) {
            return false;
        }
        GsSpelerData.van(p).skillsTag(b.skills.copy());
        GsSkills.sync(p);
        GsInventaris.leeg(p);
        for (int i = 0; i < b.inventaris.size() && i < GsInventaris.VAKKEN; i++) {
            GsInventaris.zet(p, i, b.inventaris.get(i));
        }
        GsGevechtData d = GsGevechtData.van(p);
        GsGebeden.allesUit(p);
        d.invoer.clear();
        for (int i = 0; i < d.uitrusting.size(); i++) {
            d.uitrusting.set(i, i < b.uitrusting.size() ? b.uitrusting.get(i).copy() : ItemStack.EMPTY);
        }
        d.gebedPunten = b.gebed;
        d.spec = b.spec;
        d.stijl = b.stijl;
        java.util.Arrays.fill(d.boost, 0);
        System.arraycopy(b.boost, 0, d.boost, 0, Math.min(b.boost.length, d.boost.length));
        d.autocast = b.autocast;
        d.vuil = true;
        Bewaard leeg = new Bewaard();
        p.setData(BEWAARD, leeg);
        GsInventaris.sync(p);
        return true;
    }

    private static ItemStack st(String id, int n) {
        Item it = BuiltInRegistries.ITEM.getOptional(Identifier.parse("guhs:" + id)).orElse(null);
        return it == null ? ItemStack.EMPTY : new ItemStack(it, n);
    }
}
