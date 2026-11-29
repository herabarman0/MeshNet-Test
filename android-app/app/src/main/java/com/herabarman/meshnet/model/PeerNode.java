package com.herabarman.meshnet.model;

public class PeerNode {
    private final String id;
    private String displayName;
    private boolean onlineNearby;
    private boolean keyRevoked;
    private boolean keyChangedPendingAccept;
    private int linkQualityPercent;
    private String lastMessagePreview;
    private long lastSeenTimestamp;

    public PeerNode(String id, String displayName) {
        this.id = id;
        this.displayName = displayName != null && !displayName.isEmpty() ? displayName : id;
        this.onlineNearby = false;
        this.keyRevoked = false;
        this.keyChangedPendingAccept = false;
        this.linkQualityPercent = 0;
        this.lastMessagePreview = "";
        this.lastSeenTimestamp = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public boolean isOnlineNearby() { return onlineNearby; }
    public void setOnlineNearby(boolean onlineNearby) { this.onlineNearby = onlineNearby; }
    public boolean isKeyRevoked() { return keyRevoked; }
    public void setKeyRevoked(boolean keyRevoked) { this.keyRevoked = keyRevoked; }
    public boolean isKeyChangedPendingAccept() { return keyChangedPendingAccept; }
    public void setKeyChangedPendingAccept(boolean v) { this.keyChangedPendingAccept = v; }
    public int getLinkQualityPercent() { return linkQualityPercent; }
    public void setLinkQualityPercent(int linkQualityPercent) { this.linkQualityPercent = linkQualityPercent; }
    public String getLastMessagePreview() { return lastMessagePreview; }
    public void setLastMessagePreview(String lastMessagePreview) { this.lastMessagePreview = lastMessagePreview; }
    public long getLastSeenTimestamp() { return lastSeenTimestamp; }
    public void setLastSeenTimestamp(long lastSeenTimestamp) { this.lastSeenTimestamp = lastSeenTimestamp; }
}
