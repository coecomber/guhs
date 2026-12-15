package nl.juiced.guhs.feature.guhguhgo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nullable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 1.13.1 GuhGuh GO: talks to the GuhGuh GO API on the same machine (only app → Minecraft). Every {@link GoConfig#pollTicks}
 * and a few seconds after someone logs in it asks {@code GET /api/mc/beloningen?uuids=<online>}, hands the rewards out on
 * the server thread ({@link GoLevering}) and confirms them with {@code POST /api/mc/beloningen/ack}.
 * <p>
 * Never on the server thread: every call runs on one daemon thread ("Guhs GuhGuh GO") with short timeouts (3 s connect,
 * 5 s read), at most one poll at a time, and a small queue (extra calls are dropped). When the API is down nothing breaks:
 * the poll just ends, and the log says so at most once per 10 minutes. Without a key ({@link GoConfig#sleutel}) nothing
 * happens at all.
 */
public final class GoKoppeling {
    static final Logger LOG = LoggerFactory.getLogger("guhs/guhguhgo");
    static final String HEADER = "X-Guhs-Mc-Sleutel";
    private static final long LOG_PAUZE_MS = 10 * 60_000L;
    /** A poll that hangs longer than this is forgotten (the next one may start). */
    private static final long BEZIG_MAX_MS = 60_000L;
    /** After a login: the poll comes this many ticks later (the player is in by then). */
    static final int NA_LOGIN_TICKS = 5 * 20;

    /** An answer of the API. */
    public record Antwoord(int status, String body) {
        boolean ok() {
            return status >= 200 && status < 300;
        }
    }

    /** How a call reaches the API (gametests replace it with a fake API). */
    @FunctionalInterface
    public interface Vervoer {
        CompletableFuture<Antwoord> vraag(String methode, String pad, @Nullable String body, String sleutel);
    }

    static volatile Vervoer vervoer = GoKoppeling::http;
    /** Gametests: no regular polls (only the ones a test starts). */
    static volatile boolean testGeenTik;

    private static volatile long bezigSinds;           // 0 = no poll running
    private static volatile long volgendeTick = 20 * 20;
    private static volatile long laatsteLog = Long.MIN_VALUE / 2;
    /** Failed calls (tests; the log is throttled). */
    static final AtomicInteger FOUTEN = new AtomicInteger();
    /** Finished polls (tests). */
    static final AtomicInteger POLLS = new AtomicInteger();

    private static volatile ExecutorService exec;

    private GoKoppeling() {
    }

    // =====================================================================================================================
    // the rhythm (server thread)
    // =====================================================================================================================

    /** Every server tick (cheap): starts a poll when it is time. */
    static void tik(MinecraftServer server) {
        long nu = server.getTickCount();
        if (nu < volgendeTick || testGeenTik) {
            return;
        }
        volgendeTick = nu + GoConfig.pollTicks();
        if (!GoConfig.actief()) {
            return;
        }
        List<UUID> online = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            online.add(p.getUUID());
        }
        poll(server, online);
    }

    /** Someone logged in: poll soon (for everyone online). */
    static void ingelogd(MinecraftServer server) {
        volgendeTick = Math.min(volgendeTick, server.getTickCount() + NA_LOGIN_TICKS);
    }

    /** The server stopped: forget the rhythm (a new world starts fresh). */
    static void gestopt() {
        bezigSinds = 0;
        volgendeTick = 20 * 20;
    }

    // =====================================================================================================================
    // poll -> hand out -> ack
    // =====================================================================================================================

    /**
     * Asks the rewards of these players, hands them out on the server thread and acks them. False = nothing started (off, no
     * players, or a poll is still running).
     */
    static boolean poll(MinecraftServer server, Collection<UUID> uuids) {
        String sleutel = GoConfig.sleutel();
        if (sleutel == null || uuids.isEmpty()) {
            return false;
        }
        long nu = System.currentTimeMillis();
        long sinds = bezigSinds;
        if (sinds != 0 && nu - sinds < BEZIG_MAX_MS) {
            return false;
        }
        bezigSinds = nu;
        StringBuilder pad = new StringBuilder("/api/mc/beloningen?uuids=");
        int n = 0;
        for (UUID u : uuids) {
            if (n++ >= 200) {
                break;
            }
            pad.append(n > 1 ? "," : "").append(u);
        }
        CompletableFuture<Antwoord> vraag;
        try {
            vraag = vervoer.vraag("GET", pad.toString(), null, sleutel);
        } catch (RuntimeException e) {
            klaar(e.toString());
            return true;
        }
        vraag.whenComplete((antw, fout) -> {
            try {
                if (fout != null || antw == null || !antw.ok()) {
                    klaar(fout != null ? oorzaak(fout) : antw == null ? "geen antwoord" : "HTTP " + antw.status());
                    return;
                }
                List<GoLevering.Beloning> lijst = beloningen(antw.body());
                if (lijst.isEmpty()) {
                    klaar(null);
                    return;
                }
                server.execute(() -> {
                    List<Long> ack;
                    try {
                        ack = GoLevering.lever(server, lijst);
                    } catch (RuntimeException e) {
                        LOG.error("GuhGuh GO: uitdelen mislukt", e);
                        ack = List.of();
                    }
                    if (ack.isEmpty()) {
                        klaar(null);
                        return;
                    }
                    ack(ack, sleutel);
                });
            } catch (RuntimeException e) {
                klaar(e.toString());
            }
        });
        return true;
    }

    private static void ack(List<Long> ids, String sleutel) {
        JsonObject body = new JsonObject();
        JsonArray arr = new JsonArray();
        ids.forEach(arr::add);
        body.add("ids", arr);
        try {
            vervoer.vraag("POST", "/api/mc/beloningen/ack", body.toString(), sleutel).whenComplete((antw, fout) ->
                    klaar(fout != null ? oorzaak(fout) : antw == null || !antw.ok() ? "ack: " + (antw == null ? "geen antwoord" : "HTTP " + antw.status()) : null));
        } catch (RuntimeException e) {
            klaar(e.toString());
        }
    }

    /** A poll ended (fout = what went wrong, null = fine). */
    private static void klaar(@Nullable String fout) {
        if (fout != null) {
            meldFout(fout);
        }
        POLLS.incrementAndGet();
        bezigSinds = 0;
    }

    /** Something went wrong talking to the API: counted always, logged at most once per 10 minutes. */
    static void meldFout(String wat) {
        FOUTEN.incrementAndGet();
        long nu = System.currentTimeMillis();
        if (nu - laatsteLog >= LOG_PAUZE_MS) {
            laatsteLog = nu;
            LOG.warn("GuhGuh GO: API op {} niet bereikbaar ({}); de beloningen wachten. (Volgende melding hierover pas over 10 minuten.)",
                    GoConfig.api(), wat);
        }
    }

    static String oorzaak(Throwable t) {
        Throwable c = t instanceof CompletionException && t.getCause() != null ? t.getCause() : t;
        return c.getClass().getSimpleName() + (c.getMessage() == null ? "" : ": " + c.getMessage());
    }

    /** {@code {"beloningen":[{id, uuid, soort, waarde, reden}]}} → the rewards (a broken entry is skipped). */
    static List<GoLevering.Beloning> beloningen(String json) {
        List<GoLevering.Beloning> uit = new ArrayList<>();
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonObject() || !root.getAsJsonObject().has("beloningen")) {
            return uit;
        }
        for (JsonElement e : root.getAsJsonObject().getAsJsonArray("beloningen")) {
            try {
                JsonObject o = e.getAsJsonObject();
                uit.add(new GoLevering.Beloning(o.get("id").getAsLong(), UUID.fromString(o.get("uuid").getAsString()), o.get("soort").getAsString(),
                        o.get("waarde").getAsString(), o.has("reden") ? o.get("reden").getAsString() : ""));
            } catch (RuntimeException ignored) {
                // (skip it; it stays in the queue)
            }
        }
        return uit;
    }

    // =====================================================================================================================
    // the real transport: HttpURLConnection (java.base) on one daemon thread
    // =====================================================================================================================

    private static ExecutorService exec() {
        ExecutorService e = exec;
        if (e == null) {
            synchronized (GoKoppeling.class) {
                e = exec;
                if (e == null) {
                    // one thread, at most 16 calls waiting (more are refused: the caller sees a failure, nothing piles up)
                    e = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(16), r -> {
                        Thread t = new Thread(r, "Guhs GuhGuh GO");
                        t.setDaemon(true);
                        return t;
                    });
                    exec = e;
                }
            }
        }
        return e;
    }

    static CompletableFuture<Antwoord> http(String methode, String pad, @Nullable String body, String sleutel) {
        return CompletableFuture.supplyAsync(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) URI.create(GoConfig.api() + pad).toURL().openConnection(Proxy.NO_PROXY);
                c.setConnectTimeout(3000);
                c.setReadTimeout(5000);
                c.setUseCaches(false);
                c.setRequestMethod(methode);
                c.setRequestProperty(HEADER, sleutel);
                c.setRequestProperty("Accept", "application/json");
                if (body != null) {
                    byte[] b = body.getBytes(StandardCharsets.UTF_8);
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/json");
                    c.setFixedLengthStreamingMode(b.length);
                    try (OutputStream out = c.getOutputStream()) {
                        out.write(b);
                    }
                }
                int status = c.getResponseCode();
                InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
                return new Antwoord(status, in == null ? "" : lees(in));
            } catch (IOException e) {
                throw new CompletionException(e);
            } finally {
                if (c != null) {
                    c.disconnect();
                }
            }
        }, exec());
    }

    private static String lees(InputStream in) throws IOException {
        try (in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 1 << 20) {
                    throw new IOException("antwoord te groot");
                }
            }
            return out.toString(StandardCharsets.UTF_8);
        }
    }
}
