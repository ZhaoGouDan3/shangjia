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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Fetches circular-cropped player portrait avatars in batches via the public Wikipedia
 * MediaWiki pageimages API (1 batch call per match) with in-memory LruCache.
 */
public final class PlayerAvatarLoader {

    public interface Callback {
        void onAvatarLoaded(String playerKey, Bitmap circularBitmap);
    }

    private static final String USER_AGENT = "PitchBoardAndroid/1.1 (football-utility-app)";
    private static final String NO_IMAGE = "";
    private static final int AVATAR_PX = 112;

    private static final ExecutorService QUERY_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final ExecutorService IMG_EXECUTOR = Executors.newFixedThreadPool(4);
    private static final Map<String, String> URL_CACHE = new ConcurrentHashMap<>();

    private static final class AndroidCaches {
        static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
        static final LruCache<String, Bitmap> BITMAP_CACHE = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount();
            }
        };
    }

    private PlayerAvatarLoader() {
    }

    public static void loadAvatars(List<String> fullNames, Callback callback) {
        if (fullNames == null || fullNames.isEmpty() || callback == null) return;

        Set<String> uniqueNames = new LinkedHashSet<>();
        for (String n : fullNames) {
            if (n != null && !n.trim().isEmpty()) {
                uniqueNames.add(n.trim());
            }
        }
        if (uniqueNames.isEmpty()) return;

        List<String> needUrlLookup = new ArrayList<>();
        List<String> needDownload = new ArrayList<>();

        for (String name : uniqueNames) {
            Bitmap cached = AndroidCaches.BITMAP_CACHE.get(name);
            if (cached != null) {
                callback.onAvatarLoaded(name, cached);
                continue;
            }
            String cachedUrl = URL_CACHE.get(name);
            if (cachedUrl == null) {
                needUrlLookup.add(name);
            } else if (!cachedUrl.isEmpty()) {
                needDownload.add(name);
            }
        }

        for (String name : needDownload) {
            String url = URL_CACHE.get(name);
            if (url != null && !url.isEmpty()) {
                downloadAndDeliver(name, url, callback);
            }
        }

        if (needUrlLookup.isEmpty()) return;

        QUERY_EXECUTOR.execute(() -> {
            // Pass 1: Direct full name batch query (1 HTTPS call for all players)
            Map<String, String> found = batchQueryWikipedia(needUrlLookup, false);
            List<String> retryWithSuffix = new ArrayList<>();
            for (String name : needUrlLookup) {
                String url = found.get(name);
                if (url != null && !url.isEmpty()) {
                    URL_CACHE.put(name, url);
                    downloadAndDeliver(name, url, callback);
                } else {
                    retryWithSuffix.add(name);
                }
            }

            // Pass 2: Fallback "(footballer)" disambiguation batch for unresolved players
            if (!retryWithSuffix.isEmpty()) {
                Map<String, String> foundFallback = batchQueryWikipedia(retryWithSuffix, true);
                for (String name : retryWithSuffix) {
                    String url = foundFallback.get(name);
                    if (url != null && !url.isEmpty()) {
                        URL_CACHE.put(name, url);
                        downloadAndDeliver(name, url, callback);
                    } else {
                        URL_CACHE.put(name, NO_IMAGE);
                    }
                }
            }
        });
    }

    private static Map<String, String> batchQueryWikipedia(List<String> names, boolean appendFootballerSuffix) {
        Map<String, String> result = new HashMap<>();
        if (names == null || names.isEmpty()) return result;

        // MediaWiki allows up to 50 titles per query; 22 starters fit in a single request
        Map<String, String> queryTitleToOriginal = new HashMap<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            String orig = names.get(i);
            String queryTitle = appendFootballerSuffix ? (orig + " (footballer)") : orig;
            queryTitleToOriginal.put(queryTitle, orig);
            if (i > 0) sb.append('|');
            sb.append(queryTitle);
        }

        try {
            String encodedTitles = URLEncoder.encode(sb.toString(), "UTF-8");
            String apiUrl = "https://en.wikipedia.org/w/api.php?action=query&format=json&redirects=1"
                    + "&prop=pageimages|description&piprop=thumbnail&pithumbsize=160&titles=" + encodedTitles;

            String json = httpGetText(apiUrl);
            if (json == null || json.isEmpty()) return result;

            JSONObject root = new JSONObject(json);
            JSONObject query = root.optJSONObject("query");
            if (query == null) return result;

            // Track normalized + redirected title mappings back to original requested names
            Map<String, String> forwardMap = new HashMap<>();
            parseFromToMap(query.optJSONArray("normalized"), forwardMap);
            parseFromToMap(query.optJSONArray("redirects"), forwardMap);

            Map<String, List<String>> finalTitleToOriginals = new HashMap<>();
            for (Map.Entry<String, String> entry : queryTitleToOriginal.entrySet()) {
                String resolved = resolveChain(entry.getKey(), forwardMap);
                List<String> list = finalTitleToOriginals.get(resolved);
                if (list == null) {
                    list = new ArrayList<>();
                    finalTitleToOriginals.put(resolved, list);
                }
                list.add(entry.getValue());
            }

            JSONObject pages = query.optJSONObject("pages");
            if (pages == null) return result;

            Iterator<String> keys = pages.keys();
            while (keys.hasNext()) {
                JSONObject page = pages.optJSONObject(keys.next());
                if (page == null) continue;
                String title = page.optString("title", "");
                String desc = page.optString("description", "");
                JSONObject thumb = page.optJSONObject("thumbnail");
                String src = thumb != null ? thumb.optString("source", "") : "";
                if (src.isEmpty() || !isFootballerDescription(desc)) {
                    continue;
                }
                List<String> originals = finalTitleToOriginals.get(title);
                if (originals != null) {
                    for (String orig : originals) {
                        result.put(orig, src);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private static void parseFromToMap(JSONArray arr, Map<String, String> out) {
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj != null) {
                String from = obj.optString("from", "");
                String to = obj.optString("to", "");
                if (!from.isEmpty() && !to.isEmpty()) {
                    out.put(from, to);
                }
            }
        }
    }

    private static String resolveChain(String start, Map<String, String> forwardMap) {
        String cur = start;
        for (int hop = 0; hop < 6; hop++) {
            String next = forwardMap.get(cur);
            if (next == null || next.equals(cur)) break;
            cur = next;
        }
        return cur;
    }

    /**
     * Guards against non-footballer Wikipedia name collisions (e.g. politicians, films, name lists).
     */
    public static boolean isFootballerDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            return true;
        }
        String d = description.toLowerCase(Locale.ROOT);
        if (d.contains("disambiguation") || d.contains("topics referred to") || d.contains("name list")) {
            return false;
        }
        return d.contains("football")
                || d.contains("soccer")
                || d.contains("goalkeeper")
                || d.contains("midfielder")
                || d.contains("defender")
                || d.contains("striker")
                || d.contains("forward")
                || d.contains("winger")
                || d.contains("athlete");
    }

    private static void downloadAndDeliver(String playerKey, String imageUrl, Callback callback) {
        IMG_EXECUTOR.execute(() -> {
            Bitmap cached = AndroidCaches.BITMAP_CACHE.get(playerKey);
            if (cached != null) {
                AndroidCaches.MAIN_HANDLER.post(() -> callback.onAvatarLoaded(playerKey, cached));
                return;
            }
            Bitmap raw = fetchBitmap(imageUrl);
            if (raw == null) return;
            Bitmap circle = cropTopBiasedCircle(raw, AVATAR_PX);
            if (raw != circle) {
                raw.recycle();
            }
            if (circle == null) return;
            AndroidCaches.BITMAP_CACHE.put(playerKey, circle);
            AndroidCaches.MAIN_HANDLER.post(() -> callback.onAvatarLoaded(playerKey, circle));
        });
    }

    private static Bitmap fetchBitmap(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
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

    /**
     * Crops a portrait image into a crisp circle, biased toward the top 15% on vertical portraits
     * so the player's face stays centered rather than cropping at the chest.
     */
    private static Bitmap cropTopBiasedCircle(Bitmap src, int sizePx) {
        if (src == null || src.getWidth() <= 0 || src.getHeight() <= 0) return null;
        int sw = src.getWidth();
        int sh = src.getHeight();
        int side = Math.min(sw, sh);
        int left = (sw - side) / 2;
        int top = sh > sw ? Math.round((sh - side) * 0.15f) : (sh - side) / 2;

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
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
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

    public static List<String> emptyListSafe(List<String> list) {
        return list == null ? Collections.emptyList() : list;
    }
}
