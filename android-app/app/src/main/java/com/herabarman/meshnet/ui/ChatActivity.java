package com.herabarman.meshnet.ui;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.model.PeerNode;
import com.herabarman.meshnet.ui.adapter.MessageAdapter;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_PEER_ID = "extra_peer_id";

    private MeshEngineManager engine;
    private String peerId;
    private MessageAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etMessage;
    private CheckBox cbHighPriority;
    private View keyWarningBanner;
    private TextView tvPttStatus;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) sendSelectedBytes(uri, true);
            });

    private final ActivityResultLauncher<String> pickFileLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) sendSelectedBytes(uri, false);
            });

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        engine = MeshEngineManager.getInstance();
        engine.init(this);
        boolean deepBlue = engine.getConfig().isDeepBlueTheme();
        if (deepBlue) {
            setTheme(R.style.Theme_MeshNet_DeepBlue);
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        peerId = getIntent().getStringExtra(EXTRA_PEER_ID);
        if (peerId == null || peerId.isEmpty()) {
            finish();
            return;
        }

        engine.knowUser(peerId);

        MaterialToolbar toolbar = findViewById(R.id.chat_toolbar);
        if (deepBlue) {
            toolbar.setBackgroundColor(getColor(R.color.mesh_deep_blue_primary));
        }
        toolbar.setTitle(peerId);
        toolbar.setSubtitle(R.string.subtitle_e2e_pq);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvMessages = findViewById(R.id.rv_messages);
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(deepBlue);
        rvMessages.setAdapter(adapter);

        etMessage = findViewById(R.id.et_chat_input);
        cbHighPriority = findViewById(R.id.cb_high_priority);
        keyWarningBanner = findViewById(R.id.banner_key_warning);
        tvPttStatus = findViewById(R.id.tv_ptt_status);

        Button btnSend = findViewById(R.id.btn_send);
        Button btnSos = findViewById(R.id.btn_send_sos);
        Button btnPhoto = findViewById(R.id.btn_pick_photo);
        Button btnFile = findViewById(R.id.btn_pick_file);
        Button btnPtt = findViewById(R.id.btn_ptt_hold);
        Button btnAcceptKey = findViewById(R.id.btn_accept_new_key);

        btnSend.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (text.isEmpty()) return;
            engine.sendText(peerId, text, cbHighPriority.isChecked());
            etMessage.setText("");
        });

        btnSos.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (text.isEmpty()) text = getString(R.string.default_sos_text);
            engine.sendSos(peerId, text);
            etMessage.setText("");
            Toast.makeText(this, R.string.toast_sos_sent, Toast.LENGTH_SHORT).show();
        });

        btnPhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnFile.setOnClickListener(v -> pickFileLauncher.launch("*/*"));

        btnPtt.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                engine.pttPress(peerId);
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                engine.pttRelease();
                return true;
            }
            return false;
        });

        btnAcceptKey.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.title_accept_new_key)
                .setMessage(R.string.msg_accept_new_key)
                .setPositiveButton(R.string.action_accept, (d, w) -> {
                    engine.acceptNewKey(peerId);
                    updateKeyWarning();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show());

        engine.getChatUpdateTick().observe(this, tick -> refreshMessages());
        engine.getPttStatusLive().observe(this, s -> tvPttStatus.setText("PTT: " + s));
        engine.getPeersLive().observe(this, peers -> updateKeyWarning());

        refreshMessages();
        updateKeyWarning();
    }

    private void refreshMessages() {
        adapter.submitList(engine.getMessagesForPeer(peerId));
        if (adapter.getItemCount() > 0) {
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        }
        engine.markChatSeen(peerId);
    }

    private void updateKeyWarning() {
        PeerNode peer = engine.getPeer(peerId);
        if (peer != null && (peer.isKeyRevoked() || peer.isKeyChangedPendingAccept())) {
            keyWarningBanner.setVisibility(View.VISIBLE);
        } else {
            keyWarningBanner.setVisibility(View.GONE);
        }
    }

    private void sendSelectedBytes(Uri uri, boolean isPhoto) {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) return;
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = is.read(chunk)) != -1) {
                buffer.write(chunk, 0, n);
            }
            byte[] data = buffer.toByteArray();
            if (isPhoto) {
                engine.sendPhoto(peerId, data);
            } else {
                boolean useLarge = data.length > 64 * 1024;
                engine.sendBlobOrLarge(peerId, data, useLarge);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Read failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
