package nl.juiced.guhs.feature.guhscape.wereldbeeld.client;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.client.ui.GsWereldbeeldUi;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;

/**
 * Guhscape golf 3 (wereldbeeld): the <b>requirements</b> the mouse tooltip shows ("Vereist: 15 Houthakken", red when you do not
 * have it, green when you do) and the <b>combat level</b> of monsters (name + level in a colour by the level difference).
 * Client-side, so any slice can sign up its blocks and creatures in its client init:
 * <pre>
 * GsVereisten.blok(Blocks.OAK_LOG, GsSkill.HOUTHAKKEN, 1, "gui.guhs.guhscape.actie.hakken");
 * GsVereisten.blok("guhs:gs_koperader", GsSkill.MIJNBOUW, 1, "gui.guhs.guhscape.actie.hakken");   // by id (another slice's block)
 * GsVereisten.blok(st -&gt; st.is(MIJN_TAG), GsSkill.MIJNBOUW, 15, "gui.guhs.guhscape.berg.actie.mijnen");
 * GsVereisten.entity("guhs:gs_visplek", GsSkill.VISSEN, 5, "gui.guhs.guhscape.bos.actie.aas");
 * GsVereisten.monster(e -&gt; e instanceof GsVechter, e -&gt; ((GsVechter) e).gsStats().gevechtsLevel());
 * </pre>
 * The {@code actie} is the translation key of the menu action the requirement belongs to: the tooltip only shows it when the
 * default action under the mouse (the top menu line) is that action, so a fishing spot can have "Net" lv 1 and "Aas" lv 5;
 * {@code null} = whatever the action is (not for "Lopen hier"). A level of 1 or less is not shown (nothing to say).
 */
public final class GsVereisten {
    /** One requirement: a skill level for an action. */
    public record Eis(GsSkill skill, int level, @Nullable String actie) {
        /** Does the player have the level (the interface's levels, boosts not counted)? */
        public boolean heeft() {
            return GsWereldbeeldUi.level(skill) >= level;
        }

        public boolean past(@Nullable String actieSleutel) {
            return actie == null ? !"gui.guhs.guhscape.actie.lopen".equals(actieSleutel) : actie.equals(actieSleutel);
        }
    }

    private record BlokEis(Predicate<BlockState> wie, Eis eis) {
    }

    private record EntityEis(Predicate<Entity> wie, Eis eis) {
    }

    private record Monster(Predicate<Entity> wie, ToIntFunction<Entity> level) {
    }

    private static final List<BlokEis> BLOKKEN = new CopyOnWriteArrayList<>();
    private static final List<EntityEis> ENTITIES = new CopyOnWriteArrayList<>();
    private static final List<Monster> MONSTERS = new CopyOnWriteArrayList<>();

    private GsVereisten() {
    }

    // ---- signing up --------------------------------------------------------------------------------------------------------

    public static void blok(Block b, GsSkill skill, int level, @Nullable String actie) {
        blok(st -> st.is(b), skill, level, actie);
    }

    /** By block id ("guhs:gs_koperader"), looked up when asked: for blocks of another slice. */
    public static void blok(String blokId, GsSkill skill, int level, @Nullable String actie) {
        Identifier id = Identifier.parse(blokId);
        blok(st -> id.equals(BuiltInRegistries.BLOCK.getKey(st.getBlock())), skill, level, actie);
    }

    public static void blok(Predicate<BlockState> wie, GsSkill skill, int level, @Nullable String actie) {
        BLOKKEN.add(new BlokEis(wie, new Eis(skill, level, actie)));
    }

    public static void entity(EntityType<?> type, GsSkill skill, int level, @Nullable String actie) {
        entity(e -> e.getType() == type, skill, level, actie);
    }

    /** By entity type id ("guhs:gs_visplek"): for creatures of another slice. */
    public static void entity(String typeId, GsSkill skill, int level, @Nullable String actie) {
        Identifier id = Identifier.parse(typeId);
        entity(e -> id.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())), skill, level, actie);
    }

    public static void entity(Predicate<Entity> wie, GsSkill skill, int level, @Nullable String actie) {
        ENTITIES.add(new EntityEis(wie, new Eis(skill, level, actie)));
    }

    /** A requirement that depends on WHERE the block is (a stall, a patch, an obstacle), or on its state (a full rock). */
    @FunctionalInterface
    public interface PlekBron {
        @Nullable
        Eis eis(BlockPos pos, BlockState st);
    }

    private static final List<PlekBron> PLEKKEN = new CopyOnWriteArrayList<>();

    public static void plek(PlekBron bron) {
        PLEKKEN.add(bron);
    }

    /** A kind of monster and how to read its combat level (on the client entity). */
    public static void monster(Predicate<Entity> wie, ToIntFunction<Entity> gevechtsLevel) {
        MONSTERS.add(new Monster(wie, gevechtsLevel));
    }

    // ---- asking ------------------------------------------------------------------------------------------------------------

    /** Every requirement of this block. */
    public static List<Eis> voor(BlockState st) {
        List<Eis> uit = new ArrayList<>();
        for (BlokEis b : BLOKKEN) {
            if (b.wie().test(st)) {
                uit.add(b.eis());
            }
        }
        return uit;
    }

    /** Every requirement of this creature. */
    public static List<Eis> voor(Entity e) {
        List<Eis> uit = new ArrayList<>();
        for (EntityEis b : ENTITIES) {
            if (b.wie().test(e)) {
                uit.add(b.eis());
            }
        }
        return uit;
    }

    /** The requirement for this action on this block (the highest level if more match), or null. */
    @Nullable
    public static Eis voor(BlockState st, @Nullable String actie) {
        return hoogste(voor(st), actie);
    }

    /** Like {@link #voor(BlockState, String)}, plus the place-bound requirements ({@link #plek}). */
    @Nullable
    public static Eis voor(BlockPos pos, BlockState st, @Nullable String actie) {
        List<Eis> l = voor(st);
        for (PlekBron b : PLEKKEN) {
            Eis e = b.eis(pos, st);
            if (e != null) {
                l.add(e);
            }
        }
        return hoogste(l, actie);
    }

    @Nullable
    public static Eis voor(Entity e, @Nullable String actie) {
        return hoogste(voor(e), actie);
    }

    @Nullable
    private static Eis hoogste(List<Eis> l, @Nullable String actie) {
        Eis beste = null;
        for (Eis e : l) {
            if (e.past(actie) && (beste == null || e.level() > beste.level())) {
                beste = e;
            }
        }
        return beste;
    }

    /** The combat level of a monster, or empty (not a monster). */
    public static OptionalInt monsterLevel(Entity e) {
        for (Monster m : MONSTERS) {
            if (m.wie().test(e)) {
                return OptionalInt.of(m.level().applyAsInt(e));
            }
        }
        return OptionalInt.empty();
    }
}
