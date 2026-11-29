package com.herabarman.meshnet.core;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.herabarman.meshnet.Alerts;
import com.herabarman.meshnet.Groups;
import com.herabarman.meshnet.ImageShrinker;
import com.herabarman.meshnet.MeshClient;
import com.herabarman.meshnet.MeshNet;
import com.herabarman.meshnet.MeshService;
import com.herabarman.meshnet.PushToTalk;
import com.herabarman.meshnet.R;
import com.herabarman.meshnet.VoiceKit;
import com.herabarman.meshnet.model.AlertItem;
import com.herabarman.meshnet.model.ChatMessage;
import com.herabarman.meshnet.model.GroupMessageItem;
import com.herabarman.meshnet.model.PeerNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Central coordinator around MeshNet CoreEngine SDK v1.0.1.
 * Handles lifecycle, MeshNet.Options, Messaging, Photos, Groups, Alerts,
 * Push-to-Talk Voice, Lost Phone Finder, Mini-Apps/OTA, and Diagnostics.
 */
public class MeshEngineManager {

    private static final MeshEngineManager INSTANCE = new MeshEngineManager();

    public static MeshEngineManager getInstance() {
        return INSTANCE;
    }

    private Context appContext;
    private MeshConfigStore configStore;
    private MeshNet mesh;
    private PushToTalk pushToTalk;
    private boolean running = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final Map<String, PeerNode> peerMap = new LinkedHashMap<>();
    private final Map<String, List<ChatMessage>> chatHistory = new LinkedHashMap<>();
    private final Map<String, List<GroupMessageItem>> groupMessages = new LinkedHashMap<>();
    private final Map<String, Set<String>> groupMembersMap = new LinkedHashMap<>();
    private final List<AlertItem> alertList = new ArrayList<>();
    private final List<String> lostSightingsLog = new ArrayList<>();

    private final MutableLiveData<Boolean> engineRunningLive = new MutableLiveData<>(false);
    private final MutableLiveData<List<PeerNode>> peersLive = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> chatUpdateTick = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> groupUpdateTick = new MutableLiveData<>(0);
    private final MutableLiveData<List<AlertItem>> alertsLive = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> pttStatusLive = new MutableLiveData<>("Idle");
    private final MutableLiveData<String> lostCommandEventLive = new MutableLiveData<>();
    private final MutableLiveData<String> antiStalkingAlertLive = new MutableLiveData<>();
    private final MutableLiveData<String> zoneLive = new MutableLiveData<>("--");

    private MeshEngineManager() {}

    public synchronized void init(Context context) {
        if (this.appContext != null) return;
        this.appContext = context.getApplicationContext();
        this.configStore = new MeshConfigStore(this.appContext);
    }

    public MeshConfigStore getConfig() {
        return configStore;
    }

    public synchronized void startMesh() {
        if (running) return;
        MeshNet.Options opt = buildOptionsFromPrefs();
        String userId = configStore.getUserId();
        String serverUrl = configStore.getServerUrl();
        String resolvedServer = (serverUrl == null || serverUrl.isEmpty()) ? null : serverUrl;

        MeshNet.Listener listener = createCoreListener();

        if (configStore.isBackgroundServiceEnabled()) {
            MeshService.configure(
                    ctx -> {
                        mesh = MeshNet.start(ctx, userId, listener, resolvedServer, null, opt);
                        configurePostStartFeatures();
                        return mesh;
                    },
                    appContext.getString(R.string.notif_mesh_running_title),
                    appContext.getString(R.string.notif_mesh_running_body),
                    R.drawable.ic_notification
            );
            ContextCompat.startForegroundService(appContext, new Intent(appContext, MeshService.class));
        } else {
            mesh = MeshNet.start(appContext, userId, listener, resolvedServer, null, opt);
            configurePostStartFeatures();
        }

        running = true;
        engineRunningLive.postValue(true);
    }

    public synchronized void restartMesh() {
        stopMesh();
        startMesh();
    }

    public synchronized void stopMesh() {
        if (pushToTalk != null) {
            try {
                pushToTalk.stop();
            } catch (Exception ignored) {}
            pushToTalk = null;
        }
        if (mesh != null) {
            try {
                mesh.stop();
            } catch (Exception ignored) {}
            mesh = null;
        }
        if (configStore.isBackgroundServiceEnabled()) {
            appContext.stopService(new Intent(appContext, MeshService.class));
        }
        running = false;
        engineRunningLive.postValue(false);
    }

