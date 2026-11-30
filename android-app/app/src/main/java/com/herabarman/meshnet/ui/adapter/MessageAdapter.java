package com.herabarman.meshnet.ui.adapter;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.model.ChatMessage;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageVH> {

    private final List<ChatMessage> items = new ArrayList<>();
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final boolean deepBlue;

    public MessageAdapter() {
        this(false);
    }

    public MessageAdapter(boolean deepBlue) {
        this.deepBlue = deepBlue;
    }

    public void submitList(List<ChatMessage> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MessageVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
        return new MessageVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageVH holder, int position) {
        ChatMessage msg = items.get(position);
        holder.bind(msg, timeFmt, deepBlue);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class MessageVH extends RecyclerView.ViewHolder {
        private final View container;
        private final View bubble;
        private final TextView tvBadge;
        private final TextView tvText;
        private final ImageView ivPhoto;
        private final TextView tvMeta;

        MessageVH(@NonNull View itemView) {
            super(itemView);
            container = itemView.findViewById(R.id.msg_row_container);
            bubble = itemView.findViewById(R.id.msg_bubble);
            tvBadge = itemView.findViewById(R.id.tv_msg_badge);
            tvText = itemView.findViewById(R.id.tv_msg_text);
            ivPhoto = itemView.findViewById(R.id.iv_msg_photo);
            tvMeta = itemView.findViewById(R.id.tv_msg_meta);
        }

        void bind(ChatMessage msg, SimpleDateFormat fmt, boolean deepBlue) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) bubble.getLayoutParams();
            if (msg.isOutgoing()) {
                ((android.widget.LinearLayout) container).setGravity(android.view.Gravity.END);
                int outBg = deepBlue ? R.drawable.bg_bubble_out_blue : R.drawable.bg_bubble_out;
                bubble.setBackgroundResource(msg.getType() == ChatMessage.Type.SOS
                        ? R.drawable.bg_sos_card : outBg);
                tvText.setTextColor(Color.WHITE);
                tvMeta.setTextColor(Color.parseColor(deepBlue ? "#CBD5E1" : "#DCFCE7"));
                lp.setMarginStart(64);
                lp.setMarginEnd(0);
            } else {
                ((android.widget.LinearLayout) container).setGravity(android.view.Gravity.START);
                bubble.setBackgroundResource(msg.getType() == ChatMessage.Type.SOS
                        ? R.drawable.bg_sos_card : R.drawable.bg_bubble_in);
                tvText.setTextColor(msg.getType() == ChatMessage.Type.SOS ? Color.WHITE : Color.parseColor("#0F172A"));
                tvMeta.setTextColor(msg.getType() == ChatMessage.Type.SOS ? Color.WHITE : Color.parseColor("#64748B"));
                lp.setMarginStart(0);
                lp.setMarginEnd(64);
            }
            bubble.setLayoutParams(lp);

            if (msg.getType() == ChatMessage.Type.SOS) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText("SOS EMERGENCY");
            } else if (msg.isHighPriority()) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText("HIGH PRIORITY");
            } else {
                tvBadge.setVisibility(View.GONE);
            }

            tvText.setText(msg.getText());

            if (msg.getType() == ChatMessage.Type.PHOTO && msg.getPayload() != null) {
                Bitmap bmp = BitmapFactory.decodeByteArray(msg.getPayload(), 0, msg.getPayload().length);
                if (bmp != null) {
                    ivPhoto.setVisibility(View.VISIBLE);
                    ivPhoto.setImageBitmap(bmp);
                } else {
                    ivPhoto.setVisibility(View.GONE);
                }
            } else {
                ivPhoto.setVisibility(View.GONE);
            }

            String tick = "";
            if (msg.isOutgoing()) {
                switch (msg.getStatus()) {
                    case PENDING:
                        tick = " · Waiting";
                        break;
                    case SENT:
                        tick = " · ✓";
                        break;
                    case SEEN:
                        tick = " · ✓✓";
                        break;
                    case FAILED:
                        tick = " · Failed";
                        break;
                }
            }
            tvMeta.setText(fmt.format(new Date(msg.getTimestamp())) + tick);
        }
    }
}
