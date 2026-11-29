# MeshNet CoreEngine: সব ফিচার ও চালু করার নিয়ম

Gradle: `implementation "com.herabarman.meshnet:meshnet-coreengine-android:1.0.+"`
(`1.0.+` লেখা থাকলে `1.0.0`-ও মেলে। ভার্সন নিয়ে সমস্যা হলে হুবহু `1.0.0` লেখো।)

সব ঐচ্ছিক ফিচার `MeshNet.Options`-এ চালু করতে হয়। ডিফল্টে বন্ধ থাকে।
```java
MeshNet.Options opt = new MeshNet.Options();
opt.dtn = true;                       // যেটা চালু করতে চাও
mesh = MeshNet.start(this, me, listener, null, null, opt);
```

## ক. সবসময় চালু (কিছু করতে হয় না)
- **অফলাইন মেশ:** ব্লুটুথ/Wi-Fi/Nearby দিয়ে কাছের ফোন নিজে নিজে জোড়া লাগে, ইন্টারনেট ছাড়াই।
- **মাল্টি-হপ:** মাঝের ফোন দিয়ে মেসেজ দূরে পৌঁছায়।
- **এন্ড-টু-এন্ড এনক্রিপশন:** Double Ratchet + ML-KEM-768 (কোয়ান্টাম-প্রতিরোধী) + X25519।
- **ডেলিভারি নিশ্চয়তা:** এক টিক (পৌঁছেছে), নীল টিক (পড়েছে), ২৪ ঘণ্টা পর্যন্ত আবার চেষ্টা।
- **প্রায়োরিটি:** SOS, ভয়েস, জরুরি, সাধারণ, বড় ফাইল, ব্যাকগ্রাউন্ড। জরুরি আগে যায়।
- **ছবি সংকোচন:** `sendPhoto` ছোট (প্রায় ১২০ KB) আকারে পাঠায়।
- **বড় ফাইল:** টুকরো করে, ভুল সংশোধনসহ।
- **ফ্লাড-সুরক্ষা:** অতিরিক্ত বার্তা পাঠানো প্রতিবেশীকে নিজে আটকায়।

## খ. মেসেজ পাঠানোর সব উপায়
```java
mesh.sendText("bob", "হ্যালো");                              // সাধারণ
mesh.sendText("bob", "জরুরি", MeshClient.PRIORITY_HIGH);      // দ্রুত
mesh.sendSos("bob", "বিপদে আছি");                             // SOS (আলাদা লেন, সবচেয়ে দ্রুত)
mesh.sendBytes("bob", bytes);                                  // যেকোনো ছোট বাইনারি
mesh.sendLarge("bob", bigBytes);                               // বড় ডেটা, ফেল করলে mesh.retryLarge(id)
mesh.sendBlob("bob", bytes);                                   // ছবি/ফাইল; আসে onBlob-এ, অগ্রগতি onBlobProgress-এ
mesh.markSeen("bob", id1, id2);                                // "পড়েছি" জানাতে
mesh.knowUser("bob");                                          // আগে থেকে ব্যবহারকারী চিনিয়ে রাখা
```
`Listener`-এর অতিরিক্ত কলব্যাক (সব ঐচ্ছিক): `onBlobProgress`, `onKeyRevoked`, `onZone`, `onPeers`।

## গ. ছবি
```java
mesh.sendPhoto("bob", bytes, ImageShrinker.Config.ultraCompactVisuallyLossless(), callback);
```
- `opt.enhanceReceivedPhotos = true;` রিসিভ করা ছবি বড় ও ধারালো হয়ে আসে।
- সরাসরি: `MeshNet.enhancePhoto(byte[])`।

## ঘ. নিরাপত্তা ও পরিচয়
```java
String card = mesh.client().myContactCard();         // QR/টেক্সট কার্ড
mesh.client().addContact(otherCard);                  // অন্যেরটা যোগ
String fp = mesh.client().myFingerprint();           // নিজের ফিঙ্গারপ্রিন্ট (মিলিয়ে দেখার জন্য)
byte[] doc = mesh.client().revokeMyIdentity();        // ফোন হারালে/চুরি হলে নিজের কী বাতিল ঘোষণা
mesh.client().revokeContactKey("bob");               // কারো কী আর বিশ্বাস না করা
```
- কারো কী বদলালে মেসেজ আটকে থাকে, `acceptNewKey` দিয়ে মেনে নিলে আবার চলে।
- `opt.maskTraffic = true;` মেসেজের দৈর্ঘ্য লুকাতে প্যাডিং।

