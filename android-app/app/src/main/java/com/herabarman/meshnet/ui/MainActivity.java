package com.herabarman.meshnet.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.herabarman.meshnet.R;
import com.herabarman.meshnet.android.MeshNet;
import com.herabarman.meshnet.android.VoiceKit;
import com.herabarman.meshnet.core.MeshEngineManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private MeshEngineManager engine;
    private MaterialToolbar toolbar;
    private boolean appliedDeepBlue;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                engine.startMesh();
                Toast.makeText(this, R.string.toast_mesh_started, Toast.LENGTH_SHORT).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        engine = MeshEngineManager.getInstance();
        engine.init(this);
        if (!engine.getConfig().isOnboarded()
                || (engine.getConfig().isPasswordLockEnabled() && !engine.isSessionUnlocked())) {
            super.onCreate(savedInstanceState);
            startActivity(new Intent(this, AuthGateActivity.class));
            finish();
            return;
        }
        appliedDeepBlue = engine.getConfig().isDeepBlueTheme();
        if (appliedDeepBlue) {
            setTheme(R.style.Theme_MeshNet_DeepBlue);
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.top_app_bar);
        if (appliedDeepBlue) {
            toolbar.setBackgroundColor(getColor(R.color.mesh_deep_blue_primary));
        }
        setSupportActionBar(toolbar);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_chats) {
                selected = new ChatsFragment();
                toolbar.setTitle(R.string.title_chats);
            } else if (id == R.id.nav_groups) {
                selected = new GroupsFragment();
                toolbar.setTitle(R.string.title_groups);
            } else if (id == R.id.nav_alerts) {
                selected = new AlertsFragment();
                toolbar.setTitle(R.string.title_alerts);
            } else if (id == R.id.nav_peers) {
                selected = new PeersFragment();
                toolbar.setTitle(R.string.title_peers);
            } else {
                selected = new ToolsFragment();
                toolbar.setTitle(R.string.title_tools);
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, selected)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_chats);
        }

        observeEngineState();
        requestMeshPermissionsAndStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (engine != null && engine.getConfig().isDeepBlueTheme() != appliedDeepBlue) {
            recreate();
        }
    }

    private void observeEngineState() {
        engine.getEngineRunningLive().observe(this, running -> {
            String user = engine.getConfig().getPeerToken();
            toolbar.setSubtitle(Boolean.TRUE.equals(running)
                    ? getString(R.string.subtitle_mesh_active, user)
                    : getString(R.string.subtitle_mesh_stopped));
        });

        engine.getLostCommandEventLive().observe(this, cmdEvent -> {
            if (cmdEvent == null) return;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.title_lost_command_received)
                    .setMessage(cmdEvent)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });

        engine.getAntiStalkingAlertLive().observe(this, info -> {
            if (info == null) return;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.title_anti_stalking_warning)
                    .setMessage(info)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });
    }

    private void requestMeshPermissionsAndStart() {
        List<String> needed = new ArrayList<>();
        needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
        needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        needed.add(Manifest.permission.RECORD_AUDIO);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            needed.add(Manifest.permission.BLUETOOTH_SCAN);
            needed.add(Manifest.permission.BLUETOOTH_CONNECT);
            needed.add(Manifest.permission.BLUETOOTH_ADVERTISE);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.NEARBY_WIFI_DEVICES);
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        try {
            String[] meshPerms = MeshNet.requiredPermissions();
            if (meshPerms != null) {
                for (String p : meshPerms) {
                    if (!needed.contains(p)) needed.add(p);
                }
            }
            String[] voicePerms = VoiceKit.permissions();
            if (voicePerms != null) {
                for (String p : voicePerms) {
                    if (!needed.contains(p)) needed.add(p);
                }
            }
        } catch (Exception ignored) {}

        List<String> missing = new ArrayList<>();
        for (String perm : needed) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                missing.add(perm);
            }
        }

        if (missing.isEmpty()) {
            engine.startMesh();
        } else {
            permissionLauncher.launch(missing.toArray(new String[0]));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_top_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_new_chat) {
            showNewPeerDialog();
            return true;
        } else if (id == R.id.action_lock_app) {
            engine.lockSession();
            startActivity(new Intent(this, AuthGateActivity.class));
            finish();
            return true;
        } else if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showNewPeerDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, 0);

        final EditText etPeerId = new EditText(this);
        etPeerId.setHint(R.string.hint_enter_peer_id);
        layout.addView(etPeerId);

        new AlertDialog.Builder(this)
                .setTitle(R.string.title_start_offline_chat)
                .setView(layout)
                .setPositiveButton(R.string.action_open_chat, (dialog, which) -> {
                    String peerId = com.herabarman.meshnet.core.MeshConfigStore.normalizeUsername(
                            etPeerId.getText().toString()
                    );
                    if (!peerId.isEmpty()) {
                        engine.knowUser(peerId);
                        Intent intent = new Intent(this, ChatActivity.class);
                        intent.putExtra(ChatActivity.EXTRA_PEER_ID, peerId);
                        startActivity(intent);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
