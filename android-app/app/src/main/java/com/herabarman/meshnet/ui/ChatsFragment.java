package com.herabarman.meshnet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshConfigStore;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.model.PeerNode;
import com.herabarman.meshnet.ui.adapter.PeerAdapter;

import java.util.ArrayList;
import java.util.List;

public class ChatsFragment extends Fragment {

    private PeerAdapter adapter;
    private TextView tvEmpty;
    private List<PeerNode> allPeers = new ArrayList<>();
    private String currentQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_chats, container, false);
        RecyclerView rv = v.findViewById(R.id.rv_chats);
        tvEmpty = v.findViewById(R.id.tv_chats_empty);
        TextView tvBanner = v.findViewById(R.id.tv_auto_connect_banner);
        EditText etSearch = v.findViewById(R.id.et_chat_search_user);

        MeshEngineManager engine = MeshEngineManager.getInstance();
        tvBanner.setText(getString(R.string.label_auto_connect_active, engine.getMyPeerToken()));
        if (engine.getConfig().isDeepBlueTheme()) {
            tvBanner.setTextColor(requireContext().getColor(R.color.mesh_deep_blue_primary));
        }

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PeerAdapter(peer -> {
            Intent intent = new Intent(requireContext(), ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_PEER_ID, peer.getId());
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = MeshConfigStore.normalizeUsername(s != null ? s.toString() : "");
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        engine.getPeersLive().observe(getViewLifecycleOwner(), peers -> {
            allPeers = peers != null ? peers : new ArrayList<>();
            applyFilter();
        });

        return v;
    }

    private void applyFilter() {
        List<PeerNode> filtered;
        if (currentQuery.isEmpty()) {
            filtered = allPeers;
        } else {
            filtered = new ArrayList<>();
            for (PeerNode p : allPeers) {
                if (p.getId().contains(currentQuery)
                        || p.getDisplayName().toLowerCase().contains(currentQuery)) {
                    filtered.add(p);
                }
            }
        }
        adapter.submitList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
