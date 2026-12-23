package com.pitchboard.football;

import com.pitchboard.football.model.FormationPresets;
import com.pitchboard.football.model.MatchEvent;
import com.pitchboard.football.model.MatchRecord;
import com.pitchboard.football.ui.ScoreboardFragment;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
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
}
