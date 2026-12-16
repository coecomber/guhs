package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQT.T;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;

/**
 * One reward of a quest (shown on the "Quest voltooid!" scroll and in the journal): base XP in a skill (x RATE, as all XP), items
 * by id (looked up at runtime, so items of other slices work), guhlden, or just a line ("Je mag de oven gebruiken.").
 */
public sealed interface GsQuestBeloning {
    /** The coin item: the Guhlden ({@code guhs:gs_guhlden}, registered by skills-dorp's DorpItems). */
    String MUNT = nl.juiced.guhs.feature.guhscape.skill.dorp.DorpItems.MUNTEN;

    void geef(ServerPlayer p);

    Component tekst();

    static GsQuestBeloning xp(GsSkill s, double basis) {
        return new Xp(s, basis);
    }

    static GsQuestBeloning item(String id, int n) {
        return new Spul(id, n);
    }

    static GsQuestBeloning guhlden(int n) {
        return new Guhlden(n);
    }

    static GsQuestBeloning regel(Component c) {
        return new Regel(c);
    }

    /** The item of an id, or null. */
    static Item itemVan(String id) {
        Identifier rl = Identifier.tryParse(id);
        if (rl == null) {
            return null;
        }
        return BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
    }

    static Item munt() {
        return nl.juiced.guhs.feature.guhscape.skill.dorp.DorpItems.munten();
    }

    /** Into the 28 slots, or on the ground at the player's feet when they are full. */
    static void geefOfLeg(ServerPlayer p, ItemStack st) {
        if (st.isEmpty()) {
            return;
        }
        if (GsInventaris.stapelbaar(st) || st.getCount() == 1) {
            if (!GsInventaris.pastErin(p, st) || !GsInventaris.voegToe(p, st)) {
                GsInventaris.vallenHaak.accept(p, st.copy());
            }
            return;
        }
        for (int i = 0; i < st.getCount(); i++) {
            geefOfLeg(p, st.copyWithCount(1));
        }
    }

    record Xp(GsSkill skill, double basis) implements GsQuestBeloning {
        @Override
        public void geef(ServerPlayer p) {
            GsSkills.geefXp(p, skill, basis);
        }

        @Override
        public Component tekst() {
            return T("beloning.xp", "%s %s-XP", String.format(java.util.Locale.ROOT, "%,d", Math.round(basis * GsXp.RATE)).replace(',', '.'), skill.naam());
        }
    }

    record Spul(String id, int n) implements GsQuestBeloning {
        @Override
        public void geef(ServerPlayer p) {
            Item it = itemVan(id);
            if (it != null) {
                geefOfLeg(p, new ItemStack(it, n));
            }
        }

        @Override
        public Component tekst() {
            Item it = itemVan(id);
            Component naam = it == null ? Component.literal(id) : new ItemStack(it).getHoverName();
            return n > 1 ? T("beloning.items", "%sx %s", n, naam) : naam;
        }
    }

    record Guhlden(int n) implements GsQuestBeloning {
        @Override
        public void geef(ServerPlayer p) {
            geefOfLeg(p, new ItemStack(munt(), n));
        }

        @Override
        public Component tekst() {
            return T("beloning.guhlden", "%s guhlden", n);
        }
    }

    record Regel(Component tekst) implements GsQuestBeloning {
        @Override
        public void geef(ServerPlayer p) {
        }
    }
}
