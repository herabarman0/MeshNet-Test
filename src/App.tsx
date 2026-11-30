import React, { useState } from 'react';
import { Download } from 'lucide-react';
import {
  DEFAULT_MESH_OPTIONS,
  MeshOptionsState,
  PacketPulse,
  SimAlert,
  SimGroup,
  SimMessage,
  SimPeer,
} from './types/mesh';
import { AndroidPhonePreview } from './components/AndroidPhonePreview';
import { MeshTopologyCanvas } from './components/MeshTopologyCanvas';
import { SourceCodeExplorer } from './components/SourceCodeExplorer';
import { SdkOptionsPanel } from './components/SdkOptionsPanel';
import { BuildGuidePanel } from './components/BuildGuidePanel';
import { androidProjectFiles, downloadAndroidProjectZip } from './data/androidProjectFiles';

type SectionView = 'app' | 'source' | 'options' | 'guide';

const INITIAL_PEERS: SimPeer[] = [
  {
    id: 'bob',
    name: 'Bob',
    onlineNearby: true,
    linkQuality: 92,
    batteryPercent: 84,
    hops: 1,
    transport: 'BLE/Nearby',
    fingerprint: '7F3A 91C4 08E2 D511 44B9',
    keyChanged: false,
    keyRevoked: false,
    autoDiscovered: true,
    x: 24,
    y: 34,
  },
  {
    id: 'rahim',
    name: 'Rahim',
    onlineNearby: true,
    linkQuality: 78,
    batteryPercent: 61,
    hops: 1,
    transport: 'Wi-Fi Direct :47475',
    fingerprint: 'A19D 22F0 5B71 9C03 E812',
    keyChanged: false,
    keyRevoked: false,
    autoDiscovered: true,
    x: 78,
    y: 32,
  },
  {
    id: 'nadia',
    name: 'Nadia',
    onlineNearby: true,
    linkQuality: 65,
    batteryPercent: 18,
    hops: 2,
    transport: 'BLE/Nearby',
    fingerprint: 'C408 E71B 33A9 11D4 8F02',
    keyChanged: false,
    keyRevoked: false,
    autoDiscovered: true,
    x: 82,
    y: 74,
  },
  {
    id: 'karim',
    name: 'Karim',
    onlineNearby: false,
    linkQuality: 0,
    batteryPercent: 52,
    hops: 3,
    transport: 'DTN Store',
    fingerprint: '55E1 90A2 7B4C D081 6A3F',
    keyChanged: false,
    keyRevoked: false,
    autoDiscovered: false,
    x: 20,
    y: 76,
  },
];

const INITIAL_MESSAGES: SimMessage[] = [
  {
    id: 'm1',
    peerId: 'bob',
    outgoing: false,
    type: 'TEXT',
    text: 'নেটওয়ার্ক নেই, তবুও MeshNet দিয়ে কানেক্টেড আছি!',
    timestamp: Date.now() - 240000,
    status: 'seen',
    hopsUsed: 1,
  },
  {
    id: 'm2',
    peerId: 'bob',
    outgoing: true,
    type: 'TEXT',
    text: 'দারুণ! Double Ratchet + ML-KEM-768 এনক্রিপশন চালু আছে।',
    timestamp: Date.now() - 180000,
    status: 'seen',
    hopsUsed: 1,
  },
];

const INITIAL_GROUPS: SimGroup[] = [
  {
    id: 'grp_friends',
    name: 'বন্ধুরা (Offline Group)',
    isChannel: false,
    members: ['alice', 'bob', 'rahim', 'nadia'],
    messages: [
      {
        opId: 'op_1',
        author: 'rahim',
        text: 'সবাইকে হ্যালো! ইন্টারনেট ছাড়াই গ্রুপ মেসেজ কাজ করছে।',
        timestamp: Date.now() - 300000,
        reactions: { '👍': 2 },
      },
    ],
  },
  {
    id: 'chn_news',
    name: 'জরুরি খবর (Channel)',
    isChannel: true,
    members: ['alice', 'bob', 'rahim', 'nadia', 'karim'],
    messages: [
      {
        opId: 'op_2',
        author: 'bob',
        text: 'উত্তর দিকের রিলে নোড সক্রিয় করা হয়েছে।',
        timestamp: Date.now() - 120000,
        reactions: {},
      },
    ],
  },
];

