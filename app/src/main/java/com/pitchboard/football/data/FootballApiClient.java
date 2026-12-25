package com.pitchboard.football.data;

import com.pitchboard.football.model.FormationPresets;
import com.pitchboard.football.model.LeagueMatch;
import com.pitchboard.football.model.LeagueRound;
import com.pitchboard.football.model.MatchLineupData;
import com.pitchboard.football.model.StandingRow;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 * Fetches live Top 5 European football standings, rounds, matches, and lineups
 * from public ESPN Web API endpoints without requiring any API key.
 */
public class FootballApiClient {

    private static final String BASE_V2 = "https://site.web.api.espn.com/apis/v2/sports/soccer/";
    private static final String BASE_SITE = "https://site.web.api.espn.com/apis/site/v2/sports/soccer/";
    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36";

    private static final Map<String, List<StandingRow>> standingsCache = new HashMap<>();
    private static final Map<String, List<LeagueRound>> roundsCache = new HashMap<>();
    private static final Map<String, List<LeagueMatch>> roundMatchesCache = new HashMap<>();
    private static final Map<String, MatchLineupData> lineupCache = new HashMap<>();

    public static void clearCacheForStandings(String leagueCode) {
        standingsCache.remove(leagueCode);
    }

    public static void clearCacheForRound(String leagueCode, LeagueRound round) {
        if (round != null) {
            roundMatchesCache.remove(leagueCode + ":" + round.getCacheKey());
        }
    }

    public static void clearCacheForLeague(String leagueCode) {
        standingsCache.remove(leagueCode);
        roundsCache.remove(leagueCode);
        List<String> keysToRemove = new ArrayList<>();
        for (String k : roundMatchesCache.keySet()) {
            if (k.startsWith(leagueCode + ":")) {
                keysToRemove.add(k);
            }
        }
        for (String k : keysToRemove) {
            roundMatchesCache.remove(k);
        }
    }

    public static List<StandingRow> getCachedStandings(String leagueCode) {
        List<StandingRow> cached = standingsCache.get(leagueCode);
        return cached != null ? new ArrayList<>(cached) : null;
    }

    public static List<LeagueRound> getCachedSeasonRounds(String leagueCode) {
        List<LeagueRound> cached = roundsCache.get(leagueCode);
        return cached != null ? new ArrayList<>(cached) : null;
    }

    public static List<LeagueMatch> getCachedRoundMatches(String leagueCode, LeagueRound round) {
        if (round == null) return null;
        List<LeagueMatch> cached = roundMatchesCache.get(leagueCode + ":" + round.getCacheKey());
        return cached != null ? new ArrayList<>(cached) : null;
    }

    public static List<StandingRow> fetchStandings(String leagueCode, boolean forceRefresh) throws IOException, JSONException {
        if (!forceRefresh && standingsCache.containsKey(leagueCode)) {
            return new ArrayList<>(standingsCache.get(leagueCode));
        }
        String raw = httpGet(BASE_V2 + leagueCode + "/standings");
        List<StandingRow> rows = parseStandingsJson(raw);
        if (!rows.isEmpty()) {
            standingsCache.put(leagueCode, new ArrayList<>(rows));
        }
        return rows;
    }

    public static List<LeagueRound> fetchSeasonRounds(String leagueCode, boolean forceRefresh) throws IOException, JSONException {
        if (!forceRefresh && roundsCache.containsKey(leagueCode)) {
            return new ArrayList<>(roundsCache.get(leagueCode));
        }
        String raw = httpGet(BASE_SITE + leagueCode + "/scoreboard");
        List<LeagueRound> rounds = parseCalendarToRounds(leagueCode, raw);
        if (!rounds.isEmpty()) {
            roundsCache.put(leagueCode, new ArrayList<>(rounds));
        }
        return rounds;
    }

