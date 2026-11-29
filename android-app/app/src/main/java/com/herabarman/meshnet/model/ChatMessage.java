package com.herabarman.meshnet.model;

public class ChatMessage {
    public enum Type {
        TEXT,
        SOS,
        PHOTO,
        LARGE_FILE,
        BLOB
    }

    public enum Status {
        PENDING,
        SENT,       // Single tick: delivered to peer
        SEEN,       // Blue double tick: read by peer
        FAILED
    }

    private final String id;
    private final String peerId;
    private final boolean outgoing;
    private final Type type;
    private final String text;
    private final byte[] payload;
    private final long timestamp;
    private final boolean highPriority;
    private Status status;
    private int progressPercent;

    public ChatMessage(
            String id,
            String peerId,
            boolean outgoing,
            Type type,
            String text,
            byte[] payload,
            long timestamp,
            boolean highPriority,
            Status status
    ) {
        this.id = id;
        this.peerId = peerId;
        this.outgoing = outgoing;
        this.type = type;
        this.text = text;
        this.payload = payload;
        this.timestamp = timestamp;
        this.highPriority = highPriority;
        this.status = status;
        this.progressPercent = status == Status.PENDING ? 0 : 100;
    }

    public String getId() { return id; }
    public String getPeerId() { return peerId; }
    public boolean isOutgoing() { return outgoing; }
    public Type getType() { return type; }
    public String getText() { return text; }
    public byte[] getPayload() { return payload; }
    public long getTimestamp() { return timestamp; }
    public boolean isHighPriority() { return highPriority; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
}
