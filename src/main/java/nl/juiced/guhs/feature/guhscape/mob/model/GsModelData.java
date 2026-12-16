package nl.juiced.guhs.feature.guhscape.mob.model;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.minecraft.world.entity.EntityDimensions;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsMonsterStats;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;

/**
 * Guhscape golf 4: the data of every non-boss model of the models session ({@code data/guhs/guhscape/gevechtsdata.json} and
 * {@code verborgen_botten.json}, copied unchanged by {@code tools/features/guhscape_monsters.py}), read once from the mod's own
 * resources on both sides. A new genre monster costs only data: its geo / animation / textures under {@code guhscape/} and an entry
 * in the json.
 * <ul>
 *   <li>{@link Model}: one model folder (size in tiles, hitbox from the geo's cubes, its animation names, bones hidden by default).</li>
 *   <li>{@link Variant}: the base or one variant (the variant's fields override the base's): look (texture, scale, hidden bones),
 *   name, examine text, and its {@link GsMonsterSoort} for the monster framework (stats, attacks with anim / raakTick / reach /
 *   projectile, aggression, leash, loot).</li>
 *   <li>Spawn ids: the base is {@code <model>}; a variant whose key is its own name keeps that key ({@code reuzenspin}, {@code rat});
 *   the others are {@code <model>_<variant>} ({@code koe_kalf}); mika_schurk's outfits are always {@code mika_schurk_<outfit>}.
 *   Every variant also answers to {@code <model>_<variant>}.</li>
 * </ul>
 */
public final class GsModelData {
    private static final Logger LOG = LogUtils.getLogger();
    public static final String DATA = "/data/guhs/guhscape/gevechtsdata.json";
    public static final String BOTTEN = "/data/guhs/guhscape/verborgen_botten.json";

    /** The bosses and their helpers (not this agent's: baas/, baas2/, riool/, ritme/). */
    public static final Set<String> BAZEN = Set.of("rattenkoning", "hatsjoerak", "ritme_mika", "takkenkroon", "mosmoeke", "spierbal",
            "baron_bloedworst", "reuzenmol", "zeevads", "reuzendutkrab", "snotje", "ritmesifon", "kaasbrok", "stekje");
    /** Models whose base is no monster of its own: the Rattenkoning's swarm rat (only its variants), mika_schurk (needs an outfit). */
    public static final Set<String> GEEN_BASIS = Set.of("rattenzwerm_ratje", "mika_schurk");
    /**
     * Peaceful animals (the user, 2026-12-16, as in the genre): attackable, XP and loot from the data, but never aggressive. They
     * only hit back when their data has an attack; without one they do nothing. Koe and kip were never on this list.
     */
    public static final Set<String> VREDIG = Set.of("eend", "meeuw", "ram", "kikker", "aap");
    /** These models already had an entity type of golf 3 with the same name ({@code guhs:gs_kip}, {@code guhs:gs_wolf}): reused. */
    public static final Set<String> EIGEN_TYPE = Set.of("kip", "wolf");

    /** One model folder. */
    public static final class Model {
        public final String id;
        public final int grootte;
        /** Hitbox from the geo's cubes (blocks; scaled by a variant's schaal); {@code lengte}: its z extent (the zoo's spacing). */
        public final float breedte, hoogte, lengte;
        /** Its animation names (from the animation file). */
        public final Set<String> anims;
        public final Set<String> standaardVerborgen;
        @Nullable
        Variant basis;
        final Map<String, Variant> varianten = new LinkedHashMap<>();

        Model(String id, int grootte, float breedte, float hoogte, float lengte, Set<String> anims, Set<String> standaardVerborgen) {
            this.id = id;
            this.grootte = grootte;
            this.breedte = breedte;
            this.hoogte = hoogte;
            this.lengte = lengte;
            this.anims = anims;
            this.standaardVerborgen = standaardVerborgen;
        }

        /** The base, or (mika_schurk, no base) its first variant. */
        public Variant standaard() {
            return basis != null && !GEEN_BASIS.contains(id) ? basis : varianten.values().iterator().next();
        }

        /** "" / "basis" = the base (its standaard), else a variant key; null when unknown. */
        @Nullable
        public Variant variant(String key) {
            if (key == null || key.isEmpty() || key.equals("basis")) {
                return standaard();
            }
            return varianten.get(key);
        }

        public Map<String, Variant> varianten() {
            return Collections.unmodifiableMap(varianten);
        }

        public EntityDimensions maat() {
            return EntityDimensions.scalable(breedte, hoogte).withEyeHeight(hoogte * 0.8f);
        }
    }

