package com.pitchboard.football.model;

import java.util.Arrays;
import java.util.List;

public class LeagueInfo {
    public final String code;
    public final String nameEn;
    public final String nameZh;

    public LeagueInfo(String code, String nameEn, String nameZh) {
        this.code = code;
        this.nameEn = nameEn;
        this.nameZh = nameZh;
    }

    public static List<LeagueInfo> topFiveLeagues() {
        return Arrays.asList(
                new LeagueInfo("eng.1", "Premier League", "英超"),
                new LeagueInfo("esp.1", "La Liga", "西甲"),
                new LeagueInfo("ger.1", "Bundesliga", "德甲"),
                new LeagueInfo("ita.1", "Serie A", "意甲"),
                new LeagueInfo("fra.1", "Ligue 1", "法甲")
        );
    }
}
