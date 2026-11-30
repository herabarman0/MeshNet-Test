package com.herabarman.meshnet.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.android.MeshService;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.kit.LostPhone;

import java.util.List;

public class ToolsFragment extends Fragment {

    private TextView tvDiagnostics;
    private TextView tvSightings;
    private TextView tvVoiceTest;
    private TextView tvHotspotStatus;
    private TextView tvBenchmark;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tools, container, false);
        MeshEngineManager engine = MeshEngineManager.getInstance();

        EditText etSecret = v.findViewById(R.id.et_lost_secret);
        Button btnArm = v.findViewById(R.id.btn_arm_lost);
        Button btnSearch = v.findViewById(R.id.btn_search_lost);
        Button btnRing = v.findViewById(R.id.btn_cmd_ring);
        Button btnLock = v.findViewById(R.id.btn_cmd_lock);
        Button btnHotspot = v.findViewById(R.id.btn_toggle_hotspot);
        Button btnBattery = v.findViewById(R.id.btn_battery_exempt);
        Button btnVoiceTest = v.findViewById(R.id.btn_voice_self_test);
        Button btnBenchmark = v.findViewById(R.id.btn_engine_benchmark);
        Button btnRefreshDiag = v.findViewById(R.id.btn_refresh_diagnostics);

        tvSightings = v.findViewById(R.id.tv_lost_sightings);
        tvHotspotStatus = v.findViewById(R.id.tv_hotspot_status);
        tvVoiceTest = v.findViewById(R.id.tv_voice_test_result);
        tvBenchmark = v.findViewById(R.id.tv_engine_benchmark_result);
        tvDiagnostics = v.findViewById(R.id.tv_diagnostics_output);

        btnArm.setOnClickListener(view -> {
            String secret = etSecret.getText().toString().trim();
            if (!secret.isEmpty()) {
                engine.armLostPhone(secret);
                Toast.makeText(requireContext(), R.string.toast_lost_armed, Toast.LENGTH_SHORT).show();
            }
        });

        btnSearch.setOnClickListener(view -> {
            String secret = etSecret.getText().toString().trim();
            if (!secret.isEmpty()) {
                engine.searchLostPhone(secret);
                refreshSightings(engine);
            }
        });

        btnRing.setOnClickListener(view -> engine.sendLostPhoneCommand(LostPhone.CMD_RING));
        btnLock.setOnClickListener(view -> engine.sendLostPhoneCommand(LostPhone.CMD_LOCK));

        btnHotspot.setOnClickListener(view -> engine.toggleLocalHotspot());
        engine.getHotspotStatusLive().observe(getViewLifecycleOwner(), status -> tvHotspotStatus.setText(status));

        btnBattery.setOnClickListener(view -> {
            try {
                startActivity(MeshService.batteryExemptionIntent(requireContext()));
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Battery settings unavailable", Toast.LENGTH_SHORT).show();
            }
        });

        btnVoiceTest.setOnClickListener(view -> {
            tvVoiceTest.setText("Testing audio & codecs...");
            engine.runVoiceSelfTestAsync(report -> tvVoiceTest.setText(report));
        });

        btnBenchmark.setOnClickListener(view -> tvBenchmark.setText(engine.runEngineBenchmark()));

        btnRefreshDiag.setOnClickListener(view -> {
            tvDiagnostics.setText(engine.getDiagnosticsText());
            refreshSightings(engine);
        });

        tvDiagnostics.setText(engine.getDiagnosticsText());
        return v;
    }

    private void refreshSightings(MeshEngineManager engine) {
        List<String> list = engine.getLostSightings();
        if (list.isEmpty()) {
            tvSightings.setText(R.string.label_no_sightings);
        } else {
            tvSightings.setText(String.join("\n", list));
        }
    }
}
