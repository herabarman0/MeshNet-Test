package com.herabarman.meshnet.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class GroupMessageItem {
    private final String groupId;
    private final String opId;
    private final String author;
    private final long timestamp;
    private final String text;
    private final Map<String, Integer> reactions = new LinkedHashMap<>();

    public GroupMessageItem(String groupId, String opId, String author, long timestamp, String text) {
        this.groupId = groupId;
        this.opId = opId;
        this.author = author;
        this.timestamp = timestamp;
        this.text = text;
    }

    public String getGroupId() { return groupId; }
    public String getOpId() { return opId; }
    public String getAuthor() { return author; }
    public long getTimestamp() { return timestamp; }
    public String getText() { return text; }
    public Map<String, Integer> getReactions() { return reactions; }

    public void toggleReaction(String emoji, boolean on) {
        int count = reactions.getOrDefault(emoji, 0);
        if (on) {
            reactions.put(emoji, count + 1);
        } else if (count > 1) {
            reactions.put(emoji, count - 1);
        } else {
            reactions.remove(emoji);
        }
    }
}