    /** The base or one variant of a model. */
    public static final class Variant {
        public final Model model;
        /** "" for the base, else the variant key. */
        public final String key;
        public final String spawnId;
        public final String naam, rol;
        /** The texture file name (in textures/entity/guhscape/). */
        public final String texture;
        public final float schaal;
        public final Set<String> verborgen;
        public final boolean vredig;
        /** Does it hit back when attacked (every non-peaceful one; a peaceful one only with an attack in its data)? */
        public final boolean vechtTerug;
        public final GsMonsterSoort soort;

        Variant(Model model, String key, String spawnId, String naam, String rol, String texture, float schaal, Set<String> verborgen,
                boolean vredig, boolean vechtTerug, GsMonsterSoort soort) {
            this.model = model;
            this.key = key;
            this.spawnId = spawnId;
            this.naam = naam;
            this.rol = rol;
            this.texture = texture;
            this.schaal = schaal;
            this.verborgen = verborgen;
            this.vredig = vredig;
            this.vechtTerug = vechtTerug;
            this.soort = soort;
        }

        /** The key to store on an entity ("basis" for the base). */
        public String opslagKey() {
            return key.isEmpty() ? "basis" : key;
        }

        public boolean heeftAnim(String anim) {
            return model.anims.contains(anim);
        }

        @Override
        public String toString() {
            return spawnId;
        }
    }

    private static volatile boolean geladen;
    private static final Map<String, Model> MODELLEN = new LinkedHashMap<>();
    /** Spawn id (and every synonym) -> variant. */
    private static final Map<String, Variant> IDS = new LinkedHashMap<>();
    /** The canonical spawn ids in the data's order. */
    private static final List<String> SPAWN_IDS = new ArrayList<>();
    private static final List<String> FOUTEN = new ArrayList<>();

    private GsModelData() {
    }

    // ---- the API ----------------------------------------------------------------------------------------------------------------

    public static Map<String, Model> modellen() {
        laad();
        return Collections.unmodifiableMap(MODELLEN);
    }

    @Nullable
    public static Model model(String id) {
        laad();
        return MODELLEN.get(id);
    }

    /** A spawn id ({@code reuzenspin}, {@code koe_kalf}, {@code mika_schurk_heks}, ...) or a synonym; null when unknown. */
    @Nullable
    public static Variant spawn(String id) {
        laad();
        return IDS.get(id.toLowerCase(Locale.ROOT));
    }

    /** {@code model} + optional variant key ("" = the base). */
    @Nullable
    public static Variant variant(String model, String key) {
        Model m = model(model);
        return m == null ? null : m.variant(key);
    }

    /** Every canonical spawn id, in the data's order. */
    public static List<String> spawnIds() {
        laad();
        return Collections.unmodifiableList(SPAWN_IDS);
    }

    /** Every variant (one per canonical spawn id). */
    public static List<Variant> alle() {
        laad();
        List<Variant> l = new ArrayList<>();
        for (String s : SPAWN_IDS) {
            l.add(IDS.get(s));
        }
        return l;
    }

    /** The variant whose GsMonsterSoort this is (identity), or null (an old golf 3 kind). */
    @Nullable
    public static Variant vanSoort(GsMonsterSoort s) {
        laad();
        for (Variant v : IDS.values()) {
            if (v.soort == s) {
                return v;
            }
        }
        return null;
    }

    /** What went wrong while loading (empty = all fine; the game test checks it). */
    public static List<String> fouten() {
        laad();
        return Collections.unmodifiableList(FOUTEN);
    }

    // ---- loading ----------------------------------------------------------------------------------------------------------------

    static synchronized void laad() {
        if (geladen) {
            return;
        }
        try {
            JsonObject data = json(DATA);
            JsonObject botten = json(BOTTEN);
            if (data == null) {
                FOUTEN.add("geen " + DATA);
                return;
            }
            for (Map.Entry<String, JsonElement> e : data.entrySet()) {
                String m = e.getKey();
                if (m.startsWith("_") || BAZEN.contains(m)) {
                    continue;
                }
                try {
                    laadModel(m, e.getValue().getAsJsonObject(), botten != null && botten.has(m) ? botten.getAsJsonObject(m) : null);
                } catch (RuntimeException ex) {
                    FOUTEN.add(m + ": " + ex);
                    LOG.error("Guhscape: model {} could not be read", m, ex);
                }
            }
        } finally {
            geladen = true;
            if (!FOUTEN.isEmpty()) {
                LOG.warn("Guhscape: gevechtsdata problems: {}", FOUTEN);
            }
        }
    }