    private MeshNet.Options buildOptionsFromPrefs() {
        MeshNet.Options opt = new MeshNet.Options();
        opt.dtn = configStore.isDtnEnabled();
        opt.adaptive = configStore.isAdaptiveEnabled();
        opt.bulk = configStore.isBulkEnabled();
        opt.spill = configStore.isSpillEnabled();
        opt.spillBudgetBytesPerSec = configStore.getSpillBudgetBytesPerSec();

        opt.wifiChannel = configStore.isWifiChannelEnabled();
        opt.wifiChannelPort = 47474;
        opt.wifiDirectChannel = configStore.isWifiDirectEnabled();
        opt.wifiDirectPort = 47475;

        opt.maskTraffic = configStore.isMaskTrafficEnabled();
        opt.enhanceReceivedPhotos = configStore.isEnhancePhotosEnabled();
        opt.direct = configStore.isDirectEnabled();

        // Groups & Channels listener
        opt.groupListener = new Groups.Listener() {
            @Override
            public void onMessage(String groupId, String author, long ts, String text, String opId) {
                mainHandler.post(() -> {
                    List<GroupMessageItem> list = groupMessages.computeIfAbsent(groupId, k -> new ArrayList<>());
                    list.add(new GroupMessageItem(groupId, opId, author, ts, text));
                    groupUpdateTick.setValue(groupUpdateTick.getValue() == null ? 1 : groupUpdateTick.getValue() + 1);
                });
            }

            @Override
            public void onReaction(String groupId, String opId, String emoji, String reactor, boolean on) {
                mainHandler.post(() -> {
                    List<GroupMessageItem> list = groupMessages.get(groupId);
                    if (list != null) {
                        for (GroupMessageItem item : list) {
                            if (item.getOpId().equals(opId)) {
                                item.toggleReaction(emoji, on);
                                break;
                            }
                        }
                        groupUpdateTick.setValue(groupUpdateTick.getValue() == null ? 1 : groupUpdateTick.getValue() + 1);
                    }
                });
            }

            @Override
            public void onMembers(String groupId, Set<String> members) {
                mainHandler.post(() -> {
                    groupMembersMap.put(groupId, members);
                    groupUpdateTick.setValue(groupUpdateTick.getValue() == null ? 1 : groupUpdateTick.getValue() + 1);
                });
            }
        };

        // Signed Emergency Alerts listener
        opt.alertListener = alert -> mainHandler.post(() -> {
            AlertItem item = new AlertItem(
                    alert.type,
                    alert.text,
                    alert.area,
                    alert.lat,
                    alert.lon,
                    alert.official,
                    System.currentTimeMillis()
            );
            alertList.add(0, item);
            alertsLive.setValue(new ArrayList<>(alertList));
        });

        // Lost Phone Finder & Remote Command listeners
        opt.lostPhone = configStore.isLostPhoneEnabled();
        opt.lostListener = sighting -> mainHandler.post(() -> {
            lostSightingsLog.add(0, String.valueOf(sighting));
        });
        opt.lostCommandListener = (cmd, counter) -> mainHandler.post(() -> {
            lostCommandEventLive.setValue("CMD:" + cmd + "#" + counter);
        });

        // Mini-apps & Scripts
        opt.miniApps = configStore.isMiniAppsEnabled();
        opt.signedMiniApps = configStore.isSignedMiniAppsEnabled();

        return opt;
    }

    private void configurePostStartFeatures() {
        if (mesh == null) return;
        try {
            if (mesh.lostPhone() != null) {
                mesh.lostPhone().setAntiStalkingListener(trackerInfo ->
                        mainHandler.post(() -> antiStalkingAlertLive.setValue(String.valueOf(trackerInfo)))
                );
            }
        } catch (Exception ignored) {}
    }

