import React, { useState } from 'react';
import {
  MessageSquare,
  Users,
  AlertTriangle,
  Share2,
  Wrench,
  ArrowLeft,
  Send,
  Mic,
  Image as ImageIcon,
  Paperclip,
  Check,
  CheckCheck,
  ShieldAlert,
  Copy,
  BellRing,
  Lock,
  Search,
  Radio,
} from 'lucide-react';
import { MeshOptionsState, SimAlert, SimGroup, SimMessage, SimPeer } from '../types/mesh';

interface AndroidPhonePreviewProps {
  myUserId: string;
  myFingerprint: string;
  myContactCard: string;
  authMode: 'unlocked' | 'unlock' | 'setup';
  appPasswordHint: string;
  options: MeshOptionsState;
  peers: SimPeer[];
  messages: SimMessage[];
  groups: SimGroup[];
  alerts: SimAlert[];
  diagnosticsText: string;
  onSendMessage: (peerId: string, text: string, type: SimMessage['type'], highPriority: boolean) => void;
  onCreateGroup: (name: string, isChannel: boolean) => void;
  onPostGroupMessage: (groupId: string, text: string) => void;
  onReactGroupMessage: (groupId: string, opId: string) => void;
  onSendAlert: (type: SimAlert['type'], text: string, area: string) => void;
  onAddPeer: (peerId: string) => void;
  onAcceptKey: (peerId: string) => void;
  onRevokeKey: (peerId: string) => void;
  onSetAuthMode: (mode: 'unlocked' | 'unlock' | 'setup') => void;
  onCompleteOnboarding: (username: string, password: string) => void;
  onUnlockApp: (password: string) => boolean;
}

type TabKey = 'chats' | 'groups' | 'alerts' | 'peers' | 'tools';

