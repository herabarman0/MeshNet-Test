package com.herabarman.meshnet.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.kit.Alerts;
import com.herabarman.meshnet.ui.adapter.AlertAdapter;

public class AlertsFragment extends Fragment {

    private AlertAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_alerts, container, false);

        Spinner spType = v.findViewById(R.id.sp_alert_type);
        EditText etText = v.findViewById(R.id.et_alert_text);
        EditText etArea = v.findViewById(R.id.et_alert_area);
        Button btnSend = v.findViewById(R.id.btn_broadcast_alert);
        RecyclerView rv = v.findViewById(R.id.rv_alerts);

        String[] types = {"SOS", "WARNING", "PIN", "INFO"};
        spType.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, types));

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new AlertAdapter();
        rv.setAdapter(adapter);

        btnSend.setOnClickListener(view -> {
            String text = etText.getText().toString().trim();
            String area = etArea.getText().toString().trim();
            if (text.isEmpty()) return;
            if (area.isEmpty()) area = "Local Mesh Zone";

            int pos = spType.getSelectedItemPosition();
            int type = Alerts.INFO;
            if (pos == 0) type = Alerts.SOS;
            else if (pos == 1) type = Alerts.WARNING;
            else if (pos == 2) type = Alerts.PIN;

            MeshEngineManager.getInstance().sendEmergencyAlert(
                    type, text, 23.8103, 90.4125, area, 6 * 3600_000L
            );
            etText.setText("");
            Toast.makeText(requireContext(), R.string.toast_alert_broadcast, Toast.LENGTH_SHORT).show();
        });

        MeshEngineManager.getInstance().getAlertsLive().observe(getViewLifecycleOwner(), items -> adapter.submitList(items));
        return v;
    }
}
