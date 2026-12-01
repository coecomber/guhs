package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/** What zone 9's little games keep for everyone: the record of the day per game, and what lies in the give-basket. */
public final class Z9SpelData extends SavedData {
    public static final SavedDataType<Z9SpelData> TYPE = GuhSavedData.tagType("vr_z9spelen", Z9SpelData::new, Z9SpelData::new, d -> d.tag.copy());
    /** The basket never holds more than this (the oldest goes). */
    public static final int MAND = 40;

    private final CompoundTag tag;

    public Z9SpelData() {
        this(new CompoundTag());
    }

    private Z9SpelData(CompoundTag t) {
        tag = t.copy();
    }

    public static Z9SpelData get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // ---- the record of the day -----------------------------------------------------------------------------------------------------------

    /** Higher = better. True: the best of today so far. */
    public boolean zet(String spel, long dag, String naam, int score) {
        if (score <= score(spel, dag)) {
            return false;
        }
        CompoundTag t = new CompoundTag();
        t.putLong("dag", dag);
        t.putString("naam", naam);
        t.putInt("score", score);
        tag.put("record_" + spel, t);
        setDirty();
        return true;
    }

    private CompoundTag record(String spel, long dag) {
        CompoundTag t = tag.getCompoundOrEmpty("record_" + spel);
        return t.getLongOr("dag", -1) == dag ? t : new CompoundTag();
    }

    public int score(String spel, long dag) {
        return record(spel, dag).getIntOr("score", 0);
    }

    public String naam(String spel, long dag) {
        return record(spel, dag).getStringOr("naam", "-");
    }

    // ---- the give-basket: "giver|item" -----------------------------------------------------------------------------------------------------

    public List<String> mand() {
        List<String> l = new ArrayList<>();
        for (String s : tag.getStringOr("mand", "").split(";")) {
            if (!s.isEmpty()) {
                l.add(s);
            }
        }
        return l;
    }

    private void mand(List<String> l) {
        while (l.size() > MAND) {
            l.remove(0);
        }
        tag.putString("mand", String.join(";", l));
        setDirty();
    }

    public void leg(String gever, String item) {
        List<String> l = mand();
        l.add(gever + "|" + item);
        mand(l);
    }

    /** Takes the oldest thing somebody else put in (its item id), or null. */
    @javax.annotation.Nullable
    public String pak(String ontvanger) {
        List<String> l = mand();
        for (int i = 0; i < l.size(); i++) {
            if (!l.get(i).startsWith(ontvanger + "|")) {
                String s = l.remove(i);
                mand(l);
                return s.substring(s.indexOf('|') + 1);
            }
        }
        return null;
    }

    public void wis() {
        for (String k : List.copyOf(tag.keySet())) {
            tag.remove(k);
        }
        setDirty();
    }
}
