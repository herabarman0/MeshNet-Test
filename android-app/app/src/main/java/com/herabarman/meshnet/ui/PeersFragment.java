package com.herabarman.meshnet.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.kit.MeshClient;
import com.herabarman.meshnet.ui.adapter.PeerAdapter;

public class PeersFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_peers, container, false);

        MeshEngineManager engine = MeshEngineManager.getInstance();

        TextView tvFingerprint = v.findViewById(R.id.tv_my_fingerprint);
        Button btnCopyCard = v.findViewById(R.id.btn_copy_contact_card);
        Button btnAddContact = v.findViewById(R.id.btn_add_contact_card);
        Button btnRevokeSelf = v.findViewById(R.id.btn_revoke_my_identity);
        RecyclerView rvPeers = v.findViewById(R.id.rv_peers);

        tvFingerprint.setText(getString(R.string.label_my_fingerprint, engine.getMyFingerprint()));

        btnCopyCard.setOnClickListener(view -> {
            String card = engine.getMyContactCard();
            ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && card != null) {
                cm.setPrimaryClip(ClipData.newPlainText("MeshNet Contact Card", card));
                Toast.makeText(requireContext(), R.string.toast_card_copied, Toast.LENGTH_SHORT).show();
            }
        });

        btnAddContact.setOnClickListener(view -> {
            final EditText et = new EditText(requireContext());
            et.setHint(R.string.hint_paste_contact_card);
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.action_add_contact)
                    .setView(et)
                    .setPositiveButton(android.R.string.ok, (d, w) -> {
                        String card = et.getText().toString().trim();
                        if (!card.isEmpty()) {
                            MeshClient.ContactResult res = engine.addContactCard(card);
                            Toast.makeText(requireContext(), "Contact: " + res, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });

        btnRevokeSelf.setOnClickListener(view -> new AlertDialog.Builder(requireContext())
                .setTitle(R.string.action_revoke_identity)
                .setMessage(R.string.msg_revoke_identity_confirm)
                .setPositiveButton(R.string.action_revoke, (d, w) -> {
                    byte[] doc = engine.revokeMyIdentity();
                    Toast.makeText(requireContext(),
                            getString(R.string.toast_identity_revoked, doc.length),
                            Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show());

        rvPeers.setLayoutManager(new LinearLayoutManager(requireContext()));
        PeerAdapter adapter = new PeerAdapter(peer -> {
            String[] actions = {
                    getString(R.string.action_open_chat),
                    getString(R.string.action_revoke_peer_key)
            };
            new AlertDialog.Builder(requireContext())
                    .setTitle(peer.getId())
                    .setItems(actions, (d, idx) -> {
                        if (idx == 0) {
                            Intent intent = new Intent(requireContext(), ChatActivity.class);
                            intent.putExtra(ChatActivity.EXTRA_PEER_ID, peer.getId());
                            startActivity(intent);
                        } else {
                            engine.revokeContactKey(peer.getId());
                        }
                    })
                    .show();
        });
        rvPeers.setAdapter(adapter);
        engine.getPeersLive().observe(getViewLifecycleOwner(), adapter::submitList);

        return v;
    }
}