    private MeshNet.Listener createCoreListener() {
        return new MeshNet.Listener() {
            @Override
            public void onMessage(String from, String id, String text, long ts) {
                mainHandler.post(() -> appendIncomingMessage(from, id, ChatMessage.Type.TEXT, text, null, ts, false));
            }

            @Override
            public void onSos(String from, String id, String text, long ts) {
                mainHandler.post(() -> appendIncomingMessage(from, id, ChatMessage.Type.SOS, text, null, ts, true));
            }

            @Override
            public void onPhoto(String from, String id, byte[] imageBytes, long ts) {
                byte[] processed = configStore.isEnhancePhotosEnabled()
                        ? MeshNet.enhancePhoto(imageBytes)
                        : imageBytes;
                mainHandler.post(() -> appendIncomingMessage(from, id, ChatMessage.Type.PHOTO,
                        appContext.getString(R.string.label_photo_received), processed, ts, false));
            }

            @Override
            public void onBlob(String from, String id, byte[] data, long ts) {
                mainHandler.post(() -> appendIncomingMessage(from, id, ChatMessage.Type.BLOB,
                        appContext.getString(R.string.label_file_received, data.length / 1024), data, ts, false));
            }

            @Override
            public void onBlobProgress(String peerId, String id, int percent) {
                mainHandler.post(() -> updateMessageProgress(peerId, id, percent));
            }

            @Override
            public void onDelivered(String to, String id) {
                mainHandler.post(() -> updateMessageStatus(to, id, ChatMessage.Status.SENT));
            }

            @Override
            public void onSeen(String by, String id) {
                mainHandler.post(() -> updateMessageStatus(by, id, ChatMessage.Status.SEEN));
            }

            @Override
            public void onKeyRevoked(String peerId) {
                mainHandler.post(() -> {
                    PeerNode node = ensurePeer(peerId);
                    node.setKeyRevoked(true);
                    peersLive.setValue(new ArrayList<>(peerMap.values()));
                });
            }

            @Override
            public void onZone(String zone) {
                mainHandler.post(() -> zoneLive.setValue(zone));
            }

            @Override
            public void onPeers(Set<String> peers) {
                mainHandler.post(() -> {
                    for (PeerNode p : peerMap.values()) {
                        p.setOnlineNearby(false);
                    }
                    if (peers != null) {
                        for (String peerId : peers) {
                            PeerNode node = ensurePeer(peerId);
                            node.setOnlineNearby(true);
                            node.setLastSeenTimestamp(System.currentTimeMillis());
                            if (mesh != null && mesh.client() != null) {
                                node.setLinkQualityPercent(mesh.client().linkQuality());
                            }
                        }
                    }
                    peersLive.setValue(new ArrayList<>(peerMap.values()));
                });
            }
        };
    }

    private PeerNode ensurePeer(String peerId) {
        PeerNode existing = peerMap.get(peerId);
        if (existing == null) {
            existing = new PeerNode(peerId, peerId);
            peerMap.put(peerId, existing);
        }
        return existing;
    }

    private void appendIncomingMessage(
            String from,
            String id,
            ChatMessage.Type type,
            String text,
            byte[] payload,
            long ts,
            boolean sos
    ) {
        PeerNode peer = ensurePeer(from);
        peer.setLastMessagePreview(sos ? "[SOS] " + text : text);
        peer.setLastSeenTimestamp(ts);

        List<ChatMessage> list = chatHistory.computeIfAbsent(from, k -> new ArrayList<>());
        list.add(new ChatMessage(id, from, false, type, text, payload, ts, sos, ChatMessage.Status.SENT));

        peersLive.setValue(new ArrayList<>(peerMap.values()));
        chatUpdateTick.setValue(chatUpdateTick.getValue() == null ? 1 : chatUpdateTick.getValue() + 1);
    }

    private void updateMessageStatus(String peerId, String msgId, ChatMessage.Status status) {
        List<ChatMessage> list = chatHistory.get(peerId);
        if (list == null) return;
        for (ChatMessage msg : list) {
            if (msg.getId().equals(msgId)) {
                msg.setStatus(status);
                break;
            }
        }
        chatUpdateTick.setValue(chatUpdateTick.getValue() == null ? 1 : chatUpdateTick.getValue() + 1);
    }

    private void updateMessageProgress(String peerId, String msgId, int percent) {
        List<ChatMessage> list = chatHistory.get(peerId);
        if (list == null) return;
        for (ChatMessage msg : list) {
            if (msg.getId().equals(msgId)) {
                msg.setProgressPercent(percent);
                break;
            }
        }
        chatUpdateTick.setValue(chatUpdateTick.getValue() == null ? 1 : chatUpdateTick.getValue() + 1);
    }

    // ---------- Messaging APIs ----------

    public void sendText(String peerId, String text, boolean highPriority) {
        if (mesh == null) return;
        ensurePeer(peerId);
        String msgId = UUID.randomUUID().toString();
        if (highPriority) {
            mesh.sendText(peerId, text, MeshClient.PRIORITY_HIGH);
        } else {
            mesh.sendText(peerId, text);
        }
        recordOutgoing(peerId, msgId, ChatMessage.Type.TEXT, text, null, highPriority);
    }

    public void sendSos(String peerId, String text) {
        if (mesh == null) return;
        ensurePeer(peerId);
        String msgId = UUID.randomUUID().toString();
        mesh.sendSos(peerId, text);
        recordOutgoing(peerId, msgId, ChatMessage.Type.SOS, text, null, true);
    }

