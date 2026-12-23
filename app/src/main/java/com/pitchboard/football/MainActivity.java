package com.pitchboard.football;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pitchboard.football.ui.HistoryFragment;
import com.pitchboard.football.ui.LeaguesFragment;
import com.pitchboard.football.ui.ScoreboardFragment;
import com.pitchboard.football.ui.TacticsFragment;

public class MainActivity extends AppCompatActivity implements ScoreboardFragment.OnMatchSavedListener {

    private LeaguesFragment leaguesFragment;
    private ScoreboardFragment scoreboardFragment;
    private TacticsFragment tacticsFragment;
    private HistoryFragment historyFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Android 15 (API 35) edge-to-edge safe system bar padding
        View root = findViewById(R.id.rootContainer);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_about) {
                showAboutDialog();
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            leaguesFragment = new LeaguesFragment();
            scoreboardFragment = new ScoreboardFragment();
            tacticsFragment = new TacticsFragment();
            historyFragment = new HistoryFragment();
            activeFragment = leaguesFragment;

            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragmentContainer, historyFragment, "history").hide(historyFragment)
                    .add(R.id.fragmentContainer, tacticsFragment, "tactics").hide(tacticsFragment)
                    .add(R.id.fragmentContainer, scoreboardFragment, "scoreboard").hide(scoreboardFragment)
                    .add(R.id.fragmentContainer, leaguesFragment, "leagues")
                    .commit();
        } else {
            leaguesFragment = (LeaguesFragment) getSupportFragmentManager().findFragmentByTag("leagues");
            scoreboardFragment = (ScoreboardFragment) getSupportFragmentManager().findFragmentByTag("scoreboard");
            tacticsFragment = (TacticsFragment) getSupportFragmentManager().findFragmentByTag("tactics");
            historyFragment = (HistoryFragment) getSupportFragmentManager().findFragmentByTag("history");
            activeFragment = leaguesFragment != null ? leaguesFragment : scoreboardFragment;
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_leagues) {
                switchTo(leaguesFragment);
                return true;
            } else if (id == R.id.nav_scoreboard) {
                switchTo(scoreboardFragment);
                return true;
            } else if (id == R.id.nav_tactics) {
                switchTo(tacticsFragment);
                return true;
            } else if (id == R.id.nav_history) {
                switchTo(historyFragment);
                if (historyFragment != null) {
                    historyFragment.refreshHistory();
                }
                return true;
            }
            return false;
        });
    }

    private void switchTo(Fragment target) {
        if (target == null || target == activeFragment) return;
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (activeFragment != null) {
            tx.hide(activeFragment);
        }
        tx.show(target).commit();
        activeFragment = target;
    }

    @Override
    public void onMatchSaved() {
        if (historyFragment != null) {
            historyFragment.refreshHistory();
        }
    }

    private void showAboutDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.dialog_ok, null)
                .show();
    }
}
