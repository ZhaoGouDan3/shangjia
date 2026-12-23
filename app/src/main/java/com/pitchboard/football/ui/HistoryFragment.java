package com.pitchboard.football.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pitchboard.football.R;
import com.pitchboard.football.data.MatchDatabaseHelper;
import com.pitchboard.football.model.MatchRecord;

import java.util.List;
import java.util.Locale;

public class HistoryFragment extends Fragment {

    private MatchDatabaseHelper dbHelper;
    private MatchHistoryAdapter adapter;
    private TextView tvStatMatches;
    private TextView tvStatGoals;
    private TextView tvStatAvg;
    private View layoutEmpty;
    private RecyclerView rvHistory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = new MatchDatabaseHelper(requireContext());

        tvStatMatches = view.findViewById(R.id.tvStatMatches);
        tvStatGoals = view.findViewById(R.id.tvStatGoals);
        tvStatAvg = view.findViewById(R.id.tvStatAvg);
        layoutEmpty = view.findViewById(R.id.layoutHistoryEmpty);
        rvHistory = view.findViewById(R.id.rvHistory);

        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new MatchHistoryAdapter(new MatchHistoryAdapter.OnMatchActionListener() {
            @Override
            public void onMatchClick(MatchRecord record) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(record.homeTeam + " " + record.homeScore + " - "
                                + record.awayScore + " " + record.awayTeam)
                        .setMessage(record.formatShareSummary())
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show();
            }

            @Override
            public void onDeleteClick(MatchRecord record) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.history_delete_title)
                        .setMessage(getString(R.string.history_delete_msg, record.homeTeam, record.awayTeam))
                        .setPositiveButton(R.string.dialog_delete, (d, w) -> {
                            dbHelper.deleteMatch(record.id);
                            refreshHistory();
                        })
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .show();
            }
        });
        rvHistory.setAdapter(adapter);
        refreshHistory();
    }

    public void refreshHistory() {
        if (dbHelper == null || adapter == null) return;
        List<MatchRecord> list = dbHelper.getAllMatches();
        adapter.setItems(list);

        int count = list.size();
        int totalGoals = 0;
        for (MatchRecord r : list) {
            totalGoals += r.getTotalGoals();
        }
        double avg = count == 0 ? 0.0 : (double) totalGoals / count;

        tvStatMatches.setText(String.valueOf(count));
        tvStatGoals.setText(String.valueOf(totalGoals));
        tvStatAvg.setText(String.format(Locale.US, "%.1f", avg));

        boolean empty = list.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
