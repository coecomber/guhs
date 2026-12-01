package nl.juiced.guhs.feature.vadsrijk.zone8.beweging.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.feature.vadsrijk.contra.client.Z8FilmDecor;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.RijkGuh;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8Films;
import nl.juiced.guhs.feature.verhaal.Cutscene;
import nl.juiced.guhs.feature.verhaal.client.CutsceneSpeler;

/**
 * Z8-BEWEGING: the actors of the films: entities that only exist in this client's level (the viewer on a knight's horse, Ridder Brie
 * on his, the audience, Streng, Bram, the gardener). They are placed every tick after the film's own time ({@link Z8Films#tijd}). Who is
 * not in the tree yet (the Ridderpaard of slice rijden, the general's model of slice raid, the npc's looks of slice verhaal) is played
 * by a stand-in (a horse, a plain guh). While a film plays, the real people round its anchor and the viewer are hidden.
 */
final class FilmSpeler {
    private static final Map<String, Entity> ACTEURS = new HashMap<>();
    private static final Set<Integer> IDS = new HashSet<>();
    @Nullable
    private static String film;
    @Nullable
    private static ClientLevel level;
    private static int volgendeId = -4_600_000;

    private FilmSpeler() {
    }

    static void init() {
        CutsceneSpeler.OOK_VERBORGEN.add(FilmSpeler::verborgen);
    }

    /** Hidden during one of our films: the viewer, and every real living thing within 70 blocks of its anchor. */
    private static boolean verborgen(Entity e) {
        if (film == null || IDS.contains(e.getId()) || !(e instanceof LivingEntity)) {
            return false;
        }
        return e instanceof LocalPlayer || e.distanceToSqr(Vec3.atCenterOf(CutsceneSpeler.anker())) < 70 * 70;
    }

    static boolean actief() {
        return film != null;
    }

    static void tik() {
        Minecraft mc = Minecraft.getInstance();
        Cutscene s = CutsceneSpeler.scene();
        String nu = s != null && s.id().startsWith(Z8Films.PRE) ? s.id() : null;
        if (nu == null || mc.level == null || mc.level != level || !nu.equals(film)) {
            stop();
            if (nu == null || mc.level == null || mc.player == null) {
                return;
            }
            film = nu;
            level = mc.level;
            begin(mc);
        }
        Vec3 a = Vec3.atLowerCornerOf(CutsceneSpeler.anker());
        try {
            switch (film) {
                case Z8Films.FINALE -> finale(a, CutsceneSpeler.tijd());
                case Z8Films.SCHUIFT -> schuift(a, CutsceneSpeler.tijd());
                default -> {
                }
            }
        } catch (RuntimeException ex) {
            com.mojang.logging.LogUtils.getLogger().warn("z8 film {}", film, ex);   // (a film never breaks the game tick)
            stop();
        }
    }

