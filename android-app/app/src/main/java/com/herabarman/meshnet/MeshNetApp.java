package com.herabarman.meshnet;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.herabarman.meshnet.core.MeshEngineManager;

public class MeshNetApp extends Application {

    public static final String CHANNEL_MESH_SERVICE = "meshnet_service_channel";
    public static final String CHANNEL_ALERTS = "meshnet_alerts_channel";

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
        MeshEngineManager.getInstance().init(this);
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;

            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_MESH_SERVICE,
                    getString(R.string.channel_service_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            serviceChannel.setDescription(getString(R.string.channel_service_desc));
            manager.createNotificationChannel(serviceChannel);

            NotificationChannel alertsChannel = new NotificationChannel(
                    CHANNEL_ALERTS,
                    getString(R.string.channel_alerts_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            alertsChannel.setDescription(getString(R.string.channel_alerts_desc));
            manager.createNotificationChannel(alertsChannel);
        }
    }
}
