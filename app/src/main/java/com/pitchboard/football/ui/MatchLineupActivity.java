package com.pitchboard.football.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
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
import com.pitchboard.football.data.PlayerAvatarLoader;
import com.pitchboard.football.data.TeamLogoLoader;
import com.pitchboard.football.data.TeamNameLocalizer;
import com.pitchboard.football.model.FormationPresets;
import com.pitchboard.football.model.MatchLineupData;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchLineupActivity extends AppCompatActivity {

    public static final String EXTRA_LEAGUE_CODE = "league_code";
    public static final String EXTRA_EVENT_ID = "event_id";
    public static final String EXTRA_HOME_TEAM = "home_team";
    public static final String EXTRA_AWAY_TEAM = "away_team";
    public static final String EXTRA_HOME_LOGO = "home_logo";
    public static final String EXTRA_AWAY_LOGO = "away_logo";
    public static final String EXTRA_SCORE = "score";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ProgressBar progressBar;
    private TextView tvMessage;
    private View layoutContent;
    private ImageView ivHomeLogo;
    private ImageView ivAwayLogo;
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
        String homeTeamRaw = getIntent().getStringExtra(EXTRA_HOME_TEAM);
        String awayTeamRaw = getIntent().getStringExtra(EXTRA_AWAY_TEAM);
        String homeLogoUrl = getIntent().getStringExtra(EXTRA_HOME_LOGO);
        String awayLogoUrl = getIntent().getStringExtra(EXTRA_AWAY_LOGO);
        String score = getIntent().getStringExtra(EXTRA_SCORE);

        String homeLoc = TeamNameLocalizer.localize(homeTeamRaw);
        String awayLoc = TeamNameLocalizer.localize(awayTeamRaw);

        ivHomeLogo = findViewById(R.id.ivLineupHomeLogo);
        ivAwayLogo = findViewById(R.id.ivLineupAwayLogo);
        TeamLogoLoader.load(ivHomeLogo, homeLogoUrl);
        TeamLogoLoader.load(ivAwayLogo, awayLogoUrl);

        TextView tvTitle = findViewById(R.id.tvLineupMatchTitle);
        tvTitle.setText(homeLoc + "  " + score + "  " + awayLoc);

        tvHomeFormationBadge = findViewById(R.id.tvHomeFormationBadge);
        tvAwayFormationBadge = findViewById(R.id.tvAwayFormationBadge);
        tvHomeFormationBadge.setText(homeLoc + " · " + getString(R.string.lineup_formation_unknown));
        tvAwayFormationBadge.setText(awayLoc + " · " + getString(R.string.lineup_formation_unknown));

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
            String name = TeamNameLocalizer.localize(data.home.teamName);
            String f = data.home.formation.isEmpty() ? unknown : data.home.formation;
            if (!data.home.logoUrl.isEmpty()) TeamLogoLoader.load(ivHomeLogo, data.home.logoUrl);
            tvHomeFormationBadge.setText(name + " · " + f);
            tvHomeRosterHeader.setText(name + " (" + f + ")");
            tvHomeRosterList.setText(formatRosterText(data.home));
        }
        if (data.away != null) {
            String name = TeamNameLocalizer.localize(data.away.teamName);
            String f = data.away.formation.isEmpty() ? unknown : data.away.formation;
            if (!data.away.logoUrl.isEmpty()) TeamLogoLoader.load(ivAwayLogo, data.away.logoUrl);
            tvAwayFormationBadge.setText(name + " · " + f);
            tvAwayRosterHeader.setText(name + " (" + f + ")");
            tvAwayRosterList.setText(formatRosterText(data.away));
        }

        List<FormationPresets.PlayerToken> tokens = FootballApiClient.buildLineupTokens(data);
        pitchView.setCustomTokens(tokens);
        layoutContent.setVisibility(View.VISIBLE);

        String homeTeamName = data.home != null ? data.home.teamName : "";
        String awayTeamName = data.away != null ? data.away.teamName : "";
        List<PlayerAvatarLoader.PlayerQuery> queries = new ArrayList<>();
        for (FormationPresets.PlayerToken t : tokens) {
            if (t.avatarKey != null && !t.avatarKey.isEmpty()) {
                queries.add(new PlayerAvatarLoader.PlayerQuery(
                        t.avatarKey, t.isHome ? homeTeamName : awayTeamName
                ));
            }
        }
        PlayerAvatarLoader.loadAvatars(queries, (key, bitmap) -> {
            if (!isFinishing() && !isDestroyed() && pitchView != null) {
                pitchView.setPlayerAvatar(key, bitmap);
            }
        });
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
