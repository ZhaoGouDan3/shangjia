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

    private int currentFormat = 7;
    private String currentFormation = "2-3-1";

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

        MaterialButtonToggleGroup toggleFormat = view.findViewById(R.id.toggleFormat);
        toggleFormat.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnFormat5) {
                currentFormat = 5;
            } else if (checkedId == R.id.btnFormat11) {
                currentFormat = 11;
            } else {
                currentFormat = 7;
            }
            refreshFormationSpinner();
        });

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
        currentFormation = formations.get(0);
        pitchView.loadFormation(currentFormat, currentFormation);
    }
}
