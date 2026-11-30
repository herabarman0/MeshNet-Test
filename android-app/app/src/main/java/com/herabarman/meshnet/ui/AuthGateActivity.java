package com.herabarman.meshnet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshConfigStore;
import com.herabarman.meshnet.core.MeshEngineManager;

public class AuthGateActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        MeshEngineManager engine = MeshEngineManager.getInstance();
        engine.init(this);
        MeshConfigStore cfg = engine.getConfig();

        boolean deepBlue = cfg.isDeepBlueTheme();
        if (deepBlue) {
            setTheme(R.style.Theme_MeshNet_DeepBlue);
        }
        super.onCreate(savedInstanceState);

        if (cfg.isOnboarded() && (!cfg.isPasswordLockEnabled() || engine.isSessionUnlocked())) {
            engine.markSessionUnlocked();
            openMain();
            return;
        }

        setContentView(R.layout.activity_auth_gate);

        MaterialCardView headerCard = findViewById(R.id.card_auth_header);
        TextView tvAuthSubtitle = findViewById(R.id.tv_auth_subtitle);
        if (deepBlue) {
            headerCard.setCardBackgroundColor(getColor(R.color.mesh_deep_blue_primary));
            tvAuthSubtitle.setTextColor(0xFFCBD5E1);
        }

        View setupLayout = findViewById(R.id.layout_onboarding_setup);
        View unlockLayout = findViewById(R.id.layout_unlock_app);

        if (!cfg.isOnboarded()) {
            setupLayout.setVisibility(View.VISIBLE);
            unlockLayout.setVisibility(View.GONE);
            bindSetup(engine, cfg);
        } else {
            setupLayout.setVisibility(View.GONE);
            unlockLayout.setVisibility(View.VISIBLE);
            bindUnlock(engine, cfg, deepBlue);
        }
    }

    private void bindSetup(MeshEngineManager engine, MeshConfigStore cfg) {
        EditText etUsername = findViewById(R.id.et_setup_username);
        TextView tvPreview = findViewById(R.id.tv_setup_token_preview);
        EditText etPassword = findViewById(R.id.et_setup_password);
        EditText etConfirm = findViewById(R.id.et_setup_confirm_password);
        Button btnSubmit = findViewById(R.id.btn_complete_setup);

        etUsername.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String norm = MeshConfigStore.normalizeUsername(s != null ? s.toString() : "");
                tvPreview.setText("পিয়ার টোকেন: @" + (norm.isEmpty() ? "--" : norm));
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnSubmit.setOnClickListener(v -> {
            String rawUser = etUsername.getText().toString();
            String normUser = MeshConfigStore.normalizeUsername(rawUser);
            String pass = etPassword.getText().toString();
            String confirm = etConfirm.getText().toString();

            if (!MeshConfigStore.isValidUsername(normUser)) {
                etUsername.setError("৩ থেকে ২৪ অক্ষরের ইংরেজি ইউজারনেম দিন (যেমন: rahim)");
                return;
            }
            if (pass.length() < 4) {
                etPassword.setError("কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন");
                return;
            }
            if (!pass.equals(confirm)) {
                etConfirm.setError("পাসওয়ার্ড দুইটি মেলেনি");
                return;
            }

            if (cfg.completeOnboarding(normUser, rawUser.trim(), pass)) {
                engine.markSessionUnlocked();
                Toast.makeText(this, "ইউজারনেম @" + cfg.getUserId() + " সেট হয়েছে!", Toast.LENGTH_SHORT).show();
                openMain();
            }
        });
    }

    private void bindUnlock(MeshEngineManager engine, MeshConfigStore cfg, boolean deepBlue) {
        TextView tvBadge = findViewById(R.id.tv_locked_username_badge);
        EditText etPassword = findViewById(R.id.et_unlock_password);
        Button btnUnlock = findViewById(R.id.btn_unlock_app);

        tvBadge.setText("স্থায়ী ইউজারনেম ও টোকেন: " + cfg.getPeerToken());
        if (deepBlue) {
            tvBadge.setTextColor(getColor(R.color.mesh_deep_blue_primary));
        }

        btnUnlock.setOnClickListener(v -> {
            String pass = etPassword.getText().toString();
            if (cfg.verifyPassword(pass)) {
                engine.markSessionUnlocked();
                openMain();
            } else {
                etPassword.setError("ভুল পাসওয়ার্ড");
            }
        });
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
