package com.herabarman.meshnet.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshConfigStore;
import com.herabarman.meshnet.core.MeshEngineManager;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        MeshEngineManager engine = MeshEngineManager.getInstance();
        engine.init(this);
        MeshConfigStore cfg = engine.getConfig();
        if (cfg.isDeepBlueTheme()) {
            setTheme(R.style.Theme_MeshNet_DeepBlue);
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        MaterialToolbar toolbar = findViewById(R.id.settings_toolbar);
        if (cfg.isDeepBlueTheme()) {
            toolbar.setBackgroundColor(getColor(R.color.mesh_deep_blue_primary));
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        EditText etUserId = findViewById(R.id.et_user_id);
        EditText etNewPassword = findViewById(R.id.et_new_password);
        EditText etServerUrl = findViewById(R.id.et_server_url);
        EditText etSpillBudget = findViewById(R.id.et_spill_budget);

        SwitchMaterial swPassLock = findViewById(R.id.sw_pass_lock);
        SwitchMaterial swDtn = findViewById(R.id.sw_dtn);
        SwitchMaterial swAdaptive = findViewById(R.id.sw_adaptive);
        SwitchMaterial swBulk = findViewById(R.id.sw_bulk);
        SwitchMaterial swSpill = findViewById(R.id.sw_spill);
        SwitchMaterial swWifiChannel = findViewById(R.id.sw_wifi_channel);
        SwitchMaterial swWifiDirect = findViewById(R.id.sw_wifi_direct);
        SwitchMaterial swMaskTraffic = findViewById(R.id.sw_mask_traffic);
        SwitchMaterial swEnhancePhotos = findViewById(R.id.sw_enhance_photos);
        SwitchMaterial swLostPhone = findViewById(R.id.sw_lost_phone);
        SwitchMaterial swMiniApps = findViewById(R.id.sw_mini_apps);
        SwitchMaterial swSignedMiniApps = findViewById(R.id.sw_signed_mini_apps);
        SwitchMaterial swDirect = findViewById(R.id.sw_direct);
        SwitchMaterial swDeepBlue = findViewById(R.id.sw_deep_blue_theme);
        SwitchMaterial swBgService = findViewById(R.id.sw_bg_service);

        etUserId.setText(cfg.getPeerToken());
        etServerUrl.setText(cfg.getServerUrl());
        etSpillBudget.setText(String.valueOf(cfg.getSpillBudgetBytesPerSec()));

        swPassLock.setChecked(cfg.isPasswordLockEnabled());
        swDeepBlue.setChecked(cfg.isDeepBlueTheme());
        swDtn.setChecked(cfg.isDtnEnabled());
        swAdaptive.setChecked(cfg.isAdaptiveEnabled());
        swBulk.setChecked(cfg.isBulkEnabled());
        swSpill.setChecked(cfg.isSpillEnabled());
        swWifiChannel.setChecked(cfg.isWifiChannelEnabled());
        swWifiDirect.setChecked(cfg.isWifiDirectEnabled());
        swMaskTraffic.setChecked(cfg.isMaskTrafficEnabled());
        swEnhancePhotos.setChecked(cfg.isEnhancePhotosEnabled());
        swLostPhone.setChecked(cfg.isLostPhoneEnabled());
        swMiniApps.setChecked(cfg.isMiniAppsEnabled());
        swSignedMiniApps.setChecked(cfg.isSignedMiniAppsEnabled());
        swDirect.setChecked(cfg.isDirectEnabled());
        swBgService.setChecked(cfg.isBackgroundServiceEnabled());

        Button btnSaveApply = findViewById(R.id.btn_save_apply_options);
        btnSaveApply.setOnClickListener(v -> {
            cfg.setPasswordLockEnabled(swPassLock.isChecked());
            String newPass = etNewPassword.getText().toString();
            if (!newPass.isEmpty()) {
                if (newPass.length() < 4) {
                    etNewPassword.setError("কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন");
                    return;
                }
                cfg.updatePassword(newPass);
            }
            cfg.setServerUrl(etServerUrl.getText().toString().trim());
            try {
                cfg.setSpillBudgetBytesPerSec(Integer.parseInt(etSpillBudget.getText().toString().trim()));
            } catch (NumberFormatException ignored) {}

            cfg.setDtnEnabled(swDtn.isChecked());
            cfg.setAdaptiveEnabled(swAdaptive.isChecked());
            cfg.setBulkEnabled(swBulk.isChecked());
            cfg.setSpillEnabled(swSpill.isChecked());
            cfg.setWifiChannelEnabled(swWifiChannel.isChecked());
            cfg.setWifiDirectEnabled(swWifiDirect.isChecked());
            cfg.setMaskTrafficEnabled(swMaskTraffic.isChecked());
            cfg.setEnhancePhotosEnabled(swEnhancePhotos.isChecked());
            cfg.setLostPhoneEnabled(swLostPhone.isChecked());
            cfg.setMiniAppsEnabled(swMiniApps.isChecked());
            cfg.setSignedMiniAppsEnabled(swSignedMiniApps.isChecked());
            cfg.setDirectEnabled(swDirect.isChecked());
            cfg.setBackgroundServiceEnabled(swBgService.isChecked());
            cfg.setUiTheme(swDeepBlue.isChecked() ? "deep_blue" : "teal");

            engine.restartMesh();
            Toast.makeText(this, R.string.toast_options_applied, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