## ঙ. ডেটা মিউল (DTN)
```java
opt.dtn = true;
```
পাশ দিয়ে যাওয়ার সময় অন্যের বার্তা বহন করে পরে পৌঁছে দেয়। সংযোগ না থাকা জায়গাতেও মেসেজ যায়।

## চ. স্মার্ট রাউটিং ও ব্যাটারি
```java
opt.adaptive = true;     // লিংকের মান, ব্যাটারি, চলাচল দেখে রুট বাছে; দুর্বল ব্যাটারির ফোনকে রেহাই দেয়
```
ব্যাটারি কমে গেলে ফোন নিজে "লিফ মোডে" যায়। (প্রতি ১৫ সেকেন্ডে একটা ছোট বিকন যায়।)

## ছ. বড় ফাইলের জন্য দ্রুত পথ ও ভিড়ের সুরক্ষা
```java
opt.bulk = true;                       // সরাসরি প্রতিবেশীকে ১৬ KB+ ডেটা দ্রুত পথে (Nearby ফাইল/Wi-Fi Direct)
opt.spill = true;                      // ভিড়ে সাধারণ রেডিও ভরে গেলে বাড়তি ডেটা দ্রুত পথে
opt.spillBudgetBytesPerSec = 40_000;   // সাধারণ রেডিও প্রতি সেকেন্ডে কতটা বইতে পারে
```

## জ. জ্যাম-প্রতিরোধ (দ্বিতীয় রেডিও)
```java
opt.wifiChannel = true;          // একই Wi-Fi/হটস্পটে UDP চ্যানেল (দুই ফোনেই চালু)
opt.wifiChannelPort = 47474;
opt.wifiDirectChannel = true;    // Wi-Fi Direct গ্রুপ আরেকটা চ্যানেল
opt.wifiDirectPort = 47475;
```
একটা রেডিও জ্যাম হলে লিংক অন্যটায় সরে যায়।

## ঝ. গ্রুপ ও চ্যানেল
```java
opt.groupListener = new Groups.Listener() {
    public void onMessage(String groupId, String author, long ts, String text, String opId) { }
    public void onReaction(String groupId, String opId, String emoji, String reactor, boolean on) { }
    public void onMembers(String groupId, Set<String> members) { }
};
// চালুর পর:
Groups g = mesh.groups();
String id = g.createGroup("বন্ধুরা");      // বা g.createChannel("খবর")
g.addMember(id, "bob");                     // g.removeMember(id, "bob")
g.post(id, "সবাইকে হ্যালো");
g.react(id, opId, "👍", true);
g.history(id);  g.members(id);  g.groupIds();
// চ্যানেলে যোগ: g.joinChannel(groupId, name)
```

## ঞ. জরুরি সতর্কতা (Alerts)
```java
opt.alertListener = alert -> { /* alert.type, alert.text, alert.area, alert.lat/lon, alert.official */ };
opt.trustedAuthorities.add(authorityPublicKey);       // যাদের সতর্কতা "OFFICIAL" ধরা হবে
// পাঠাতে:
mesh.alerts().send(Alerts.WARNING, "বন্যার সতর্কতা", lat, lon, "এলাকার নাম", 6 * 3600_000L);
```
ধরন: `Alerts.SOS`, `WARNING`, `PIN`, `INFO`। সতর্কতা সাইন করা থাকে, জাল ধরা পড়ে।

## ট. ভয়েস (Push-to-Talk)
```java
String[] perms = VoiceKit.permissions();       // মাইক্রোফোনের অনুমতি চাইতে
PushToTalk ptt = VoiceKit.pushToTalk(mesh.client(), new PushToTalk.Events() {
    public void onTalkStart(String from) { }
    public void onTalkEnd(String from) { }
    public void onQuality(String to, int lossPercent) { }
    public void onError(String msg) { }
});
ptt.start();
ptt.press("bob");       // বোতাম চাপলে কথা শুরু
ptt.release();          // ছাড়লে শেষ
ptt.stop();
```
ফোনে ভয়েস মান পরীক্ষা: `VoiceKit.selfTest()`।

