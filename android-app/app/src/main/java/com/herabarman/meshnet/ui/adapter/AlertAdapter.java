package com.herabarman.meshnet.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.model.AlertItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.AlertVH> {

    private final List<AlertItem> items = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd MMM HH:mm", Locale.getDefault());

    public void submitList(List<AlertItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlertVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alert, parent, false);
        return new AlertVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertVH holder, int position) {
        holder.bind(items.get(position), fmt);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AlertVH extends RecyclerView.ViewHolder {
        private final TextView tvType;
        private final TextView tvText;
        private final TextView tvMeta;

        AlertVH(@NonNull View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tv_alert_type);
            tvText = itemView.findViewById(R.id.tv_alert_text);
            tvMeta = itemView.findViewById(R.id.tv_alert_meta);
        }

        void bind(AlertItem item, SimpleDateFormat fmt) {
            String typeLabel = "INFO";
            if (item.getType() == com.herabarman.meshnet.kit.Alerts.SOS) typeLabel = "SOS";
            else if (item.getType() == com.herabarman.meshnet.kit.Alerts.WARNING) typeLabel = "WARNING";
            else if (item.getType() == com.herabarman.meshnet.kit.Alerts.PIN) typeLabel = "PIN";

            tvType.setText(typeLabel + (item.isOfficial() ? " · OFFICIAL" : ""));
            tvText.setText(item.getText());
            tvMeta.setText(item.getArea() + " · "
                    + String.format(Locale.US, "%.4f, %.4f", item.getLat(), item.getLon())
                    + " · " + fmt.format(new Date(item.getTimestamp())));
        }
    }
}
