package com.pitchboard.football.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.pitchboard.football.model.MatchEvent;
import com.pitchboard.football.model.MatchRecord;

import java.util.ArrayList;
import java.util.List;

public class MatchDatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "pitchboard_local.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE_MATCHES = "matches";

    public MatchDatabaseHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_MATCHES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "home_team TEXT NOT NULL,"
                + "away_team TEXT NOT NULL,"
                + "home_score INTEGER NOT NULL,"
                + "away_score INTEGER NOT NULL,"
                + "duration_text TEXT NOT NULL,"
                + "timestamp_ms INTEGER NOT NULL,"
                + "events_json TEXT NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MATCHES);
        onCreate(db);
    }

    public long insertMatch(MatchRecord record) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("home_team", record.homeTeam);
        cv.put("away_team", record.awayTeam);
        cv.put("home_score", record.homeScore);
        cv.put("away_score", record.awayScore);
        cv.put("duration_text", record.durationText);
        cv.put("timestamp_ms", record.timestampMs);
        cv.put("events_json", MatchEvent.listToJson(record.events));
        return db.insert(TABLE_MATCHES, null, cv);
    }

    public List<MatchRecord> getAllMatches() {
        List<MatchRecord> results = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_MATCHES,
                null,
                null,
                null,
                null,
                null,
                "timestamp_ms DESC"
        )) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
                String homeTeam = cursor.getString(cursor.getColumnIndexOrThrow("home_team"));
                String awayTeam = cursor.getString(cursor.getColumnIndexOrThrow("away_team"));
                int homeScore = cursor.getInt(cursor.getColumnIndexOrThrow("home_score"));
                int awayScore = cursor.getInt(cursor.getColumnIndexOrThrow("away_score"));
                String durationText = cursor.getString(cursor.getColumnIndexOrThrow("duration_text"));
                long timestampMs = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp_ms"));
                String eventsJson = cursor.getString(cursor.getColumnIndexOrThrow("events_json"));
                results.add(new MatchRecord(
                        id,
                        homeTeam,
                        awayTeam,
                        homeScore,
                        awayScore,
                        durationText,
                        timestampMs,
                        MatchEvent.listFromJson(eventsJson)
                ));
            }
        }
        return results;
    }

    public void deleteMatch(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_MATCHES, "id = ?", new String[]{String.valueOf(id)});
    }
}
