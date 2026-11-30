package com.herabarman.meshnet.core;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.herabarman.meshnet.R;
import com.herabarman.meshnet.android.HotspotHelper;
import com.herabarman.meshnet.android.MeshNet;
import com.herabarman.meshnet.android.MeshService;
import com.herabarman.meshnet.android.VoiceKit;
import com.herabarman.meshnet.core.image.ImageShrinker;
import com.herabarman.meshnet.kit.Alerts;
import com.herabarman.meshnet.kit.FramedTransport;
import com.herabarman.meshnet.kit.Groups;
import com.herabarman.meshnet.kit.LostPhone;
import com.herabarman.meshnet.kit.MeshClient;
import com.herabarman.meshnet.kit.PhotoSender;
import com.herabarman.meshnet.kit.PushToTalk;
import com.herabarman.meshnet.kit.VoiceSelfTest;
import com.herabarman.meshnet.model.AlertItem;
import com.herabarman.meshnet.model.ChatMessage;
import com.herabarman.meshnet.model.GroupMessageItem;
import com.herabarman.meshnet.model.PeerNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Central coordinator around local MeshNet CoreEngine SDK (:core + :kit + :android-kit).
 * Handles onboarding session lock, automatic mesh peer discovery with username-based tokens,
 * MeshNet.Options, Messaging, Photos, Groups, Alerts, Push-to-Talk Voice, Lost Phone Finder,
 * LocalOnlyHotspot, Engine Lab, and Diagnostics.
 */
public class MeshEngineManager {

    private static final int BCAST_PRESENCE = 0x15;
    private static final long PRESENCE_REFRESH_MS = 15_000L;

    private static final MeshEngineManager INSTANCE = new MeshEngineManager();

    public static MeshEngineManager getInstance() {
        return INSTANCE;
    }

    private Context appContext;
    private MeshConfigStore configStore;
    private MeshNet mesh;
    private PushToTalk pushToTalk;
    private HotspotHelper hotspotHelper;
    private boolean running = false;
    private volatile boolean sessionUnlocked = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    private final Map<String, PeerNode> peerMap = new LinkedHashMap<>();
    private final Map<String, List<ChatMessage>> chatHistory = new LinkedHashMap<>();
    private final Map<Long, ChatMessage> messagesByLocalId = new ConcurrentHashMap<>();
    private final Map<String, List<GroupMessageItem>> groupMessages = new LinkedHashMap<>();
    private final Map<String, Set<String>> groupMembersMap = new LinkedHashMap<>();
    private final List<AlertItem> alertList = new ArrayList<>();
    private final List<String> lostSightingsLog = new ArrayList<>();

    private final MutableLiveData<Boolean> engineRunningLive = new MutableLiveData<>(false);
    private final MutableLiveData<List<PeerNode>> peersLive = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> peerCountLive = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> chatUpdateTick = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> groupUpdateTick = new MutableLiveData<>(0);
    private final MutableLiveData<List<AlertItem>> alertsLive = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> pttStatusLive = new MutableLiveData<>("Idle");
    private final MutableLiveData<String> lostCommandEventLive = new MutableLiveData<>();
    private final MutableLiveData<String> antiStalkingAlertLive = new MutableLiveData<>();
    private final MutableLiveData<String> zoneLive = new MutableLiveData<>("--");
    private final MutableLiveData<String> hotspotStatusLive = new MutableLiveData<>("হটস্পট বন্ধ");