    public static List<LeagueMatch> fetchRoundMatches(String leagueCode, LeagueRound round, boolean forceRefresh)
            throws IOException, JSONException {
        String cacheKey = leagueCode + ":" + round.getCacheKey();
        if (!forceRefresh && roundMatchesCache.containsKey(cacheKey)) {
            return new ArrayList<>(roundMatchesCache.get(cacheKey));
        }
        Map<String, LeagueMatch> dedup = new LinkedHashMap<>();
        for (String dateKey : round.dateKeys) {
            String raw = httpGet(BASE_SITE + leagueCode + "/scoreboard?dates=" + dateKey);
            List<LeagueMatch> dayMatches = parseScoreboardMatches(leagueCode, raw);
            for (LeagueMatch m : dayMatches) {
                dedup.put(m.eventId, m);
            }
        }
        List<LeagueMatch> result = new ArrayList<>(dedup.values());
        if (!result.isEmpty()) {
            roundMatchesCache.put(cacheKey, new ArrayList<>(result));
        }
        return result;
    }

    public static MatchLineupData fetchMatchLineup(String leagueCode, String eventId, boolean forceRefresh)
            throws IOException, JSONException {
        String key = leagueCode + ":" + eventId;
        if (!forceRefresh && lineupCache.containsKey(key)) {
            return lineupCache.get(key);
        }
        String raw = httpGet(BASE_SITE + leagueCode + "/summary?event=" + eventId);
        MatchLineupData data = parseMatchLineupJson(raw);
        lineupCache.put(key, data);
        return data;
    }

    public static int findBestDefaultRoundIndex(List<LeagueRound> rounds) {
        if (rounds == null || rounds.isEmpty()) return 0;
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
        String today = fmt.format(new Date());
        int lastPastIdx = 0;
        for (int i = 0; i < rounds.size(); i++) {
            List<String> dates = rounds.get(i).dateKeys;
            if (!dates.isEmpty() && dates.get(0).compareTo(today) <= 0) {
                lastPastIdx = i;
            }
        }
        return lastPastIdx;
    }

    public static List<StandingRow> parseStandingsJson(String raw) throws JSONException {
        List<StandingRow> rows = new ArrayList<>();
        JSONObject root = new JSONObject(raw);
        JSONArray children = root.optJSONArray("children");
        if (children == null || children.length() == 0) return rows;

        JSONObject standingsObj = children.getJSONObject(0).optJSONObject("standings");
        if (standingsObj == null) return rows;

        JSONArray entries = standingsObj.optJSONArray("entries");
        if (entries == null) return rows;

        for (int i = 0; i < entries.length(); i++) {
            JSONObject entry = entries.getJSONObject(i);
            JSONObject team = entry.optJSONObject("team");
            String displayName = team != null ? team.optString("displayName", "-") : "-";
            String shortName = team != null ? team.optString("shortDisplayName", displayName) : displayName;
            String logoUrl = extractLogoUrl(team);

            int rank = i + 1;
            int played = 0, wins = 0, draws = 0, losses = 0, points = 0;
            String gd = "0";

            JSONArray stats = entry.optJSONArray("stats");
            if (stats != null) {
                for (int j = 0; j < stats.length(); j++) {
                    JSONObject st = stats.getJSONObject(j);
                    String name = st.optString("name", "");
                    switch (name) {
                        case "rank":
                            rank = (int) Math.round(st.optDouble("value", rank));
                            break;
                        case "gamesPlayed":
                            played = (int) Math.round(st.optDouble("value", 0));
                            break;
                        case "wins":
                            wins = (int) Math.round(st.optDouble("value", 0));
                            break;
                        case "ties":
                            draws = (int) Math.round(st.optDouble("value", 0));
                            break;
                        case "losses":
                            losses = (int) Math.round(st.optDouble("value", 0));
                            break;
                        case "points":
                            points = (int) Math.round(st.optDouble("value", 0));
                            break;
                        case "pointDifferential":
                            gd = st.optString("displayValue", String.valueOf((int) Math.round(st.optDouble("value", 0))));
                            break;
                        default:
                            break;
                    }
                }
            }
            rows.add(new StandingRow(rank, displayName, shortName, logoUrl, played, wins, draws, losses, gd, points));
        }

        Collections.sort(rows, Comparator.comparingInt(a -> a.rank));
        return rows;
    }