export const AndroidPhonePreview: React.FC<AndroidPhonePreviewProps> = ({
  myUserId,
  myFingerprint,
  myContactCard,
  authMode,
  appPasswordHint,
  options,
  peers,
  messages,
  groups,
  alerts,
  diagnosticsText,
  onSendMessage,
  onCreateGroup,
  onPostGroupMessage,
  onReactGroupMessage,
  onSendAlert,
  onAddPeer,
  onAcceptKey,
  onRevokeKey,
  onSetAuthMode,
  onCompleteOnboarding,
  onUnlockApp,
}) => {
  const [tab, setTab] = useState<TabKey>('chats');
  const [activePeerId, setActivePeerId] = useState<string | null>(null);
  const [activeGroupId, setActiveGroupId] = useState<string | null>(null);

  const [draftText, setDraftText] = useState('');
  const [highPriority, setHighPriority] = useState(false);
  const [pttActive, setPttActive] = useState(false);

  const [groupInput, setGroupInput] = useState('');
  const [newGroupName, setNewGroupName] = useState('');

  const [alertType, setAlertType] = useState<SimAlert['type']>('WARNING');
  const [alertArea, setAlertArea] = useState('Sylhet Sadar');
  const [alertText, setAlertText] = useState('');

  const [chatSearch, setChatSearch] = useState('');
  const [peerSearch, setPeerSearch] = useState('');
  const [newPeerInput, setNewPeerInput] = useState('');
  const [copiedToken, setCopiedToken] = useState(false);
  const [copiedCard, setCopiedCard] = useState(false);

  const [setupUsername, setSetupUsername] = useState('');
  const [setupPassword, setSetupPassword] = useState('');
  const [setupConfirm, setSetupConfirm] = useState('');
  const [unlockPassword, setUnlockPassword] = useState('');
  const [authError, setAuthError] = useState<string | null>(null);

  const [lostSecret, setLostSecret] = useState('mesh-secret-721');
  const [lostStatus, setLostStatus] = useState('Not armed');
  const [voiceTestResult, setVoiceTestResult] = useState<string | null>(null);

  const activePeer = peers.find((p) => p.id === activePeerId) || null;
  const activeGroup = groups.find((g) => g.id === activeGroupId) || null;
  const isDeepBlue = options.uiTheme === 'deep_blue';

  const statusBarCls = isDeepBlue ? 'bg-[#152943] text-slate-200' : 'bg-[#0B554F] text-teal-100';
  const headerBarCls = isDeepBlue ? 'bg-[#1E3A5F] text-white' : 'bg-[#0F766E] text-white';
  const headerSubCls = isDeepBlue ? 'text-slate-200' : 'text-teal-100';
  const headerHoverCls = isDeepBlue ? 'hover:bg-[#284B76]' : 'hover:bg-[#115E59]';
  const primaryBtnCls = isDeepBlue ? 'bg-[#1E3A5F] hover:bg-[#162D4A] text-white' : 'bg-[#0F766E] hover:bg-[#0B554F] text-white';
  const accentTextCls = isDeepBlue ? 'text-[#1E3A5F]' : 'text-[#0F766E]';

  const peerMessages = activePeer
    ? messages.filter((m) => m.peerId === activePeer.id)
    : [];

  const handleCopyToken = () => {
    navigator.clipboard.writeText(`@${myUserId}`);
    setCopiedToken(true);
    setTimeout(() => setCopiedToken(false), 1800);
  };

  const handleCopyCard = () => {
    navigator.clipboard.writeText(myContactCard);
    setCopiedCard(true);
    setTimeout(() => setCopiedCard(false), 1800);
  };

  const normalizedSetupPreview = setupUsername
    .trim()
    .replace(/^@+/, '')
    .toLowerCase()
    .replace(/[^a-z0-9_.-]/g, '');

  const normalizedChatQuery = chatSearch.trim().replace(/^@+/, '').toLowerCase();
  const filteredChatPeers = peers.filter(
    (p) =>
      !normalizedChatQuery ||
      p.id.toLowerCase().includes(normalizedChatQuery) ||
      p.name.toLowerCase().includes(normalizedChatQuery)
  );

  const normalizedPeerQuery = peerSearch.trim().replace(/^@+/, '').toLowerCase();
  const filteredPeers = peers.filter(
    (p) =>
      !normalizedPeerQuery ||
      p.id.toLowerCase().includes(normalizedPeerQuery) ||
      p.name.toLowerCase().includes(normalizedPeerQuery)
  );

  return (
    <div className="mx-auto w-full max-w-[380px] bg-slate-900 rounded-[36px] p-3 border border-slate-800 shadow-lg">
      {/* Inner Android Viewport */}
      <div className={`${isDeepBlue ? 'bg-[#EFF4F9]' : 'bg-[#F8FAFC]'} rounded-[28px] overflow-hidden flex flex-col h-[680px] border border-slate-700/40`}>
        {/* Android Status Bar */}
        <div className={`${statusBarCls} px-4 py-1.5 flex items-center justify-between text-[10px] font-mono transition-colors`}>
          <span>{options.backgroundService ? 'MeshService Active' : 'Mesh Foreground'}</span>
          <span>Offline · No SIM/Wi-Fi Net</span>
        </div>

        {/* Screen Header */}
        {authMode !== 'unlocked' ? (
          <div className={`${headerBarCls} px-4 py-3 flex items-center justify-between shrink-0 transition-colors`}>
            <div>
              <div className="text-base font-semibold leading-tight">MeshNet</div>
              <div className={`text-[11px] ${headerSubCls}`}>
                {authMode === 'setup' ? 'প্রথমবার সেটআপ' : `লক করা · @${myUserId}`}
              </div>
            </div>
            <button
              type="button"
              onClick={() => {
                setAuthError(null);
                onSetAuthMode('unlocked');
              }}
              className={`px-2.5 py-1 rounded-md text-[11px] font-medium ${headerHoverCls} ${headerSubCls} transition-colors`}
            >
              ফিরে যান
            </button>
          </div>
        ) : activePeer ? (
          <div className={`${headerBarCls} px-3 py-2.5 flex items-center gap-2.5 shrink-0 transition-colors`}>
            <button
              type="button"
              onClick={() => setActivePeerId(null)}
              className={`p-1.5 rounded-lg ${headerHoverCls} transition-colors`}
              aria-label="Back"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div className="min-w-0 flex-1">
              <div className="text-sm font-semibold truncate">{activePeer.name} · @{activePeer.id}</div>
              <div className={`text-[10px] ${headerSubCls} truncate`}>
                Double Ratchet + ML-KEM-768 · {activePeer.onlineNearby ? `${activePeer.hops}-hop` : 'DTN Queue'}
              </div>
            </div>
          </div>
        ) : activeGroup ? (
          <div className={`${headerBarCls} px-3 py-2.5 flex items-center gap-2.5 shrink-0 transition-colors`}>
            <button
              type="button"
              onClick={() => setActiveGroupId(null)}
              className={`p-1.5 rounded-lg ${headerHoverCls} transition-colors`}
              aria-label="Back"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div className="min-w-0 flex-1">
              <div className="text-sm font-semibold truncate">{activeGroup.name}</div>
              <div className={`text-[10px] ${headerSubCls} truncate`}>
                {activeGroup.isChannel ? 'Channel' : 'Group'} · {activeGroup.members.length} members
              </div>
            </div>
          </div>
        ) : (
          <div className={`${headerBarCls} px-4 py-3 flex items-center justify-between shrink-0 transition-colors`}>
            <div>
              <div className="text-base font-semibold leading-tight">MeshNet</div>
              <div className={`text-[11px] ${headerSubCls}`}>
                অফলাইন মেশ চালু · @{myUserId}
              </div>
            </div>
            <div className="flex items-center gap-2">
              <div className={`flex items-center gap-1 text-[11px] font-mono ${headerSubCls}`}>
                <Radio className="w-3.5 h-3.5" />
                <span>{peers.filter((p) => p.onlineNearby).length} peers</span>
              </div>
              <button
                type="button"
                onClick={() => {
                  setAuthError(null);
                  setUnlockPassword('');
                  onSetAuthMode('unlock');
                }}
                title="অ্যাপ লক / পাসওয়ার্ড ও প্রথমবার সেটআপ টেস্ট করুন"
                className={`p-1.5 rounded-lg ${headerHoverCls} ${headerSubCls} transition-colors`}
                aria-label="Lock App"
              >
                <Lock className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        )}

        {/* Main Scrollable Content */}
        <div className={`flex-1 overflow-y-auto ${isDeepBlue ? 'bg-[#EFF4F9]' : 'bg-[#F8FAFC]'}`}>
          {/* AuthGate Onboarding & Unlock Preview */}
          {authMode !== 'unlocked' && (
            <div className="p-4 space-y-4">
              <div className={`${headerBarCls} rounded-2xl p-4 shadow-sm`}>
                <div className="text-lg font-bold">MeshNet</div>
                <div className={`text-xs mt-1 leading-relaxed ${headerSubCls}`}>
                  {authMode === 'setup'
                    ? 'প্রথমবার সেটআপ — ইউজারনেম স্থায়ী হবে ও টোকেন হিসেবে কাজ করবে'
                    : 'অ্যাপ পাসওয়ার্ড দিয়ে আনলক করুন'}
                </div>
              </div>

              {authMode === 'setup' ? (
                <div className="bg-white border border-slate-200 rounded-2xl p-4 space-y-3 shadow-sm">
                  <div className="text-sm font-bold text-slate-900">স্থায়ী ইউজারনেম সেট করুন</div>
                  <div className="text-[11px] text-slate-600 leading-relaxed">
                    এই ইউজারনেমটি একবারে স্থায়ী হয়ে যাবে এবং আপনার পিয়ার টোকেন (@username) হবে, যাতে আশেপাশের সবাই অটোমেটিক খুঁজে পায়।
                  </div>
                  <input
                    type="text"
                    value={setupUsername}
                    onChange={(e) => {
                      setSetupUsername(e.target.value);
                      setAuthError(null);
                    }}
                    placeholder="ইউজারনেম (যেমন: rahim)"
                    className="w-full text-xs border border-slate-200 rounded-lg px-3 py-2"
                  />
                  <div className={`text-[11px] font-mono font-semibold ${accentTextCls}`}>
                    পিয়ার টোকেন: @{normalizedSetupPreview || '--'}
                  </div>
                  <input
                    type="password"
                    value={setupPassword}
                    onChange={(e) => {
                      setSetupPassword(e.target.value);
                      setAuthError(null);
                    }}
                    placeholder="অ্যাপ পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর)"
                    className="w-full text-xs border border-slate-200 rounded-lg px-3 py-2"
                  />
                  <input
                    type="password"
                    value={setupConfirm}
                    onChange={(e) => {
                      setSetupConfirm(e.target.value);
                      setAuthError(null);
                    }}
                    placeholder="পাসওয়ার্ড আবার লিখুন"
                    className="w-full text-xs border border-slate-200 rounded-lg px-3 py-2"
                  />
                  {authError && (
                    <div className="text-[11px] text-red-600 font-medium">{authError}</div>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      if (!/^[a-z0-9_.-]{3,24}$/.test(normalizedSetupPreview)) {
                        setAuthError('৩ থেকে ২৪ অক্ষরের ইংরেজি ইউজারনেম দিন');
                        return;
                      }
                      if (setupPassword.length < 4) {
                        setAuthError('কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন');
                        return;
                      }
                      if (setupPassword !== setupConfirm) {
                        setAuthError('পাসওয়ার্ড দুইটি মেলেনি');
                        return;
                      }
                      onCompleteOnboarding(normalizedSetupPreview, setupPassword);
                      setSetupUsername('');
                      setSetupPassword('');
                      setSetupConfirm('');
                      setAuthError(null);
                    }}
                    className={`w-full py-2.5 text-xs font-semibold rounded-xl ${primaryBtnCls}`}
                  >
                    শুরু করুন
                  </button>
                </div>
              ) : (
                <div className="bg-white border border-slate-200 rounded-2xl p-4 space-y-3 shadow-sm">
                  <div className={`text-xs font-mono font-semibold ${accentTextCls}`}>
                    স্থায়ী ইউজারনেম ও টোকেন: @{myUserId}
                  </div>
                  <input
                    type="password"
                    value={unlockPassword}
                    onChange={(e) => {
                      setUnlockPassword(e.target.value);
                      setAuthError(null);
                    }}
                    placeholder="পাসওয়ার্ড দিন"
                    className="w-full text-xs border border-slate-200 rounded-lg px-3 py-2"
                  />
                  <div className="text-[10px] text-slate-400 font-mono">
                    Simulator Password: {appPasswordHint}
                  </div>
                  {authError && (
                    <div className="text-[11px] text-red-600 font-medium">{authError}</div>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      if (!onUnlockApp(unlockPassword)) {
                        setAuthError('ভুল পাসওয়ার্ড');
                      } else {
                        setAuthError(null);
                        setUnlockPassword('');
                      }
                    }}
                    className={`w-full py-2.5 text-xs font-semibold rounded-xl ${primaryBtnCls}`}
                  >
                    আনলক করুন
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setAuthError(null);
                      onSetAuthMode('setup');
                    }}
                    className={`w-full py-1.5 text-[11px] font-medium ${accentTextCls} hover:underline`}
                  >
                    প্রথমবার ইউজারনেম সেটআপ টেস্ট করুন →
                  </button>
                </div>
              )}
            </div>
          )}

          {/* 1-to-1 Chat Thread */}
          {authMode === 'unlocked' && activePeer && (
            <div className="flex flex-col h-full">
              {activePeer.keyChanged && (
                <div className="bg-amber-100 border-b border-amber-200 px-3 py-2 flex items-center justify-between gap-2">
                  <div className="text-[11px] text-amber-900 flex items-center gap-1.5">
                    <ShieldAlert className="w-3.5 h-3.5 shrink-0" />
                    <span>Key changed. Verify &amp; accept to resume.</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => onAcceptKey(activePeer.id)}
                    className="px-2 py-1 text-[10px] font-semibold bg-amber-700 text-white rounded"
                  >
                    Accept
                  </button>
                </div>
              )}

              <div className="flex-1 overflow-y-auto p-3 space-y-2.5">
                {peerMessages.length === 0 ? (
                  <div className="text-center text-xs text-slate-500 py-10">
                    End-to-end encrypted via ML-KEM-768. Send an offline message below.
                  </div>
                ) : (
                  peerMessages.map((msg) => (
                    <div
                      key={msg.id}
                      className={`flex ${msg.outgoing ? 'justify-end' : 'justify-start'}`}
                    >
                      <div
                        className={`max-w-[82%] rounded-2xl px-3 py-2 text-xs ${
                          msg.type === 'SOS'
                            ? 'bg-red-600 text-white'
                            : msg.outgoing
                              ? isDeepBlue
                                ? 'bg-[#1E3A5F] text-white'
                                : 'bg-[#0F766E] text-white'
                              : 'bg-white border border-slate-200 text-slate-900'
                        }`}
                      >
                        {msg.type === 'SOS' && (
                          <div className="text-[10px] font-bold text-amber-200 mb-0.5">
                            SOS EMERGENCY
                          </div>
                        )}
                        {msg.highPriority && msg.type !== 'SOS' && (
                          <div className={`text-[10px] font-semibold mb-0.5 ${isDeepBlue ? 'text-sky-200' : 'text-teal-200'}`}>
                            PRIORITY_HIGH
                          </div>
                        )}
                        {msg.type === 'PHOTO' && (
                          <div className="mb-1.5 rounded-lg bg-slate-900/30 border border-white/15 p-2 text-[11px] font-mono">
                            ImageShrinker: 118 KB · {options.enhanceReceivedPhotos ? 'Enhanced' : 'Standard'}
                          </div>
                        )}
                        {msg.type === 'LARGE' && (
                          <div className="mb-1 text-[11px] font-mono opacity-90">
                            {options.bulk ? 'Bulk Fast Path' : 'Chunked FEC'} · {msg.sizeLabel || '240 KB'}
                          </div>
                        )}
                        <div className="leading-relaxed">{msg.text}</div>
                        <div
                          className={`mt-1 text-[10px] flex items-center justify-end gap-1 ${
                            msg.outgoing ? (isDeepBlue ? 'text-slate-300' : 'text-teal-100') : 'text-slate-400'
                          }`}
                        >
                          <span>
                            {new Date(msg.timestamp).toLocaleTimeString([], {
                              hour: '2-digit',
                              minute: '2-digit',
                            })}
                          </span>
                          <span>· {msg.hopsUsed}h</span>
                          {msg.outgoing && (
                            msg.status === 'seen' ? (
                              <CheckCheck className="w-3.5 h-3.5 text-sky-300" />
                            ) : msg.status === 'sent' ? (
                              <Check className="w-3.5 h-3.5" />
                            ) : (
                              <span>(DTN)</span>
                            )
                          )}
                        </div>
                      </div>
                    </div>
                  ))
                )}
              </div>

              {/* Chat Composer */}
              <div className="bg-white border-t border-slate-200 p-2 space-y-1.5 shrink-0">
                <div className="flex items-center justify-between text-[11px] text-slate-600 px-1">
                  <label className="flex items-center gap-1 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={highPriority}
                      onChange={(e) => setHighPriority(e.target.checked)}
                    />
                    <span>High Priority</span>
                  </label>
                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() =>
                        onSendMessage(activePeer.id, 'Compressed photo (ultraCompact)', 'PHOTO', false)
                      }
                      className="px-2 py-1 rounded hover:bg-slate-100 text-slate-700 flex items-center gap-1"
                    >
                      <ImageIcon className="w-3.5 h-3.5" />
                      <span>ছবি</span>
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onSendMessage(activePeer.id, 'Offline document.pdf (FEC)', 'LARGE', false)
                      }
                      className="px-2 py-1 rounded hover:bg-slate-100 text-slate-700 flex items-center gap-1"
                    >
                      <Paperclip className="w-3.5 h-3.5" />
                      <span>ফাইল</span>
                    </button>
                    <button
                      type="button"
                      onMouseDown={() => setPttActive(true)}
                      onMouseUp={() => setPttActive(false)}
                      onMouseLeave={() => setPttActive(false)}
                      onTouchStart={() => setPttActive(true)}
                      onTouchEnd={() => setPttActive(false)}
                      className={`px-2 py-1 rounded flex items-center gap-1 font-medium transition-colors ${
                        pttActive
                          ? 'bg-red-600 text-white'
                          : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                      }`}
                    >
                      <Mic className="w-3.5 h-3.5" />
                      <span>{pttActive ? 'Talking...' : 'PTT'}</span>
                    </button>
                  </div>
                </div>

                <div className="flex items-center gap-1.5">
                  <input
                    type="text"
                    value={draftText}
                    onChange={(e) => setDraftText(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' && draftText.trim()) {
                        onSendMessage(activePeer.id, draftText.trim(), 'TEXT', highPriority);
                        setDraftText('');
                      }
                    }}
                    placeholder="অফলাইন মেসেজ লিখুন..."
                    className="flex-1 text-xs border border-slate-200 rounded-lg px-2.5 py-2 focus:outline-none focus:border-[#0F766E]"
                  />
                  <button
                    type="button"
                    onClick={() => {
                      const txt = draftText.trim() || 'জরুরি সাহায্য প্রয়োজন!';
                      onSendMessage(activePeer.id, txt, 'SOS', true);
                      setDraftText('');
                    }}
                    className="px-2.5 py-2 bg-red-600 hover:bg-red-700 text-white text-xs font-semibold rounded-lg"
                  >
                    SOS
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      if (!draftText.trim()) return;
                      onSendMessage(activePeer.id, draftText.trim(), 'TEXT', highPriority);
                      setDraftText('');
                    }}
                    className={`p-2 rounded-lg ${primaryBtnCls}`}
                    aria-label="Send"
                  >
                    <Send className="w-4 h-4" />
                  </button>
                </div>
              </div>
            </div>
          )}

          {/* Group Thread */}
          {authMode === 'unlocked' && activeGroup && (
            <div className="flex flex-col h-full">
              <div className="flex-1 overflow-y-auto p-3 space-y-2">
                {activeGroup.messages.map((gm) => (
                  <div
                    key={gm.opId}
                    onClick={() => onReactGroupMessage(activeGroup.id, gm.opId)}
                    className="bg-white border border-slate-200 rounded-xl p-2.5 cursor-pointer hover:border-teal-300"
                  >
                    <div className="flex items-center justify-between text-[11px] text-slate-500">
                      <span className="font-semibold text-slate-800">@{gm.author}</span>
                      <span>
                        {new Date(gm.timestamp).toLocaleTimeString([], {
                          hour: '2-digit',
                          minute: '2-digit',
                        })}
                      </span>
                    </div>
                    <div className="text-xs text-slate-900 mt-1">{gm.text}</div>
                    <div className="mt-1.5 flex items-center gap-2 text-[11px] text-slate-600">
                      {Object.entries(gm.reactions).map(([emoji, count]) => (
                        <span key={emoji} className="font-mono">
                          {emoji} {count}
                        </span>
                      ))}
                      <span className={`text-[10px] ml-auto ${accentTextCls}`}>Tap to react 👍</span>
                    </div>
                  </div>
                ))}
              </div>
              <div className="bg-white border-t border-slate-200 p-2 flex items-center gap-1.5">
                <input
                  type="text"
                  value={groupInput}
                  onChange={(e) => setGroupInput(e.target.value)}
                  placeholder="গ্রুপে মেসেজ লিখুন..."
                  className="flex-1 text-xs border border-slate-200 rounded-lg px-2.5 py-2"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!groupInput.trim()) return;
                    onPostGroupMessage(activeGroup.id, groupInput.trim());
                    setGroupInput('');
                  }}
                  className={`px-3 py-2 text-xs font-medium rounded-lg ${primaryBtnCls}`}
                >
                  Post
                </button>
              </div>
            </div>
          )}

          {/* Top-Level Tab Content */}
          {authMode === 'unlocked' && !activePeer && !activeGroup && tab === 'chats' && (
            <div>
              <div className="px-3 py-2 bg-white/80 border-b border-slate-200 space-y-1.5">
                <div className={`text-[11px] font-medium font-mono ${accentTextCls}`}>
                  অটো-কানেক্ট সক্রিয় · টোকেন: @{myUserId}
                </div>
                <input
                  type="text"
                  value={chatSearch}
                  onChange={(e) => setChatSearch(e.target.value)}
                  placeholder="টোকেন (@username) দিয়ে খুঁজুন..."
                  className="w-full text-xs bg-white border border-slate-200 rounded-lg px-2.5 py-1.5 focus:outline-none focus:border-[#0F766E]"
                />
              </div>
              <div className="divide-y divide-slate-200">
                {filteredChatPeers.map((peer) => {
                  const thread = messages.filter((m) => m.peerId === peer.id);
                  const last = thread[thread.length - 1];
                  return (
                    <button
                      key={peer.id}
                      type="button"
                      onClick={() => setActivePeerId(peer.id)}
                      className="w-full px-3.5 py-3 flex items-center gap-3 hover:bg-white transition-colors text-left"
                    >
                      <div className={`w-10 h-10 rounded-xl text-white flex items-center justify-center font-semibold text-sm shrink-0 ${isDeepBlue ? 'bg-[#1E3A5F]' : 'bg-[#0F766E]'}`}>
                        {peer.name.slice(0, 1).toUpperCase()}
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-sm font-semibold text-slate-900 truncate">
                            {peer.name} <span className="text-xs font-normal text-slate-500 font-mono">@{peer.id}</span>
                          </span>
                          <span
                            className={`text-[11px] font-mono shrink-0 ${
                              peer.onlineNearby ? accentTextCls : 'text-slate-500'
                            }`}
                          >
                            {peer.onlineNearby
                              ? `${peer.autoDiscovered ? 'Auto · ' : ''}${peer.linkQuality}%`
                              : 'DTN'}
                          </span>
                        </div>
                        <div className="text-xs text-slate-500 truncate mt-0.5">
                          {last ? last.text : peer.onlineNearby ? 'Direct mesh link ready' : 'DTN carry-forward'}
                        </div>
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {authMode === 'unlocked' && !activePeer && !activeGroup && tab === 'groups' && (
            <div className="p-3 space-y-3">
              <div className="flex gap-1.5">
                <input
                  type="text"
                  value={newGroupName}
                  onChange={(e) => setNewGroupName(e.target.value)}
                  placeholder="গ্রুপ বা চ্যানেলের নাম..."
                  className="flex-1 text-xs bg-white border border-slate-200 rounded-lg px-2.5 py-2"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!newGroupName.trim()) return;
                    onCreateGroup(newGroupName.trim(), false);
                    setNewGroupName('');
                  }}
                  className={`px-2.5 py-2 text-xs font-medium rounded-lg whitespace-nowrap ${primaryBtnCls}`}
                >
                  + Group
                </button>
                <button
                  type="button"
                  onClick={() => {
                    if (!newGroupName.trim()) return;
                    onCreateGroup(newGroupName.trim(), true);
                    setNewGroupName('');
                  }}
                  className="px-2.5 py-2 bg-slate-800 text-white text-xs font-medium rounded-lg whitespace-nowrap"
                >
                  + Channel
                </button>
              </div>
              <div className="space-y-2">
                {groups.map((g) => (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => setActiveGroupId(g.id)}
                    className="w-full text-left bg-white border border-slate-200 rounded-xl p-3 hover:border-teal-600 transition-colors"
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-sm font-semibold text-slate-900">{g.name}</span>
                      <span className="text-[11px] font-mono text-slate-500">
                        {g.isChannel ? 'Channel' : 'Group'} · {g.members.length}
                      </span>
                    </div>
                    <div className="text-xs text-slate-500 mt-1 truncate">
                      {g.messages[g.messages.length - 1]?.text || 'No messages yet'}
                    </div>
                  </button>
                ))}
              </div>
            </div>
          )}

          {authMode === 'unlocked' && !activePeer && !activeGroup && tab === 'alerts' && (
            <div className="p-3 space-y-3">
              <div className="bg-white border border-slate-200 rounded-xl p-3 space-y-2">
                <div className="flex gap-1.5">
                  {(['SOS', 'WARNING', 'PIN', 'INFO'] as const).map((t) => (
                    <button
                      key={t}
                      type="button"
                      onClick={() => setAlertType(t)}
                      className={`flex-1 py-1.5 text-[11px] font-semibold rounded-lg border ${
                        alertType === t
                          ? 'bg-red-600 text-white border-red-600'
                          : 'bg-slate-50 text-slate-700 border-slate-200'
                      }`}
                    >
                      {t}
                    </button>
                  ))}
                </div>
                <input
                  type="text"
                  value={alertArea}
                  onChange={(e) => setAlertArea(e.target.value)}
                  placeholder="Area name"
                  className="w-full text-xs border border-slate-200 rounded-lg px-2.5 py-1.5"
                />
                <input
                  type="text"
                  value={alertText}
                  onChange={(e) => setAlertText(e.target.value)}
                  placeholder="জরুরি সতর্কতা লিখুন..."
                  className="w-full text-xs border border-slate-200 rounded-lg px-2.5 py-1.5"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!alertText.trim()) return;
                    onSendAlert(alertType, alertText.trim(), alertArea.trim() || 'Local Zone');
                    setAlertText('');
                  }}
                  className="w-full py-2 bg-red-600 hover:bg-red-700 text-white text-xs font-semibold rounded-lg"
                >
                  মেশে সতর্কতা পাঠান (Signed)
                </button>
              </div>

              <div className="space-y-2">
                {alerts.map((al) => (
                  <div key={al.id} className="bg-white border border-slate-200 rounded-xl p-3">
                    <div className="flex items-center justify-between text-[11px]">
                      <span className="font-bold text-red-600">
                        {al.type} {al.official ? '· OFFICIAL' : ''}
                      </span>
                      <span className="text-slate-400 font-mono">
                        {al.lat.toFixed(3)}, {al.lon.toFixed(3)}
                      </span>
                    </div>
                    <div className="text-xs font-medium text-slate-900 mt-1">{al.text}</div>
                    <div className="text-[11px] text-slate-500 mt-1">{al.area}</div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {authMode === 'unlocked' && !activePeer && !activeGroup && tab === 'peers' && (
            <div className="p-3 space-y-3">
              <div className="bg-white border border-slate-200 rounded-xl p-3 space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] text-slate-500">আমার পিয়ার টোকেন (Username)</span>
                  <span className={`text-xs font-mono font-bold ${accentTextCls}`}>@{myUserId}</span>
                </div>
                <div className="text-[11px] text-slate-500">Fingerprint: <span className="font-mono text-slate-800">{myFingerprint}</span></div>
                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={handleCopyToken}
                    className={`py-1.5 text-[11px] font-medium rounded-lg flex items-center justify-center gap-1 ${primaryBtnCls}`}
                  >
                    <Copy className="w-3 h-3" />
                    <span>{copiedToken ? 'Token Copied' : 'Copy @Token'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={handleCopyCard}
                    className="py-1.5 text-[11px] font-medium rounded-lg border border-slate-200 text-slate-700 hover:bg-slate-50 flex items-center justify-center gap-1"
                  >
                    <Copy className="w-3 h-3" />
                    <span>{copiedCard ? 'Card Copied' : 'Contact Card'}</span>
                  </button>
                </div>
              </div>

              <input
                type="text"
                value={peerSearch}
                onChange={(e) => setPeerSearch(e.target.value)}
                placeholder="@username দিয়ে পিয়ার খুঁজুন..."
                className="w-full text-xs bg-white border border-slate-200 rounded-lg px-2.5 py-1.5"
              />

              <div className="flex gap-1.5">
                <input
                  type="text"
                  value={newPeerInput}
                  onChange={(e) => setNewPeerInput(e.target.value)}
                  placeholder="knowUser(@username) যেমন: @tarek"
                  className="flex-1 text-xs bg-white border border-slate-200 rounded-lg px-2.5 py-2"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!newPeerInput.trim()) return;
                    onAddPeer(newPeerInput.trim());
                    setNewPeerInput('');
                  }}
                  className="px-3 py-2 bg-slate-900 text-white text-xs font-medium rounded-lg"
                >
                  Add
                </button>
              </div>

              <div className="space-y-2">
                {filteredPeers.map((p) => (
                  <div
                    key={p.id}
                    className="bg-white border border-slate-200 rounded-xl p-2.5 flex items-center justify-between gap-2"
                  >
                    <div className="min-w-0">
                      <div className="text-xs font-semibold text-slate-900 truncate">
                        {p.name} <span className={`font-mono ${accentTextCls}`}>@{p.id}</span>
                      </div>
                      <div className="text-[10px] font-mono text-slate-500 truncate">
                        {p.onlineNearby && p.autoDiscovered ? 'Auto-connected · ' : ''}{p.fingerprint}
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => onRevokeKey(p.id)}
                      className="px-2 py-1 text-[10px] font-medium border border-red-200 text-red-700 rounded hover:bg-red-50 shrink-0"
                    >
                      {p.keyRevoked ? 'Revoked' : 'Revoke Key'}
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}

          {authMode === 'unlocked' && !activePeer && !activeGroup && tab === 'tools' && (
            <div className="p-3 space-y-3">
              <div className="bg-white border border-slate-200 rounded-xl p-3 space-y-2">
                <div className="text-xs font-semibold text-slate-900">
                  Lost Phone Finder &amp; Anti-Stalking
                </div>
                <input
                  type="text"
                  value={lostSecret}
                  onChange={(e) => setLostSecret(e.target.value)}
                  className="w-full text-xs border border-slate-200 rounded-lg px-2.5 py-1.5 font-mono"
                />
                <div className="grid grid-cols-2 gap-1.5">
                  <button
                    type="button"
                    onClick={() => setLostStatus('Armed (15m rotating beacon)')}
                    className={`py-1.5 text-xs font-medium rounded-lg ${primaryBtnCls}`}
                  >
                    Arm Beacon
                  </button>
                  <button
                    type="button"
                    onClick={() => setLostStatus('Sighting: karim relay · 1m ago')}
                    className="py-1.5 bg-slate-800 text-white text-xs font-medium rounded-lg flex items-center justify-center gap-1"
                  >
                    <Search className="w-3 h-3" /> Search
                  </button>
                  <button
                    type="button"
                    onClick={() => setLostStatus('Sent signed CMD_RING')}
                    className="py-1.5 border border-slate-200 text-slate-700 text-xs font-medium rounded-lg flex items-center justify-center gap-1"
                  >
                    <BellRing className="w-3 h-3" /> CMD_RING
                  </button>
                  <button
                    type="button"
                    onClick={() => setLostStatus('Sent signed CMD_LOCK')}
                    className="py-1.5 border border-slate-200 text-slate-700 text-xs font-medium rounded-lg flex items-center justify-center gap-1"
                  >
                    <Lock className="w-3 h-3" /> CMD_LOCK
                  </button>
                </div>
                <div className="text-[11px] font-mono text-slate-600">{lostStatus}</div>
              </div>

              <div className="bg-white border border-slate-200 rounded-xl p-3 space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-900">VoiceKit &amp; Mini-Apps</span>
                  <button
                    type="button"
                    onClick={() => setVoiceTestResult('AudioTrack OK · Mic 16kHz PCM · Loss 0%')}
                    className="px-2.5 py-1 bg-slate-100 hover:bg-slate-200 text-slate-800 text-[11px] font-medium rounded"
                  >
                    VoiceKit.selfTest()
                  </button>
                </div>
                {voiceTestResult && (
                  <div className={`text-[11px] font-mono ${accentTextCls}`}>{voiceTestResult}</div>
                )}
                <div className="text-[11px] text-slate-600">
                  MiniApps: {options.miniApps ? 'Host Active' : 'Disabled'} · Signed Only:{' '}
                  {options.signedMiniApps ? 'Yes' : 'No'}
                </div>
              </div>

              <div className="bg-slate-900 text-slate-200 rounded-xl p-3 font-mono text-[10px] leading-relaxed whitespace-pre-wrap">
                {diagnosticsText}
              </div>
            </div>
          )}
        </div>

        {/* Bottom 5-Tab Navigation Bar */}
        {authMode === 'unlocked' && !activePeer && !activeGroup && (
          <div className="bg-white border-t border-slate-200 grid grid-cols-5 h-14 shrink-0">
            {(
              [
                { id: 'chats', label: 'Chats', icon: MessageSquare },
                { id: 'groups', label: 'Groups', icon: Users },
                { id: 'alerts', label: 'Alerts', icon: AlertTriangle },
                { id: 'peers', label: 'Peers', icon: Share2 },
                { id: 'tools', label: 'Tools', icon: Wrench },
              ] as const
            ).map((item) => {
              const Icon = item.icon;
              const active = tab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setTab(item.id)}
                  className={`flex flex-col items-center justify-center gap-0.5 text-[10px] font-medium transition-colors ${
                    active ? accentTextCls : 'text-slate-500 hover:text-slate-800'
                  }`}
                >
                  <Icon className="w-4 h-4" />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