    private static void stop() {
        if (level != null) {
            for (Entity e : ACTEURS.values()) {
                e.stopRiding();
                level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED);
            }
        }
        ACTEURS.clear();
        IDS.clear();
        film = null;
        level = null;
        Z8FilmDecor.ridder = Z8FilmDecor.ridderO = Z8FilmDecor.brie = Z8FilmDecor.brieO = null;
    }

    // ---- making actors -------------------------------------------------------------------------------------------------------------

    @Nullable
    private static Entity voeg(String naam, @Nullable Entity e, Vec3 p, float yaw) {
        if (e == null || level == null) {
            return null;
        }
        e.setId(volgendeId--);
        e.noPhysics = true;
        e.setNoGravity(true);
        e.setSilent(true);
        e.snapTo(p.x, p.y, p.z, yaw, 0);
        e.setOldPosAndRot();
        IDS.add(e.getId());
        ACTEURS.put(naam, e);
        level.addEntity(e);
        return e;
    }

    /** The first of these entity types that exists (the one of a slice that may not be there, then the stand-in). */
    @Nullable
    private static Entity maak(String... ids) {
        for (String id : ids) {
            EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElse(null);
            if (t == null) {
                continue;
            }
            try {
                Entity e = t.create(level, EntitySpawnReason.LOAD);
                if (e instanceof Mob m) {
                    m.setNoAi(true);
                }
                if (e != null) {
                    return e;
                }
            } catch (RuntimeException ex) {
                // (the next one)
            }
        }
        return null;
    }

    /** A guh of the Vadsrijk as NPC {@code id} (its looks when the story knows it). */
    @Nullable
    private static Entity npc(String id, GuhVariant anders) {
        RijkGuh g = Npcs.type(id).create(level, EntitySpawnReason.LOAD);
        if (g == null) {
            return null;
        }
        NpcDef d = Npcs.van(id);
        if (d != null) {
            g.stelIn(d);
        } else {
            g.setVariant(anders);
        }
        g.setCustomNameVisible(false);
        g.setNoAi(true);
        return g;
    }

    private static void begin(Minecraft mc) {
        Vec3 a = Vec3.atLowerCornerOf(CutsceneSpeler.anker());
        if (film.equals(Z8Films.SCHUIFT)) {
            voeg("tuinman", npc("z8_grasmat", GuhVariant.values()[1]), a.add(-40, 0, 14), 90);
            voeg("knecht", npc("z8_stijf", GuhVariant.values()[0]), a.add(-42, 0, 4), 90);
        } else if (film.equals(Z8Films.FINALE)) {
            Entity p1 = voeg("paard", maak("guhs:vr_eco_ridderpaard", "minecraft:horse"), a.add(Z8Films.baan(-Z8Films.BAAN, 0, Z8Films.NAAST)), Z8Films.BAAN_YAW);
            Entity p2 = voeg("paard_brie", maak("guhs:vr_eco_ridderpaard", "minecraft:horse"), a.add(Z8Films.baan(Z8Films.BAAN, 0, -Z8Films.NAAST)), Z8Films.BAAN_YAW + 180);
            rijdt(voeg("ridder", new Dubbel(level, mc.player), a, -90), p1);
            rijdt(voeg("brie", npc("z8_brie", GuhVariant.values()[0]), a, 90), p2);
            voeg("streng", maak("guhs:vr_z8raid_baas_streng"), streng(a).add(0, -40, 0), 180);
            if (!ACTEURS.containsKey("streng")) {
                voeg("streng", npc("z8_streng", GuhVariant.values()[0]), streng(a).add(0, -40, 0), 180);
            }
            voeg("bram", npc("z8_bram", GuhVariant.values()[2]), a.add(Z8Films.BURCHT).add(-70, 0, 10), -90);
            GuhVariant[] alle = GuhVariant.values();
            for (int i = 0; i < 16; i++) {
                double x = -30 + (i % 8) * 8.5, z = (i < 8 ? -1 : 1) * (9.5 + (i % 3) * 0.9);
                voeg("publiek" + i, npc("z8_publiek", alle[(i * 5 + 3) % Math.min(alle.length, 24)]), a.add(Z8Films.baan(x, 0, z)), (i < 8 ? 0 : 180) + 45);
            }
        }
    }

    private static Vec3 streng(Vec3 a) {
        return a.add(Z8Films.baan(Z8Films.STRENG.x, 0, Z8Films.STRENG.z));
    }

    private static void rijdt(@Nullable Entity r, @Nullable Entity paard) {
        if (r != null && paard != null) {
            r.startRiding(paard, true, false);
        }
    }

    // ---- moving them ---------------------------------------------------------------------------------------------------------------

    private static void zet(String naam, Vec3 p, float yaw, float loopt) {
        Entity e = ACTEURS.get(naam);
        if (e == null) {
            return;
        }
        e.setPos(p.x, p.y, p.z);
        e.setYRot(yaw);
        e.setDeltaMovement(Vec3.ZERO);
        e.setOnGround(true);
        if (e instanceof LivingEntity l) {
            l.setYBodyRot(yaw);
            l.setYHeadRot(yaw);
            l.walkAnimation.update(loopt, 0.5f, 1f);
        }
        for (Entity r : e.getPassengers()) {
            e.positionRider(r);
            r.setYRot(yaw);
            if (r instanceof LivingEntity l) {
                l.setYBodyRot(yaw);
                l.setYHeadRot(yaw);
            }
        }
    }

    private static float sinds(String moment, int t) {
        return t - Z8Films.tijd(film, moment);
    }

    private static void finale(Vec3 a, int t) {
        // which ride is on, and how far
        double x = -Z8Films.BAAN;
        float draf = 0;
        for (int n = 1; n <= 3; n++) {
            float s = sinds("rit" + n, t) / Z8Films.RIT_TICKS;
            if (s >= 0) {
                double f = Mth.clamp(s, 0, 1);
                double van = n % 2 == 1 ? -Z8Films.BAAN : Z8Films.BAAN;
                x = Mth.lerp(f * f * (3 - 2 * f), van, -van);
                draf = s > 0.02f && s < 0.98f ? 1.2f : 0;
            }
        }
        boolean samen = sinds("samen", t) >= 0;
        boolean heen = sinds("rit2", t) < 0 || sinds("rit3", t) >= 0;   // (they turn round when the next ride starts)
        Vec3 pr = a.add(samen ? Z8Films.baan(-2.2, 0, Z8Films.SAMEN) : Z8Films.baan(x, 0, Z8Films.NAAST));
        Vec3 pb = a.add(samen ? Z8Films.baan(2.2, 0, Z8Films.SAMEN) : Z8Films.baan(-x, 0, -Z8Films.NAAST));
        float yr = Z8Films.BAAN_YAW + (samen || heen ? 0 : 180), yb = yr + 180;
        zet("paard", pr, yr, draf);
        zet("paard_brie", pb, yb, draf);
        Z8FilmDecor.ridderO = Z8FilmDecor.ridder == null ? pr : Z8FilmDecor.ridder;
        Z8FilmDecor.brieO = Z8FilmDecor.brie == null ? pb : Z8FilmDecor.brie;
        Z8FilmDecor.ridder = pr;
        Z8FilmDecor.brie = pb;
        if (Z8FilmDecor.ridderO.distanceToSqr(pr) > 100) {
            Z8FilmDecor.ridderO = pr;
            Z8FilmDecor.brieO = pb;
        }
        Z8FilmDecor.ridderYaw = yr;
        Z8FilmDecor.brieYaw = yb;
        // his chest swells with every boast, and empties after the POP
        float maat = 1;
        for (int n = 1; n <= 3; n++) {
            maat += 0.16f * Mth.clamp(sinds("bluf" + n, t) / 50f, 0, 1);
        }
        float pop = sinds("pop", t);
        if (pop >= 0) {
            maat = Math.max(0.9f, 1.48f - pop * 0.004f);
            if (pop == 1) {
                ontmasker();
            }
            if (pop < 160 && t % 3 == 0) {
                level.addParticle(ParticleTypes.CLOUD, pb.x, pb.y + 2.6, pb.z, 0, 0.05, 0.05);
            }
        }
        if (ACTEURS.get("brie") instanceof LivingEntity l && l.getAttribute(Attributes.SCALE) != null) {
            l.getAttribute(Attributes.SCALE).setBaseValue(maat);
        }
        zet("streng", streng(a).add(0, pop >= 0 ? 0 : -40, 0), 180, 0);
        for (int i = 0; i < 16; i++) {   // the audience: a little hop now and then
            Entity e = ACTEURS.get("publiek" + i);
            if (e != null) {
                double hop = (t / 4 + i * 7) % 40 < 3 && pop < 0 ? 0.35 : 0;
                zet("publiek" + i, new Vec3(e.getX(), a.y + hop, e.getZ()), (i < 8 ? 0 : 180) + 45, 0);
            }
        }
        float wielen = sinds("wielen", t), rijdt = sinds("rijdt", t), rem = sinds("rem", t);
        if (wielen >= 0) {
            Vec3 b = a.add(Z8Films.BURCHT);
            zet("bram", b.add(-64, 0, 8), -90, 0);
            if (rijdt > 0 && rem < 0) {
                double dx = Z8Films.BURCHT_AANLOOP * (1 - Math.min(1, rijdt / 130));
                for (int k = 0; k < 6; k++) {
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, b.x + dx + 30 - level.getRandom().nextInt(64), b.y + 1,
                            b.z + (level.getRandom().nextBoolean() ? 32 : -32), 0.05, 0.03, 0);
                }
                for (int k = -1; k <= 1; k++) {
                    level.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, b.x + dx + 30, b.y + 84, b.z + k * 14, 0.08, 0.06, 0);
                }
            }
        }
    }

    /** POP: the knight was somebody else (the model of the raid's slice when it is there). */
    private static void ontmasker() {
        Entity oud = ACTEURS.get("brie"), paard = ACTEURS.get("paard_brie");
        Entity nieuw = maak("guhs:vr_z8raid_baas_brie");
        if (nieuw == null || oud == null || paard == null || level == null) {
            return;
        }
        oud.stopRiding();
        level.removeEntity(oud.getId(), Entity.RemovalReason.DISCARDED);
        voeg("brie", nieuw, paard.position(), paard.getYRot());
        if (nieuw.getBbHeight() < 2.2f) {
            nieuw.startRiding(paard, true, false);
        }
    }

    private static void schuift(Vec3 a, int t) {
        float gras = sinds("gras", t);
        double f = Mth.clamp(gras / 60.0, 0, 1);
        zet("tuinman", a.add(-40 - 8 * f, 0, 14 - 2 * f), 90, gras > 0 && f < 1 ? 1 : 0);
        float rok = sinds("rok", t);
        zet("knecht", a.add(-42, 0, 4), rok < -60 ? 30 : rok < 0 ? 150 : 90, 0);
        if (gras > 60 && t % 12 == 0 && level != null) {
            level.addParticle(ParticleTypes.NOTE, a.x - 48, a.y + 1.6, a.z + 12, 0.3, 0, 0);
        }
    }

    /** The viewer's stand-in: the same skin, never a name tag. */
    private static final class Dubbel extends RemotePlayer {
        private final LocalPlayer echt;

        Dubbel(ClientLevel level, LocalPlayer echt) {
            super(level, new GameProfile(java.util.UUID.randomUUID(), echt.getGameProfile().name()));
            this.echt = echt;
        }

        @Override
        public PlayerSkin getSkin() {
            return echt.getSkin();
        }

        @Override
        public boolean shouldShowName() {
            return false;
        }

        @Override
        public boolean isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart part) {
            return echt.isModelPartShown(part);
        }
    }
}
