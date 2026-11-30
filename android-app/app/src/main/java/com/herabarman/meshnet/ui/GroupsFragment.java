package com.herabarman.meshnet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.core.MeshEngineManager;
import com.herabarman.meshnet.kit.Groups;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class GroupsFragment extends Fragment {

    private final List<String> groupIds = new ArrayList<>();
    private ArrayAdapter<String> listAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_groups, container, false);
        ListView lvGroups = v.findViewById(R.id.lv_groups);
        Button btnCreateGroup = v.findViewById(R.id.btn_create_group);
        Button btnCreateChannel = v.findViewById(R.id.btn_create_channel);
        Button btnJoinChannel = v.findViewById(R.id.btn_join_channel);

        listAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, groupIds);
        lvGroups.setAdapter(listAdapter);

        lvGroups.setOnItemClickListener((parent, view, position, id) -> {
            String gid = groupIds.get(position);
            Intent intent = new Intent(requireContext(), GroupChatActivity.class);
            intent.putExtra(GroupChatActivity.EXTRA_GROUP_ID, gid);
            intent.putExtra(GroupChatActivity.EXTRA_GROUP_NAME, gid);
            startActivity(intent);
        });

        btnCreateGroup.setOnClickListener(view -> promptName(false));
        btnCreateChannel.setOnClickListener(view -> promptName(true));
        btnJoinChannel.setOnClickListener(view -> promptJoinChannel());

        MeshEngineManager.getInstance().getGroupUpdateTick().observe(getViewLifecycleOwner(), tick -> refreshList());
        refreshList();
        return v;
    }

    private void refreshList() {
        Groups g = MeshEngineManager.getInstance().groups();
        groupIds.clear();
        if (g != null) {
            Set<String> ids = g.groupIds();
            if (ids != null) groupIds.addAll(ids);
        }
        listAdapter.notifyDataSetChanged();
    }

    private void promptName(boolean isChannel) {
        final EditText et = new EditText(requireContext());
        et.setHint(isChannel ? R.string.hint_channel_name : R.string.hint_group_name);
        new AlertDialog.Builder(requireContext())
                .setTitle(isChannel ? R.string.action_create_channel : R.string.action_create_group)
                .setView(et)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String name = et.getText().toString().trim();
                    Groups g = MeshEngineManager.getInstance().groups();
                    if (!name.isEmpty() && g != null) {
                        String id = isChannel ? g.createChannel(name) : g.createGroup(name);
                        refreshList();
                        Toast.makeText(requireContext(), "Created: " + id, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void promptJoinChannel() {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        final EditText etId = new EditText(requireContext());
        etId.setHint("Channel ID");
        final EditText etName = new EditText(requireContext());
        etName.setHint("Channel Name");
        layout.addView(etId);
        layout.addView(etName);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.action_join_channel)
                .setView(layout)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    Groups g = MeshEngineManager.getInstance().groups();
                    String id = etId.getText().toString().trim();
                    String name = etName.getText().toString().trim();
                    if (!id.isEmpty() && g != null) {
                        g.joinChannel(id, name);
                        refreshList();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