    private static void laadModel(String m, JsonObject basis, @Nullable JsonObject botten) {
        Set<String> standaard = new LinkedHashSet<>(strings(botten, "standaard_verborgen"));
        float[] maat = maat(m);
        int grootte = Math.max(1, int_(basis, "grootte", 1));
        Model model = new Model(m, grootte, Math.max(0.4f, Math.min(grootte * 0.95f, maat[0])), Math.max(0.4f, maat[1]), maat[2], anims(m), standaard);
        MODELLEN.put(m, model);
        if (!basis.get("stats").isJsonNull() || !GEEN_BASIS.contains(m)) {
            Variant b = maakVariant(model, "", m, basis, basis);
            model.basis = b;
            if (!GEEN_BASIS.contains(m)) {
                voegToe(b, List.of());
            }
        }
        JsonObject vars = basis.has("varianten") && basis.get("varianten").isJsonObject() ? basis.getAsJsonObject("varianten") : new JsonObject();
        for (Map.Entry<String, JsonElement> ve : vars.entrySet()) {
            String k = ve.getKey();
            JsonObject var = ve.getValue().getAsJsonObject();
            if ("baas".equals(str(var, "rol", ""))) {
                continue;   // (Roetsnoet, Prutsel: not in golf 4)
            }
            JsonObject samen = basis.deepCopy();
            for (Map.Entry<String, JsonElement> f : var.entrySet()) {
                samen.add(f.getKey(), f.getValue());
            }
            String lang = m + "_" + k;
            String sid = k.equals(slug(str(samen, "naam_nl", ""))) && !m.equals("mika_schurk") ? k : lang;
            Variant v = maakVariant(model, k, sid, samen, var);
            model.varianten.put(k, v);
            voegToe(v, sid.equals(lang) ? List.of() : List.of(lang));
        }
    }

    private static void voegToe(Variant v, List<String> synoniemen) {
        if (IDS.containsKey(v.spawnId)) {
            FOUTEN.add("dubbele spawn-id " + v.spawnId);
            return;
        }
        IDS.put(v.spawnId, v);
        SPAWN_IDS.add(v.spawnId);
        for (String s : synoniemen) {
            IDS.putIfAbsent(s, v);
        }
    }

    /** {@code e} = base + variant merged; {@code eigen} = only the variant's own fields (for hidden / shown bones). */
    private static Variant maakVariant(Model model, String key, String sid, JsonObject e, JsonObject eigen) {
        String m = model.id;
        Set<String> verborgen = new LinkedHashSet<>(model.standaardVerborgen);
        if (eigen != e || key.isEmpty()) {
            verborgen.addAll(strings(eigen, "verborgen"));
            for (String t : strings(eigen, "toon")) {
                verborgen.remove(t);
            }
        }
        String rol = str(e, "rol", "monster");
        boolean vredig = VREDIG.contains(m);
        String tex = str(e, "texture", m + ".png");
        if (key.isEmpty()) {
            tex = m + ".png";
        }
        float schaal = e.has("schaal") && !e.get("schaal").isJsonNull() ? e.get("schaal").getAsFloat() : 1f;
        if (key.isEmpty()) {
            schaal = 1f;
        }
        JsonObject st = e.get("stats").getAsJsonObject();
        String naamSleutel = "entity.guhs.gs_" + sid;
        GsMonsterStats stats = new GsMonsterStats(naamSleutel, int_(st, "gevechtsLevel", 1), int_(st, "maxHp", 1), int_(st, "aanval", 1),
                int_(st, "kracht", 1), int_(st, "verdediging", 1), int_(st, "boog", 1), int_(st, "magie", 1), int_(st, "verdSteek", 0),
                int_(st, "verdHak", 0), int_(st, "verdPlet", 0), int_(st, "verdBoog", 0), int_(st, "verdMagie", 0));
        int snelheid = Math.max(1, int_(e, "aanvalsSnelheid", 4));
        List<GsMonsterSoort.Aanval> aanvallen = new ArrayList<>();
        for (JsonElement ae : e.getAsJsonArray("aanvallen")) {
            JsonObject a = ae.getAsJsonObject();
            String anim = str(a, "anim", "aanval_melee");
            if (!model.anims.contains(anim)) {
                FOUTEN.add(sid + ": animatie " + anim + " bestaat niet");
            }
            aanvallen.add(new GsMonsterSoort.Aanval(type(str(a, "type", "melee_plet")), int_(a, "maxHit", 1), snelheid, Math.max(1, int_(a, "bereik", 1)),
                    anim, Math.max(0, int_(a, "raakTick", 1)), a.has("projectiel") && a.get("projectiel").getAsBoolean()));
        }
        boolean vechtTerug = !vredig || !aanvallen.isEmpty();
        if (aanvallen.isEmpty()) {
            if (!vredig) {
                FOUTEN.add(sid + ": geen aanvallen");
            }
            aanvallen.add(new GsMonsterSoort.Aanval(GsAanvalType.PLET, 1, snelheid, 1, "aanval_melee", 1, false));
        }
        boolean agressief = !vredig && e.has("agressief") && e.get("agressief").getAsBoolean();
        int leash = Math.max(4, int_(e, "leash", 8));
        int cb = stats.gevechtsLevel();
        List<GsMonsterSoort.Loot> loot = new ArrayList<>();
        if (e.has("loot") && e.get("loot").isJsonArray()) {
            for (JsonElement le : e.getAsJsonArray("loot")) {
                GsMonsterSoort.Loot l = GsModelLoot.loot(str(le.getAsJsonObject(), "item_omschrijving", ""), str(le.getAsJsonObject(), "kans", "altijd"));
                if (l != null) {
                    loot.add(l);
                }
            }
        }
        GsMonsterSoort soort = new GsMonsterSoort("gs_" + sid, stats, List.copyOf(aanvallen), agressief, false,
                Math.min(8, Math.max(3, leash / 2)), model.grootte > 2 ? 2 : 3, leash, Math.min(100, 25 + cb / 2), List.copyOf(loot),
                "gui.guhs.guhscape.monster.onderzoek." + sid);
        return new Variant(model, key, sid, str(e, "naam_nl", m), rol, tex, schaal, Collections.unmodifiableSet(verborgen), vredig, vechtTerug, soort);
    }

