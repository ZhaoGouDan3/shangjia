package com.pitchboard.football;

import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.navigation.NavigationView;
import com.pitchboard.football.data.AppSettings;
import com.pitchboard.football.ui.HistoryFragment;
import com.pitchboard.football.ui.LeaguesFragment;
import com.pitchboard.football.ui.ScoreboardFragment;
import com.pitchboard.football.ui.TacticsFragment;

public class MainActivity extends AppCompatActivity implements ScoreboardFragment.OnMatchSavedListener {

    private static final String STATE_ACTIVE_TAG = "state_active_tag";
    private static final String TAG_LEAGUES = "leagues";
    private static final String TAG_SCOREBOARD = "scoreboard";
    private static final String TAG_TACTICS = "tactics";
    private static final String TAG_HISTORY = "history";

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private MaterialToolbar topAppBar;
    private BottomNavigationView bottomNav;
    private TextView tvNavHeaderTitle;
    private TextView tvNavHeaderSubtitle;

    private LeaguesFragment leaguesFragment;
    private ScoreboardFragment scoreboardFragment;
    private TacticsFragment tacticsFragment;
    private HistoryFragment historyFragment;
    private Fragment activeFragment;
    private String activeTag = TAG_LEAGUES;
    private String lastLocaleTag = "";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        bottomNav = findViewById(R.id.bottomNav);

