package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.party.Partijen;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScene;
import nl.juiced.guhs.feature.vadsrijk.kern.scene.RijkScenes;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;

/**
 * The little things of the eight outposts (VERHAAL 9), the daily pull at the sword's bread and the Molgang. Nothing gives power or xp.
 * Memory: {@code extra("z8verhaal")}: dag_* (the day of the last time), bon (toll tickets), lantaarn (name), snor (game time);
 * {@code extra("npc").z8_posten}: the outposts (and the strip's two places) you walked up to, for the book.
 */
final class Z8Posten {
    private static final Map<UUID, Integer> STREEP = new HashMap<>();

    private Z8Posten() {
    }

    private static CompoundTag data(ServerPlayer p) {
        return Spelers.data(p).extra("z8verhaal");
    }

    /** True when this is the first time today (the Vadsrijk's own day: 06:00). */
    static boolean vandaag(ServerPlayer p, String wat) {
        if (isVandaag(p, wat)) {
            return false;
        }
        data(p).putString("dag_" + wat, Z3Data.dag());
        Spelers.opgeslagen(p);
        return true;
    }

    private static boolean isVandaag(ServerPlayer p, String wat) {
        return data(p).getStringOr("dag_" + wat, "").equals(Z3Data.dag());
    }

    static void registreer() {
        String o = Z8Verhaal.Z + "post.";
        Z8VerhaalRegistry.optie("z8_plakpoot", o + "honing.optie", p -> true, Z8Posten::honing);
        Z8VerhaalRegistry.optie("z8_nietsaandehand", o + "wacht.optie", p -> true, Z8Posten::bel);
        Z8VerhaalRegistry.optie("z8_porselein", o + "thee.optie", p -> true, p -> thee(p, false));
        Z8VerhaalRegistry.optie("z8_plonsveer", o + "boot.optie", p -> true, Z8Posten::boot);
        Z8VerhaalRegistry.optie("z8_blaadje", o + "boomhut.optie", p -> true, Z8Posten::kijk);
        Z8VerhaalRegistry.optie("z8_vonkstil", o + "kapel.optie", p -> true, Z8Posten::lantaarn);
        Z8VerhaalRegistry.optie("z8_gepast", o + "tol.optie", p -> true, Z8Posten::tol);
        Z8VerhaalRegistry.optie("z8_korstje", Z8Verhaal.Z + "zwaard.optie", p -> Questlog.klaar(p, "z8_zw3_broodmes"), Z8Posten::brood);
        Z8VerhaalRegistry.optie("z8_rechtdoor", Z8Verhaal.Z + "mol.gang.optie", p -> Questlog.klaar(p, Z8Haken.MOL3), Z8Posten::molgang);
        Z8VerhaalRegistry.optie("z8_leermeester_naaien", Z8Verhaal.Z + "naai.optie", p -> Z8Haken.wil(p, "guhs:vr_z8_npc_zadelriem"), Z8Posten::naai);
    }

    private static Praat.Regel van(ServerPlayer p, String npc, String key) {
        var g = p.level() instanceof ServerLevel sl ? Npcs.levend(sl, npc) : null;
        var d = Npcs.van(npc);
        return new Praat.Regel(g, d == null ? "vadsrijk.npc.verteller" : d.naamKey(), Z8Verhaal.Z + key);
    }

    static void honing(ServerPlayer p) {
        data(p).putLong("snor", p.level().getGameTime() + 36000);   // half an hour of honey moustache (drips, only looks)
        p.level().playSound(null, p.blockPosition(), SoundEvents.HONEY_BLOCK_STEP, SoundSource.PLAYERS, 1f, 1f);
        Z8Verhaal.zeg(p, "post.honing", ChatFormatting.GOLD);
    }

