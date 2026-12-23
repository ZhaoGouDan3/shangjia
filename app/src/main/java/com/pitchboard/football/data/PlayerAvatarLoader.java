package com.pitchboard.football.data;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Fetches circular-cropped studio player headshots asynchronously with in-memory LruCache.
 * Uses direct-access football player lookup (works globally including mainland China without VPN)
 * and matches club name to disambiguate players who share the same name.
 */
public final class PlayerAvatarLoader {

    public static final class PlayerQuery {
        public final String playerKey;
        public final String teamName;

        public PlayerQuery(String playerKey, String teamName) {
            this.playerKey = playerKey == null ? "" : playerKey.trim();
            this.teamName = teamName == null ? "" : teamName.trim();
        }
    }

    public interface Callback {
        void onAvatarLoaded(String playerKey, Bitmap circularBitmap);
    }

    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36";
    private static final String NO_IMAGE = "";
    private static final int AVATAR_PX = 120;

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(6);
    private static final Map<String, String> URL_CACHE = new ConcurrentHashMap<>();

    private static final class AndroidCaches {
        static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
        static final LruCache<String, Bitmap> BITMAP_CACHE = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount();
            }
        };
    }

    private PlayerAvatarLoader() {
    }

    public static void loadAvatars(List<PlayerQuery> queries, Callback callback) {
        if (queries == null || queries.isEmpty() || callback == null) return;

        Map<String, String> dedup = new LinkedHashMap<>();
        for (PlayerQuery q : queries) {
            if (q != null && !q.playerKey.isEmpty() && !dedup.containsKey(q.playerKey)) {
                dedup.put(q.playerKey, q.teamName);
            }
        }

        for (Map.Entry<String, String> entry : dedup.entrySet()) {
            final String playerKey = entry.getKey();
            final String teamName = entry.getValue();

            Bitmap cached = AndroidCaches.BITMAP_CACHE.get(playerKey);
            if (cached != null) {
                callback.onAvatarLoaded(playerKey, cached);
                continue;
            }

            String cachedUrl = URL_CACHE.get(playerKey);
            if (NO_IMAGE.equals(cachedUrl)) {
                continue;
            }

            EXECUTOR.execute(() -> {
                String imgUrl = URL_CACHE.get(playerKey);
                if (imgUrl == null) {
                    imgUrl = resolveAvatarUrl(playerKey, teamName);
                    URL_CACHE.put(playerKey, imgUrl == null ? NO_IMAGE : imgUrl);
                }
                if (imgUrl == null || imgUrl.isEmpty()) return;

                Bitmap raw = fetchBitmap(imgUrl);
                if (raw == null) return;
                Bitmap circle = cropToCircle(raw, AVATAR_PX);
                if (raw != circle) {
                    raw.recycle();
                }
                if (circle == null) return;
                AndroidCaches.BITMAP_CACHE.put(playerKey, circle);
                AndroidCaches.MAIN_HANDLER.post(() -> callback.onAvatarLoaded(playerKey, circle));
            });
        }
    }

    private static String resolveAvatarUrl(String fullName, String teamName) {
        String id = searchPlayerId(fullName, teamName);
        if (id == null) {
            String ascii = stripAccents(fullName);
            if (!ascii.equals(fullName)) {
                id = searchPlayerId(ascii, teamName);
            }
        }
        if (id == null) {
            // Try last two tokens if player has a long 3+ word compound name
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length >= 3) {
                String shorter = parts[0] + " " + parts[parts.length - 1];
                id = searchPlayerId(stripAccents(shorter), teamName);
            }
        }
        if (id == null || id.isEmpty()) return null;
        return "https://images.fotmob.com/image_resources/playerimages/" + id + ".png";
    }

    private static String searchPlayerId(String queryName, String expectedTeam) {
        try {
            String encoded = URLEncoder.encode(queryName, "UTF-8").replace("+", "%20");
            String url = "https://apigw.fotmob.com/searchapi/suggest?term=" + encoded + "&lang=en";
            String raw = httpGetText(url);
            if (raw == null || raw.isEmpty()) return null;

            JSONObject root = new JSONObject(raw);
            JSONArray suggest = root.optJSONArray("squadMemberSuggest");
            if (suggest == null || suggest.length() == 0) return null;
            JSONObject firstGroup = suggest.optJSONObject(0);
            if (firstGroup == null) return null;
            JSONArray options = firstGroup.optJSONArray("options");
            if (options == null || options.length() == 0) return null;

            String bestFallbackId = null;
            String normExpectedTeam = normalizeForMatch(expectedTeam);

            for (int i = 0; i < options.length(); i++) {
                JSONObject opt = options.optJSONObject(i);
                if (opt == null) continue;
                JSONObject payload = opt.optJSONObject("payload");
                if (payload == null) continue;
                if (payload.optBoolean("isCoach", false)) continue;

                String id = payload.optString("id", "").trim();
                if (id.isEmpty()) continue;

                String candTeam = normalizeForMatch(payload.optString("teamName", ""));
                if (teamsMatch(normExpectedTeam, candTeam)) {
                    return id;
                }
                if (bestFallbackId == null) {
                    bestFallbackId = id;
                }
            }
            return bestFallbackId;
        } catch (Exception ignored) {
            return null;
        }
    }

    public static String stripAccents(String input) {
        if (input == null) return "";
        String norm = Normalizer.normalize(input, Normalizer.Form.NFD);
        return norm.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    public static String normalizeForMatch(String text) {
        if (text == null) return "";
        return stripAccents(text).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    public static boolean teamsMatch(String expectedNorm, String candidateNorm) {
        if (expectedNorm == null || expectedNorm.isEmpty() || candidateNorm == null || candidateNorm.isEmpty()) {
            return false;
        }
        if (expectedNorm.equals(candidateNorm)
                || expectedNorm.contains(candidateNorm)
                || candidateNorm.contains(expectedNorm)) {
            return true;
        }
        String[] tokens = expectedNorm.split(" ");
        for (String tok : tokens) {
            if (tok.length() >= 4 && !tok.equals("real") && !tok.equals("club") && !tok.equals("united") && !tok.equals("city")) {
                if (candidateNorm.contains(tok)) return true;
            }
        }
        return false;
    }

    private static Bitmap fetchBitmap(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                return null;
            }
            try (InputStream in = conn.getInputStream()) {
                return BitmapFactory.decodeStream(in);
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static Bitmap cropToCircle(Bitmap src, int sizePx) {
        if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) return null;
        int sw = src.getWidth();
        int sh = src.getHeight();
        int side = Math.min(sw, sh);
        int left = (sw - side) / 2;
        int top = sh > sw ? Math.round((sh - side) * 0.10f) : 0;

        Bitmap out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        RectF dst = new RectF(0, 0, sizePx, sizePx);
        canvas.drawOval(dst, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        Rect srcRect = new Rect(left, top, left + side, top + side);
        canvas.drawBitmap(src, srcRect, dst, paint);
        return out;
    }

    private static String httpGetText(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }
            return sb.toString();
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