    private static class DateBucket {
        final boolean isWeekend;
        final List<String> dateKeys = new ArrayList<>();

        DateBucket(boolean isWeekend) {
            this.isWeekend = isWeekend;
        }
    }

    private static int standardRoundsForLeague(String leagueCode) {
        if ("ger.1".equals(leagueCode) || "fra.1".equals(leagueCode)) {
            return 34;
        }
        return 38;
    }

    public static List<LeagueRound> parseCalendarToRounds(String leagueCode, String raw) throws JSONException {
        JSONObject root = new JSONObject(raw);
        JSONArray leagues = root.optJSONArray("leagues");
        if (leagues == null || leagues.length() == 0) return new ArrayList<>();
        JSONArray cal = leagues.getJSONObject(0).optJSONArray("calendar");
        if (cal == null || cal.length() == 0) return new ArrayList<>();

        List<String> sortedDateKeys = new ArrayList<>();
        for (int i = 0; i < cal.length(); i++) {
            String iso = cal.optString(i, "");
            if (iso.length() >= 10) {
                String key = iso.substring(0, 10).replace("-", "");
                if (!sortedDateKeys.contains(key)) {
                    sortedDateKeys.add(key);
                }
            }
        }
        return groupDateKeysToRounds(leagueCode, sortedDateKeys);
    }

