package com.pitchboard.football.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.pitchboard.football.R;
import com.pitchboard.football.model.FormationPresets;

import java.util.List;

public class TacticsFragment extends Fragment {

    private TacticsPitchView pitchView;
    private Spinner spinnerFormation;
    private TextView tvTip;
    private MaterialButton btnToggleDraw;

    private static final String STATE_FORMAT = "tactics_format";
    private static final String STATE_FORMATION = "tactics_formation";
    private static final String STATE_DRAW_MODE = "tactics_draw_mode";

    private int currentFormat = 7;
    private String currentFormation = "2-3-1";
    private boolean restoredDrawMode = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tactics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pitchView = view.findViewById(R.id.pitchView);
        spinnerFormation = view.findViewById(R.id.spinnerFormation);
        tvTip = view.findViewById(R.id.tvTacticsTip);
        btnToggleDraw = view.findViewById(R.id.btnToggleDraw);

        Bundle state = savedInstanceState != null ? savedInstanceState : getArguments();
        if (state != null) {
            currentFormat = state.getInt(STATE_FORMAT, 7);
            currentFormation = state.getString(STATE_FORMATION, "2-3-1");
            restoredDrawMode = state.getBoolean(STATE_DRAW_MODE, false);
        }

        MaterialButtonToggleGroup toggleFormat = view.findViewById(R.id.toggleFormat);
        int checkedFormatId = R.id.btnFormat7;
        if (currentFormat == 5) checkedFormatId = R.id.btnFormat5;
        else if (currentFormat == 11) checkedFormatId = R.id.btnFormat11;
        toggleFormat.check(checkedFormatId);

        toggleFormat.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            int nextFormat = 7;
            if (checkedId == R.id.btnFormat5) {
                nextFormat = 5;
            } else if (checkedId == R.id.btnFormat11) {
                nextFormat = 11;
            }
            if (nextFormat != currentFormat) {
                currentFormat = nextFormat;
                currentFormation = FormationPresets.getFormationsForFormat(currentFormat).get(0);
                refreshFormationSpinner();
            }
        });

        pitchView.setDrawMode(restoredDrawMode);
        btnToggleDraw.setText(restoredDrawMode ? R.string.tactics_mode_draw : R.string.tactics_mode_move);
        tvTip.setText(restoredDrawMode ? R.string.tactics_tip_draw : R.string.tactics_tip_move);

        btnToggleDraw.setOnClickListener(v -> {
            boolean nextDraw = !pitchView.isDrawMode();
            pitchView.setDrawMode(nextDraw);
            btnToggleDraw.setText(nextDraw ? R.string.tactics_mode_draw : R.string.tactics_mode_move);
            tvTip.setText(nextDraw ? R.string.tactics_tip_draw : R.string.tactics_tip_move);
        });

        view.findViewById(R.id.btnUndoStroke).setOnClickListener(v -> pitchView.undoLastStroke());
        view.findViewById(R.id.btnClearDrawings).setOnClickListener(v -> pitchView.clearDrawings());
        view.findViewById(R.id.btnResetFormation).setOnClickListener(v -> {
            pitchView.clearDrawings();
            pitchView.loadFormation(currentFormat, currentFormation);
        });

        refreshFormationSpinner();
    }

    private void refreshFormationSpinner() {
        List<String> formations = FormationPresets.getFormationsForFormat(currentFormat);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                formations
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFormation.setAdapter(adapter);
        int selectedIdx = formations.indexOf(currentFormation);
        if (selectedIdx < 0) selectedIdx = 0;
        currentFormation = formations.get(selectedIdx);
        spinnerFormation.setSelection(selectedIdx, false);
        spinnerFormation.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFormation = formations.get(position);
                pitchView.loadFormation(currentFormat, currentFormation);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        pitchView.loadFormation(currentFormat, currentFormation);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FORMAT, currentFormat);
        outState.putString(STATE_FORMATION, currentFormation);
        outState.putBoolean(STATE_DRAW_MODE, pitchView != null && pitchView.isDrawMode());
    }
}