## ঠ. হারানো ফোন খোঁজা
```java
opt.lostPhone = true;                                  // প্রতিটি ইনস্টলে চালু রাখো (যত বেশি ফোন, তত সুযোগ)
opt.lostListener = sighting -> { /* কোথায় দেখা গেছে */ };
opt.lostCommandListener = (cmd, counter) -> { /* CMD_RING, CMD_LOCK, CMD_WIPE: অ্যাপ নিজে কাজটা করবে */ };
// যে ফোন হারাতে পারে:
mesh.lostPhone().arm(secret);
// হারানোর পর যেকোনো ফোনে:
mesh.lostPhone().search(secret);
mesh.lostPhone().sendCommand(cmd);                     // ফোনে বাজানো/লক/মোছার সই করা নির্দেশ
mesh.lostPhone().sightings();                          // সব দেখা-পাওয়ার তালিকা
```
- ঘোরানো বিকন (১৫ মিনিট) থাকায় অন্যরা ট্র্যাক করতে পারে না।
- অচেনা ট্র্যাকার তিন সময়-স্লট ধরে পাশে থাকলে সতর্ক করে: `setAntiStalkingListener`।

## ড. মিনি-অ্যাপ, স্ক্রিপ্ট ও অফলাইন আপডেট
```java
opt.miniApps = true;               // গেম/কুইজ/মার্কেট ধরনের মিনি-অ্যাপ হোস্ট
opt.signedMiniApps = true;         // সই ছাড়া মিনি-অ্যাপ বাতিল
opt.scriptPublishers.add(pubKey);  // যাদের স্ক্রিপ্ট-অ্যাপ প্রতিবেশীর কাছ থেকে নেওয়া যাবে
opt.ota = otaConfig;               // মেশের মধ্যে অ্যাপ আপডেট (appId, installedVersion, trustedPublishers)
```
`mesh.miniApps()`, `mesh.scripts()`, `mesh.ota()` দিয়ে এগুলো ব্যবহার করো।

## ঢ. ইন্টারনেট-সহায়তা (ঐচ্ছিক)
```java
mesh = MeshNet.start(this, me, listener, "https://তোমার-সার্ভার", tokenSource, opt);
opt.direct = true;     // অনলাইন ফোনের মধ্যে সরাসরি UDP পথ (STUN + hole punching)
```
সার্ভার না দিলে (`null`) শুধু রেডিও মেশ চলে। সার্ভার থাকলে মেশ না পাওয়া গেলে ইন্টারনেট দিয়েও যায়।

## ণ. ডায়াগনস্টিক ও তথ্য
```java
mesh.client().peerCount();        mesh.client().neighbors();
mesh.client().sentCount();        mesh.client().receivedCount();   mesh.client().deliveredCount();
mesh.client().pendingCount();     mesh.client().linkQuality();
mesh.client().diagnostics();      // সব কিছুর সারাংশ টেক্সট
mesh.client().zone();             mesh.client().currentGeohash();
```

## ত. ব্যাকগ্রাউন্ড সার্ভিস
```java
MeshService.configure(ctx -> MeshNet.start(ctx, "me", listener, null, null, opt),
    "Mesh চলছে", "কাছের ফোনের মেসেজ বহন করছে", R.drawable.ic_notification);
ContextCompat.startForegroundService(this, new Intent(this, MeshService.class));
```

## থ. বন্ধ করা
```java
mesh.stop();
```

## সব Options এক নজরে

| Option | কাজ |
|---|---|
| `enhanceReceivedPhotos` | রিসিভ করা ছবি পরিষ্কার করা |
| `dtn` | ডেটা মিউল |
| `maskTraffic` | মেসেজের দৈর্ঘ্য লুকানো |
| `adaptive` | স্মার্ট রাউটিং ও ব্যাটারি-সচেতনতা |
| `bulk` | বড় ডেটার দ্রুত পথ |
| `spill` | ভিড়ের সময় বাড়তি ডেটার দ্রুত পথ |
| `wifiChannel`, `wifiDirectChannel` | জ্যাম-প্রতিরোধ, দ্বিতীয় রেডিও |
| `direct` | অনলাইন ফোনের সরাসরি পথ |
| `lostPhone`, `lostListener`, `lostCommandListener` | হারানো ফোন খোঁজা |
| `groupListener` | গ্রুপ ও চ্যানেল |
| `alertListener`, `trustedAuthorities` | জরুরি সতর্কতা |
| `miniApps`, `signedMiniApps`, `scriptPublishers` | মিনি-অ্যাপ ও স্ক্রিপ্ট |
| `ota` | মেশের মধ্যে অ্যাপ আপডেট |