    public static List<LeagueRound> groupDateKeysToRounds(String leagueCode, List<String> rawDateKeys) {
        List<LeagueRound> rounds = new ArrayList<>();
        if (rawDateKeys == null || rawDateKeys.isEmpty()) return rounds;
        List<String> sortedDateKeys = new ArrayList<>(rawDateKeys);
        Collections.sort(sortedDateKeys);

        // Group dates into European matchweek buckets:
        // Weekend matchweek = Friday -> Monday; Midweek matchweek = Tuesday -> Thursday
        SimpleDateFormat df = new SimpleDateFormat("yyyyMMdd", Locale.US);
        df.setTimeZone(TimeZone.getTimeZone("UTC"));
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));

        Map<String, DateBucket> bucketMap = new LinkedHashMap<>();
        for (String dk : sortedDateKeys) {
            Date dt;
            try {
                dt = df.parse(dk);
            } catch (ParseException e) {
                continue;
            }
            if (dt == null) continue;
            c.setTime(dt);
            // Calendar: SUN=1, MON=2, TUE=3, WED=4, THU=5, FRI=6, SAT=7
            int dow = c.get(Calendar.DAY_OF_WEEK);
            boolean isWeekend = (dow == Calendar.FRIDAY || dow == Calendar.SATURDAY
                    || dow == Calendar.SUNDAY || dow == Calendar.MONDAY);
            int daysSinceAnchor;
            if (isWeekend) {
                // Distance back to Friday: Fri=0, Sat=1, Sun=2, Mon=3
                daysSinceAnchor = (dow - Calendar.FRIDAY + 7) % 7;
            } else {
                // Distance back to Tuesday: Tue=0, Wed=1, Thu=2
                daysSinceAnchor = dow - Calendar.TUESDAY;
            }
            c.add(Calendar.DAY_OF_MONTH, -daysSinceAnchor);
            String anchorKey = df.format(c.getTime()) + (isWeekend ? "_W" : "_M");

            DateBucket bucket = bucketMap.get(anchorKey);
            if (bucket == null) {
                bucket = new DateBucket(isWeekend);
                bucketMap.put(anchorKey, bucket);
            }
            bucket.dateKeys.add(dk);
        }

        // Merge standalone Thursday opener into immediately following Friday-Monday weekend round
        List<DateBucket> rawList = new ArrayList<>(bucketMap.values());
        List<DateBucket> merged = new ArrayList<>();
        for (int i = 0; i < rawList.size(); i++) {
            DateBucket cur = rawList.get(i);
            if (!cur.isWeekend && cur.dateKeys.size() == 1
                    && i + 1 < rawList.size() && rawList.get(i + 1).isWeekend) {
                try {
                    Date d1 = df.parse(cur.dateKeys.get(0));
                    Date d2 = df.parse(rawList.get(i + 1).dateKeys.get(0));
                    if (d1 != null && d2 != null) {
                        c.setTime(d1);
                        long diffDays = (d2.getTime() - d1.getTime()) / (1000L * 60L * 60L * 24L);
                        if (c.get(Calendar.DAY_OF_WEEK) == Calendar.THURSDAY && diffDays == 1) {
                            rawList.get(i + 1).dateKeys.add(0, cur.dateKeys.get(0));
                            continue;
                        }
                    }
                } catch (ParseException ignored) {
                }
            }
            merged.add(cur);
        }

        int stdCount = standardRoundsForLeague(leagueCode);
        boolean hasExtraCatchUps = merged.size() > stdCount;
        int roundNum = 1;
        int catchUpNum = 1;

        for (DateBucket b : merged) {
            if (hasExtraCatchUps && !b.isWeekend && b.dateKeys.size() == 1) {
                rounds.add(makeRound(catchUpNum++, b.dateKeys, true));
            } else {
                rounds.add(makeRound(roundNum++, b.dateKeys, false));
            }
        }
        return rounds;
    }

    private static LeagueRound makeRound(int num, List<String> keys, boolean isCatchUp) {
        String first = keys.get(0);
        String last = keys.get(keys.size() - 1);
        String label = formatMmDd(first);
        if (!first.equals(last)) {
            label = label + " - " + formatMmDd(last);
        }
        return new LeagueRound(num, keys, label, isCatchUp);
    }

    private static String formatMmDd(String yyyymmdd) {
        if (yyyymmdd == null || yyyymmdd.length() < 8) return "";
        return yyyymmdd.substring(4, 6) + "/" + yyyymmdd.substring(6, 8);
    }

    public static List<LeagueMatch> parseScoreboardMatches(String leagueCode, String raw) throws JSONException {
        List<LeagueMatch> list = new ArrayList<>();
        JSONObject root = new JSONObject(raw);
        JSONArray events = root.optJSONArray("events");
        if (events == null) return list;

        for (int i = 0; i < events.length(); i++) {
            JSONObject ev = events.getJSONObject(i);
            String eventId = ev.optString("id", "");
            String isoDate = ev.optString("date", "");
            JSONArray comps = ev.optJSONArray("competitions");
            if (comps == null || comps.length() == 0) continue;
            JSONObject comp = comps.getJSONObject(0);

            String homeTeam = "Home", awayTeam = "Away";
            String homeLogo = "", awayLogo = "";
            String homeScore = "-", awayScore = "-";
            JSONArray competitors = comp.optJSONArray("competitors");
            if (competitors != null) {
                for (int j = 0; j < competitors.length(); j++) {
                    JSONObject c = competitors.getJSONObject(j);
                    String ha = c.optString("homeAway", "");
                    JSONObject t = c.optJSONObject("team");
                    String tName = t != null ? t.optString("shortDisplayName", t.optString("displayName", "")) : "";
                    String tLogo = extractLogoUrl(t);
                    String score = c.optString("score", "0");
                    if ("home".equals(ha)) {
                        homeTeam = tName;
                        homeLogo = tLogo;
                        homeScore = score;
                    } else if ("away".equals(ha)) {
                        awayTeam = tName;
                        awayLogo = tLogo;
                        awayScore = score;
                    }
                }
            }

            JSONObject status = comp.optJSONObject("status");
            JSONObject statusType = status != null ? status.optJSONObject("type") : null;
            String state = statusType != null ? statusType.optString("state", "pre") : "pre";
            String detail = statusType != null ? statusType.optString("shortDetail", "") : "";
            if ("pre".equals(state)) {
                homeScore = "-";
                awayScore = "-";
            }

            list.add(new LeagueMatch(
                    eventId,
                    leagueCode,
                    homeTeam,
                    awayTeam,
                    homeLogo,
                    awayLogo,
                    homeScore,
                    awayScore,
                    state,
                    detail,
                    formatLocalKickoff(isoDate)
            ));
        }
        return list;
    }

    public static MatchLineupData parseMatchLineupJson(String raw) throws JSONException {
        JSONObject root = new JSONObject(raw);

        // Extract exact substitution minutes from keyEvents (keyed by athleteId and displayName)
        Map<String, String> subInById = new HashMap<>();
        Map<String, String> subOutById = new HashMap<>();
        Map<String, String> subInByName = new HashMap<>();
        Map<String, String> subOutByName = new HashMap<>();
        JSONArray keyEvents = root.optJSONArray("keyEvents");
        if (keyEvents != null) {
            for (int i = 0; i < keyEvents.length(); i++) {
                JSONObject ev = keyEvents.optJSONObject(i);
                if (ev == null) continue;
                JSONObject typeObj = ev.optJSONObject("type");
                String typeText = typeObj != null ? typeObj.optString("text", "") : "";
                if (!typeText.toLowerCase(Locale.US).contains("substitution")) continue;

                JSONObject clockObj = ev.optJSONObject("clock");
                String clock = clockObj != null ? clockObj.optString("displayValue", "") : "";
                JSONArray participants = ev.optJSONArray("participants");
                if (participants == null) continue;

                if (participants.length() >= 1) {
                    JSONObject pIn = participants.optJSONObject(0);
                    JSONObject athIn = pIn != null ? pIn.optJSONObject("athlete") : null;
                    if (athIn != null) {
                        String id = athIn.optString("id", "");
                        String dn = athIn.optString("displayName", "").trim().toLowerCase(Locale.ROOT);
                        if (!id.isEmpty()) subInById.put(id, clock);
                        if (!dn.isEmpty()) subInByName.put(dn, clock);
                    }
                }
                if (participants.length() >= 2) {
                    JSONObject pOut = participants.optJSONObject(1);
                    JSONObject athOut = pOut != null ? pOut.optJSONObject("athlete") : null;
                    if (athOut != null) {
                        String id = athOut.optString("id", "");
                        String dn = athOut.optString("displayName", "").trim().toLowerCase(Locale.ROOT);
                        if (!id.isEmpty()) subOutById.put(id, clock);
                        if (!dn.isEmpty()) subOutByName.put(dn, clock);
                    }
                }
            }
        }

        JSONArray rosters = root.optJSONArray("rosters");
        MatchLineupData.TeamLineup home = null;
        MatchLineupData.TeamLineup away = null;

        if (rosters != null) {
            for (int i = 0; i < rosters.length(); i++) {
                JSONObject r = rosters.getJSONObject(i);
                boolean isHome = "home".equalsIgnoreCase(r.optString("homeAway", ""));
                JSONObject teamObj = r.optJSONObject("team");
                String teamName = teamObj != null ? teamObj.optString("displayName", "") : "";
                String teamLogo = extractLogoUrl(teamObj);
                String formation = r.optString("formation", "");

                List<MatchLineupData.PlayerEntry> starters = new ArrayList<>();
                List<MatchLineupData.PlayerEntry> subs = new ArrayList<>();

                JSONArray players = r.optJSONArray("roster");
                if (players != null) {
                    for (int j = 0; j < players.length(); j++) {
                        JSONObject p = players.getJSONObject(j);
                        boolean isStarter = p.optBoolean("starter", false);
                        boolean subbedIn = p.optBoolean("subbedIn", false);
                        boolean subbedOut = p.optBoolean("subbedOut", false);
                        String jersey = p.optString("jersey", "");
                        int place = p.optInt("formationPlace", 0);
                        JSONObject ath = p.optJSONObject("athlete");
                        String athleteId = ath != null ? ath.optString("id", "") : "";
                        String pName = ath != null
                                ? ath.optString("shortName", ath.optString("displayName", ""))
                                : "";
                        String pFullName = ath != null
                                ? ath.optString("fullName", ath.optString("displayName", pName))
                                : pName;
                        String pDisplayLower = ath != null
                                ? ath.optString("displayName", pFullName).trim().toLowerCase(Locale.ROOT)
                                : pFullName.trim().toLowerCase(Locale.ROOT);
                        JSONObject pos = p.optJSONObject("position");
                        String posAbbr = pos != null ? pos.optString("abbreviation", "") : "";

                        int goals = 0;
                        int yellowCards = 0;
                        int redCards = 0;
                        JSONArray stats = p.optJSONArray("stats");
                        if (stats != null) {
                            for (int s = 0; s < stats.length(); s++) {
                                JSONObject st = stats.optJSONObject(s);
                                if (st == null) continue;
                                String sName = st.optString("name", "");
                                int val = (int) Math.round(st.optDouble("value", 0));
                                if ("totalGoals".equals(sName)) goals = val;
                                else if ("yellowCards".equals(sName)) yellowCards = val;
                                else if ("redCards".equals(sName)) redCards = val;
                            }
                        }

                        String subInMin = subInById.get(athleteId);
                        if (subInMin == null) subInMin = subInByName.get(pDisplayLower);
                        String subOutMin = subOutById.get(athleteId);
                        if (subOutMin == null) subOutMin = subOutByName.get(pDisplayLower);

                        // Fallback to player's own plays array if keyEvents missed a clock
                        JSONArray plays = p.optJSONArray("plays");
                        if (plays != null) {
                            for (int k = 0; k < plays.length(); k++) {
                                JSONObject pl = plays.optJSONObject(k);
                                if (pl == null) continue;
                                boolean isSubPlay = pl.optBoolean("substitution", false);
                                JSONObject clk = pl.optJSONObject("clock");
                                String clkVal = clk != null ? clk.optString("displayValue", "") : "";
                                if (isSubPlay && !clkVal.isEmpty()) {
                                    if (subbedIn && (subInMin == null || subInMin.isEmpty())) {
                                        subInMin = clkVal;
                                    } else if (subbedOut && (subOutMin == null || subOutMin.isEmpty())) {
                                        subOutMin = clkVal;
                                    }
                                }
                            }
                        }

                        MatchLineupData.PlayerEntry pe = new MatchLineupData.PlayerEntry(
                                athleteId, jersey, pName, pFullName, posAbbr, place, isStarter,
                                goals, yellowCards, redCards,
                                subbedIn, subInMin == null ? "" : subInMin,
                                subbedOut, subOutMin == null ? "" : subOutMin
                        );
                        if (isStarter) starters.add(pe);
                        else subs.add(pe);
                    }
                }
                MatchLineupData.TeamLineup tl = new MatchLineupData.TeamLineup(
                        teamName, teamLogo, isHome, formation, starters, subs
                );
                if (isHome) home = tl;
                else away = tl;
            }
        }
        return new MatchLineupData(home, away);
    }

    /**
     * Dynamically maps any real formation string (e.g. "4-2-3-1", "3-4-2-1", "4-3-3")
     * and starting 11 player list into normalized pitch tokens [0..1, 0..1].
     */
    public static List<FormationPresets.PlayerToken> buildLineupTokens(MatchLineupData data) {
        List<FormationPresets.PlayerToken> result = new ArrayList<>();
        if (data == null) return result;
        if (data.home != null && !data.home.starters.isEmpty()) {
            result.addAll(layoutTeamOnHalf(data.home, true));
        }
        if (data.away != null && !data.away.starters.isEmpty()) {
            result.addAll(layoutTeamOnHalf(data.away, false));
        }
        return result;
    }

    private static List<FormationPresets.PlayerToken> layoutTeamOnHalf(
            MatchLineupData.TeamLineup team, boolean isHome
    ) {
        List<FormationPresets.PlayerToken> out = new ArrayList<>();
        List<MatchLineupData.PlayerEntry> starters = new ArrayList<>(team.starters);

        // Identify goalkeeper first
        MatchLineupData.PlayerEntry gk = null;
        for (MatchLineupData.PlayerEntry p : starters) {
            if ("G".equalsIgnoreCase(p.position) || "GK".equalsIgnoreCase(p.position) || p.formationPlace == 1) {
                gk = p;
                break;
            }
        }
        if (gk == null && !starters.isEmpty()) {
            gk = starters.get(0);
        }

        List<MatchLineupData.PlayerEntry> outfield = new ArrayList<>();
        for (MatchLineupData.PlayerEntry p : starters) {
            if (p != gk) outfield.add(p);
        }

        // Parse formation rows (e.g. "4-2-3-1" -> [4, 2, 3, 1])
        List<Integer> rowCounts = parseFormationRows(team.formation, outfield.size());

        // Sort outfield players from defensive lines -> attacking lines, and left -> right within each line
        Collections.sort(outfield, (a, b) -> {
            int depthCmp = Integer.compare(positionDepthRank(a.position), positionDepthRank(b.position));
            if (depthCmp != 0) return depthCmp;
            return Integer.compare(positionLateralRank(a.position), positionLateralRank(b.position));
        });

        // Place Goalkeeper with room for name label inside the pitch
        if (gk != null) {
            float gkY = isHome ? 0.925f : 0.06f;
            out.add(makeToken(gk, isHome, true, 0.50f, gkY));
        }

        // Distribute outfield lines evenly between defense and midfield/attack
        int numRows = rowCounts.size();
        int cursor = 0;
        for (int r = 0; r < numRows && cursor < outfield.size(); r++) {
            int count = Math.min(rowCounts.get(r), outfield.size() - cursor);
            List<MatchLineupData.PlayerEntry> rowPlayers = new ArrayList<>(outfield.subList(cursor, cursor + count));
            cursor += count;

            // Sort players within this tactical line left-to-right
            Collections.sort(rowPlayers, Comparator.comparingInt(p -> positionLateralRank(p.position)));

            // Depth fraction 0 (back line) .. 1 (front line)
            float frac = numRows == 1 ? 0.5f : (float) r / (numRows - 1);
            // Home spans y = 0.815 (defense) -> 0.555 (striker); Away spans y = 0.175 -> 0.430
            float y = isHome ? (0.815f - frac * 0.26f) : (0.175f + frac * 0.255f);

            for (int c = 0; c < count; c++) {
                float x = computeRowX(c, count);
                if (!isHome) x = 1.0f - x; // Away team faces downward so left/right mirror
                out.add(makeToken(rowPlayers.get(c), isHome, false, x, y));
            }
        }

        return out;
    }

    /**
     * Computes evenly distributed, tactically centered horizontal x coordinates [0..1]
     * for a formation line of {@code count} players:
     * - 1 player: centered [0.50]
     * - 2 players: half-spaces [0.34, 0.66] instead of pushed to the touchlines
     * - 3 players: balanced channels [0.23, 0.50, 0.77]
     * - 4 players: full pitch width [0.15, 0.383, 0.617, 0.85]
     * - 5+ players: full pitch width [0.12 .. 0.88]
     */
    public static float computeRowX(int index, int count) {
        if (count <= 1) return 0.50f;
        float margin;
        if (count == 2) {
            margin = 0.34f;
        } else if (count == 3) {
            margin = 0.23f;
        } else if (count == 4) {
            margin = 0.15f;
        } else {
            margin = 0.12f;
        }
        float span = 1.0f - 2.0f * margin;
        return margin + (span * index / (count - 1));
    }

    private static FormationPresets.PlayerToken makeToken(
            MatchLineupData.PlayerEntry p, boolean isHome, boolean isGk, float nx, float ny
    ) {
        int num = 0;
        try {
            num = Integer.parseInt(p.jersey.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException ignored) {
        }
        String localizedShort = PlayerNameLocalizer.getImmediatePitchShortName(p.fullName, p.name);
        String pitchLabel = MatchLineupData.PlayerEntry.formatPitchLabel(localizedShort, p.jersey);
        return new FormationPresets.PlayerToken(
                num, isHome, isGk, nx, ny,
                pitchLabel, p.fullName,
                p.goals, p.yellowCards, p.redCards,
                p.subbedIn, p.subInMinute,
                p.subbedOut, p.subOutMinute
        );
    }

    public static List<Integer> parseFormationRows(String formation, int expectedOutfield) {
        List<Integer> rows = new ArrayList<>();
        if (formation != null && !formation.trim().isEmpty()) {
            String[] parts = formation.trim().split("-");
            int sum = 0;
            for (String s : parts) {
                try {
                    int n = Integer.parseInt(s.trim());
                    if (n > 0) {
                        rows.add(n);
                        sum += n;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            if (sum == expectedOutfield && !rows.isEmpty()) {
                return rows;
            }
        }
        // Fallback default for 10 outfield players
        rows.clear();
        if (expectedOutfield == 10) {
            rows.add(4);
            rows.add(3);
            rows.add(3);
        } else if (expectedOutfield > 0) {
            rows.add(expectedOutfield);
        }
        return rows;
    }

    private static int positionDepthRank(String pos) {
        if (pos == null) return 3;
        String u = pos.toUpperCase(Locale.US);
        if (u.startsWith("LB") || u.startsWith("RB") || u.startsWith("CD") || u.startsWith("CB") || u.equals("D") || u.contains("WB")) {
            return 1; // Defenders
        }
        if (u.startsWith("DM") || u.equals("CDM")) {
            return 2; // Defensive mids
        }
        if (u.equals("LM") || u.equals("RM") || u.startsWith("CM") || u.equals("M")) {
            return 3; // Central/wide mids
        }
        if (u.startsWith("AM") || u.equals("LW") || u.equals("RW") || u.equals("CAM")) {
            return 4; // Attacking mids / wingers
        }
        if (u.equals("F") || u.startsWith("CF") || u.startsWith("ST") || u.startsWith("FW")) {
            return 5; // Forwards
        }
        return 3;
    }

    private static int positionLateralRank(String pos) {
        if (pos == null) return 0;
        String u = pos.toUpperCase(Locale.US);
        if (u.equals("LB") || u.equals("LWB") || u.equals("LM") || u.equals("LW") || u.endsWith("-L")) {
            return u.startsWith("CD") || u.startsWith("CB") || u.startsWith("CM") ? -1 : -2;
        }
        if (u.equals("RB") || u.equals("RWB") || u.equals("RM") || u.equals("RW") || u.endsWith("-R")) {
            return u.startsWith("CD") || u.startsWith("CB") || u.startsWith("CM") ? 1 : 2;
        }
        return 0;
    }

    private static String formatLocalKickoff(String isoDate) {
        if (isoDate == null || isoDate.length() < 16) return "";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = in.parse(isoDate.substring(0, 16));
            if (d != null) {
                SimpleDateFormat out = new SimpleDateFormat("MM/dd HH:mm", Locale.getDefault());
                return out.format(d);
            }
        } catch (ParseException ignored) {
        }
        return isoDate.substring(5, 16).replace("T", " ");
    }

    private static String extractLogoUrl(JSONObject teamObj) {
        if (teamObj == null) return "";
        String direct = teamObj.optString("logo", "");
        if (!direct.isEmpty()) return direct;
        JSONArray logos = teamObj.optJSONArray("logos");
        if (logos != null && logos.length() > 0) {
            JSONObject first = logos.optJSONObject(0);
            if (first != null) {
                return first.optString("href", "");
            }
        }
        return "";
    }

    private static String httpGet(String urlStr) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "application/json");

        int status = conn.getResponseCode();
        InputStream stream = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
        if (stream == null) {
            conn.disconnect();
            throw new IOException("HTTP " + status);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        } finally {
            conn.disconnect();
        }
        if (status < 200 || status >= 300) {
            throw new IOException("HTTP " + status);
        }
        return sb.toString();
    }
}
