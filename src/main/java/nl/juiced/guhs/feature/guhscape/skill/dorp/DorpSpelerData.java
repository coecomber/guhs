package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * skills-dorp per player (own attachment {@code guhs:gs_dorp}, kept on death): the farming patches and compost bins (by plek id),
 * the dev fast-forward of the growth clock, and whether the herb booklet was read (the stand-in for the Bosbes quest).
 */
public final class DorpSpelerData implements ValueIOSerializable {
    final Map<String, Landbouw.Vak> vakken = new LinkedHashMap<>();
    final Map<String, Landbouw.Bak> bakken = new LinkedHashMap<>();
    /** Dev: growth slots added to the clock ({@code /guhs guhscape dorp groei}). */
    public long extraSlots;
    public boolean kruidenboekje;

    public static DorpSpelerData van(Player p) {
        return p.getData(DorpFeature.DATA.get());
    }

    public Landbouw.Vak vak(String plek) {
        return vakken.computeIfAbsent(plek, k -> new Landbouw.Vak());
    }

    @Nullable
    Landbouw.Vak vakOfNull(String plek) {
        return vakken.get(plek);
    }

    public Landbouw.Bak bak(String plek) {
        return bakken.computeIfAbsent(plek, k -> new Landbouw.Bak());
    }

    @Override
    public void serialize(ValueOutput out) {
        CompoundTag v = new CompoundTag();
        for (Map.Entry<String, Landbouw.Vak> e : vakken.entrySet()) {
            Landbouw.Vak x = e.getValue();
            CompoundTag c = new CompoundTag();
            c.putString("g", x.gewas);
            c.putInt("o", x.onkruid);
            c.putInt("s", x.stap);
            c.putInt("l", x.levens);
            c.putInt("c", x.compost);
            c.putInt("w", x.waterStap);
            c.putInt("t", x.leegTeller);
            c.putBoolean("z", x.ziek);
            c.putBoolean("d", x.dood);
            c.putLong("slot", x.slot);
            v.put(e.getKey(), c);
        }
        out.store("vakken", CompoundTag.CODEC, v);
        CompoundTag b = new CompoundTag();
        for (Map.Entry<String, Landbouw.Bak> e : bakken.entrySet()) {
            Landbouw.Bak x = e.getValue();
            CompoundTag c = new CompoundTag();
            c.putInt("n", x.aantal);
            c.putInt("k", x.klaar);
            c.putBoolean("s", x.superC);
            c.putLong("dicht", x.dicht);
            b.put(e.getKey(), c);
        }
        out.store("bakken", CompoundTag.CODEC, b);
        out.putLong("extra", extraSlots);
        out.putBoolean("boekje", kruidenboekje);
    }

    @Override
    public void deserialize(ValueInput in) {
        vakken.clear();
        bakken.clear();
        CompoundTag v = in.read("vakken", CompoundTag.CODEC).orElse(new CompoundTag());
        for (String k : v.keySet()) {
            CompoundTag c = v.getCompoundOrEmpty(k);
            Landbouw.Vak x = new Landbouw.Vak();
            x.gewas = c.getStringOr("g", "");
            x.onkruid = c.getIntOr("o", Landbouw.MAX_ONKRUID);
            x.stap = c.getIntOr("s", 0);
            x.levens = c.getIntOr("l", 0);
            x.compost = c.getIntOr("c", 0);
            x.waterStap = c.getIntOr("w", -1);
            x.leegTeller = c.getIntOr("t", 0);
            x.ziek = c.getBooleanOr("z", false);
            x.dood = c.getBooleanOr("d", false);
            x.slot = c.getLongOr("slot", -1L);
            vakken.put(k, x);
        }
        CompoundTag b = in.read("bakken", CompoundTag.CODEC).orElse(new CompoundTag());
        for (String k : b.keySet()) {
            CompoundTag c = b.getCompoundOrEmpty(k);
            Landbouw.Bak x = new Landbouw.Bak();
            x.aantal = c.getIntOr("n", 0);
            x.klaar = c.getIntOr("k", 0);
            x.superC = c.getBooleanOr("s", true);
            x.dicht = c.getLongOr("dicht", -1L);
            bakken.put(k, x);
        }
        extraSlots = in.getLongOr("extra", 0L);
        kruidenboekje = in.getBooleanOr("boekje", false);
    }
}
