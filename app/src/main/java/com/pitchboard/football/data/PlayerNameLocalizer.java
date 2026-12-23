package com.pitchboard.football.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.pitchboard.football.model.MatchLineupData;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Localizes player names according to the active in-app language:
 * - zh: built-in Top-5 star dictionary + persistent SharedPreferences cache + live Baidu Baike / MyMemory lookup
 * - en: clean ASCII English spelling (strips Spanish/Portuguese/French/German diacritics)
 * - es / pt: authentic native Latin spelling
 */
public final class PlayerNameLocalizer {

    public interface Callback {
        void onNameResolved(String fullName, String localizedFullName);
    }

    private static final String PREFS_ZH = "pitchboard_player_names_zh";
    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36";

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(8);
    private static final Map<String, String> ZH_MEMORY_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, String> BUILTIN_ZH = new HashMap<>();

    private static final class MainHolder {
        static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    }

    static {
        // Common Top 5 league stars for instant 0ms Chinese display
        reg("Unai Simón", "乌奈·西蒙");
        reg("Aymeric Laporte", "艾默里克·拉波特");
        reg("Dani Vivian", "达尼·维维安");
        reg("Yuri Berchiche", "尤里·贝尔奇切");
        reg("Oihan Sancet", "奥伊汉·桑塞特");
        reg("Iñaki Williams", "伊尼亚基·威廉姆斯");
        reg("Nico Williams", "尼科·威廉姆斯");
        reg("Robert Navarro", "罗伯特·纳瓦罗");
        reg("Isco", "伊斯科");
        reg("Marc Bartra", "马克·巴特拉");
        reg("Héctor Bellerín", "埃克托·贝莱林");
        reg("Junior Firpo", "儒尼奥尔·菲尔波");
        reg("Marc Roca", "马克·罗卡");
        reg("Abde Ezzalzouli", "阿布德");
        reg("Cucho Hernández", "库乔·埃尔南德斯");
        reg("Aitor Ruibal", "艾托尔·鲁伊瓦尔");
        reg("Kylian Mbappé", "基利安·姆巴佩");
        reg("Vinícius Júnior", "维尼修斯");
        reg("Jude Bellingham", "裘德·贝林厄姆");
        reg("Federico Valverde", "费德里科·巴尔韦德");
        reg("Thibaut Courtois", "蒂博·库尔图瓦");
        reg("Rodrygo", "罗德里戈");
        reg("Luka Modrić", "卢卡·莫德里奇");
        reg("Lamine Yamal", "拉明·亚马尔");
        reg("Pedri", "佩德里");
        reg("Gavi", "加维");
        reg("Raphinha", "拉菲尼亚");
        reg("Robert Lewandowski", "罗伯特·莱万多夫斯基");
        reg("Frenkie de Jong", "弗伦基·德容");
        reg("Dani Olmo", "达尼·奥尔莫");
        reg("Antoine Griezmann", "安东尼·格列兹曼");
        reg("Julián Álvarez", "胡利安·阿尔瓦雷斯");
        reg("Jan Oblak", "扬·奥布拉克");
        reg("Erling Haaland", "埃尔林·哈兰德");
        reg("Phil Foden", "菲尔·福登");
        reg("Rodri", "罗德里");
        reg("Kevin De Bruyne", "凯文·德布劳内");
        reg("Bernardo Silva", "贝尔纳多·席尔瓦");
        reg("Bukayo Saka", "布卡约·萨卡");
        reg("Martin Ødegaard", "马丁·厄德高");
        reg("Declan Rice", "德克兰·赖斯");
        reg("William Saliba", "威廉·萨利巴");
        reg("David Raya", "大卫·拉亚");
        reg("Mohamed Salah", "穆罕默德·萨拉赫");
        reg("Virgil van Dijk", "维吉尔·范戴克");
        reg("Alexis Mac Allister", "亚历克西斯·麦卡利斯特");
        reg("Alisson", "阿利松");
        reg("Cole Palmer", "科尔·帕尔默");
        reg("Moisés Caicedo", "莫伊塞斯·凯塞多");
        reg("Enzo Fernández", "恩佐·费尔南德斯");
        reg("Bruno Fernandes", "布鲁诺·费尔南德斯");
        reg("Son Heung-Min", "孙兴慜");
        reg("Harry Kane", "哈里·凯恩");
        reg("Jamal Musiala", "贾马尔·穆西亚拉");
        reg("Florian Wirtz", "弗洛里安·维尔茨");
        reg("Joshua Kimmich", "约书亚·基米希");
        reg("Manuel Neuer", "曼努埃尔·诺伊尔");
        reg("Michael Olise", "迈克尔·奥利塞");
        reg("Lautaro Martínez", "劳塔罗·马丁内斯");
        reg("Nicolò Barella", "尼科洛·巴雷拉");
        reg("Marcus Thuram", "马库斯·图拉姆");
        reg("Rafael Leão", "拉斐尔·莱奥");
        reg("Christian Pulisic", "克里斯蒂安·普利西奇");
        reg("Mike Maignan", "迈克·迈尼昂");
        reg("Khvicha Kvaratskhelia", "克瓦拉茨赫利亚");
        reg("Ousmane Dembélé", "奥斯曼·登贝莱");
        reg("Achraf Hakimi", "阿什拉夫·哈基米");
        reg("Gianluigi Donnarumma", "吉安路易吉·多纳鲁马");
        reg("Vitinha", "维蒂尼亚");
        reg("Bradley Barcola", "布拉德利·巴尔科拉");
    }