    static GsAanvalType type(String t) {
        return switch (t) {
            case "melee_steek" -> GsAanvalType.STEEK;
            case "melee_hak" -> GsAanvalType.HAK;
            case "magie" -> GsAanvalType.MAGIE;
            case "boog", "afstand" -> GsAanvalType.BOOG;
            case "onweerbaar" -> GsAanvalType.ONWEERBAAR;
            default -> GsAanvalType.PLET;
        };
    }

    /** Width (x extent, blocks), height and length (z extent) of the geo's cubes. */
    private static float[] maat(String m) {
        JsonObject g = json("/assets/guhs/geckolib/models/entity/guhscape/" + m + ".geo.json");
        if (g == null) {
            FOUTEN.add(m + ": geen geo.json");
            return new float[] {0.8f, 1f, 1f};
        }
        float x0 = 0, x1 = 0, y1 = 0, z0 = 0, z1 = 0;
        for (JsonElement geo : g.getAsJsonArray("minecraft:geometry")) {
            for (JsonElement be : geo.getAsJsonObject().getAsJsonArray("bones")) {
                JsonObject b = be.getAsJsonObject();
                if (!b.has("cubes")) {
                    continue;
                }
                for (JsonElement ce : b.getAsJsonArray("cubes")) {
                    JsonArray o = ce.getAsJsonObject().getAsJsonArray("origin"), s = ce.getAsJsonObject().getAsJsonArray("size");
                    x0 = Math.min(x0, o.get(0).getAsFloat());
                    x1 = Math.max(x1, o.get(0).getAsFloat() + s.get(0).getAsFloat());
                    y1 = Math.max(y1, o.get(1).getAsFloat() + s.get(1).getAsFloat());
                    z0 = Math.min(z0, o.get(2).getAsFloat());
                    z1 = Math.max(z1, o.get(2).getAsFloat() + s.get(2).getAsFloat());
                }
            }
        }
        return new float[] {(x1 - x0) / 16f, y1 / 16f, (z1 - z0) / 16f};
    }

    private static Set<String> anims(String m) {
        JsonObject a = json("/assets/guhs/geckolib/animations/entity/guhscape/" + m + ".animation.json");
        if (a == null || !a.has("animations")) {
            FOUTEN.add(m + ": geen animation.json");
            return Set.of();
        }
        return Collections.unmodifiableSet(new LinkedHashSet<>(a.getAsJsonObject("animations").keySet()));
    }

    @Nullable
    private static JsonObject json(String pad) {
        try (InputStream in = GsModelData.class.getResourceAsStream(pad)) {
            if (in == null) {
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception ex) {
            FOUTEN.add(pad + ": " + ex);
            return null;
        }
    }

    static String slug(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    private static String str(@Nullable JsonObject o, String k, String standaard) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : standaard;
    }

    private static int int_(@Nullable JsonObject o, String k, int standaard) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : standaard;
    }

    private static List<String> strings(@Nullable JsonObject o, String k) {
        List<String> l = new ArrayList<>();
        if (o != null && o.has(k) && o.get(k).isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray(k)) {
                l.add(e.getAsString());
            }
        }
        return l;
    }
}