    static void bel(ServerPlayer p) {
        p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8f, 1.4f);
        if (!vandaag(p, "bel")) {
            Z8Verhaal.zeg(p, "post.wacht.morgen", ChatFormatting.GRAY);
            return;
        }
        Z8Verhaal.zeg(p, "post.wacht", ChatFormatting.GOLD);
        Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("hapje")));
    }

    static void thee(ServerPlayer p, boolean fout) {
        List<Praat.Regel> l = new ArrayList<>();
        if (fout) {
            l.add(van(p, "z8_porselein", "post.thee.fout"));
        }
        l.add(van(p, "z8_porselein", "post.thee.vraag"));
        Z8Keuze.vraag(p, l, 0, new Z8Keuze.Keus(Z8Verhaal.Z + "post.thee.1", x -> {
            Praat.scene(x, Z8Verhaal.SLEUTEL, List.of(van(x, "z8_porselein", "post.thee.goed")));
            x.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, false, false));
            x.level().playSound(null, x.blockPosition(), SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }), new Z8Keuze.Keus(Z8Verhaal.Z + "post.thee.2", x -> thee(x, true)), new Z8Keuze.Keus(Z8Verhaal.Z + "post.thee.3", x -> thee(x, true)));
    }

    /** The free little round along the bank: a view over the lake, you stay where you are. */
    static void boot(ServerPlayer p) {
        BlockPos b = Z8VerhaalPlekken.NPC.get("z8_plonsveer");
        Vec3 c = b == null || b.distSqr(p.blockPosition()) > 100 * 100 ? p.position() : Vec3.atCenterOf(b);
        RijkScenes.speel(p, RijkScene.maak("npc:z8_bootje", 160).camera(0, c.add(-4, 2.2, 3), c.add(-12, 0, 8)).camera(80, c.add(-22, 2.6, 18), c.add(-34, 1, 2))
                .camera(160, c.add(-8, 2.2, -6), c).bouw());
        Z8Verhaal.zeg(p, "post.boot", ChatFormatting.AQUA);
        Z8Verhaal.geluid(p, SoundEvents.BOAT_PADDLE_WATER, 0.8f, 0.9f);
    }

    static void kijk(ServerPlayer p) {
        int n = data(p).getIntOr("blaadje", 0) % 4;
        data(p).putInt("blaadje", n + 1);
        Praat.scene(p, Z8Verhaal.SLEUTEL, List.of(van(p, "z8_blaadje", "post.boomhut." + n)));
    }

    static void lantaarn(ServerPlayer p) {
        if (isVandaag(p, "lantaarn")) {
            Z8Verhaal.zeg(p, "post.kapel.brandt", ChatFormatting.GOLD, naam(p));
            return;
        }
        List<Z8Keuze.Keus> k = new ArrayList<>();
        k.add(new Z8Keuze.Keus(Z8Verhaal.Z + "post.kapel.iedereen", x -> steekAan(x, "")));
        for (ServerPlayer v : Partijen.leden(p)) {   // (your party; a player's name is no lang key, so it shows as it is)
            if (v != p && k.size() < 6) {
                String naam = v.getGameProfile().name();
                k.add(new Z8Keuze.Keus(naam, x -> steekAan(x, naam)));
            }
        }
        Z8Keuze.vraag(p, List.of(van(p, "z8_vonkstil", "post.kapel.vraag")), 0, k.toArray(new Z8Keuze.Keus[0]));
    }

    private static Component naam(ServerPlayer p) {
        String n = data(p).getStringOr("lantaarn", "");
        return n.isEmpty() ? Component.translatable(Z8Verhaal.Z + "post.kapel.iedereen") : Component.literal(n);
    }

    private static void steekAan(ServerPlayer p, String naam) {
        vandaag(p, "lantaarn");
        data(p).putString("lantaarn", naam);
        p.level().playSound(null, p.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.7f, 1.2f);
        Z8Verhaal.zeg(p, "post.kapel", ChatFormatting.GOLD, naam(p));
    }

    static void tol(ServerPlayer p) {
        CompoundTag d = data(p);
        long nu = p.level().getGameTime(), was = d.getLongOr("tol", -9999L);
        if (nu >= was && nu - was < 1200) {
            Z8Verhaal.zeg(p, "post.tol.net", ChatFormatting.GRAY);
            return;
        }
        d.putLong("tol", nu);
        int n = d.getIntOr("bon", 0) + 1;
        d.putInt("bon", n);
        Spelers.opgeslagen(p);
        Z8Verhaal.zeg(p, "post.tol", ChatFormatting.GRAY, 1000 + Math.floorMod(p.getUUID().hashCode(), 900) * 10 + n, Math.min(10, n));
        if (n == 10) {
            Z8Verhaal.zeg(p, "post.tol.rol", ChatFormatting.GOLD);
            Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("bonnenrol")));
        }
    }

    /** Once a day: pull at the bread; something silly comes out (never power, very rarely another bread knife). */
    static void brood(ServerPlayer p) {
        if (!vandaag(p, "brood")) {
            Z8Verhaal.zeg(p, "zwaard.morgen", ChatFormatting.GRAY);
            return;
        }
        int r = p.getRandom().nextInt(40), n = r == 0 ? 4 : r < 18 ? 5 : r % 4;
        Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item(n == 4 ? "broodmes" : n == 5 ? "boterham" : "broodding")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1f, 1.2f);
        Z8Verhaal.zeg(p, "zwaard.dag", ChatFormatting.YELLOW, Component.translatable(Z8Verhaal.Z + "zwaard.ding." + n));
    }

    /** Ridder Rechtdoor digs you to the field: one of five places, four of them wrong, all of them safe. */
    static void molgang(ServerPlayer p) {
        String[] uit = {"z8_lijst", "z8_post_honing", "z8_herberg", "z8_pension", "z8_zwaard"};
        int n = p.getRandom().nextInt(uit.length);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1f, 0.6f);
        Z8Verhaal.zet(p, Z8WereldPlekken.plek(uit[n]), p.getYRot());
        Z8Verhaal.zeg(p, n == 0 ? "mol.gang.goed" : "mol.gang.fout", ChatFormatting.LIGHT_PURPLE);
    }

    static void naai(ServerPlayer p) {
        Item bast = Z8VerhaalRegistry.item("taaie_bast"), vlas = Z8VerhaalRegistry.item("vlas");
        if (tel(p, bast) < 3 || tel(p, vlas) < 2) {
            Z8Verhaal.zeg(p, "naai.mist", ChatFormatting.GRAY);
            return;
        }
        neem(p, bast, 3);
        neem(p, vlas, 2);
        Questlog.geef(p, new ItemStack(Z8VerhaalRegistry.item("zadelriem")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.PLAYERS, 1f, 1f);
        Z8Verhaal.zeg(p, "naai.klaar", ChatFormatting.GREEN);
        Questlog.kijkLive(p);
    }

    private static int tel(ServerPlayer p, Item item) {
        int n = 0;
        for (int s = 0; s < p.getInventory().getContainerSize(); s++) {
            ItemStack st = p.getInventory().getItem(s);
            n += st.is(item) ? st.getCount() : 0;
        }
        return n;
    }

    private static void neem(ServerPlayer p, Item item, int n) {
        for (int s = 0; s < p.getInventory().getContainerSize() && n > 0; s++) {
            ItemStack st = p.getInventory().getItem(s);
            if (st.is(item)) {
                int weg = Math.min(n, st.getCount());
                st.shrink(weg);
                n -= weg;
            }
        }
    }

    /** Every 10 ticks in the zone: the white line, the honey moustache, your lantern, the outposts for the book. */
    static void tik(ServerPlayer p, ServerLevel sl) {
        BlockPos streep = Z8VerhaalPlekken.poi("z8_streep");
        if (streep != null && NpcHaken.bij(p, streep, 1.6, 2)) {
            int n = STREEP.merge(p.getUUID(), 1, Integer::sum);
            if (n == 20) {
                Praat.scene(p, Z8Verhaal.SLEUTEL, List.of(van(p, "z8_stram", "post.streep")));
            } else if (n < 20 && n % 2 == 0) {
                p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "post.streep.tel", 10 - n / 2).withStyle(ChatFormatting.GRAY));
            }
        } else {
            STREEP.remove(p.getUUID());
        }
        CompoundTag d = data(p);
        if (d.contains("snor")) {
            if (p.level().getGameTime() > d.getLongOr("snor", 0L)) {
                d.remove("snor");
            } else if (p.getRandom().nextInt(3) == 0) {
                Vec3 k = p.getLookAngle();
                sl.sendParticles(ParticleTypes.FALLING_HONEY, p.getX() + k.x * 0.35, p.getEyeY() - 0.2, p.getZ() + k.z * 0.35, 1, 0.08, 0.02, 0.08, 0);
            }
        }
        BlockPos kapel = Z8WereldPlekken.plek("z8_post_kapel");
        if (kapel != null && isVandaag(p, "lantaarn") && NpcHaken.bij(p, kapel, 24, 16)) {
            sl.sendParticles(p, ParticleTypes.SMALL_FLAME, false, false, kapel.getX() + 2.5, kapel.getY() + 2.2, kapel.getZ() + 1.5, 1, 0.1, 0.1, 0.1, 0);
            if (NpcHaken.bij(p, kapel, 8, 8) && Z8Haken.probeer(p, "lantaarn", 1200)) {
                p.sendOverlayMessage(Component.translatable(Z8Verhaal.Z + "post.kapel.brandt", naam(p)).withStyle(ChatFormatting.GOLD));
            }
        }
        for (String post : Z8VerhaalPlekken.POSTEN.keySet()) {
            bezocht(p, post, 12, 24);
        }
        bezocht(p, "z8_nl_tapijtrust", 14, 12);
        bezocht(p, "z8_nl_schildknaap", 10, 12);
    }

    /** Walked up to this place: it counts in the book. */
    static void bezocht(ServerPlayer p, String post, double straal, double hoogte) {
        BlockPos b = Z8WereldPlekken.plek(post);
        CompoundTag m = Questlog.map(p, "z8_posten");
        if (b != null && !m.getBooleanOr(post, false) && NpcHaken.bij(p, b, straal, hoogte)) {
            m.putBoolean(post, true);
            Spelers.opgeslagen(p);
        }
    }
}
