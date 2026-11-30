package com.herabarman.meshnet.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

public class MeshConfigStore {

    private static final String PREFS_NAME = "meshnet_config_prefs";

    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_DTN = "opt_dtn";
    private static final String KEY_ADAPTIVE = "opt_adaptive";
    private static final String KEY_BULK = "opt_bulk";
    private static final String KEY_SPILL = "opt_spill";
    private static final String KEY_SPILL_BUDGET = "opt_spill_budget";
    private static final String KEY_WIFI_CHANNEL = "opt_wifi_channel";
    private static final String KEY_WIFI_DIRECT = "opt_wifi_direct";
    private static final String KEY_MASK_TRAFFIC = "opt_mask_traffic";
    private static final String KEY_ENHANCE_PHOTOS = "opt_enhance_photos";
    private static final String KEY_LOST_PHONE = "opt_lost_phone";
    private static final String KEY_MINI_APPS = "opt_mini_apps";
    private static final String KEY_SIGNED_MINI_APPS = "opt_signed_mini_apps";
    private static final String KEY_DIRECT_UDP = "opt_direct";
    private static final String KEY_SERVER_URL = "opt_server_url";
    private static final String KEY_BG_SERVICE = "opt_bg_service";
    private static final String KEY_UI_THEME = "ui_theme";

    private final SharedPreferences prefs;

    public MeshConfigStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getUserId() {
        String existing = prefs.getString(KEY_USER_ID, null);
        if (existing == null || existing.trim().isEmpty()) {
            existing = "user_" + UUID.randomUUID().toString().substring(0, 6);
            prefs.edit().putString(KEY_USER_ID, existing).apply();
        }
        return existing;
    }

    public void setUserId(String userId) {
        prefs.edit().putString(KEY_USER_ID, userId.trim()).apply();
    }

    public String getDisplayName() {
        return prefs.getString(KEY_DISPLAY_NAME, "MeshNode");
    }

    public void setDisplayName(String name) {
        prefs.edit().putString(KEY_DISPLAY_NAME, name.trim()).apply();
    }

    public boolean isDtnEnabled() { return prefs.getBoolean(KEY_DTN, true); }
    public void setDtnEnabled(boolean v) { prefs.edit().putBoolean(KEY_DTN, v).apply(); }

    public boolean isAdaptiveEnabled() { return prefs.getBoolean(KEY_ADAPTIVE, true); }
    public void setAdaptiveEnabled(boolean v) { prefs.edit().putBoolean(KEY_ADAPTIVE, v).apply(); }

    public boolean isBulkEnabled() { return prefs.getBoolean(KEY_BULK, true); }
    public void setBulkEnabled(boolean v) { prefs.edit().putBoolean(KEY_BULK, v).apply(); }

    public boolean isSpillEnabled() { return prefs.getBoolean(KEY_SPILL, true); }
    public void setSpillEnabled(boolean v) { prefs.edit().putBoolean(KEY_SPILL, v).apply(); }

    public int getSpillBudgetBytesPerSec() { return prefs.getInt(KEY_SPILL_BUDGET, 40_000); }
    public void setSpillBudgetBytesPerSec(int v) { prefs.edit().putInt(KEY_SPILL_BUDGET, v).apply(); }

    public boolean isWifiChannelEnabled() { return prefs.getBoolean(KEY_WIFI_CHANNEL, true); }
    public void setWifiChannelEnabled(boolean v) { prefs.edit().putBoolean(KEY_WIFI_CHANNEL, v).apply(); }

    public boolean isWifiDirectEnabled() { return prefs.getBoolean(KEY_WIFI_DIRECT, true); }
    public void setWifiDirectEnabled(boolean v) { prefs.edit().putBoolean(KEY_WIFI_DIRECT, v).apply(); }

    public boolean isMaskTrafficEnabled() { return prefs.getBoolean(KEY_MASK_TRAFFIC, false); }
    public void setMaskTrafficEnabled(boolean v) { prefs.edit().putBoolean(KEY_MASK_TRAFFIC, v).apply(); }

    public boolean isEnhancePhotosEnabled() { return prefs.getBoolean(KEY_ENHANCE_PHOTOS, true); }
    public void setEnhancePhotosEnabled(boolean v) { prefs.edit().putBoolean(KEY_ENHANCE_PHOTOS, v).apply(); }

    public boolean isLostPhoneEnabled() { return prefs.getBoolean(KEY_LOST_PHONE, true); }
    public void setLostPhoneEnabled(boolean v) { prefs.edit().putBoolean(KEY_LOST_PHONE, v).apply(); }

    public boolean isMiniAppsEnabled() { return prefs.getBoolean(KEY_MINI_APPS, true); }
    public void setMiniAppsEnabled(boolean v) { prefs.edit().putBoolean(KEY_MINI_APPS, v).apply(); }

    public boolean isSignedMiniAppsEnabled() { return prefs.getBoolean(KEY_SIGNED_MINI_APPS, false); }
    public void setSignedMiniAppsEnabled(boolean v) { prefs.edit().putBoolean(KEY_SIGNED_MINI_APPS, v).apply(); }

    public boolean isDirectEnabled() { return prefs.getBoolean(KEY_DIRECT_UDP, false); }
    public void setDirectEnabled(boolean v) { prefs.edit().putBoolean(KEY_DIRECT_UDP, v).apply(); }

    public String getServerUrl() { return prefs.getString(KEY_SERVER_URL, ""); }
    public void setServerUrl(String url) { prefs.edit().putString(KEY_SERVER_URL, url == null ? "" : url.trim()).apply(); }

    public boolean isBackgroundServiceEnabled() { return prefs.getBoolean(KEY_BG_SERVICE, true); }
    public void setBackgroundServiceEnabled(boolean v) { prefs.edit().putBoolean(KEY_BG_SERVICE, v).apply(); }

    public String getUiTheme() { return prefs.getString(KEY_UI_THEME, "deep_green"); }
    public void setUiTheme(String theme) {
        prefs.edit().putString(KEY_UI_THEME, "deep_blue".equals(theme) ? "deep_blue" : "deep_green").apply();
    }

    public boolean isDeepBlueTheme() {
        return "deep_blue".equals(getUiTheme());
    }
}
