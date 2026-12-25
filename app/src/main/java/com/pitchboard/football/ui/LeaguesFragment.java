package com.pitchboard.football.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.ChipGroup;
import com.pitchboard.football.R;
import com.pitchboard.football.data.FootballApiClient;
import com.pitchboard.football.model.LeagueMatch;
import com.pitchboard.football.model.LeagueRound;
import com.pitchboard.football.model.StandingRow;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LeaguesFragment extends Fragment {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private View layoutStandingsHeader;
    private View layoutRoundPicker;
    private Spinner spinnerRound;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private RecyclerView rvStandings;
    private RecyclerView rvRoundMatches;

    private StandingsAdapter standingsAdapter;
    private LeagueMatchesAdapter matchesAdapter;

    private static final String STATE_LEAGUE = "state_league";
    private static final String STATE_SHOWING_STANDINGS = "state_showing_standings";
    private static final String STATE_ROUND_INDEX = "state_round_index";

    private String currentLeagueCode = "eng.1";
    private boolean showingStandings = true;
    private final List<LeagueRound> currentRounds = new ArrayList<>();
    private int currentRoundIndex = 0;
    private int restoredRoundIndex = -1;
    private boolean ignoreSpinnerEvent = false;
    private int requestSeq = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_leagues, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutStandingsHeader = view.findViewById(R.id.layoutStandingsHeader);
        layoutRoundPicker = view.findViewById(R.id.layoutRoundPicker);
        spinnerRound = view.findViewById(R.id.spinnerRound);
        progressBar = view.findViewById(R.id.progressLeague);
        tvStatus = view.findViewById(R.id.tvLeagueStatus);
        rvStandings = view.findViewById(R.id.rvStandings);
        rvRoundMatches = view.findViewById(R.id.rvRoundMatches);

        rvStandings.setLayoutManager(new LinearLayoutManager(requireContext()));
        standingsAdapter = new StandingsAdapter();
        rvStandings.setAdapter(standingsAdapter);

        rvRoundMatches.setLayoutManager(new LinearLayoutManager(requireContext()));
        matchesAdapter = new LeagueMatchesAdapter(match -> {
            Intent intent = new Intent(requireContext(), MatchLineupActivity.class);
            intent.putExtra(MatchLineupActivity.EXTRA_LEAGUE_CODE, match.leagueCode);
            intent.putExtra(MatchLineupActivity.EXTRA_EVENT_ID, match.eventId);
            intent.putExtra(MatchLineupActivity.EXTRA_HOME_TEAM, match.homeTeam);
            intent.putExtra(MatchLineupActivity.EXTRA_AWAY_TEAM, match.awayTeam);
            intent.putExtra(MatchLineupActivity.EXTRA_HOME_LOGO, match.homeLogoUrl);
            intent.putExtra(MatchLineupActivity.EXTRA_AWAY_LOGO, match.awayLogoUrl);
            intent.putExtra(MatchLineupActivity.EXTRA_SCORE, match.homeScore + " - " + match.awayScore);
            startActivity(intent);
        });
        rvRoundMatches.setAdapter(matchesAdapter);

        Bundle state = savedInstanceState != null ? savedInstanceState : getArguments();
        if (state != null) {
            currentLeagueCode = state.getString(STATE_LEAGUE, "eng.1");
            showingStandings = state.getBoolean(STATE_SHOWING_STANDINGS, true);
            restoredRoundIndex = state.getInt(STATE_ROUND_INDEX, -1);
        }

        ChipGroup chipGroup = view.findViewById(R.id.chipGroupLeagues);
        int checkedChipId = R.id.chipEng;
        if ("esp.1".equals(currentLeagueCode)) checkedChipId = R.id.chipEsp;
        else if ("ger.1".equals(currentLeagueCode)) checkedChipId = R.id.chipGer;
        else if ("ita.1".equals(currentLeagueCode)) checkedChipId = R.id.chipIta;
        else if ("fra.1".equals(currentLeagueCode)) checkedChipId = R.id.chipFra;
        chipGroup.check(checkedChipId);

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            String nextCode = "eng.1";
            if (id == R.id.chipEsp) nextCode = "esp.1";
            else if (id == R.id.chipGer) nextCode = "ger.1";
            else if (id == R.id.chipIta) nextCode = "ita.1";
            else if (id == R.id.chipFra) nextCode = "fra.1";
            if (!nextCode.equals(currentLeagueCode)) {
                currentLeagueCode = nextCode;
                currentRounds.clear();
                restoredRoundIndex = -1;
                loadCurrentTabData(false);
            }
        });

        MaterialButtonToggleGroup toggleTab = view.findViewById(R.id.toggleLeagueTab);
        toggleTab.check(showingStandings ? R.id.btnTabStandings : R.id.btnTabRounds);
        toggleTab.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            boolean nextStandings = (checkedId == R.id.btnTabStandings);
            if (nextStandings != showingStandings) {
                showingStandings = nextStandings;
                updateSubTabVisibility();
                loadCurrentTabData(false);
            }
        });

        view.findViewById(R.id.btnRefreshLeague).setOnClickListener(v -> {
            if (showingStandings) {
                FootballApiClient.clearCacheForStandings(currentLeagueCode);
                loadStandings(true);
            } else if (!currentRounds.isEmpty() && currentRoundIndex >= 0 && currentRoundIndex < currentRounds.size()) {
                // Keep the currently selected round and only refresh its matches
                FootballApiClient.clearCacheForRound(currentLeagueCode, currentRounds.get(currentRoundIndex));
                loadMatchesForCurrentRound(true);
            } else {
                FootballApiClient.clearCacheForLeague(currentLeagueCode);
                currentRounds.clear();
                loadRoundsThenMatches(true);
            }
        });

        view.findViewById(R.id.btnPrevRound).setOnClickListener(v -> {
            if (currentRoundIndex > 0) {
                currentRoundIndex--;
                selectRoundAndLoad(false);
            }
        });

        view.findViewById(R.id.btnNextRound).setOnClickListener(v -> {
            if (currentRoundIndex + 1 < currentRounds.size()) {
                currentRoundIndex++;
                selectRoundAndLoad(false);
            }
        });

        updateSubTabVisibility();
        loadCurrentTabData(false);
    }

    private void updateSubTabVisibility() {
        layoutStandingsHeader.setVisibility(showingStandings ? View.VISIBLE : View.GONE);
        rvStandings.setVisibility(showingStandings ? View.VISIBLE : View.GONE);
        layoutRoundPicker.setVisibility(showingStandings ? View.GONE : View.VISIBLE);
        rvRoundMatches.setVisibility(showingStandings ? View.GONE : View.VISIBLE);
        tvStatus.setVisibility(View.GONE);
    }

    private void loadCurrentTabData(boolean forceRefresh) {
        if (showingStandings) {
            loadStandings(forceRefresh);
        } else {
            loadRoundsThenMatches(forceRefresh);
        }
    }

    private void loadStandings(boolean forceRefresh) {
        final String league = currentLeagueCode;
        final int seq = ++requestSeq;
        if (!forceRefresh) {
            List<StandingRow> cached = FootballApiClient.getCachedStandings(league);
            if (cached != null && !cached.isEmpty()) {
                showLoading(false);
                standingsAdapter.setRows(cached);
                tvStatus.setVisibility(View.GONE);
                rvStandings.setVisibility(View.VISIBLE);
                return;
            }
        }
        showLoading(true);
        executor.execute(() -> {
            try {
                List<StandingRow> rows = FootballApiClient.fetchStandings(league, forceRefresh);
                mainHandler.post(() -> {
                    if (!isAdded() || seq != requestSeq || !league.equals(currentLeagueCode) || !showingStandings) return;
                    showLoading(false);
                    standingsAdapter.setRows(rows);
                    if (rows.isEmpty()) {
                        showError(getString(R.string.league_load_error));
                    } else {
                        tvStatus.setVisibility(View.GONE);
                        rvStandings.setVisibility(View.VISIBLE);
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (!isAdded() || seq != requestSeq || !league.equals(currentLeagueCode)) return;
                    showLoading(false);
                    showError(getString(R.string.league_load_error));
                });
            }
        });
    }

    private void loadRoundsThenMatches(boolean forceRefresh) {
        final String league = currentLeagueCode;
        if (!forceRefresh && !currentRounds.isEmpty()) {
            loadMatchesForCurrentRound(false);
            return;
        }
        if (!forceRefresh) {
            List<LeagueRound> cachedRounds = FootballApiClient.getCachedSeasonRounds(league);
            if (cachedRounds != null && !cachedRounds.isEmpty()) {
                currentRounds.clear();
                currentRounds.addAll(cachedRounds);
                if (restoredRoundIndex >= 0 && restoredRoundIndex < currentRounds.size()) {
                    currentRoundIndex = restoredRoundIndex;
                } else {
                    currentRoundIndex = FootballApiClient.findBestDefaultRoundIndex(cachedRounds);
                }
                restoredRoundIndex = -1;
                bindRoundSpinner();
                loadMatchesForCurrentRound(false);
                return;
            }
        }
        final int seq = ++requestSeq;
        showLoading(true);
        executor.execute(() -> {
            try {
                List<LeagueRound> rounds = FootballApiClient.fetchSeasonRounds(league, forceRefresh);
                int defaultIdx = FootballApiClient.findBestDefaultRoundIndex(rounds);
                mainHandler.post(() -> {
                    if (!isAdded() || seq != requestSeq || !league.equals(currentLeagueCode) || showingStandings) return;
                    currentRounds.clear();
                    currentRounds.addAll(rounds);
                    if (restoredRoundIndex >= 0 && restoredRoundIndex < currentRounds.size()) {
                        currentRoundIndex = restoredRoundIndex;
                    } else {
                        currentRoundIndex = defaultIdx;
                    }
                    restoredRoundIndex = -1;
                    bindRoundSpinner();
                    if (currentRounds.isEmpty()) {
                        showLoading(false);
                        showError(getString(R.string.league_no_matches));
                    } else {
                        loadMatchesForCurrentRound(forceRefresh);
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (!isAdded() || seq != requestSeq || !league.equals(currentLeagueCode)) return;
                    showLoading(false);
                    showError(getString(R.string.league_load_error));
                });
            }
        });
    }

    private void bindRoundSpinner() {
        List<String> labels = new ArrayList<>();
        for (LeagueRound r : currentRounds) {
            if (r.isCatchUp) {
                labels.add(getString(R.string.round_catchup_label, r.dateRangeLabel));
            } else {
                labels.add(getString(R.string.round_label, r.roundNumber, r.dateRangeLabel));
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                labels
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRound.setOnItemSelectedListener(null);
        ignoreSpinnerEvent = true;
        spinnerRound.setAdapter(adapter);
        if (currentRoundIndex >= 0 && currentRoundIndex < labels.size()) {
            spinnerRound.setSelection(currentRoundIndex, false);
        }
        spinnerRound.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (ignoreSpinnerEvent) {
                    ignoreSpinnerEvent = false;
                    return;
                }
                if (position != currentRoundIndex) {
                    currentRoundIndex = position;
                    loadMatchesForCurrentRound(false);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void selectRoundAndLoad(boolean forceRefresh) {
        ignoreSpinnerEvent = true;
        spinnerRound.setSelection(currentRoundIndex);
        loadMatchesForCurrentRound(forceRefresh);
    }

    private void loadMatchesForCurrentRound(boolean forceRefresh) {
        if (currentRounds.isEmpty() || currentRoundIndex < 0 || currentRoundIndex >= currentRounds.size()) return;
        final String league = currentLeagueCode;
        final LeagueRound round = currentRounds.get(currentRoundIndex);
        final int seq = ++requestSeq;
        if (!forceRefresh) {
            List<LeagueMatch> cached = FootballApiClient.getCachedRoundMatches(league, round);
            if (cached != null) {
                showLoading(false);
                matchesAdapter.setMatches(cached);
                if (cached.isEmpty()) {
                    showError(getString(R.string.league_no_matches));
                } else {
                    tvStatus.setVisibility(View.GONE);
                    rvRoundMatches.setVisibility(View.VISIBLE);
                }
                return;
            }
        }
        showLoading(true);
        executor.execute(() -> {
            try {
                List<LeagueMatch> matches = FootballApiClient.fetchRoundMatches(league, round, forceRefresh);
                mainHandler.post(() -> {
                    if (!isAdded() || seq != requestSeq || !league.equals(currentLeagueCode) || showingStandings) return;
                    showLoading(false);
                    matchesAdapter.setMatches(matches);
                    if (matches.isEmpty()) {
                        showError(getString(R.string.league_no_matches));
                    } else {
                        tvStatus.setVisibility(View.GONE);
                        rvRoundMatches.setVisibility(View.VISIBLE);
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (!isAdded() || seq != requestSeq || !league.equals(currentLeagueCode)) return;
                    showLoading(false);
                    showError(getString(R.string.league_load_error));
                });
            }
        });
    }

    private void showLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            tvStatus.setVisibility(View.GONE);
            rvStandings.setVisibility(View.GONE);
            rvRoundMatches.setVisibility(View.GONE);
        }
    }

    private void showError(String message) {
        tvStatus.setText(message);
        tvStatus.setVisibility(View.VISIBLE);
        rvStandings.setVisibility(View.GONE);
        rvRoundMatches.setVisibility(View.GONE);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_LEAGUE, currentLeagueCode);
        outState.putBoolean(STATE_SHOWING_STANDINGS, showingStandings);
        outState.putInt(STATE_ROUND_INDEX, currentRounds.isEmpty() ? restoredRoundIndex : currentRoundIndex);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