const INITIAL_ALERTS: SimAlert[] = [
  {
    id: 'al_1',
    type: 'WARNING',
    text: 'বন্যার সতর্কতা: নিচু এলাকা থেকে নিরাপদ স্থানে সরে যান।',
    area: 'Sylhet Sadar',
    lat: 24.8949,
    lon: 91.8687,
    official: true,
    timestamp: Date.now() - 420000,
  },
];

export default function App() {
  const [view, setView] = useState<SectionView>('app');
  const [options, setOptions] = useState<MeshOptionsState>(DEFAULT_MESH_OPTIONS);
  const [peers, setPeers] = useState<SimPeer[]>(INITIAL_PEERS);
  const [messages, setMessages] = useState<SimMessage[]>(INITIAL_MESSAGES);
  const [groups, setGroups] = useState<SimGroup[]>(INITIAL_GROUPS);
  const [alerts, setAlerts] = useState<SimAlert[]>(INITIAL_ALERTS);
  const [bleJammed, setBleJammed] = useState(false);
  const [pulses, setPulses] = useState<PacketPulse[]>([]);
  const [downloading, setDownloading] = useState(false);

  const [myUserId, setMyUserId] = useState('alice');
  const [appPassword, setAppPassword] = useState('1234');
  const [authMode, setAuthMode] = useState<'unlocked' | 'unlock' | 'setup'>('unlocked');

  const myFingerprint = '9E2B 44A1 77C8 F013 62D9';
  const myContactCard = `mesh1:${myUserId}:9e2b44a177c8f013`;

  const normalizeUsername = (raw: string) =>
    raw.trim().replace(/^@+/, '').toLowerCase().replace(/[^a-z0-9_.-]/g, '');

  const handleCompleteOnboarding = (rawUsername: string, password: string) => {
    const clean = normalizeUsername(rawUsername);
    if (!clean) return;
    setMyUserId(clean);
    setAppPassword(password);
    setAuthMode('unlocked');
    const onlineTarget = peers.find((p) => p.onlineNearby);
    if (onlineTarget) {
      emitPulse([clean, onlineTarget.id], `@${clean}`, '#14B8A6');
    }
  };

  const handleUnlockApp = (password: string) => {
    if (password === appPassword) {
      setAuthMode('unlocked');
      return true;
    }
    return false;
  };

  const emitPulse = (path: string[], label: string, color: string) => {
    const id = 'pulse_' + Date.now() + Math.random();
    setPulses((prev) => [...prev, { id, path, label, color, createdAt: Date.now() }]);
    setTimeout(() => {
      setPulses((prev) => prev.filter((p) => p.id !== id));
    }, 1800);
  };

  const handleSendMessage = (
    peerId: string,
    text: string,
    type: SimMessage['type'],
    highPriority: boolean
  ) => {
    const target = peers.find((p) => p.id === peerId);
    const id = 'msg_' + Date.now();
    const isReachable = target ? target.onlineNearby : false;
    const hopsUsed = target ? target.hops : 1;

    const newMsg: SimMessage = {
      id,
      peerId,
      outgoing: true,
      type,
      text,
      timestamp: Date.now(),
      highPriority,
      status: isReachable ? 'pending' : 'pending',
      hopsUsed,
    };

    setMessages((prev) => [...prev, newMsg]);

    if (isReachable) {
      const relay = peers.find((p) => p.hops === 1 && p.onlineNearby && p.id !== peerId);
      const path = hopsUsed > 1 && relay ? [myUserId, relay.id, peerId] : [myUserId, peerId];
      emitPulse(path, type, type === 'SOS' ? '#EF4444' : '#14B8A6');

      const deliveryDelay = type === 'SOS' ? 350 : highPriority ? 550 : 900;
      setTimeout(() => {
        setMessages((prev) =>
          prev.map((m) => (m.id === id ? { ...m, status: 'sent' } : m))
        );
      }, deliveryDelay);
      setTimeout(() => {
        setMessages((prev) =>
          prev.map((m) => (m.id === id ? { ...m, status: 'seen' } : m))
        );
      }, deliveryDelay + 800);
    }
  };

  const handleCreateGroup = (name: string, isChannel: boolean) => {
    const newGroup: SimGroup = {
      id: (isChannel ? 'chn_' : 'grp_') + Date.now().toString().slice(-4),
      name,
      isChannel,
      members: [myUserId, 'bob'],
      messages: [],
    };
    setGroups((prev) => [newGroup, ...prev]);
  };

  const handlePostGroupMessage = (groupId: string, text: string) => {
    setGroups((prev) =>
      prev.map((g) =>
        g.id === groupId
          ? {
              ...g,
              messages: [
                ...g.messages,
                {
                  opId: 'op_' + Date.now(),
                  author: myUserId,
                  text,
                  timestamp: Date.now(),
                  reactions: {},
                },
              ],
            }
          : g
      )
    );
    emitPulse([myUserId, 'bob'], 'GROUP', '#14B8A6');
  };

  const handleReactGroupMessage = (groupId: string, opId: string) => {
    setGroups((prev) =>
      prev.map((g) => {
        if (g.id !== groupId) return g;
        return {
          ...g,
          messages: g.messages.map((m) => {
            if (m.opId !== opId) return m;
            const current = m.reactions['👍'] || 0;
            return { ...m, reactions: { ...m.reactions, '👍': current + 1 } };
          }),
        };
      })
    );
  };

  const handleSendAlert = (type: SimAlert['type'], text: string, area: string) => {
    const item: SimAlert = {
      id: 'al_' + Date.now(),
      type,
      text,
      area,
      lat: 23.8103,
      lon: 90.4125,
      official: false,
      timestamp: Date.now(),
    };
    setAlerts((prev) => [item, ...prev]);
    emitPulse([myUserId, 'bob'], type, '#EF4444');
  };

  const handleAddPeer = (rawPeerId: string) => {
    const peerId = normalizeUsername(rawPeerId);
    if (!peerId || peerId === myUserId || peers.some((p) => p.id === peerId)) return;
    setPeers((prev) => [
      ...prev,
      {
        id: peerId,
        name: peerId.charAt(0).toUpperCase() + peerId.slice(1),
        onlineNearby: true,
        linkQuality: 85,
        batteryPercent: 72,
        hops: 1,
        transport: 'BLE/Nearby',
        fingerprint: 'D21A 44F8 19B3 C702 88E4',
        keyChanged: false,
        keyRevoked: false,
        autoDiscovered: true,
        x: 50,
        y: 20,
      },
    ]);
  };

  const handleAcceptKey = (peerId: string) => {
    setPeers((prev) =>
      prev.map((p) => (p.id === peerId ? { ...p, keyChanged: false, keyRevoked: false } : p))
    );
  };

  const handleRevokeKey = (peerId: string) => {
    setPeers((prev) =>
      prev.map((p) => (p.id === peerId ? { ...p, keyRevoked: !p.keyRevoked } : p))
    );
  };

  const handleTogglePeerReachability = (peerId: string) => {
    setPeers((prev) =>
      prev.map((p) =>
        p.id === peerId
          ? {
              ...p,
              onlineNearby: !p.onlineNearby,
              linkQuality: !p.onlineNearby ? 80 : 0,
              autoDiscovered: !p.onlineNearby ? true : p.autoDiscovered,
            }
          : p
      )
    );
  };

  const handleTriggerBatteryDrop = (peerId: string) => {
    setPeers((prev) =>
      prev.map((p) =>
        p.id === peerId
          ? { ...p, batteryPercent: p.batteryPercent < 20 ? 78 : 14 }
          : p
      )
    );
  };

  const sentCount = messages.filter((m) => m.outgoing).length;
  const receivedCount = messages.filter((m) => !m.outgoing).length;
  const deliveredCount = messages.filter((m) => m.outgoing && m.status !== 'pending').length;
  const pendingCount = messages.filter((m) => m.outgoing && m.status === 'pending').length;

  const diagnosticsText = `Peers: ${peers.filter((p) => p.onlineNearby).length} | Neighbors: [${peers
    .filter((p) => p.onlineNearby)
    .map((p) => p.id)
    .join(', ')}]
Sent: ${sentCount} | Received: ${receivedCount} | Delivered: ${deliveredCount} | Pending: ${pendingCount}
Link Quality: ${bleJammed ? (options.wifiChannel ? '74% (UDP)' : '28%') : '88%'}
Zone: dhaka-south | Geohash: wh0r3k
Options: dtn=${options.dtn}, adaptive=${options.adaptive}, bulk=${options.bulk}, spill=${options.spill}`;

  const handleDownloadZip = async () => {
    setDownloading(true);
    try {
      await downloadAndroidProjectZip();
    } finally {
      setDownloading(false);
    }
  };

  const isDeepBlue = options.uiTheme === 'deep_blue';

  return (
    <div className={`min-h-screen ${isDeepBlue ? 'bg-[#F0F4F8]' : 'bg-[#F8FAFC]'} text-slate-900 flex flex-col transition-colors`}>
      {/* Strict 3-Zone Top Bar */}
      <header className="bg-white border-b border-slate-200 px-6 py-3.5 flex items-center justify-between gap-8 sticky top-0 z-30">
        <a
          href="#top"
          onClick={(e) => {
            e.preventDefault();
            setView('app');
          }}
          className="text-lg font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0 font-display"
        >
          MeshNet Studio
        </a>

        <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600">
          {(
            [
              { id: 'app', label: 'Interactive App' },
              { id: 'source', label: 'Android Source' },
              { id: 'options', label: 'SDK Options' },
              { id: 'guide', label: 'Build Guide' },
            ] as const
          ).map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setView(item.id)}
              className={`whitespace-nowrap shrink-0 transition-colors pb-0.5 border-b-2 ${
                view === item.id
                  ? isDeepBlue
                    ? 'text-[#1E3A5F] border-[#1E3A5F]'
                    : 'text-[#0F766E] border-[#0F766E]'
                  : 'text-slate-600 border-transparent hover:text-slate-900'
              }`}
            >
              {item.label}
            </button>
          ))}
        </nav>

        <div className="flex items-center gap-3 shrink-0">
          <button
            type="button"
            onClick={handleDownloadZip}
            disabled={downloading}
            className={`px-4 py-2 text-xs font-semibold text-white rounded-lg transition-colors whitespace-nowrap shrink-0 flex items-center gap-2 ${
              isDeepBlue
                ? 'bg-[#1E3A5F] hover:bg-[#162D4A]'
                : 'bg-[#0F766E] hover:bg-[#0B554F]'
            }`}
          >
            <Download className="w-4 h-4" />
            <span>{downloading ? 'Packaging...' : 'Download Project ZIP'}</span>
          </button>
        </div>
      </header>

      {/* Mobile Navigation Bar (visible < md) */}
      <div className="md:hidden bg-white border-b border-slate-200 px-4 py-2 flex items-center gap-2 overflow-x-auto">
        {(
          [
            { id: 'app', label: 'Interactive App' },
            { id: 'source', label: 'Android Source' },
            { id: 'options', label: 'SDK Options' },
            { id: 'guide', label: 'Build Guide' },
          ] as const
        ).map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setView(item.id)}
            className={`px-3 py-1.5 text-xs font-medium rounded-lg whitespace-nowrap shrink-0 ${
              view === item.id
                ? isDeepBlue
                  ? 'bg-[#1E3A5F] text-white'
                  : 'bg-[#0F766E] text-white'
                : 'bg-slate-100 text-slate-700'
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {/* Main Content Container */}
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 py-6 flex-1 space-y-6">
        {/* Clean Unboxed Metadata Strip + Workspace Theme Option */}
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900 tracking-tight font-display">
              MeshNet Offline Android App
            </h1>
            <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500 font-mono">
              <span>com.herabarman.meshnet</span>
              <span aria-hidden="true">·</span>
              <span>meshnet-coreengine-android:1.0.2</span>
              <span aria-hidden="true">·</span>
              <span>Java 17</span>
              <span aria-hidden="true">·</span>
              <span>Min SDK 24</span>
              <span aria-hidden="true">·</span>
              <span className="tabular-nums">{androidProjectFiles.length} Source Files</span>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-4">
            <div className="flex items-center gap-1 p-1 bg-slate-200/70 rounded-lg">
              <button
                type="button"
                onClick={() => setOptions((prev) => ({ ...prev, uiTheme: 'teal' }))}
                className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                  !isDeepBlue
                    ? 'bg-[#0F766E] text-white shadow-sm'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Original Teal
              </button>
              <button
                type="button"
                onClick={() => setOptions((prev) => ({ ...prev, uiTheme: 'deep_blue' }))}
                className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                  isDeepBlue
                    ? 'bg-[#1E3A5F] text-white shadow-sm'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Deep Blue
              </button>
            </div>

            <button
              type="button"
              onClick={() => setView('source')}
              className={`text-xs font-semibold whitespace-nowrap shrink-0 ${
                isDeepBlue ? 'text-[#1E3A5F] hover:text-[#152943]' : 'text-[#0F766E] hover:text-[#0B554F]'
              }`}
            >
              Browse Java &amp; XML Source →
            </button>
          </div>
        </div>

        {view === 'app' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
            <div className="lg:col-span-5 flex items-center justify-center">
              <AndroidPhonePreview
                myUserId={myUserId}
                myFingerprint={myFingerprint}
                myContactCard={myContactCard}
                authMode={authMode}
                appPasswordHint={appPassword}
                options={options}
                peers={peers}
                messages={messages}
                groups={groups}
                alerts={alerts}
                diagnosticsText={diagnosticsText}
                onSendMessage={handleSendMessage}
                onCreateGroup={handleCreateGroup}
                onPostGroupMessage={handlePostGroupMessage}
                onReactGroupMessage={handleReactGroupMessage}
                onSendAlert={handleSendAlert}
                onAddPeer={handleAddPeer}
                onAcceptKey={handleAcceptKey}
                onRevokeKey={handleRevokeKey}
                onSetAuthMode={setAuthMode}
                onCompleteOnboarding={handleCompleteOnboarding}
                onUnlockApp={handleUnlockApp}
              />
            </div>

            <div className="lg:col-span-7">
              <MeshTopologyCanvas
                myUserId={myUserId}
                peers={peers}
                options={options}
                bleJammed={bleJammed}
                onToggleBleJam={() => setBleJammed((b) => !b)}
                onTogglePeerReachability={handleTogglePeerReachability}
                onTriggerBatteryDrop={handleTriggerBatteryDrop}
                activePulses={pulses}
                sentCount={sentCount}
                receivedCount={receivedCount}
                deliveredCount={deliveredCount}
                pendingCount={pendingCount}
              />
            </div>
          </div>
        )}

        {view === 'source' && <SourceCodeExplorer />}

        {view === 'options' && <SdkOptionsPanel options={options} onChange={setOptions} />}

        {view === 'guide' && <BuildGuidePanel />}
      </main>
    </div>
  );
}
