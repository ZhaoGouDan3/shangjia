package com.pitchboard.football.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MatchEvent {

    public static final String TYPE_GOAL = "GOAL";
    public static final String TYPE_YELLOW = "YELLOW";
    public static final String TYPE_RED = "RED";
    public static final String TYPE_CORNER = "CORNER";

    public static final String SIDE_HOME = "HOME";
    public static final String SIDE_AWAY = "AWAY";

    public final int minute;
    public final String type;
    public final String side;
    public final String teamName;
    public final String playerNote;

    public MatchEvent(int minute, String type, String side, String teamName, String playerNote) {
        this.minute = Math.max(0, minute);
        this.type = type;
        this.side = side;
        this.teamName = teamName == null ? "" : teamName;
        this.playerNote = playerNote == null ? "" : playerNote.trim();
    }

    public String getIcon() {
        switch (type) {
            case TYPE_GOAL:
                return "\u26BD";
            case TYPE_YELLOW:
                return "\uD83D\uDFE8";
            case TYPE_RED:
                return "\uD83D\uDFE5";
            case TYPE_CORNER:
                return "\uD83D\uDEA9";
            default:
                return "\u2022";
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("minute", minute);
        obj.put("type", type);
        obj.put("side", side);
        obj.put("teamName", teamName);
        obj.put("playerNote", playerNote);
        return obj;
    }

    public static MatchEvent fromJson(JSONObject obj) {
        return new MatchEvent(
                obj.optInt("minute", 0),
                obj.optString("type", TYPE_GOAL),
                obj.optString("side", SIDE_HOME),
                obj.optString("teamName", ""),
                obj.optString("playerNote", "")
        );
    }

    public static String listToJson(List<MatchEvent> events) {
        JSONArray arr = new JSONArray();
        if (events != null) {
            for (MatchEvent e : events) {
                try {
                    arr.put(e.toJson());
                } catch (JSONException ignored) {
                }
            }
        }
        return arr.toString();
    }

    public static List<MatchEvent> listFromJson(String json) {
        List<MatchEvent> list = new ArrayList<>();
        if (json == null || json.isEmpty()) {
            return list;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    list.add(fromJson(obj));
                }
            }
        } catch (JSONException ignored) {
        }
        return list;
    }
}