    private PlayerNameLocalizer() {
    }

    private static void reg(String fullName, String zh) {
        BUILTIN_ZH.put(keyOf(fullName), zh);
    }

    private static String keyOf(String name) {
        return PlayerAvatarLoader.normalizeForMatch(name);
    }

    public static String getActiveLanguageCode() {
        Locale loc = TeamNameLocalizer.getActiveLocale();
        return loc == null ? "en" : loc.getLanguage().toLowerCase(Locale.ROOT);
    }

    public static void preloadCache(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_ZH, Context.MODE_PRIVATE);
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            if (entry.getValue() instanceof String) {
                ZH_MEMORY_CACHE.put(entry.getKey(), (String) entry.getValue());
            }
        }
    }

    public static String getImmediateDisplayName(String fullName, String shortName) {
        return getImmediateDisplayName(fullName, shortName, getActiveLanguageCode());
    }

    public static String getImmediateDisplayName(String fullName, String shortName, String lang) {
        String base = (fullName != null && !fullName.trim().isEmpty()) ? fullName.trim()
                : (shortName == null ? "" : shortName.trim());
        if (base.isEmpty()) return "";

        if ("zh".equals(lang)) {
            String key = keyOf(base);
            String cached = ZH_MEMORY_CACHE.get(key);
            if (cached != null && !cached.isEmpty()) return cached;
            String builtin = BUILTIN_ZH.get(key);
            if (builtin != null) return builtin;
            return base;
        }
        if ("en".equals(lang)) {
            return PlayerAvatarLoader.stripAccents(base);
        }
        return base;
    }

    public static String getImmediatePitchShortName(String fullName, String shortName) {
        return getImmediatePitchShortName(fullName, shortName, getActiveLanguageCode());
    }

    public static String getImmediatePitchShortName(String fullName, String shortName, String lang) {
        if ("zh".equals(lang)) {
            String key = keyOf(fullName != null && !fullName.isEmpty() ? fullName : shortName);
            String zh = ZH_MEMORY_CACHE.get(key);
            if (zh == null) zh = BUILTIN_ZH.get(key);
            if (zh != null && !zh.isEmpty()) {
                return MatchLineupData.PlayerEntry.extractShortName(zh);
            }
        }
        String src = (shortName != null && !shortName.trim().isEmpty()) ? shortName.trim()
                : (fullName == null ? "" : fullName.trim());
        if ("en".equals(lang)) {
            src = PlayerAvatarLoader.stripAccents(src);
        }
        return MatchLineupData.PlayerEntry.extractShortName(src);
    }

    /**
     * Synchronously resolves missing Chinese player names in parallel (up to {@code timeoutMs})
     * BEFORE rendering the lineup screen so users never see English/Spanish names flash first.
     */
    public static void resolveChineseNamesBlocking(Context context, List<String> fullNames, long timeoutMs) {
        if (context == null || fullNames == null || fullNames.isEmpty()) return;
        if (!"zh".equals(getActiveLanguageCode())) return;

        final Context appContext = context.getApplicationContext();
        final SharedPreferences prefs = appContext.getSharedPreferences(PREFS_ZH, Context.MODE_PRIVATE);

        List<String> missing = new java.util.ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String n : fullNames) {
            if (n == null || n.trim().isEmpty()) continue;
            String trimmed = n.trim();
            if (!seen.add(trimmed)) continue;
            String key = keyOf(trimmed);
            if (ZH_MEMORY_CACHE.containsKey(key) || BUILTIN_ZH.containsKey(key)) continue;
            String saved = prefs.getString(key, null);
            if (saved != null && !saved.isEmpty()) {
                ZH_MEMORY_CACHE.put(key, saved);
            } else {
                missing.add(trimmed);
            }
        }
        if (missing.isEmpty()) return;

        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(missing.size());
        for (final String fullName : missing) {
            EXECUTOR.execute(() -> {
                try {
                    resolveSingleChineseName(fullName, prefs);
                } finally {
                    latch.countDown();
                }
            });
        }
        try {
            latch.await(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private static String resolveSingleChineseName(String fullName, SharedPreferences prefs) {
        String key = keyOf(fullName);
        String existing = ZH_MEMORY_CACHE.get(key);
        if (existing != null && !existing.isEmpty()) return existing;

        String zh = queryBaiduBaikeFootballer(fullName);
        if (zh == null) {
            String ascii = PlayerAvatarLoader.stripAccents(fullName);
            if (!ascii.equals(fullName)) {
                zh = queryBaiduBaikeFootballer(ascii);
            }
        }
        if (zh == null) {
            zh = queryMyMemoryZh(PlayerAvatarLoader.stripAccents(fullName));
        }
        if (zh != null && containsCjk(zh)) {
            String clean = cleanChinesePlayerName(zh);
            if (!clean.isEmpty()) {
                ZH_MEMORY_CACHE.put(key, clean);
                prefs.edit().putString(key, clean).apply();
                return clean;
            }
        }
        return null;
    }

    /**
     * In Chinese mode, asynchronously fetches any remaining Chinese footballer names
     * that did not complete within the initial blocking window.
     */
    public static void resolveChineseNamesAsync(Context context, List<String> fullNames, Callback callback) {
        if (context == null || fullNames == null || fullNames.isEmpty() || callback == null) return;
        if (!"zh".equals(getActiveLanguageCode())) return;

        final Context appContext = context.getApplicationContext();
        final SharedPreferences prefs = appContext.getSharedPreferences(PREFS_ZH, Context.MODE_PRIVATE);

        Set<String> unique = new LinkedHashSet<>();
        for (String n : fullNames) {
            if (n != null && !n.trim().isEmpty()) unique.add(n.trim());
        }

        for (final String fullName : unique) {
            final String key = keyOf(fullName);
            if (ZH_MEMORY_CACHE.containsKey(key) || BUILTIN_ZH.containsKey(key)) {
                continue;
            }
            String existing = prefs.getString(key, null);
            if (existing != null && !existing.isEmpty()) {
                ZH_MEMORY_CACHE.put(key, existing);
                final String found = existing;
                MainHolder.MAIN_HANDLER.post(() -> callback.onNameResolved(fullName, found));
                continue;
            }

            EXECUTOR.execute(() -> {
                String clean = resolveSingleChineseName(fullName, prefs);
                if (clean != null && !clean.isEmpty()) {
                    MainHolder.MAIN_HANDLER.post(() -> callback.onNameResolved(fullName, clean));
                }
            });
        }
    }

    private static String queryBaiduBaikeFootballer(String name) {
        try {
            String encoded = URLEncoder.encode(name, "UTF-8").replace("+", "%20");
            String url = "https://baike.baidu.com/api/openapi/BaikeLemmaCardApi?scope=103&format=json&appid=379020&bk_key=" + encoded;
            String raw = httpGet(url);
            if (raw == null || raw.isEmpty()) return null;
            JSONObject obj = new JSONObject(raw);
            String title = obj.optString("title", "").trim();
            String desc = obj.optString("desc", "").trim();
            if (title.isEmpty() || !containsCjk(title)) return null;
            if (!isChineseFootballerDesc(desc)) return null;
            return title;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String queryMyMemoryZh(String asciiName) {
        try {
            String encoded = URLEncoder.encode(asciiName, "UTF-8").replace("+", "%20");
            String url = "https://api.mymemory.translated.net/get?q=" + encoded + "&langpair=en%7Czh-CN";
            String raw = httpGet(url);
            if (raw == null || raw.isEmpty()) return null;
            JSONObject obj = new JSONObject(raw);
            JSONObject resp = obj.optJSONObject("responseData");
            if (resp == null) return null;
            String translated = resp.optString("translatedText", "").trim();
            if (translated.isEmpty() || !containsCjk(translated) || translated.length() > 18) return null;
            return translated;
        } catch (Exception ignored) {
            return null;
        }
    }

    public static boolean isChineseFootballerDesc(String desc) {
        if (desc == null || desc.isEmpty()) return false;
        return desc.contains("足球") || desc.contains("门将") || desc.contains("前锋")
                || desc.contains("中场") || desc.contains("后卫") || desc.contains("边锋")
                || desc.contains("球员");
    }

    public static boolean containsCjk(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x4E00 && ch <= 0x9FFF) return true;
        }
        return false;
    }

    public static String cleanChinesePlayerName(String raw) {
        if (raw == null) return "";
        String s = raw.trim()
                .replace("（", "(").replace("）", ")")
                .replaceAll("\\([^)]*\\)", "")
                .replace(" ", "·")
                .replace("・", "·")
                .replaceAll("·+", "·")
                .trim();
        if (s.startsWith("·")) s = s.substring(1);
        if (s.endsWith("·")) s = s.substring(0, s.length() - 1);
        return s.trim();
    }

    private static String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(3000);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
