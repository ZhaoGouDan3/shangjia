package com.pitchboard.football;

import android.app.Application;

import com.pitchboard.football.data.AppSettings;

public class PitchBoardApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppSettings.applySavedSettings(this);
    }
}
