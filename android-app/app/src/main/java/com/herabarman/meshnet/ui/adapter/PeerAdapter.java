package com.herabarman.meshnet.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.model.PeerNode;

import java.util.ArrayList;
import java.util.List;

public class PeerAdapter extends RecyclerView.Adapter<PeerAdapter.PeerVH> {

    public interface OnPeerClickListener {
        void onPeerClick(PeerNode peer);
    }

    private final List<PeerNode> items = new ArrayList<>();
    private final OnPeerClickListener listener;

    public PeerAdapter(OnPeerClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<PeerNode> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PeerVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_peer, parent, false);
        return new PeerVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull PeerVH holder, int position) {
        PeerNode peer = items.get(position);
        holder.bind(peer, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PeerVH extends RecyclerView.ViewHolder {
        private final TextView tvAvatar;
        private final TextView tvName;
        private final TextView tvSubtitle;
        private final TextView tvStatus;

        PeerVH(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tv_peer_avatar);
            tvName = itemView.findViewById(R.id.tv_peer_name);
            tvSubtitle = itemView.findViewById(R.id.tv_peer_subtitle);
            tvStatus = itemView.findViewById(R.id.tv_peer_status);
        }

        void bind(PeerNode peer, OnPeerClickListener listener) {
            String initial = peer.getDisplayName().isEmpty()
                    ? "?"
                    : peer.getDisplayName().substring(0, 1).toUpperCase();
            tvAvatar.setText(initial);
            tvName.setText(peer.getDisplayName() + " · " + peer.getPeerToken());

            if (peer.isKeyRevoked()) {
                tvSubtitle.setText(R.string.label_key_revoked);
            } else if (!peer.getLastMessagePreview().isEmpty()) {
                tvSubtitle.setText(peer.getLastMessagePreview());
            } else {
                tvSubtitle.setText(peer.isOnlineNearby() ? R.string.label_peer_nearby : R.string.label_peer_dtn);
            }

            if (peer.isOnlineNearby()) {
                String label = peer.isAutoDiscovered() ? "Auto · " : "Mesh · ";
                tvStatus.setText(label + peer.getLinkQualityPercent() + "%");
                tvStatus.setTextColor(0xFF0F766E);
            } else {
                tvStatus.setText("DTN Relay");
                tvStatus.setTextColor(0xFF64748B);
            }

            itemView.setOnClickListener(v -> listener.onPeerClick(peer));
        }
    }
}
