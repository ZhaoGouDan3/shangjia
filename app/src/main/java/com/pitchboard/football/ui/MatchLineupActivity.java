package com.pitchboard.football.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.pitchboard.football.R;
import com.pitchboard.football.data.FootballApiClient;
import com.pitchboard.football.model.FormationPresets;
import com.pitchboard.football.model.MatchLineupData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchLineupActivity extends AppCompatActivity {

    public static final String EXTRA_LEAGUE_CODE = "league_code";
    public static final String EXTRA_EVENT_ID = "event_id";
    public static final String EXTRA_HOME_TEAM = "home_team";
    public static final String EXTRA_AWAY_TEAM = "away_team";
    public static final String EXTRA_SCORE = "score";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ProgressBar progressBar;
    private TextView tvMessage;
    private View layoutContent;
    private TextView tvHomeFormationBadge;
    private TextView tvAwayFormationBadge;
    private TacticsPitchView pitchView;
    private TextView tvHomeRosterHeader;
    private TextView tvHomeRosterList;
    private TextView tvAwayRosterHeader;
    private TextView tvAwayRosterList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_match_lineup);

        View root = findViewById(R.id.lineupRoot);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        MaterialToolbar toolbar = findViewById(R.id.lineupToolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        String leagueCode = getIntent().getStringExtra(EXTRA_LEAGUE_CODE);
        String eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        String homeTeam = getIntent().getStringExtra(EXTRA_HOME_TEAM);
        String awayTeam = getIntent().getStringExtra(EXTRA_AWAY_TEAM);
        String score = getIntent().getStringExtra(EXTRA_SCORE);

        TextView tvTitle = findViewById(R.id.tvLineupMatchTitle);
        tvTitle.setText(homeTeam + "  " + score + "  " + awayTeam);

        tvHomeFormationBadge = findViewById(R.id.tvHomeFormationBadge);
        tvAwayFormationBadge = findViewById(R.id.tvAwayFormationBadge);
        tvHomeFormationBadge.setText(homeTeam + " · " + getString(R.string.lineup_formation_unknown));
        tvAwayFormationBadge.setText(awayTeam + " · " + getString(R.string.lineup_formation_unknown));

        progressBar = findViewById(R.id.progressLineup);
        tvMessage = findViewById(R.id.tvLineupMessage);
        layoutContent = findViewById(R.id.layoutLineupContent);
        pitchView = findViewById(R.id.lineupPitchView);
        tvHomeRosterHeader = findViewById(R.id.tvHomeRosterHeader);
        tvHomeRosterList = findViewById(R.id.tvHomeRosterList);
        tvAwayRosterHeader = findViewById(R.id.tvAwayRosterHeader);
        tvAwayRosterList = findViewById(R.id.tvAwayRosterList);

        MaterialButton btnDrawMode = findViewById(R.id.btnLineupDrawMode);
        btnDrawMode.setOnClickListener(v -> {
            boolean next = !pitchView.isDrawMode();
            pitchView.setDrawMode(next);
            btnDrawMode.setText(next ? R.string.tactics_mode_draw : R.string.tactics_mode_move);
        });
        findViewById(R.id.btnLineupClear).setOnClickListener(v -> pitchView.clearDrawings());

        loadLineup(leagueCode, eventId);
    }

    private void loadLineup(String leagueCode, String eventId) {
        progressBar.setVisibility(View.VISIBLE);
        tvMessage.setVisibility(View.GONE);
        layoutContent.setVisibility(View.GONE);

        executor.execute(() -> {
            try {
                MatchLineupData data = FootballApiClient.fetchMatchLineup(leagueCode, eventId, false);
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progressBar.setVisibility(View.GONE);
                    if (data == null || !data.hasLineups()) {
                        tvMessage.setText(R.string.lineup_not_available);
                        tvMessage.setVisibility(View.VISIBLE);
                        return;
                    }
                    renderLineup(data);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    progressBar.setVisibility(View.GONE);
                    tvMessage.setText(R.string.league_load_error);
                    tvMessage.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void renderLineup(MatchLineupData data) {
        String unknown = getString(R.string.lineup_formation_unknown);
        if (data.home != null) {
            String f = data.home.formation.isEmpty() ? unknown : data.home.formation;
            tvHomeFormationBadge.setText(data.home.teamName + " · " + f);
            tvHomeRosterHeader.setText(data.home.teamName + " (" + f + ")");
            tvHomeRosterList.setText(formatRosterText(data.home));
        }
        if (data.away != null) {
            String f = data.away.formation.isEmpty() ? unknown : data.away.formation;
            tvAwayFormationBadge.setText(data.away.teamName + " · " + f);
            tvAwayRosterHeader.setText(data.away.teamName + " (" + f + ")");
            tvAwayRosterList.setText(formatRosterText(data.away));
        }

        List<FormationPresets.PlayerToken> tokens = FootballApiClient.buildLineupTokens(data);
        pitchView.setCustomTokens(tokens);
        layoutContent.setVisibility(View.VISIBLE);
    }

    private String formatRosterText(MatchLineupData.TeamLineup team) {
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.lineup_starters_label)).append(":\n");
        for (MatchLineupData.PlayerEntry p : team.starters) {
            sb.append("• ");
            if (!p.jersey.isEmpty()) sb.append("#").append(p.jersey).append(" ");
            sb.append(p.name);
            if (!p.position.isEmpty()) sb.append(" [").append(p.position).append("]");
            sb.append("\n");
        }
        if (!team.substitutes.isEmpty()) {
            sb.append("\n").append(getString(R.string.lineup_subs_label)).append(": ");
            for (int i = 0; i < team.substitutes.size(); i++) {
                MatchLineupData.PlayerEntry s = team.substitutes.get(i);
                if (i > 0) sb.append(", ");
                if (!s.jersey.isEmpty()) sb.append("#").append(s.jersey).append(" ");
                sb.append(s.name);
            }
        }
        return sb.toString().trim();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
