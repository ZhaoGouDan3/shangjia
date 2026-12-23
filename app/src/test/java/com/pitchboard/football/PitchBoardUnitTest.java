package com.pitchboard.football;

import com.pitchboard.football.data.AppSettings;
import com.pitchboard.football.data.FootballApiClient;
import com.pitchboard.football.data.PlayerAvatarLoader;
import com.pitchboard.football.data.PlayerNameLocalizer;
import com.pitchboard.football.data.TeamNameLocalizer;
import com.pitchboard.football.model.FormationPresets;
import com.pitchboard.football.model.LeagueRound;
import com.pitchboard.football.model.MatchEvent;
import com.pitchboard.football.model.MatchLineupData;
import com.pitchboard.football.model.MatchRecord;
import com.pitchboard.football.ui.ScoreboardFragment;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PitchBoardUnitTest {

    @Test
    public void formatClockFormatsMinutesAndSeconds() {
        assertEquals("00:00", ScoreboardFragment.formatClock(0));
        assertEquals("01:05", ScoreboardFragment.formatClock(65));
        assertEquals("45:00", ScoreboardFragment.formatClock(2700));
        assertEquals("90:30", ScoreboardFragment.formatClock(5430));
    }

    @Test
    public void formationPresetsReturnExactPlayerCounts() {
        List<FormationPresets.PlayerToken> five = FormationPresets.buildTokens(5, "1-2-1 Diamond");
        assertEquals(10, five.size());

        List<FormationPresets.PlayerToken> seven = FormationPresets.buildTokens(7, "2-3-1");
        assertEquals(14, seven.size());

        List<FormationPresets.PlayerToken> eleven = FormationPresets.buildTokens(11, "4-3-3");
        assertEquals(22, eleven.size());

        for (FormationPresets.PlayerToken token : eleven) {
            assertTrue(token.nx >= 0f && token.nx <= 1f);
            assertTrue(token.ny >= 0f && token.ny <= 1f);
        }
    }

    @Test
    public void matchRecordComputesTotalGoalsAndSummary() {
        MatchEvent goal = new MatchEvent(23, MatchEvent.TYPE_GOAL, MatchEvent.SIDE_HOME, "Home FC", "#10");
        MatchRecord record = new MatchRecord(
                1L, "Home FC", "Away Utd", 2, 1, "90:00",
                1797990000000L, Collections.singletonList(goal)
        );
        assertEquals(3, record.getTotalGoals());
        String summary = record.formatShareSummary();
        assertTrue(summary.contains("Home FC 2 - 1 Away Utd"));
        assertTrue(summary.contains("23'"));
        assertTrue(summary.contains("#10"));
    }

    @Test
    public void dynamicFormationParserHandlesRealFormations() {
        assertEquals(Arrays.asList(4, 2, 3, 1), FootballApiClient.parseFormationRows("4-2-3-1", 10));
        assertEquals(Arrays.asList(3, 5, 2), FootballApiClient.parseFormationRows("3-5-2", 10));
        assertEquals(Arrays.asList(4, 3, 3), FootballApiClient.parseFormationRows("", 10));

        List<MatchLineupData.PlayerEntry> homeStarters = new ArrayList<>();
        homeStarters.add(new MatchLineupData.PlayerEntry("1", "E. Martinez", "G", 1, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("2", "M. Gusto", "RB", 2, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("5", "L. Colwill", "CD-L", 6, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("4", "J. Acheampong", "CD-R", 5, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("3", "P. Chavarria", "LB", 3, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("6", "R. Lavia", "LM", 4, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("8", "M. Caicedo", "RM", 8, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("11", "P. Neto", "AM-L", 11, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("10", "M. Rogers", "AM", 10, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("7", "Estevao", "AM-R", 7, true));
        homeStarters.add(new MatchLineupData.PlayerEntry("9", "D. Welbeck", "F", 9, true));

        MatchLineupData lineup = new MatchLineupData(
                new MatchLineupData.TeamLineup("Chelsea", "", true, "4-2-3-1", homeStarters, Collections.emptyList()),
                null
        );
        List<FormationPresets.PlayerToken> tokens = FootballApiClient.buildLineupTokens(lineup);
        assertEquals(11, tokens.size());
        for (FormationPresets.PlayerToken t : tokens) {
            assertTrue(t.nx >= 0f && t.nx <= 1f);
            assertTrue(t.ny >= 0.50f && t.ny <= 1f);
        }
        // Verify 2-player line (double pivot) sits in half-spaces [0.34, 0.66], not touchlines
        assertEquals(0.34f, FootballApiClient.computeRowX(0, 2), 0.001f);
        assertEquals(0.66f, FootballApiClient.computeRowX(1, 2), 0.001f);
        assertEquals(0.50f, FootballApiClient.computeRowX(0, 1), 0.001f);
        assertEquals(0.23f, FootballApiClient.computeRowX(0, 3), 0.001f);
        assertEquals(0.50f, FootballApiClient.computeRowX(1, 3), 0.001f);
        assertEquals(0.77f, FootballApiClient.computeRowX(2, 3), 0.001f);
    }

    @Test
    public void calendarGroupingKeepsFridayToMondayTogether() {
        List<String> keys = Arrays.asList(
                "20261021",
                "20261023", "20261024", "20261025", "20261026",
                "20261030", "20261031", "20261101", "20261102"
        );
        List<LeagueRound> rounds = FootballApiClient.groupDateKeysToRounds("esp.1", keys);
        assertEquals(3, rounds.size());
        // 10/23 (Fri) - 10/26 (Mon) must stay intact as 4 days (never split Monday off)
        assertEquals(4, rounds.get(1).dateKeys.size());
        assertEquals("10/23 - 10/26", rounds.get(1).dateRangeLabel);
        assertEquals(4, rounds.get(2).dateKeys.size());
        assertEquals("10/30 - 11/02", rounds.get(2).dateRangeLabel);
    }

    @Test
    public void teamNameLocalizerTranslatesAcrossLanguages() {
        assertEquals("阿森纳", TeamNameLocalizer.localize("Arsenal", Locale.SIMPLIFIED_CHINESE));
        assertEquals("拜仁慕尼黑", TeamNameLocalizer.localize("Bayern Munich", Locale.SIMPLIFIED_CHINESE));
        assertEquals("Bayern de Múnich", TeamNameLocalizer.localize("Bayern Munich", new Locale("es")));
        assertEquals("Bayern de Munique", TeamNameLocalizer.localize("Bayern Munich", new Locale("pt")));
        assertEquals("Inter de Milão", TeamNameLocalizer.localize("Inter Milan", new Locale("pt")));
        assertEquals("Arsenal", TeamNameLocalizer.localize("Arsenal", Locale.ENGLISH));
    }

    @Test
    public void appSettingsNormalizesLanguageTags() {
        assertEquals(AppSettings.LANG_SYSTEM, AppSettings.normalizeTag(""));
        assertEquals(AppSettings.LANG_SYSTEM, AppSettings.normalizeTag(null));
        assertEquals(AppSettings.LANG_ZH, AppSettings.normalizeTag("zh-Hans-CN"));
        assertEquals(AppSettings.LANG_ES, AppSettings.normalizeTag("es-ES"));
        assertEquals(AppSettings.LANG_PT, AppSettings.normalizeTag("pt-BR"));
        assertEquals(AppSettings.LANG_EN, AppSettings.normalizeTag("en-US"));
    }

    @Test
    public void playerPitchLabelAndAvatarFilterWorkCorrectly() {
        MatchLineupData.PlayerEntry p = new MatchLineupData.PlayerEntry("14", "A. Laporte", "Aymeric Laporte", "CD-L", 6, true);
        assertEquals("Laporte·14", p.getPitchLabel());
        assertEquals("Aymeric Laporte", p.fullName);

        assertEquals("Unai Simon", PlayerAvatarLoader.stripAccents("Unai Simón"));
        assertTrue(PlayerAvatarLoader.teamsMatch(
                PlayerAvatarLoader.normalizeForMatch("Athletic Club"),
                PlayerAvatarLoader.normalizeForMatch("Athletic Bilbao")));
        assertTrue(PlayerAvatarLoader.teamsMatch(
                PlayerAvatarLoader.normalizeForMatch("Real Betis"),
                PlayerAvatarLoader.normalizeForMatch("Real Betis")));
        assertFalse(PlayerAvatarLoader.teamsMatch(
                PlayerAvatarLoader.normalizeForMatch("Real Betis"),
                PlayerAvatarLoader.normalizeForMatch("Bayern Munich")));

        // Verify multilingual player name localization (zh / en / es)
        assertEquals("乌奈·西蒙", PlayerNameLocalizer.getImmediateDisplayName("Unai Simón", "U. Simón", "zh"));
        assertEquals("西蒙", PlayerNameLocalizer.getImmediatePitchShortName("Unai Simón", "U. Simón", "zh"));
        assertEquals("Unai Simon", PlayerNameLocalizer.getImmediateDisplayName("Unai Simón", "U. Simón", "en"));
        assertEquals("Simon", PlayerNameLocalizer.getImmediatePitchShortName("Unai Simón", "U. Simón", "en"));
        assertEquals("Unai Simón", PlayerNameLocalizer.getImmediateDisplayName("Unai Simón", "U. Simón", "es"));
        assertEquals("Simón", PlayerNameLocalizer.getImmediatePitchShortName("Unai Simón", "U. Simón", "es"));
        assertEquals("艾默里克·拉波特", PlayerNameLocalizer.cleanChinesePlayerName("艾默里克·拉波特（西班牙足球运动员）"));
    }
}
