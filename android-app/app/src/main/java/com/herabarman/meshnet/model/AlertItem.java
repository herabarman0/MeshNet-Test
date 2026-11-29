package com.herabarman.meshnet.model;

public class AlertItem {
    private final int type;
    private final String text;
    private final String area;
    private final double lat;
    private final double lon;
    private final boolean official;
    private final long timestamp;

    public AlertItem(int type, String text, String area, double lat, double lon, boolean official, long timestamp) {
        this.type = type;
        this.text = text;
        this.area = area;
        this.lat = lat;
        this.lon = lon;
        this.official = official;
        this.timestamp = timestamp;
    }

    public int getType() { return type; }
    public String getText() { return text; }
    public String getArea() { return area; }
    public double getLat() { return lat; }
    public double getLon() { return lon; }
    public boolean isOfficial() { return official; }
    public long getTimestamp() { return timestamp; }
}
