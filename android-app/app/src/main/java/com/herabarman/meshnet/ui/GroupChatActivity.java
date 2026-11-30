package com.herabarman.meshnet.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.kit.Groups;
import com.herabarman.meshnet.model.GroupMessageItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class GroupChatActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_ID = "extra_group_id";
    public static final String EXTRA_GROUP_NAME = "extra_group_name";

    private MeshEngineManager engine;
    private String groupId;
    private TextView tvMembers;
    private RecyclerView rvGroupMsgs;
    private GroupMsgAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        engine = MeshEngineManager.getInstance();
        engine.init(this);
        boolean deepBlue = engine.getConfig().isDeepBlueTheme();
        if (deepBlue) {
            setTheme(R.style.Theme_MeshNet_DeepBlue);
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_chat);

        groupId = getIntent().getStringExtra(EXTRA_GROUP_ID);
        String groupName = getIntent().getStringExtra(EXTRA_GROUP_NAME);
        if (groupId == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.group_toolbar);
        if (deepBlue) {
            toolbar.setBackgroundColor(getColor(R.color.mesh_deep_blue_primary));
        }
        toolbar.setTitle(groupName != null ? groupName : groupId);
        toolbar.setSubtitle("ID: " + groupId);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvMembers = findViewById(R.id.tv_group_members);
        rvGroupMsgs = findViewById(R.id.rv_group_messages);
        rvGroupMsgs.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GroupMsgAdapter(opId -> {
            Groups g = engine.groups();
            if (g != null) {
                g.react(groupId, opId, "👍", true);
            }
        });
        rvGroupMsgs.setAdapter(adapter);

        EditText etPost = findViewById(R.id.et_group_post);
        Button btnPost = findViewById(R.id.btn_group_post);
        Button btnAddMember = findViewById(R.id.btn_add_member);

        btnPost.setOnClickListener(v -> {
            String text = etPost.getText().toString().trim();
            Groups g = engine.groups();
            if (!text.isEmpty() && g != null) {
                g.post(groupId, text);
                etPost.setText("");
            }
        });

        btnAddMember.setOnClickListener(v -> showAddMemberDialog());

        engine.getGroupUpdateTick().observe(this, tick -> refreshGroupView());
        refreshGroupView();
    }

    private void refreshGroupView() {
        Groups g = engine.groups();
        if (g != null) {
            Set<String> members = g.members(groupId);
            tvMembers.setText(getString(R.string.label_members_count, members != null ? members.size() : 0));
        }
        List<GroupMessageItem> items = engine.getGroupMessages(groupId);
        adapter.submitList(items);
        if (!items.isEmpty()) {
            rvGroupMsgs.scrollToPosition(items.size() - 1);
        }
    }

    private void showAddMemberDialog() {
        final EditText etPeer = new EditText(this);
        etPeer.setHint(R.string.hint_enter_peer_id);
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_add_member)
                .setView(etPeer)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String peer = etPeer.getText().toString().trim();
                    Groups g = engine.groups();
                    if (!peer.isEmpty() && g != null) {
                        try {
                            g.addMember(groupId, peer);
                            Toast.makeText(this, R.string.toast_member_added, Toast.LENGTH_SHORT).show();
                        } catch (IllegalStateException ex) {
                            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    static class GroupMsgAdapter extends RecyclerView.Adapter<GroupMsgAdapter.VH> {
        interface OnReact { void onReact(String opId); }

        private final List<GroupMessageItem> list = new ArrayList<>();
        private final OnReact onReact;
        private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

        GroupMsgAdapter(OnReact onReact) { this.onReact = onReact; }

        void submitList(List<GroupMessageItem> items) {
            list.clear();
            if (items != null) list.addAll(items);
            notifyDataSetChanged();
        }

        @androidx.annotation.NonNull
        @Override
        public VH onCreateViewHolder(@androidx.annotation.NonNull android.view.ViewGroup parent, int viewType) {
            android.view.View v = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(android.R.layout.simple_list_item_2, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@androidx.annotation.NonNull VH holder, int position) {
            GroupMessageItem item = list.get(position);
            StringBuilder reacts = new StringBuilder();
            for (Map.Entry<String, Integer> e : item.getReactions().entrySet()) {
                reacts.append(" ").append(e.getKey()).append(e.getValue());
            }
            holder.t1.setText(item.getAuthor() + " · " + fmt.format(new Date(item.getTimestamp())));
            holder.t2.setText(item.getText() + reacts);
            holder.itemView.setOnClickListener(v -> onReact.onReact(item.getOpId()));
        }

        @Override
        public int getItemCount() { return list.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView t1, t2;
            VH(android.view.View v) {
                super(v);
                t1 = v.findViewById(android.R.id.text1);
                t2 = v.findViewById(android.R.id.text2);
            }
        }
    }
}
