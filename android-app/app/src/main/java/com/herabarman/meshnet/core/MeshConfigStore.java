package com.herabarman.meshnet.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class MeshConfigStore {

    private static final String PREFS_NAME = "meshnet_config_prefs";

    private static final String KEY_ONBOARDED = "app_onboarded";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_PASS_HASH = "app_pass_hash";
    private static final String KEY_PASS_SALT = "app_pass_salt";
    private static final String KEY_PASS_LOCK_ENABLED = "app_pass_lock_enabled";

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

    private static final int PBKDF2_ITERATIONS = 10_000;
    private static final int HASH_BITS = 256;

    private final SharedPreferences prefs;

    public MeshConfigStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String normalizeUsername(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().toLowerCase(Locale.US);
        if (cleaned.startsWith("@")) {
            cleaned = cleaned.substring(1);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '.' || c == '-') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static boolean isValidUsername(String username) {
        String norm = normalizeUsername(username);
        return norm.length() >= 3 && norm.length() <= 24;
    }

    public boolean isOnboarded() {
        String id = prefs.getString(KEY_USER_ID, null);
        return prefs.getBoolean(KEY_ONBOARDED, false) && id != null && !id.trim().isEmpty();
    }

    public synchronized boolean completeOnboarding(String rawUsername, String rawDisplayName, String password) {
        if (isOnboarded()) {
            return false; // Username is permanently locked once set
        }
        String username = normalizeUsername(rawUsername);
        if (!isValidUsername(username) || password == null || password.length() < 4) {
            return false;
        }
        String display = (rawDisplayName != null && !rawDisplayName.trim().isEmpty())
                ? rawDisplayName.trim()
                : username;

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = hashPassword(password, salt);

        prefs.edit()
                .putString(KEY_USER_ID, username)
                .putString(KEY_DISPLAY_NAME, display)
                .putString(KEY_PASS_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_PASS_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
                .putBoolean(KEY_PASS_LOCK_ENABLED, true)
                .putBoolean(KEY_ONBOARDED, true)
                .apply();
        return true;
    }

    public boolean verifyPassword(String candidate) {
        if (candidate == null) return false;
        String saltB64 = prefs.getString(KEY_PASS_SALT, null);
        String hashB64 = prefs.getString(KEY_PASS_HASH, null);
        if (saltB64 == null || hashB64 == null) return false;
        try {
            byte[] salt = Base64.decode(saltB64, Base64.NO_WRAP);
            byte[] expected = Base64.decode(hashB64, Base64.NO_WRAP);
            byte[] actual = hashPassword(candidate, salt);
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean updatePassword(String newPassword) {
        if (newPassword == null || newPassword.length() < 4) return false;
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = hashPassword(newPassword, salt);
        prefs.edit()
                .putString(KEY_PASS_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_PASS_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
                .putBoolean(KEY_PASS_LOCK_ENABLED, true)
                .apply();
        return true;
    }

    private static byte[] hashPassword(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception fallback) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                md.update(salt);
                return md.digest(password.getBytes(StandardCharsets.UTF_8));
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
        }
    }

    public boolean isPasswordLockEnabled() {
        return prefs.getBoolean(KEY_PASS_LOCK_ENABLED, true);
    }

    public void setPasswordLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PASS_LOCK_ENABLED, enabled).apply();
    }

    public String getUserId() {
        String existing = prefs.getString(KEY_USER_ID, null);
        return existing != null ? existing : "";
    }

    public String getPeerToken() {
        String u = getUserId();
        return u.isEmpty() ? "" : "@" + u;
    }

    public String getDisplayName() {
        String dn = prefs.getString(KEY_DISPLAY_NAME, null);
        return (dn != null && !dn.isEmpty()) ? dn : getUserId();
    }

    public void setDisplayName(String name) {
        if (name == null || name.trim().isEmpty()) return;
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

    public String getUiTheme() { return prefs.getString(KEY_UI_THEME, "teal"); }
    public void setUiTheme(String theme) {
        prefs.edit().putString(KEY_UI_THEME, "deep_blue".equals(theme) ? "deep_blue" : "teal").apply();
    }

    public boolean isDeepBlueTheme() {
        return "deep_blue".equals(getUiTheme());
    }
}