    public void sendPhoto(String peerId, byte[] rawBytes) {
        if (mesh == null) return;
        ensurePeer(peerId);
        String msgId = UUID.randomUUID().toString();
        recordOutgoing(peerId, msgId, ChatMessage.Type.PHOTO,
                appContext.getString(R.string.label_photo_sending), rawBytes, false);
        mesh.sendPhoto(peerId, rawBytes, ImageShrinker.Config.ultraCompactVisuallyLossless(), ok ->
                mainHandler.post(() -> updateMessageStatus(
                        peerId,
                        msgId,
                        ok ? ChatMessage.Status.SENT : ChatMessage.Status.FAILED
                ))
        );
    }

    public void sendBlobOrLarge(String peerId, byte[] bytes, boolean useLargeReliable) {
        if (mesh == null) return;
        ensurePeer(peerId);
        String msgId = UUID.randomUUID().toString();
        if (useLargeReliable) {
            mesh.sendLarge(peerId, bytes);
            recordOutgoing(peerId, msgId, ChatMessage.Type.LARGE_FILE,
                    appContext.getString(R.string.label_large_sending, bytes.length / 1024), bytes, false);
        } else {
            mesh.sendBlob(peerId, bytes);
            recordOutgoing(peerId, msgId, ChatMessage.Type.BLOB,
                    appContext.getString(R.string.label_blob_sending, bytes.length / 1024), bytes, false);
        }
    }

    public void retryLarge(String transferId) {
        if (mesh != null) {
            mesh.retryLarge(transferId);
        }
    }

    public void sendBytes(String peerId, String utf8Data) {
        if (mesh == null) return;
        mesh.sendBytes(peerId, utf8Data.getBytes(StandardCharsets.UTF_8));
    }

    public void markChatSeen(String peerId) {
        if (mesh == null) return;
        List<ChatMessage> list = chatHistory.get(peerId);
        if (list == null || list.isEmpty()) return;
        List<String> incomingIds = new ArrayList<>();
        for (ChatMessage m : list) {
            if (!m.isOutgoing()) {
                incomingIds.add(m.getId());
            }
        }
        if (!incomingIds.isEmpty()) {
            mesh.markSeen(peerId, incomingIds.toArray(new String[0]));
        }
    }

    public void knowUser(String peerId) {
        ensurePeer(peerId);
        if (mesh != null) {
            mesh.knowUser(peerId);
        }
        peersLive.setValue(new ArrayList<>(peerMap.values()));
    }

    private void recordOutgoing(
            String peerId,
            String msgId,
            ChatMessage.Type type,
            String text,
            byte[] payload,
            boolean priority
    ) {
        PeerNode peer = ensurePeer(peerId);
        peer.setLastMessagePreview(text);
        peer.setLastSeenTimestamp(System.currentTimeMillis());

        List<ChatMessage> list = chatHistory.computeIfAbsent(peerId, k -> new ArrayList<>());
        list.add(new ChatMessage(msgId, peerId, true, type, text, payload,
                System.currentTimeMillis(), priority, ChatMessage.Status.PENDING));

        peersLive.setValue(new ArrayList<>(peerMap.values()));
        chatUpdateTick.setValue(chatUpdateTick.getValue() == null ? 1 : chatUpdateTick.getValue() + 1);
    }

    // ---------- Identity & Security ----------

    public String getMyContactCard() {
        return (mesh != null && mesh.client() != null) ? mesh.client().myContactCard() : "";
    }

    public String getMyFingerprint() {
        return (mesh != null && mesh.client() != null) ? mesh.client().myFingerprint() : "--";
    }

    public boolean addContactCard(String card) {
        if (mesh == null || mesh.client() == null) return false;
        mesh.client().addContact(card);
        return true;
    }

    public byte[] revokeMyIdentity() {
        if (mesh == null || mesh.client() == null) return new byte[0];
        return mesh.client().revokeMyIdentity();
    }

    public void revokeContactKey(String peerId) {
        if (mesh != null && mesh.client() != null) {
            mesh.client().revokeContactKey(peerId);
            PeerNode p = ensurePeer(peerId);
            p.setKeyRevoked(true);
            peersLive.setValue(new ArrayList<>(peerMap.values()));
        }
    }

    public void acceptNewKey(String peerId) {
        if (mesh != null && mesh.client() != null) {
            mesh.client().acceptNewKey(peerId);
            PeerNode p = ensurePeer(peerId);
            p.setKeyChangedPendingAccept(false);
            p.setKeyRevoked(false);
            peersLive.setValue(new ArrayList<>(peerMap.values()));
        }
    }

    // ---------- Groups & Channels ----------

    public Groups groups() {
        return mesh != null ? mesh.groups() : null;
    }

