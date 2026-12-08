package nl.juiced.guhs.feature.vadsrijk.vondst;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.nbt.CompoundTag;

/**
 * How quest targets look (1.11.6 "Vindbaar"), as data: {@code data/guhs/vadsrijk/vondsten/<file>.json} ({@link #BESTANDEN}), one entry
 * per objective ({@link nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel#doel()}, e.g. "teller:z7_posters", "z8:katrol"):
 * <pre>{"teller:z7_posters": {"item": "guhs:vr_z7_npc_poster", "stand": "muur", "kleur": "8A8AA0", "schaal": 1.0, "hoog": 0.0, "draai": 0,
 *   "vanzelf": false, "puzzel": false, "plek": {"posters_1": {"dx": 0.4, "hoog": 1.5, "draai": 90, "gebied": "gebied:x"}}}}</pre>
 * {@code item} "" = no object of our own (something is already there: only the mark and the tip). {@code stand}: "grond" (on the
 * floor of its column), "muur" (exactly at the spot, upright), "zweef" (exactly at the spot, turning), "water" (as zweef).
 * {@code vanzelf}: picked up by walking / diving to it, as before (no click). {@code puzzel}: the tracker shows the area first.
 * Texts: {@code vadsrijk.vondst.tip.<doel>} ("poster afscheuren") and {@code vadsrijk.vondst.plek.<doel>.<id>} (the place name),
 * with every ':' of the objective written as '.'.
 */
public record VondstLook(String item, String stand, int kleur, float schaal, float dx, float hoog, float dz, float draai, boolean vanzelf, boolean puzzel,
        Map<String, JsonObject> plek) {
    /** The data files; a zone adds its own. */
    public static final List<String> BESTANDEN = List.of("z1", "z2", "z3", "z4", "z5", "z6", "z7", "z8", "z9", "zone10", "zone11", "nl", "pp", "ambacht");
    private static final Map<String, VondstLook> ALLE = laad();

    private static Map<String, VondstLook> laad() {
        Map<String, VondstLook> m = new HashMap<>();
        for (String b : BESTANDEN) {
            try (InputStream in = VondstLook.class.getResourceAsStream("/data/guhs/vadsrijk/vondsten/" + b + ".json")) {
                if (in == null) {
                    continue;
                }
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String k : o.keySet()) {
                    m.put(k, van(o.getAsJsonObject(k)));
                }
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().error("vondsten: {}.json", b, e);
            }
        }
        return Map.copyOf(m);
    }

    private static VondstLook van(JsonObject o) {
        Map<String, JsonObject> plek = new HashMap<>();
        if (o.has("plek")) {
            JsonObject p = o.getAsJsonObject("plek");
            p.keySet().forEach(k -> plek.put(k, p.getAsJsonObject(k)));
        }
        return new VondstLook(o.has("item") ? o.get("item").getAsString() : "", o.has("stand") ? o.get("stand").getAsString() : "grond",
                Integer.parseInt(o.has("kleur") ? o.get("kleur").getAsString() : "FFF27A", 16), f(o, "schaal", 1f), f(o, "dx", 0f), f(o, "hoog", 0f),
                f(o, "dz", 0f), f(o, "draai", 0f), o.has("vanzelf") && o.get("vanzelf").getAsBoolean(), o.has("puzzel") && o.get("puzzel").getAsBoolean(),
                Map.copyOf(plek));
    }

    private static float f(JsonObject o, String k, float anders) {
        return o.has(k) ? o.get(k).getAsFloat() : anders;
    }

    /** The look of an objective (null: none, nothing is drawn). */
    @Nullable
    public static VondstLook van(String doel) {
        return ALLE.get(doel);
    }

    public static Map<String, VondstLook> alle() {
        return ALLE;
    }

    public boolean opGrond(String id) {
        JsonObject o = plek.get(id);
        return (o != null && o.has("stand") ? o.get("stand").getAsString() : stand).equals("grond");
    }

    /** Where the object is drawn, from its spot. */
    net.minecraft.world.phys.Vec3 verschuiving(String id) {
        JsonObject o = plek.getOrDefault(id, new JsonObject());
        return new net.minecraft.world.phys.Vec3(f(o, "dx", dx), f(o, "hoog", hoog), f(o, "dz", dz));
    }

    /** Puzzles: the area of this spot ("gebied:druipgrotten", a {@link nl.juiced.guhs.feature.vadsrijk.npc.QuestPlek}), "" = the objective's own. */
    public String gebied(String id) {
        JsonObject o = plek.get(id);
        return o != null && o.has("gebied") ? o.get("gebied").getAsString() : "";
    }

    /** Writes this look for one spot into a sync tag (the spot's own values win). */
    void schrijf(CompoundTag t, String id) {
        JsonObject o = plek.getOrDefault(id, new JsonObject());
        t.putString("item", o.has("item") ? o.get("item").getAsString() : item);
        t.putString("stand", o.has("stand") ? o.get("stand").getAsString() : stand);
        t.putInt("kleur", kleur);
        t.putFloat("schaal", f(o, "schaal", schaal));
        t.putFloat("dx", f(o, "dx", dx));
        t.putFloat("hoog", f(o, "hoog", hoog));
        t.putFloat("dz", f(o, "dz", dz));
        t.putFloat("draai", f(o, "draai", draai));
    }

    public static String tipKey(String doel) {
        return "vadsrijk.vondst.tip." + doel.replace(':', '.');
    }

    public static String plekKey(String doel, String id) {
        return "vadsrijk.vondst.plek." + doel.replace(':', '.') + "." + id;
    }
}