    private final Runnable presenceTick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            broadcastPresence();
            mainHandler.postDelayed(this, PRESENCE_REFRESH_MS);
        }
    };

    private MeshEngineManager() {}

    public synchronized void init(Context context) {
        if (this.appContext != null) return;
        this.appContext = context.getApplicationContext();
        this.configStore = new MeshConfigStore(this.appContext);
        this.hotspotHelper = new HotspotHelper(this.appContext);
    }

    public MeshConfigStore getConfig() {
        return configStore;
    }

    public boolean isSessionUnlocked() {
        return sessionUnlocked;
    }

    public void markSessionUnlocked() {
        sessionUnlocked = true;
    }

    public void lockSession() {
        sessionUnlocked = false;
    }

    public String getMyPeerToken() {
        return configStore != null ? configStore.getPeerToken() : "";
    }

    public synchronized void startMesh() {
        if (running || configStore == null || !configStore.isOnboarded()) return;
        final MeshNet.Options opt = buildOptionsFromPrefs();
        final String userId = configStore.getUserId();
        final String serverUrl = configStore.getServerUrl();
        final String resolvedServer = (serverUrl == null || serverUrl.isEmpty()) ? null : serverUrl;

        final MeshClient.Listener listener = createCoreListener();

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
        mainHandler.removeCallbacks(presenceTick);
        mainHandler.postDelayed(presenceTick, 2000L);
    }

    public synchronized void restartMesh() {
        stopMesh();
        startMesh();
    }

    public synchronized void stopMesh() {
        mainHandler.removeCallbacks(presenceTick);
        if (hotspotHelper != null && hotspotHelper.isActive()) {
            hotspotHelper.stop();
            hotspotStatusLive.postValue("হটস্পট বন্ধ");
        }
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
        if (configStore != null && configStore.isBackgroundServiceEnabled()) {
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
            public void onMessage(String groupId, String authorUser, long timestamp, String text, String opId) {
                mainHandler.post(() -> {
                    List<GroupMessageItem> list = groupMessages.computeIfAbsent(groupId, k -> new ArrayList<>());
                    list.add(new GroupMessageItem(groupId, opId, authorUser, timestamp, text));
                    bumpGroupTick();
                });
            }

            @Override
            public void onReaction(String groupId, String opId, String emoji, String reactorUser, boolean on) {
                mainHandler.post(() -> {
                    List<GroupMessageItem> list = groupMessages.get(groupId);
                    if (list != null) {
                        for (GroupMessageItem item : list) {
                            if (item.getOpId().equals(opId)) {
                                item.toggleReaction(emoji, on);
                                break;
                            }
                        }
                        bumpGroupTick();
                    }
                });
            }

            @Override
            public void onMembers(String groupId, Set<String> members) {
                mainHandler.post(() -> {
                    groupMembersMap.put(groupId, members);
                    bumpGroupTick();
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
            lostSightingsLog.add(0, sighting.toString());
        });
        opt.lostCommandListener = (cmd, counter) -> mainHandler.post(() -> {
            String name = cmd == LostPhone.CMD_RING ? "RING"
                    : (cmd == LostPhone.CMD_LOCK ? "LOCK"
                    : (cmd == LostPhone.CMD_WIPE ? "WIPE" : String.valueOf(cmd)));
            lostCommandEventLive.setValue("CMD:" + name + " #" + counter);
        });

        // Mini-apps & Scripts
        opt.miniApps = configStore.isMiniAppsEnabled();
        opt.signedMiniApps = configStore.isSignedMiniAppsEnabled();

        return opt;
    }

    private void configurePostStartFeatures() {
        if (mesh == null) return;
        try {
            final MeshClient client = mesh.client();
            if (client != null) {
                // Automatic username-based peer token discovery & handshake over mesh links
                client.registerBroadcast(BCAST_PRESENCE, (fromNode, data) ->
                        handlePresenceBroadcast(fromNode, data));

                client.addNeighborObserver((node, up) -> {
                    if (up) {
                        sendPresenceToNode(node);
                    } else {
                        mainHandler.post(() -> markNeighborOffline(node));
                    }
                });

                for (int existingNeighbor : client.neighbors()) {
                    sendPresenceToNode(existingNeighbor);
                }

                if (mesh.lostPhone() != null) {
                    client.post(() -> {
                        if (mesh != null && mesh.lostPhone() != null) {
                            mesh.lostPhone().setAntiStalkingListener((peerId, distinctSlotsHeard, firstSeenMs) ->
                                    mainHandler.post(() -> antiStalkingAlertLive.setValue(
                                            "Tracker peer #" + peerId + " heard across " + distinctSlotsHeard + " slots"
                                    ))
                            );
                        }
                    });
                }
            }
        } catch (Exception ignored) {}
    }

    private byte[] buildPresencePayload() {
        String username = configStore.getUserId();
        String card = "";
        try {
            if (mesh != null && mesh.client() != null) {
                card = mesh.client().myContactCard();
            }
        } catch (Exception ignored) {}
        String text = username + "\n" + card;
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private void sendPresenceToNode(final int node) {
        if (mesh == null || mesh.client() == null) return;
        bgExecutor.execute(() -> {
            try {
                if (mesh != null && mesh.client() != null) {
                    mesh.client().sendToNeighbor(node, BCAST_PRESENCE, buildPresencePayload());
                }
            } catch (Exception ignored) {}
        });
    }

    private void broadcastPresence() {
        if (mesh == null || mesh.client() == null) return;
        bgExecutor.execute(() -> {
            try {
                if (mesh != null && mesh.client() != null && mesh.client().peerCount() > 0) {
                    mesh.client().broadcast(BCAST_PRESENCE, buildPresencePayload());
                }
            } catch (Exception ignored) {}
        });
    }

    private void handlePresenceBroadcast(final int fromNode, final byte[] data) {
        if (data == null || data.length == 0) return;
        String raw = new String(data, StandardCharsets.UTF_8).trim();
        String[] lines = raw.split("\\R", 2);
        final String peerUsername = MeshConfigStore.normalizeUsername(lines[0]);
        if (peerUsername.isEmpty() || peerUsername.equals(configStore.getUserId())) return;

        if (mesh != null) {
            try {
                mesh.knowUser(peerUsername);
            } catch (Exception ignored) {}
        }

        if (lines.length > 1) {
            final String card = lines[1].trim();
            if (card.startsWith("mesh1:")) {
                bgExecutor.execute(() -> {
                    try {
                        addContactCard(card);
                    } catch (Exception ignored) {}
                });
            }
        }

        mainHandler.post(() -> {
            PeerNode node = ensurePeer(peerUsername);
            node.setNodeId(fromNode);
            node.setAutoDiscovered(true);
            node.setOnlineNearby(true);
            node.setLinkQualityPercent(Math.max(node.getLinkQualityPercent(), computeAverageLinkQuality()));
            node.setLastSeenTimestamp(System.currentTimeMillis());
            peersLive.setValue(new ArrayList<>(peerMap.values()));
        });
    }

    private void markNeighborOffline(int node) {
        boolean changed = false;
        for (PeerNode p : peerMap.values()) {
            if (p.getNodeId() == node) {
                p.setOnlineNearby(false);
                changed = true;
            }
        }
        if (changed) {
            peersLive.setValue(new ArrayList<>(peerMap.values()));
        }
    }

    private MeshClient.Listener createCoreListener() {
        return new MeshClient.Listener() {
            @Override
            public void onText(String fromUser, long localId, long timestamp, String text) {
                boolean isSos = text != null && text.startsWith("[SOS]");
                appendIncomingMessage(fromUser, localId,
                        isSos ? ChatMessage.Type.SOS : ChatMessage.Type.TEXT,
                        text, null, timestamp, isSos);
            }

            @Override
            public void onBytes(String fromUser, long localId, byte[] data) {
                appendIncomingMessage(fromUser, localId, ChatMessage.Type.LARGE_FILE,
                        appContext.getString(R.string.label_file_received, data.length / 1024),
                        data, System.currentTimeMillis(), false);
            }

            @Override
            public void onDelivered(long localId) {
                updateMessageStatus(localId, ChatMessage.Status.SENT);
            }

            @Override
            public void onFailed(long localId, String reason) {
                updateMessageStatus(localId, ChatMessage.Status.FAILED);
            }

            @Override
            public void onSeen(long localId) {
                updateMessageStatus(localId, ChatMessage.Status.SEEN);
            }

            @Override
            public void onBlob(String fromUser, long blobId, byte[] data) {
                boolean looksLikeImage = data != null && data.length > 12 &&
                        ((data[0] == (byte) 0xFF && data[1] == (byte) 0xD8) ||
                                (data[0] == (byte) 0x89 && data[1] == 0x50) ||
                                (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'));
                appendIncomingMessage(fromUser, blobId,
                        looksLikeImage ? ChatMessage.Type.PHOTO : ChatMessage.Type.BLOB,
                        looksLikeImage
                                ? appContext.getString(R.string.label_photo_received)
                                : appContext.getString(R.string.label_file_received, data != null ? data.length / 1024 : 0),
                        data, System.currentTimeMillis(), false);
            }

            @Override
            public void onBlobProgress(long blobId, int delivered, int total) {
                int pct = total > 0 ? Math.min(100, (delivered * 100) / total) : 0;
                updateMessageProgress(blobId, pct);
            }

            @Override
            public void onLargeProgress(long localId, int chunksDone, int chunksTotal) {
                int pct = chunksTotal > 0 ? Math.min(100, (chunksDone * 100) / chunksTotal) : 0;
                updateMessageProgress(localId, pct);
            }

            @Override
            public void onLargeFailed(long localId, String reason, int missingChunks) {
                updateMessageStatus(localId, ChatMessage.Status.FAILED);
            }

            @Override
            public void onKeyRevoked(String user, String fingerprint) {
                PeerNode node = ensurePeer(user);
                node.setKeyRevoked(true);
                peersLive.setValue(new ArrayList<>(peerMap.values()));
            }

            @Override
            public void onKeyChanged(String user, String pinnedFingerprint, String offeredFingerprint) {
                PeerNode node = ensurePeer(user);
                node.setKeyChangedPendingAccept(true);
                peersLive.setValue(new ArrayList<>(peerMap.values()));
            }

            @Override
            public void onZone(int zone, String geohash) {
                zoneLive.setValue("Z" + zone + " (" + (geohash != null ? geohash : "--") + ")");
            }

            @Override
            public void onPeers(int count) {
                peerCountLive.setValue(count);
                int avgQuality = computeAverageLinkQuality();
                java.util.Set<Integer> liveNeighbors = (mesh != null && mesh.client() != null)
                        ? mesh.client().neighbors()
                        : java.util.Collections.emptySet();
                for (PeerNode node : peerMap.values()) {
                    boolean isOnline = count > 0 && (node.getNodeId() == 0 || liveNeighbors.contains(node.getNodeId()));
                    node.setOnlineNearby(isOnline);
                    node.setLinkQualityPercent(isOnline ? avgQuality : 0);
                }
                peersLive.setValue(new ArrayList<>(peerMap.values()));
                if (count > 0) {
                    broadcastPresence();
                }
            }
        };
    }

    private int computeAverageLinkQuality() {
        if (mesh == null || mesh.client() == null) return 0;
        List<FramedTransport.LinkQuality> list = mesh.client().linkQuality();
        if (list == null || list.isEmpty()) return mesh.client().peerCount() > 0 ? 85 : 0;
        int sum = 0;
        for (FramedTransport.LinkQuality q : list) {
            sum += Math.max(0, 100 - q.lossPct);
        }
        return sum / list.size();
    }

    private PeerNode ensurePeer(String peerId) {
        String cleanId = MeshConfigStore.normalizeUsername(peerId);
        if (cleanId.isEmpty()) cleanId = peerId;
        PeerNode existing = peerMap.get(cleanId);
        if (existing == null) {
            existing = new PeerNode(cleanId, cleanId);
            peerMap.put(cleanId, existing);
        }
        return existing;
    }

    private void appendIncomingMessage(
            String from,
            long localId,
            ChatMessage.Type type,
            String text,
            byte[] payload,
            long ts,
            boolean sos
    ) {
        PeerNode peer = ensurePeer(from);
        peer.setOnlineNearby(true);
        peer.setLastMessagePreview(sos ? "[SOS] " + text : text);
        peer.setLastSeenTimestamp(ts);

        String idStr = String.valueOf(localId);
        ChatMessage msg = new ChatMessage(idStr, peer.getId(), false, type, text, payload, ts, sos, ChatMessage.Status.SENT);
        List<ChatMessage> list = chatHistory.computeIfAbsent(peer.getId(), k -> new ArrayList<>());
        list.add(msg);
        messagesByLocalId.put(localId, msg);

        peersLive.setValue(new ArrayList<>(peerMap.values()));
        bumpChatTick();
    }

    private void updateMessageStatus(long localId, ChatMessage.Status status) {
        ChatMessage msg = messagesByLocalId.get(localId);
        if (msg != null) {
            msg.setStatus(status);
            bumpChatTick();
        }
    }

    private void updateMessageProgress(long localId, int percent) {
        ChatMessage msg = messagesByLocalId.get(localId);
        if (msg != null) {
            msg.setProgressPercent(percent);
            bumpChatTick();
        }
    }

    private void bumpChatTick() {
        chatUpdateTick.setValue(chatUpdateTick.getValue() == null ? 1 : chatUpdateTick.getValue() + 1);
    }

    private void bumpGroupTick() {
        groupUpdateTick.setValue(groupUpdateTick.getValue() == null ? 1 : groupUpdateTick.getValue() + 1);
    }

    // ---------- Messaging APIs ----------

    public void sendText(String peerId, String text, boolean highPriority) {
        if (mesh == null) return;
        PeerNode p = ensurePeer(peerId);
        long localId = highPriority
                ? mesh.sendText(p.getId(), text, MeshClient.PRIORITY_HIGH)
                : mesh.sendText(p.getId(), text);
        recordOutgoing(p.getId(), localId, ChatMessage.Type.TEXT, text, null, highPriority);
    }

    public void sendSos(String peerId, String text) {
        if (mesh == null) return;
        PeerNode p = ensurePeer(peerId);
        long localId = mesh.sendSos(p.getId(), text);
        recordOutgoing(p.getId(), localId, ChatMessage.Type.SOS, text, null, true);
    }

    public void sendPhoto(final String peerId, final byte[] rawBytes) {
        if (mesh == null) return;
        final PeerNode p = ensurePeer(peerId);
        final long tempId = -System.currentTimeMillis();
        final ChatMessage pending = recordOutgoing(p.getId(), tempId, ChatMessage.Type.PHOTO,
                appContext.getString(R.string.label_photo_sending), rawBytes, false);

        mesh.sendPhoto(p.getId(), rawBytes, ImageShrinker.Config.ultraCompactVisuallyLossless(), new PhotoSender.Callback() {
            @Override
            public void onQueued(long blobId, ImageShrinker.Result result) {
                mainHandler.post(() -> {
                    messagesByLocalId.remove(tempId);
                    messagesByLocalId.put(blobId, pending);
                    pending.setStatus(ChatMessage.Status.SENT);
                    bumpChatTick();
                });
            }

            @Override
            public void onFailed(String reason) {
                mainHandler.post(() -> {
                    pending.setStatus(ChatMessage.Status.FAILED);
                    bumpChatTick();
                });
            }
        });
    }

    public void sendBlobOrLarge(String peerId, byte[] bytes, boolean useLargeReliable) {
        if (mesh == null) return;
        PeerNode p = ensurePeer(peerId);
        if (useLargeReliable) {
            long id = mesh.sendLarge(p.getId(), bytes);
            recordOutgoing(p.getId(), id, ChatMessage.Type.LARGE_FILE,
                    appContext.getString(R.string.label_large_sending, bytes.length / 1024), bytes, false);
        } else {
            long id = mesh.sendBlob(p.getId(), bytes);
            recordOutgoing(p.getId(), id, ChatMessage.Type.BLOB,
                    appContext.getString(R.string.label_blob_sending, bytes.length / 1024), bytes, false);
        }
    }

    public boolean retryLarge(long localId) {
        return mesh != null && mesh.retryLarge(localId);
    }

    public void sendBytes(String peerId, String utf8Data) {
        if (mesh == null) return;
        PeerNode p = ensurePeer(peerId);
        mesh.sendBytes(p.getId(), utf8Data.getBytes(StandardCharsets.UTF_8));
    }

    public void markChatSeen(String peerId) {
        if (mesh == null) return;
        List<ChatMessage> list = chatHistory.get(peerId);
        if (list == null || list.isEmpty()) return;
        List<Long> incomingIds = new ArrayList<>();
        for (ChatMessage m : list) {
            if (!m.isOutgoing()) {
                try {
                    long parsed = Long.parseLong(m.getId());
                    if (parsed > 0) incomingIds.add(parsed);
                } catch (NumberFormatException ignored) {}
            }
        }
        if (!incomingIds.isEmpty()) {
            long[] arr = new long[incomingIds.size()];
            for (int i = 0; i < incomingIds.size(); i++) arr[i] = incomingIds.get(i);
            mesh.markSeen(peerId, arr);
        }
    }

    public void knowUser(String peerId) {
        PeerNode p = ensurePeer(peerId);
        if (mesh != null) {
            mesh.knowUser(p.getId());
        }
        peersLive.setValue(new ArrayList<>(peerMap.values()));
    }

    private ChatMessage recordOutgoing(
            String peerId,
            long localId,
            ChatMessage.Type type,
            String text,
            byte[] payload,
            boolean priority
    ) {
        PeerNode peer = ensurePeer(peerId);
        peer.setLastMessagePreview(text);
        peer.setLastSeenTimestamp(System.currentTimeMillis());

        ChatMessage msg = new ChatMessage(
                String.valueOf(localId),
                peer.getId(),
                true,
                type,
                text,
                payload,
                System.currentTimeMillis(),
                priority,
                ChatMessage.Status.PENDING
        );
        List<ChatMessage> list = chatHistory.computeIfAbsent(peer.getId(), k -> new ArrayList<>());
        list.add(msg);
        messagesByLocalId.put(localId, msg);

        peersLive.setValue(new ArrayList<>(peerMap.values()));
        bumpChatTick();
        return msg;
    }

    // ---------- Identity & Security ----------

    public String getMyContactCard() {
        return (mesh != null && mesh.client() != null) ? mesh.client().myContactCard() : "";
    }

    public String getMyFingerprint() {
        return (mesh != null && mesh.client() != null) ? mesh.client().myFingerprint() : "--";
    }

    public MeshClient.ContactResult addContactCard(String card) {
        if (mesh == null || mesh.client() == null) return MeshClient.ContactResult.INVALID;
        return mesh.client().addContact(card);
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
                    pttStatusLive.setValue("Talking: " + from);
                }

                @Override
                public void onTalkEnd(String from) {
                    pttStatusLive.setValue("Idle");
                }

                @Override
                public void onQuality(String to, int lossPercent) {
                    pttStatusLive.setValue("Voice loss: " + lossPercent + "%");
                }

                @Override
                public void onError(String msg) {
                    pttStatusLive.setValue("Voice error: " + msg);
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

    public void runVoiceSelfTestAsync(final java.util.function.Consumer<String> callback) {
        bgExecutor.execute(() -> {
            String result;
            try {
                VoiceSelfTest.Report report = VoiceKit.selfTest();
                result = report != null ? report.toString() : "No audio hardware";
            } catch (Exception e) {
                result = "Self-test error: " + e.getMessage();
            }
            final String out = result;
            mainHandler.post(() -> callback.accept(out));
        });
    }

    // ---------- Lost Phone Finder ----------

    private byte[] deriveLostSecret(String passphrase) {
        byte[] seed = passphrase.getBytes(StandardCharsets.UTF_8);
        return LostPhone.deriveOwnerSecret(seed, configStore.getUserId());
    }

    public void armLostPhone(final String secret) {
        if (mesh != null && mesh.lostPhone() != null && mesh.client() != null) {
            final byte[] derived = deriveLostSecret(secret);
            mesh.client().post(() -> mesh.lostPhone().arm(derived));
        }
    }

    public void searchLostPhone(final String secret) {
        if (mesh != null && mesh.lostPhone() != null && mesh.client() != null) {
            final byte[] derived = deriveLostSecret(secret);
            mesh.client().post(() -> {
                mesh.lostPhone().search(derived);
                List<LostPhone.Sighting> found = mesh.lostPhone().sightings();
                mainHandler.post(() -> {
                    lostSightingsLog.clear();
                    for (LostPhone.Sighting s : found) {
                        lostSightingsLog.add(s.toString());
                    }
                });
            });
        }
    }

    public void sendLostPhoneCommand(final int cmd) {
        if (mesh != null && mesh.lostPhone() != null && mesh.client() != null) {
            mesh.client().post(() -> mesh.lostPhone().sendCommand(cmd));
        }
    }

    public List<String> getLostSightings() {
        return new ArrayList<>(lostSightingsLog);
    }

    // ---------- Local-Only Hotspot (Wi-Fi Direct / Subnet Relay) ----------

    public void toggleLocalHotspot() {
        if (hotspotHelper == null) return;
        if (hotspotHelper.isActive()) {
            hotspotHelper.stop();
            hotspotStatusLive.setValue("হটস্পট বন্ধ");
            return;
        }
        hotspotHelper.start(new HotspotHelper.Listener() {
            @Override
            public void onStarted(String ssid, String passphrase, String localIp) {
                hotspotStatusLive.setValue("চালু: SSID=" + ssid + " | Pass=" + passphrase + " | IP=" + localIp);
            }

            @Override
            public void onStopped() {
                hotspotStatusLive.setValue("হটস্পট বন্ধ");
            }

            @Override
            public void onError(int reason, String message) {
                hotspotStatusLive.setValue("হটস্পট ত্রুটি (" + reason + "): " + message);
            }
        });
    }

    // ---------- On-Device CoreEngine Crypto + FEC Benchmark ----------

    public String runEngineBenchmark() {
        long t0 = System.nanoTime();
        HybridKeyExchange.HybridIdentity alice = HybridKeyExchange.generateIdentity();
        HybridKeyExchange.HybridIdentity bob = HybridKeyExchange.generateIdentity();
        HybridKeyExchange.InitiatorOffer offer = HybridKeyExchange.initiate(alice, bob.x25519Pub, bob.mlKemEk);
        byte[] bobKey = HybridKeyExchange.respond(bob, alice.x25519Pub, offer.ciphertext);
        boolean pqMatch = Arrays.equals(offer.sessionKey, bobKey);
        long pqUs = (System.nanoTime() - t0) / 1000L;

        byte[] sample = "MeshNet Offline Mesh CoreEngine ML-KEM-768 + Reed-Solomon FEC Payload!".getBytes(StandardCharsets.UTF_8);
        byte[] compressed = PayloadCompressor.compress(sample);
        FecCodec.EncodedBlock block = FecCodec.encode(compressed, 4, 2);
        byte[][] partial = block.shards.clone();
        partial[1] = null; // Simulate 1 lost packet
        partial[3] = null; // Simulate 2nd lost packet
        byte[] recovered = FecCodec.decode(partial, 4, 2);
        byte[] decompressed = PayloadCompressor.decompress(recovered);
        boolean fecOk = Arrays.equals(sample, decompressed);

        return String.format(Locale.US,
                "ML-KEM-768 + X25519: %s (%d µs)\nLZ4 + RS-FEC (2 lost shards): %s\nCompressed %dB -> %dB",
                pqMatch ? "MATCH" : "MISMATCH", pqUs,
                fecOk ? "RECOVERED" : "FAILED",
                sample.length, compressed.length);
    }

    // ---------- Diagnostics ----------

    public String getDiagnosticsText() {
        if (mesh == null || mesh.client() == null) {
            return "Mesh engine is stopped.";
        }
        MeshClient c = mesh.client();
        return "My Peer Token: " + getMyPeerToken()
                + "\nPeers: " + c.peerCount()
                + " | Neighbors: " + c.neighbors()
                + "\nSent: " + c.sentCount()
                + " | Received: " + c.receivedCount()
                + " | Delivered: " + c.deliveredCount()
                + " | Pending: " + c.pendingCount()
                + "\nAvg Link Quality: " + computeAverageLinkQuality() + "%"
                + "\nZone: Z" + c.zone() + " | Geohash: " + c.currentGeohash()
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
    public LiveData<Integer> getPeerCountLive() { return peerCountLive; }
    public LiveData<Integer> getChatUpdateTick() { return chatUpdateTick; }
    public LiveData<Integer> getGroupUpdateTick() { return groupUpdateTick; }
    public LiveData<List<AlertItem>> getAlertsLive() { return alertsLive; }
    public LiveData<String> getPttStatusLive() { return pttStatusLive; }
    public LiveData<String> getLostCommandEventLive() { return lostCommandEventLive; }
    public LiveData<String> getAntiStalkingAlertLive() { return antiStalkingAlertLive; }
    public LiveData<String> getZoneLive() { return zoneLive; }
    public LiveData<String> getHotspotStatusLive() { return hotspotStatusLive; }
}