    public List<GroupMessageItem> getGroupMessages(String groupId) {
        return groupMessages.getOrDefault(groupId, Collections.emptyList());
    }

    public Set<String> getGroupMembers(String groupId) {
        return groupMembersMap.getOrDefault(groupId, Collections.emptySet());
    }

    // ---------- Emergency Alerts ----------

    public void sendEmergencyAlert(int type, String text, double lat, double lon, String area, long ttlMs) {
        if (mesh != null && mesh.alerts() != null) {
            mesh.alerts().send(type, text, lat, lon, area, ttlMs);
            AlertItem local = new AlertItem(type, text, area, lat, lon, false, System.currentTimeMillis());
            alertList.add(0, local);
            alertsLive.setValue(new ArrayList<>(alertList));
        }
    }

    // ---------- Push-to-Talk Voice ----------

    public void initAndStartPtt() {
        if (mesh == null || mesh.client() == null) return;
        if (pushToTalk == null) {
            pushToTalk = VoiceKit.pushToTalk(mesh.client(), new PushToTalk.Events() {
                @Override
                public void onTalkStart(String from) {
                    mainHandler.post(() -> pttStatusLive.setValue("Talking: " + from));
                }

                @Override
                public void onTalkEnd(String from) {
                    mainHandler.post(() -> pttStatusLive.setValue("Idle"));
                }

                @Override
                public void onQuality(String to, int lossPercent) {
                    mainHandler.post(() -> pttStatusLive.setValue("Voice loss: " + lossPercent + "%"));
                }

                @Override
                public void onError(String msg) {
                    mainHandler.post(() -> pttStatusLive.setValue("Voice error: " + msg));
                }
            });
        }
        pushToTalk.start();
    }

    public void pttPress(String peerId) {
        initAndStartPtt();
        if (pushToTalk != null) {
            pushToTalk.press(peerId);
            pttStatusLive.setValue("Transmitting to " + peerId);
        }
    }

    public void pttRelease() {
        if (pushToTalk != null) {
            pushToTalk.release();
            pttStatusLive.setValue("Idle");
        }
    }

    public String runVoiceSelfTest() {
        return String.valueOf(VoiceKit.selfTest());
    }

    // ---------- Lost Phone Finder ----------

    public void armLostPhone(String secret) {
        if (mesh != null && mesh.lostPhone() != null) {
            mesh.lostPhone().arm(secret);
        }
    }

    public void searchLostPhone(String secret) {
        if (mesh != null && mesh.lostPhone() != null) {
            mesh.lostPhone().search(secret);
        }
    }

    public void sendLostPhoneCommand(int cmd) {
        if (mesh != null && mesh.lostPhone() != null) {
            mesh.lostPhone().sendCommand(cmd);
        }
    }

    public List<String> getLostSightings() {
        if (mesh != null && mesh.lostPhone() != null) {
            return new ArrayList<>(lostSightingsLog);
        }
        return Collections.emptyList();
    }

    // ---------- Diagnostics ----------

    public String getDiagnosticsText() {
        if (mesh == null || mesh.client() == null) {
            return "Mesh engine is stopped.";
        }
        MeshClient c = mesh.client();
        return "Peers: " + c.peerCount()
                + " | Neighbors: " + c.neighbors()
                + "\nSent: " + c.sentCount()
                + " | Received: " + c.receivedCount()
                + " | Delivered: " + c.deliveredCount()
                + " | Pending: " + c.pendingCount()
                + "\nLink Quality: " + c.linkQuality() + "%"
                + "\nZone: " + c.zone() + " | Geohash: " + c.currentGeohash()
                + "\n\n" + c.diagnostics();
    }

    public MeshNet rawMesh() {
        return mesh;
    }

    public List<ChatMessage> getMessagesForPeer(String peerId) {
        return chatHistory.getOrDefault(peerId, Collections.emptyList());
    }

    public PeerNode getPeer(String peerId) {
        return peerMap.get(peerId);
    }

    public LiveData<Boolean> getEngineRunningLive() { return engineRunningLive; }
    public LiveData<List<PeerNode>> getPeersLive() { return peersLive; }
    public LiveData<Integer> getChatUpdateTick() { return chatUpdateTick; }
    public LiveData<Integer> getGroupUpdateTick() { return groupUpdateTick; }
    public LiveData<List<AlertItem>> getAlertsLive() { return alertsLive; }
    public LiveData<String> getPttStatusLive() { return pttStatusLive; }
    public LiveData<String> getLostCommandEventLive() { return lostCommandEventLive; }
    public LiveData<String> getAntiStalkingAlertLive() { return antiStalkingAlertLive; }
    public LiveData<String> getZoneLive() { return zoneLive; }
}