        // Android 15 (API 35) edge-to-edge safe system bar padding for main content & drawer
        View root = findViewById(R.id.rootContainer);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        View navHeader = navigationView.getHeaderView(0);
        if (navHeader != null) {
            tvNavHeaderTitle = navHeader.findViewById(R.id.tvNavHeaderTitle);
            tvNavHeaderSubtitle = navHeader.findViewById(R.id.tvNavHeaderSubtitle);
        }
        int baseHeaderTop = navHeader != null ? navHeader.getPaddingTop() : 0;
        ViewCompat.setOnApplyWindowInsetsListener(navigationView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            if (navHeader != null) {
                navHeader.setPadding(
                        navHeader.getPaddingLeft(),
                        baseHeaderTop + bars.top,
                        navHeader.getPaddingRight(),
                        navHeader.getPaddingBottom()
                );
            }
            v.setPadding(bars.left, 0, 0, bars.bottom);
            return windowInsets;
        });

        topAppBar = findViewById(R.id.topAppBar);
        lastLocaleTag = currentEffectiveLocaleTag();
        topAppBar.setNavigationOnClickListener(v -> {
            syncDrawerSelections();
            drawerLayout.openDrawer(GravityCompat.START);
        });
        topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_about) {
                showAboutDialog();
                return true;
            }
            return false;
        });

        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                syncDrawerSelections();
            }
        });

        navigationView.setNavigationItemSelectedListener(this::onDrawerItemSelected);
        syncDrawerSelections();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        if (savedInstanceState == null) {
            leaguesFragment = new LeaguesFragment();
            scoreboardFragment = new ScoreboardFragment();
            tacticsFragment = new TacticsFragment();
            historyFragment = new HistoryFragment();
            activeTag = TAG_LEAGUES;
            activeFragment = leaguesFragment;

            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragmentContainer, historyFragment, TAG_HISTORY).hide(historyFragment)
                    .add(R.id.fragmentContainer, tacticsFragment, TAG_TACTICS).hide(tacticsFragment)
                    .add(R.id.fragmentContainer, scoreboardFragment, TAG_SCOREBOARD).hide(scoreboardFragment)
                    .add(R.id.fragmentContainer, leaguesFragment, TAG_LEAGUES)
                    .commit();
        } else {
            activeTag = savedInstanceState.getString(STATE_ACTIVE_TAG, TAG_LEAGUES);
            leaguesFragment = (LeaguesFragment) getSupportFragmentManager().findFragmentByTag(TAG_LEAGUES);
            scoreboardFragment = (ScoreboardFragment) getSupportFragmentManager().findFragmentByTag(TAG_SCOREBOARD);
            tacticsFragment = (TacticsFragment) getSupportFragmentManager().findFragmentByTag(TAG_TACTICS);
            historyFragment = (HistoryFragment) getSupportFragmentManager().findFragmentByTag(TAG_HISTORY);
            activeFragment = fragmentForTag(activeTag);
            ensureOnlyActiveFragmentVisible();
        }

        bottomNav.setSelectedItemId(navIdForTag(activeTag));
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_leagues) {
                switchTo(leaguesFragment, TAG_LEAGUES);
                return true;
            } else if (id == R.id.nav_scoreboard) {
                switchTo(scoreboardFragment, TAG_SCOREBOARD);
                return true;
            } else if (id == R.id.nav_tactics) {
                switchTo(tacticsFragment, TAG_TACTICS);
                return true;
            } else if (id == R.id.nav_history) {
                switchTo(historyFragment, TAG_HISTORY);
                if (historyFragment != null) {
                    historyFragment.refreshHistory();
                }
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_ACTIVE_TAG, activeTag);
    }

    private boolean onDrawerItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        drawerLayout.closeDrawer(GravityCompat.START);

        if (id == R.id.drawer_theme_system) {
            applyThemeSmoothly(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
            return true;
        } else if (id == R.id.drawer_theme_light) {
            applyThemeSmoothly(AppCompatDelegate.MODE_NIGHT_NO);
            return true;
        } else if (id == R.id.drawer_theme_dark) {
            applyThemeSmoothly(AppCompatDelegate.MODE_NIGHT_YES);
            return true;
        } else if (id == R.id.drawer_lang_system) {
            applyLanguageSmoothly(AppSettings.LANG_SYSTEM);
            return true;
        } else if (id == R.id.drawer_lang_zh) {
            applyLanguageSmoothly(AppSettings.LANG_ZH);
            return true;
        } else if (id == R.id.drawer_lang_en) {
            applyLanguageSmoothly(AppSettings.LANG_EN);
            return true;
        } else if (id == R.id.drawer_lang_es) {
            applyLanguageSmoothly(AppSettings.LANG_ES);
            return true;
        } else if (id == R.id.drawer_lang_pt) {
            applyLanguageSmoothly(AppSettings.LANG_PT);
            return true;
        } else if (id == R.id.drawer_about) {
            mainHandler.postDelayed(this::showAboutDialog, 180L);
            return true;
        }
        return false;
    }

    private void applyThemeSmoothly(int targetMode) {
        if (AppSettings.getThemeMode(this) == targetMode
                && AppCompatDelegate.getDefaultNightMode() == targetMode) {
            return;
        }
        // Let the drawer glide closed, then apply in-place via AppCompatDelegate without restarting the app
        mainHandler.postDelayed(() -> AppSettings.setThemeMode(this, targetMode), 160L);
    }

    private void applyLanguageSmoothly(String targetLangTag) {
        if (AppSettings.getLanguageTag(this).equals(targetLangTag)) {
            return;
        }
        mainHandler.postDelayed(() -> AppSettings.setLanguageTag(this, targetLangTag), 120L);
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        String nowTag = currentEffectiveLocaleTag();
        if (!nowTag.equals(lastLocaleTag)) {
            lastLocaleTag = nowTag;
            refreshLocalizedUiInPlace();
        }
    }

    private String currentEffectiveLocaleTag() {
        Configuration cfg = getResources().getConfiguration();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            return cfg.getLocales().toLanguageTags();
        }
        //noinspection deprecation
        return cfg.locale != null ? cfg.locale.toLanguageTag() : "";
    }

    /**
     * Refreshes all strings and fragment views in-place within the live Activity window
     * so switching language never tears down the window surface or flashes black.
     */
    private void refreshLocalizedUiInPlace() {
        if (isFinishing() || isDestroyed()) return;

        if (topAppBar != null) {
            topAppBar.setTitle(R.string.app_name);
            topAppBar.setSubtitle(R.string.app_subtitle);
            topAppBar.setNavigationContentDescription(R.string.drawer_open_desc);
            MenuItem aboutItem = topAppBar.getMenu().findItem(R.id.action_about);
            if (aboutItem != null) {
                aboutItem.setTitle(R.string.menu_about);
            }
        }

        if (bottomNav != null) {
            Menu bm = bottomNav.getMenu();
            updateMenuTitle(bm, R.id.nav_leagues, R.string.nav_leagues);
            updateMenuTitle(bm, R.id.nav_scoreboard, R.string.nav_scoreboard);
            updateMenuTitle(bm, R.id.nav_tactics, R.string.nav_tactics);
            updateMenuTitle(bm, R.id.nav_history, R.string.nav_history);
        }

        if (tvNavHeaderTitle != null) {
            tvNavHeaderTitle.setText(R.string.app_name);
        }
        if (tvNavHeaderSubtitle != null) {
            tvNavHeaderSubtitle.setText(R.string.app_subtitle);
        }
        if (navigationView != null) {
            navigationView.getMenu().clear();
            navigationView.inflateMenu(R.menu.drawer_menu);
            syncDrawerSelections();
        }

        // Preserve live state of each fragment and atomically swap views in a single frame
        Bundle leaguesState = captureFragmentState(leaguesFragment);
        Bundle scoreboardState = captureFragmentState(scoreboardFragment);
        Bundle tacticsState = captureFragmentState(tacticsFragment);

        LeaguesFragment newLeagues = new LeaguesFragment();
        newLeagues.setArguments(leaguesState);
        ScoreboardFragment newScoreboard = new ScoreboardFragment();
        newScoreboard.setArguments(scoreboardState);
        TacticsFragment newTactics = new TacticsFragment();
        newTactics.setArguments(tacticsState);
        HistoryFragment newHistory = new HistoryFragment();

        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (leaguesFragment != null) tx.remove(leaguesFragment);
        if (scoreboardFragment != null) tx.remove(scoreboardFragment);
        if (tacticsFragment != null) tx.remove(tacticsFragment);
        if (historyFragment != null) tx.remove(historyFragment);

        tx.add(R.id.fragmentContainer, newHistory, TAG_HISTORY);
        tx.add(R.id.fragmentContainer, newTactics, TAG_TACTICS);
        tx.add(R.id.fragmentContainer, newScoreboard, TAG_SCOREBOARD);
        tx.add(R.id.fragmentContainer, newLeagues, TAG_LEAGUES);

        leaguesFragment = newLeagues;
        scoreboardFragment = newScoreboard;
        tacticsFragment = newTactics;
        historyFragment = newHistory;
        activeFragment = fragmentForTag(activeTag);

        Fragment[] all = {leaguesFragment, scoreboardFragment, tacticsFragment, historyFragment};
        for (Fragment f : all) {
            if (f == activeFragment) tx.show(f);
            else tx.hide(f);
        }
        tx.commitNowAllowingStateLoss();
    }

    private void updateMenuTitle(Menu menu, int itemId, int titleRes) {
        MenuItem item = menu.findItem(itemId);
        if (item != null) {
            item.setTitle(titleRes);
        }
    }

    private Bundle captureFragmentState(Fragment f) {
        Bundle b = new Bundle();
        if (f != null && f.isAdded()) {
            f.onSaveInstanceState(b);
        }
        return b;
    }

    private void syncDrawerSelections() {
        if (navigationView == null) return;
        Menu menu = navigationView.getMenu();

        int themeMode = AppSettings.getThemeMode(this);
        int themeItemId = R.id.drawer_theme_system;
        if (themeMode == AppCompatDelegate.MODE_NIGHT_NO) {
            themeItemId = R.id.drawer_theme_light;
        } else if (themeMode == AppCompatDelegate.MODE_NIGHT_YES) {
            themeItemId = R.id.drawer_theme_dark;
        }
        setCheckedInGroup(menu, new int[]{
                R.id.drawer_theme_system,
                R.id.drawer_theme_light,
                R.id.drawer_theme_dark
        }, themeItemId);

        String langTag = AppSettings.getLanguageTag(this);
        int langItemId = R.id.drawer_lang_system;
        if (AppSettings.LANG_ZH.equals(langTag)) {
            langItemId = R.id.drawer_lang_zh;
        } else if (AppSettings.LANG_EN.equals(langTag)) {
            langItemId = R.id.drawer_lang_en;
        } else if (AppSettings.LANG_ES.equals(langTag)) {
            langItemId = R.id.drawer_lang_es;
        } else if (AppSettings.LANG_PT.equals(langTag)) {
            langItemId = R.id.drawer_lang_pt;
        }
        setCheckedInGroup(menu, new int[]{
                R.id.drawer_lang_system,
                R.id.drawer_lang_zh,
                R.id.drawer_lang_en,
                R.id.drawer_lang_es,
                R.id.drawer_lang_pt
        }, langItemId);
    }

    private void setCheckedInGroup(Menu menu, int[] ids, int checkedId) {
        for (int id : ids) {
            MenuItem mi = menu.findItem(id);
            if (mi != null) {
                mi.setChecked(id == checkedId);
            }
        }
    }

    private Fragment fragmentForTag(String tag) {
        if (TAG_SCOREBOARD.equals(tag) && scoreboardFragment != null) return scoreboardFragment;
        if (TAG_TACTICS.equals(tag) && tacticsFragment != null) return tacticsFragment;
        if (TAG_HISTORY.equals(tag) && historyFragment != null) return historyFragment;
        return leaguesFragment != null ? leaguesFragment : scoreboardFragment;
    }

    private int navIdForTag(String tag) {
        if (TAG_SCOREBOARD.equals(tag)) return R.id.nav_scoreboard;
        if (TAG_TACTICS.equals(tag)) return R.id.nav_tactics;
        if (TAG_HISTORY.equals(tag)) return R.id.nav_history;
        return R.id.nav_leagues;
    }

    private void ensureOnlyActiveFragmentVisible() {
        Fragment[] all = {leaguesFragment, scoreboardFragment, tacticsFragment, historyFragment};
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        for (Fragment f : all) {
            if (f == null) continue;
            if (f == activeFragment) tx.show(f);
            else tx.hide(f);
        }
        tx.commit();
    }

    private void switchTo(Fragment target, String tag) {
        activeTag = tag;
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mainHandler.removeCallbacksAndMessages(null);
    }
}
