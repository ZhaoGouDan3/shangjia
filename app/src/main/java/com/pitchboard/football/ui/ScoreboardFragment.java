package com.pitchboard.football.ui;

import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pitchboard.football.R;
import com.pitchboard.football.data.MatchDatabaseHelper;
import com.pitchboard.football.model.MatchEvent;
import com.pitchboard.football.model.MatchRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ScoreboardFragment extends Fragment {

    public interface OnMatchSavedListener {
        void onMatchSaved();
    }

    private TextView tvPeriodBadge;
    private TextView tvStoppageBadge;
    private TextView tvHalfLength;
    private TextView tvTimer;
    private TextView tvHomeName;
    private TextView tvAwayName;
    private TextView tvHomeScore;
    private TextView tvAwayScore;
    private TextView tvEventsEmpty;
    private MaterialButton btnStartPause;

    private static final String STATE_HOME_TEAM = "sb_home_team";
    private static final String STATE_AWAY_TEAM = "sb_away_team";
    private static final String STATE_HOME_CUSTOM = "sb_home_custom";
    private static final String STATE_AWAY_CUSTOM = "sb_away_custom";
    private static final String STATE_HOME_SCORE = "sb_home_score";
    private static final String STATE_AWAY_SCORE = "sb_away_score";
    private static final String STATE_ELAPSED = "sb_elapsed";
    private static final String STATE_HALF_MIN = "sb_half_min";
    private static final String STATE_PERIOD = "sb_period";
    private static final String STATE_STOPPAGE = "sb_stoppage";
    private static final String STATE_RUNNING = "sb_running";
    private static final String STATE_ALERTED = "sb_alerted";

    // In-process session cache so live timeline events survive seamless theme/language switches
    private static final List<MatchEvent> SESSION_EVENTS = new ArrayList<>();

    private final List<MatchEvent> matchEvents = new ArrayList<>();
    private MatchEventAdapter eventAdapter;
    private MatchDatabaseHelper dbHelper;

    private String homeTeam;
    private String awayTeam;
    private boolean homeCustomNamed = false;
    private boolean awayCustomNamed = false;
    private int homeScore = 0;
    private int awayScore = 0;
    private int elapsedSeconds = 0;
    private int halfDurationMinutes = 45;
    private int periodIndex = 0; // 0 = 1st Half, 1 = 2nd Half, 2 = Extra Time
    private int stoppageMinutes = 0;
    private boolean timerRunning = false;
    private boolean halfAlerted = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            if (!timerRunning) return;
            elapsedSeconds++;
            updateTimerUi();
            int targetSec = getPeriodTargetSeconds();
            if (!halfAlerted && targetSec > 0 && elapsedSeconds >= targetSec) {
                halfAlerted = true;
                playGentleWhistleBeep();
                if (getContext() != null) {
                    Toast.makeText(getContext(), R.string.toast_timer_done, Toast.LENGTH_SHORT).show();
                }
            }
            handler.postDelayed(this, 1000L);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_scoreboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = new MatchDatabaseHelper(requireContext());

        homeTeam = getString(R.string.default_home_team);
        awayTeam = getString(R.string.default_away_team);
        matchEvents.clear();
        if (savedInstanceState != null) {
            homeCustomNamed = savedInstanceState.getBoolean(STATE_HOME_CUSTOM, false);
            awayCustomNamed = savedInstanceState.getBoolean(STATE_AWAY_CUSTOM, false);
            if (homeCustomNamed) {
                homeTeam = savedInstanceState.getString(STATE_HOME_TEAM, homeTeam);
            }
            if (awayCustomNamed) {
                awayTeam = savedInstanceState.getString(STATE_AWAY_TEAM, awayTeam);
            }
            homeScore = savedInstanceState.getInt(STATE_HOME_SCORE, 0);
            awayScore = savedInstanceState.getInt(STATE_AWAY_SCORE, 0);
            elapsedSeconds = savedInstanceState.getInt(STATE_ELAPSED, 0);
            halfDurationMinutes = savedInstanceState.getInt(STATE_HALF_MIN, 45);
            periodIndex = savedInstanceState.getInt(STATE_PERIOD, 0);
            stoppageMinutes = savedInstanceState.getInt(STATE_STOPPAGE, 0);
            timerRunning = savedInstanceState.getBoolean(STATE_RUNNING, false);
            halfAlerted = savedInstanceState.getBoolean(STATE_ALERTED, false);
            matchEvents.addAll(SESSION_EVENTS);
        } else {
            SESSION_EVENTS.clear();
        }

        tvPeriodBadge = view.findViewById(R.id.tvPeriodBadge);
        tvStoppageBadge = view.findViewById(R.id.tvStoppageBadge);
        tvHalfLength = view.findViewById(R.id.tvHalfLength);
        tvTimer = view.findViewById(R.id.tvTimer);
        tvHomeName = view.findViewById(R.id.tvHomeName);
        tvAwayName = view.findViewById(R.id.tvAwayName);
        tvHomeScore = view.findViewById(R.id.tvHomeScore);
        tvAwayScore = view.findViewById(R.id.tvAwayScore);
        tvEventsEmpty = view.findViewById(R.id.tvEventsEmpty);
        btnStartPause = view.findViewById(R.id.btnStartPause);

        RecyclerView rvEvents = view.findViewById(R.id.rvEvents);
        rvEvents.setLayoutManager(new LinearLayoutManager(requireContext()));
        eventAdapter = new MatchEventAdapter(matchEvents, pos -> {
            matchEvents.remove(pos);
            SESSION_EVENTS.clear();
            SESSION_EVENTS.addAll(matchEvents);
            eventAdapter.notifyItemRemoved(pos);
            updateEmptyEventsUi();
        });
        rvEvents.setAdapter(eventAdapter);

        tvHomeName.setOnClickListener(v -> showRenameDialog(true));
        tvAwayName.setOnClickListener(v -> showRenameDialog(false));
        tvHalfLength.setOnClickListener(v -> showHalfLengthDialog());

        view.findViewById(R.id.btnHomePlus).setOnClickListener(v -> {
            homeScore++;
            updateScoreUi();
        });
        view.findViewById(R.id.btnHomeMinus).setOnClickListener(v -> {
            if (homeScore > 0) homeScore--;
            updateScoreUi();
        });
        view.findViewById(R.id.btnAwayPlus).setOnClickListener(v -> {
            awayScore++;
            updateScoreUi();
        });
        view.findViewById(R.id.btnAwayMinus).setOnClickListener(v -> {
            if (awayScore > 0) awayScore--;
            updateScoreUi();
        });

        btnStartPause.setOnClickListener(v -> toggleTimer());
        view.findViewById(R.id.btnNextHalf).setOnClickListener(v -> advancePeriod());
        view.findViewById(R.id.btnAddStoppage).setOnClickListener(v -> {
            stoppageMinutes = (stoppageMinutes + 1) % 16;
            updatePeriodUi();
        });
        view.findViewById(R.id.btnReset).setOnClickListener(v -> confirmReset());

        view.findViewById(R.id.btnEventGoal).setOnClickListener(v -> showLogEventDialog(MatchEvent.TYPE_GOAL));
        view.findViewById(R.id.btnEventYellow).setOnClickListener(v -> showLogEventDialog(MatchEvent.TYPE_YELLOW));
        view.findViewById(R.id.btnEventRed).setOnClickListener(v -> showLogEventDialog(MatchEvent.TYPE_RED));
        view.findViewById(R.id.btnEventCorner).setOnClickListener(v -> showLogEventDialog(MatchEvent.TYPE_CORNER));

        view.findViewById(R.id.btnSaveMatch).setOnClickListener(v -> saveCurrentMatch());
        view.findViewById(R.id.btnShareMatch).setOnClickListener(v -> shareCurrentMatch());

        updateScoreUi();
        updatePeriodUi();
        updateTimerUi();
        updateEmptyEventsUi();
        btnStartPause.setText(timerRunning ? R.string.btn_pause : R.string.btn_start);
        if (timerRunning) {
            handler.removeCallbacks(timerTick);
            handler.postDelayed(timerTick, 1000L);
        }
    }

    private int getPeriodTargetSeconds() {
        if (periodIndex == 0) {
            return (halfDurationMinutes + stoppageMinutes) * 60;
        } else if (periodIndex == 1) {
            return (halfDurationMinutes * 2 + stoppageMinutes) * 60;
        } else {
            return (halfDurationMinutes * 2 + 30 + stoppageMinutes) * 60;
        }
    }

    private void toggleTimer() {
        timerRunning = !timerRunning;
        handler.removeCallbacks(timerTick);
        if (timerRunning) {
            btnStartPause.setText(R.string.btn_pause);
            handler.postDelayed(timerTick, 1000L);
        } else {
            btnStartPause.setText(R.string.btn_start);
        }
    }

    private void advancePeriod() {
        periodIndex = (periodIndex + 1) % 3;
        stoppageMinutes = 0;
        halfAlerted = false;
        if (periodIndex == 1 && elapsedSeconds < halfDurationMinutes * 60) {
            elapsedSeconds = halfDurationMinutes * 60;
        } else if (periodIndex == 2 && elapsedSeconds < halfDurationMinutes * 2 * 60) {
            elapsedSeconds = halfDurationMinutes * 2 * 60;
        } else if (periodIndex == 0) {
            elapsedSeconds = 0;
        }
        updatePeriodUi();
        updateTimerUi();
    }

    private void showHalfLengthDialog() {
        final int[] options = {15, 25, 30, 45};
        String[] labels = new String[options.length];
        int checked = 3;
        for (int i = 0; i < options.length; i++) {
            labels[i] = getString(R.string.half_length_label, options[i]);
            if (options[i] == halfDurationMinutes) checked = i;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.half_length_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    halfDurationMinutes = options[which];
                    halfAlerted = false;
                    updatePeriodUi();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showRenameDialog(boolean isHome) {
        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setHint(R.string.dialog_team_hint);
        input.setText(isHome ? homeTeam : awayTeam);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_rename_team)
                .setView(input)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        if (isHome) {
                            homeTeam = name;
                            homeCustomNamed = true;
                        } else {
                            awayTeam = name;
                            awayCustomNamed = true;
                        }
                        updateScoreUi();
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showLogEventDialog(String type) {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        RadioGroup radioGroup = new RadioGroup(requireContext());
        radioGroup.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton rbHome = new RadioButton(requireContext());
        rbHome.setText(homeTeam);
        rbHome.setChecked(true);
        RadioButton rbAway = new RadioButton(requireContext());
        rbAway.setText(awayTeam);
        radioGroup.addView(rbHome);
        radioGroup.addView(rbAway);

        EditText etPlayer = new EditText(requireContext());
        etPlayer.setHint(R.string.dialog_player_hint);
        etPlayer.setInputType(InputType.TYPE_CLASS_TEXT);

        container.addView(radioGroup);
        container.addView(etPlayer);

        int currentMinute = Math.max(1, (elapsedSeconds / 60) + (elapsedSeconds % 60 > 0 ? 1 : 0));
        String typeLabel = getEventLabel(type);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.dialog_log_event, typeLabel, currentMinute + "'"))
                .setView(container)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    boolean isHome = rbHome.isChecked();
                    String side = isHome ? MatchEvent.SIDE_HOME : MatchEvent.SIDE_AWAY;
                    String team = isHome ? homeTeam : awayTeam;
                    String note = etPlayer.getText().toString().trim();
                    MatchEvent ev = new MatchEvent(currentMinute, type, side, team, note);
                    matchEvents.add(0, ev);
                    SESSION_EVENTS.clear();
                    SESSION_EVENTS.addAll(matchEvents);
                    eventAdapter.notifyItemInserted(0);
                    if (MatchEvent.TYPE_GOAL.equals(type)) {
                        if (isHome) homeScore++;
                        else awayScore++;
                        updateScoreUi();
                    }
                    updateEmptyEventsUi();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private String getEventLabel(String type) {
        switch (type) {
            case MatchEvent.TYPE_GOAL:
                return getString(R.string.event_goal);
            case MatchEvent.TYPE_YELLOW:
                return getString(R.string.event_yellow);
            case MatchEvent.TYPE_RED:
                return getString(R.string.event_red);
            case MatchEvent.TYPE_CORNER:
                return getString(R.string.event_corner);
            default:
                return type;
        }
    }

    private void confirmReset() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_reset_title)
                .setMessage(R.string.dialog_reset_msg)
                .setPositiveButton(R.string.dialog_confirm, (d, w) -> {
                    timerRunning = false;
                    handler.removeCallbacks(timerTick);
                    btnStartPause.setText(R.string.btn_start);
                    elapsedSeconds = 0;
                    periodIndex = 0;
                    stoppageMinutes = 0;
                    halfAlerted = false;
                    homeScore = 0;
                    awayScore = 0;
                    matchEvents.clear();
                    SESSION_EVENTS.clear();
                    eventAdapter.notifyDataSetChanged();
                    updateScoreUi();
                    updatePeriodUi();
                    updateTimerUi();
                    updateEmptyEventsUi();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private MatchRecord buildCurrentRecord() {
        return new MatchRecord(
                0,
                homeTeam,
                awayTeam,
                homeScore,
                awayScore,
                formatClock(elapsedSeconds),
                System.currentTimeMillis(),
                matchEvents
        );
    }

    private void saveCurrentMatch() {
        MatchRecord record = buildCurrentRecord();
        dbHelper.insertMatch(record);
        Toast.makeText(requireContext(), R.string.toast_match_saved, Toast.LENGTH_SHORT).show();
        if (getActivity() instanceof OnMatchSavedListener) {
            ((OnMatchSavedListener) getActivity()).onMatchSaved();
        }
    }

    private void shareCurrentMatch() {
        MatchRecord record = buildCurrentRecord();
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, record.formatShareSummary());
        startActivity(Intent.createChooser(share, getString(R.string.btn_share)));
    }

    private void updateScoreUi() {
        tvHomeName.setText(homeTeam);
        tvAwayName.setText(awayTeam);
        tvHomeScore.setText(String.valueOf(homeScore));
        tvAwayScore.setText(String.valueOf(awayScore));
    }

    private void updatePeriodUi() {
        if (periodIndex == 0) {
            tvPeriodBadge.setText(R.string.period_first_half);
        } else if (periodIndex == 1) {
            tvPeriodBadge.setText(R.string.period_second_half);
        } else {
            tvPeriodBadge.setText(R.string.period_extra_time);
        }
        tvHalfLength.setText(getString(R.string.half_length_label, halfDurationMinutes));
        if (stoppageMinutes > 0) {
            tvStoppageBadge.setVisibility(View.VISIBLE);
            tvStoppageBadge.setText(getString(R.string.stoppage_format, stoppageMinutes));
        } else {
            tvStoppageBadge.setVisibility(View.GONE);
        }
    }

    private void updateTimerUi() {
        tvTimer.setText(formatClock(elapsedSeconds));
    }

    private void updateEmptyEventsUi() {
        tvEventsEmpty.setVisibility(matchEvents.isEmpty() ? View.VISIBLE : View.GONE);
    }

    public static String formatClock(int totalSeconds) {
        int safe = Math.max(0, totalSeconds);
        int mins = safe / 60;
        int secs = safe % 60;
        return String.format(Locale.US, "%02d:%02d", mins, secs);
    }

    private void playGentleWhistleBeep() {
        try {
            ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85);
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 350);
            handler.postDelayed(tg::release, 500L);
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_HOME_TEAM, homeTeam);
        outState.putString(STATE_AWAY_TEAM, awayTeam);
        outState.putBoolean(STATE_HOME_CUSTOM, homeCustomNamed);
        outState.putBoolean(STATE_AWAY_CUSTOM, awayCustomNamed);
        outState.putInt(STATE_HOME_SCORE, homeScore);
        outState.putInt(STATE_AWAY_SCORE, awayScore);
        outState.putInt(STATE_ELAPSED, elapsedSeconds);
        outState.putInt(STATE_HALF_MIN, halfDurationMinutes);
        outState.putInt(STATE_PERIOD, periodIndex);
        outState.putInt(STATE_STOPPAGE, stoppageMinutes);
        outState.putBoolean(STATE_RUNNING, timerRunning);
        outState.putBoolean(STATE_ALERTED, halfAlerted);
        SESSION_EVENTS.clear();
        SESSION_EVENTS.addAll(matchEvents);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(timerTick);
    }
}
