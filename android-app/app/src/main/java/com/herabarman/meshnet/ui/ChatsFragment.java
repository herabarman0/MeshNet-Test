package com.herabarman.meshnet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.ui.adapter.PeerAdapter;

public class ChatsFragment extends Fragment {

    private PeerAdapter adapter;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_chats, container, false);
        RecyclerView rv = v.findViewById(R.id.rv_chats);
        tvEmpty = v.findViewById(R.id.tv_chats_empty);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PeerAdapter(peer -> {
            Intent intent = new Intent(requireContext(), ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_PEER_ID, peer.getId());
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        MeshEngineManager.getInstance().getPeersLive().observe(getViewLifecycleOwner(), peers -> {
            adapter.submitList(peers);
            tvEmpty.setVisibility(peers == null || peers.isEmpty() ? View.VISIBLE : View.GONE);
        });

        return v;
    }
}
