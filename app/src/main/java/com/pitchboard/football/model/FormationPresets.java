package com.pitchboard.football.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Provides normalized [0..1] pitch coordinates for 5v5, 7v7, and 11v11 football formations.
 */
public final class FormationPresets {

    private FormationPresets() {
    }

    public static class PlayerToken {
        public final int number;
        public final boolean isHome;
        public final boolean isGoalkeeper;
        public String label;
        public final String avatarKey;
        public final int goals;
        public final int yellowCards;
        public final int redCards;
        public final boolean subbedIn;
        public final String subInMinute;
        public final boolean subbedOut;
        public final String subOutMinute;
        public float nx;
        public float ny;

        public PlayerToken(int number, boolean isHome, boolean isGoalkeeper, float nx, float ny) {
            this(number, isHome, isGoalkeeper, nx, ny, "", "", 0, 0, 0, false, "", false, "");
        }

        public PlayerToken(int number, boolean isHome, boolean isGoalkeeper, float nx, float ny, String label) {
            this(number, isHome, isGoalkeeper, nx, ny, label, "", 0, 0, 0, false, "", false, "");
        }

        public PlayerToken(int number, boolean isHome, boolean isGoalkeeper, float nx, float ny,
                           String label, String avatarKey) {
            this(number, isHome, isGoalkeeper, nx, ny, label, avatarKey, 0, 0, 0, false, "", false, "");
        }

        public PlayerToken(int number, boolean isHome, boolean isGoalkeeper, float nx, float ny,
                           String label, String avatarKey,
                           int goals, int yellowCards, int redCards,
                           boolean subbedIn, String subInMinute,
                           boolean subbedOut, String subOutMinute) {
            this.number = number;
            this.isHome = isHome;
            this.isGoalkeeper = isGoalkeeper;
            this.nx = nx;
            this.ny = ny;
            this.label = label == null ? "" : label;
            this.avatarKey = avatarKey == null ? "" : avatarKey;
            this.goals = Math.max(0, goals);
            this.yellowCards = Math.max(0, yellowCards);
            this.redCards = Math.max(0, redCards);
            this.subbedIn = subbedIn;
            this.subInMinute = subInMinute == null ? "" : subInMinute;
            this.subbedOut = subbedOut;
            this.subOutMinute = subOutMinute == null ? "" : subOutMinute;
        }
    }

    public static List<String> getFormationsForFormat(int playersPerSide) {
        if (playersPerSide == 5) {
            return Arrays.asList("1-2-1 Diamond", "2-2 Box");
        } else if (playersPerSide == 7) {
            return Arrays.asList("2-3-1", "3-2-1", "2-2-2");
        } else {
            return Arrays.asList("4-3-3", "4-4-2", "3-5-2", "4-2-3-1");
        }
    }

    public static List<PlayerToken> buildTokens(int playersPerSide, String formationName) {
        float[][] homeCoords = getHomeCoords(playersPerSide, formationName);
        List<PlayerToken> tokens = new ArrayList<>();
        // Home team occupies bottom half (attacking upward)
        for (int i = 0; i < homeCoords.length; i++) {
            float x = homeCoords[i][0];
            float y = homeCoords[i][1];
            tokens.add(new PlayerToken(i + 1, true, i == 0, x, y));
        }
        // Away team mirrored cleanly on top half (attacking downward)
        for (int i = 0; i < homeCoords.length; i++) {
            float x = 1.0f - homeCoords[i][0];
            float y = 1.0f - homeCoords[i][1];
            tokens.add(new PlayerToken(i + 1, false, i == 0, x, y));
        }
        return tokens;
    }

    private static float[][] getHomeCoords(int playersPerSide, String formationName) {
        if (playersPerSide == 5) {
            if ("2-2 Box".equals(formationName)) {
                return new float[][]{
                        {0.50f, 0.92f},
                        {0.30f, 0.77f}, {0.70f, 0.77f},
                        {0.32f, 0.58f}, {0.68f, 0.58f}
                };
            }
            // 1-2-1 Diamond
            return new float[][]{
                    {0.50f, 0.92f},
                    {0.50f, 0.79f},
                    {0.24f, 0.67f}, {0.76f, 0.67f},
                    {0.50f, 0.55f}
            };
        }

        if (playersPerSide == 7) {
            if ("3-2-1".equals(formationName)) {
                return new float[][]{
                        {0.50f, 0.93f},
                        {0.22f, 0.80f}, {0.50f, 0.82f}, {0.78f, 0.80f},
                        {0.34f, 0.66f}, {0.66f, 0.66f},
                        {0.50f, 0.54f}
                };
            }
            if ("2-2-2".equals(formationName)) {
                return new float[][]{
                        {0.50f, 0.93f},
                        {0.30f, 0.80f}, {0.70f, 0.80f},
                        {0.28f, 0.67f}, {0.72f, 0.67f},
                        {0.36f, 0.55f}, {0.64f, 0.55f}
                };
            }
            // Default 2-3-1
            return new float[][]{
                    {0.50f, 0.93f},
                    {0.32f, 0.81f}, {0.68f, 0.81f},
                    {0.20f, 0.67f}, {0.50f, 0.68f}, {0.80f, 0.67f},
                    {0.50f, 0.55f}
            };
        }

        // 11v11 presets
        if ("4-4-2".equals(formationName)) {
            return new float[][]{
                    {0.50f, 0.94f},
                    {0.16f, 0.82f}, {0.38f, 0.84f}, {0.62f, 0.84f}, {0.84f, 0.82f},
                    {0.18f, 0.68f}, {0.40f, 0.70f}, {0.60f, 0.70f}, {0.82f, 0.68f},
                    {0.38f, 0.55f}, {0.62f, 0.55f}
            };
        }
        if ("3-5-2".equals(formationName)) {
            return new float[][]{
                    {0.50f, 0.94f},
                    {0.25f, 0.83f}, {0.50f, 0.85f}, {0.75f, 0.83f},
                    {0.14f, 0.68f}, {0.34f, 0.71f}, {0.50f, 0.66f}, {0.66f, 0.71f}, {0.86f, 0.68f},
                    {0.38f, 0.55f}, {0.62f, 0.55f}
            };
        }
        if ("4-2-3-1".equals(formationName)) {
            return new float[][]{
                    {0.50f, 0.94f},
                    {0.16f, 0.83f}, {0.38f, 0.85f}, {0.62f, 0.85f}, {0.84f, 0.83f},
                    {0.37f, 0.73f}, {0.63f, 0.73f},
                    {0.20f, 0.62f}, {0.50f, 0.62f}, {0.80f, 0.62f},
                    {0.50f, 0.53f}
            };
        }
        // Default 4-3-3
        return new float[][]{
                {0.50f, 0.94f},
                {0.16f, 0.82f}, {0.38f, 0.84f}, {0.62f, 0.84f}, {0.84f, 0.82f},
                {0.28f, 0.69f}, {0.50f, 0.72f}, {0.72f, 0.69f},
                {0.22f, 0.56f}, {0.50f, 0.54f}, {0.78f, 0.56f}
        };
    }
}
