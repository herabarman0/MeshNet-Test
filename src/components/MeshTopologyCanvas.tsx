import React, { useState } from 'react';
import { ShieldCheck, BatteryLow, WifiOff, RefreshCw } from 'lucide-react';
import { MeshOptionsState, PacketPulse, SimPeer } from '../types/mesh';

interface HoveredLinkInfo {
  peerId: string;
  fromLabel: string;
  toLabel: string;
  hops: number;
  linkQuality: number;
  transport: string;
  online: boolean;
  midX: number;
  midY: number;
}

interface MeshTopologyCanvasProps {
  myUserId: string;
  peers: SimPeer[];
  options: MeshOptionsState;
  bleJammed: boolean;
  onToggleBleJam: () => void;
  onTogglePeerReachability: (peerId: string) => void;
  onTriggerBatteryDrop: (peerId: string) => void;
  activePulses: PacketPulse[];
  sentCount: number;
  receivedCount: number;
  deliveredCount: number;
  pendingCount: number;
}

export const MeshTopologyCanvas: React.FC<MeshTopologyCanvasProps> = ({
  myUserId,
  peers,
  options,
  bleJammed,
  onToggleBleJam,
  onTogglePeerReachability,
  onTriggerBatteryDrop,
  activePulses,
  sentCount,
  receivedCount,
  deliveredCount,
  pendingCount,
}) => {
  const [hoveredLink, setHoveredLink] = useState<HoveredLinkInfo | null>(null);
  const meNode = { id: myUserId, x: 50, y: 50 };
  const isDeepBlue = options.uiTheme === 'deep_blue';

  const getNodeCoords = (id: string) => {
    if (id === myUserId) return { x: meNode.x, y: meNode.y };
    const found = peers.find((p) => p.id === id);
    return found ? { x: found.x, y: found.y } : { x: 50, y: 50 };
  };

  const activeTransportLabel = bleJammed
    ? options.wifiChannel
      ? 'Wi-Fi UDP :47474 (Anti-Jam Fallback)'
      : options.wifiDirectChannel
        ? 'Wi-Fi Direct :47475'
        : 'DTN Carry-Forward Only'
    : 'BLE + Nearby + Wi-Fi Direct';

  const primaryAccentHex = isDeepBlue ? '#3B82F6' : '#14B8A6';
  const nodeFillHex = isDeepBlue ? '#1E3A5F' : '#0F766E';
  const meStrokeHex = isDeepBlue ? '#93C5FD' : '#5EEAD4';

  return (
    <div className="bg-white border border-slate-200 rounded-xl flex flex-col h-full overflow-hidden">
      <div className="px-5 py-4 border-b border-slate-200 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-slate-900">
            Live Multi-Hop Mesh Topology
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Active Radio: {activeTransportLabel} · Hover any link for hop count &amp; quality · Click peer to toggle range
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onToggleBleJam}
            className={`px-3 py-1.5 text-xs font-medium rounded-lg border transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5 ${
              bleJammed
                ? 'bg-amber-50 border-amber-300 text-amber-800 hover:bg-amber-100'
                : 'bg-slate-50 border-slate-200 text-slate-700 hover:bg-slate-100'
            }`}
          >
            {bleJammed ? <RefreshCw className="w-3.5 h-3.5" /> : <WifiOff className="w-3.5 h-3.5" />}
            {bleJammed ? 'Restore BLE Radio' : 'Simulate BLE Jam'}
          </button>
        </div>
      </div>

      {/* Topology Canvas */}
      <div
        className={`relative flex-1 min-h-[320px] p-4 select-none ${
          isDeepBlue ? 'bg-[#0B1726]' : 'bg-slate-950'
        }`}
      >
        <div className="relative w-full h-full max-h-[380px]">
          <svg viewBox="0 0 100 100" className="w-full h-full max-h-[380px]">
            <defs>
              <pattern id="meshGrid" width="10" height="10" patternUnits="userSpaceOnUse">
                <path
                  d="M 10 0 L 0 0 0 10"
                  fill="none"
                  stroke="rgba(148,163,184,0.08)"
                  strokeWidth="0.3"
                />
              </pattern>
            </defs>
            <rect width="100" height="100" fill="url(#meshGrid)" />

            {/* Radio range rings around Me */}
            <circle
              cx={meNode.x}
              cy={meNode.y}
              r="24"
              fill="none"
              stroke={
                bleJammed
                  ? 'rgba(217,119,6,0.25)'
                  : isDeepBlue
                    ? 'rgba(59,130,246,0.24)'
                    : 'rgba(20,184,166,0.24)'
              }
              strokeDasharray="1.5 1.5"
              strokeWidth="0.4"
            />
            <circle
              cx={meNode.x}
              cy={meNode.y}
              r="43"
              fill="none"
              stroke="rgba(148,163,184,0.14)"
              strokeDasharray="1.5 1.5"
              strokeWidth="0.35"
            />

            {/* Links from Me to 1-hop peers, and multi-hop links */}
            {peers.map((peer) => {
              if (!peer.onlineNearby && !options.dtn) return null;
              const isDirect = peer.hops === 1 && peer.onlineNearby;
              const relayPeer = peers.find((p) => p.hops === 1 && p.onlineNearby && p.id !== peer.id);
              const from = isDirect ? meNode : relayPeer ? { x: relayPeer.x, y: relayPeer.y } : meNode;
              const fromLabel = isDirect ? `@${myUserId}` : relayPeer ? `@${relayPeer.id}` : `@${myUserId}`;

              const isHovered = hoveredLink?.peerId === peer.id;

              const strokeColor = !peer.onlineNearby
                ? '#64748B'
                : bleJammed && !options.wifiChannel && !options.wifiDirectChannel
                  ? '#D97706'
                  : peer.batteryPercent < 20 && options.adaptive
                    ? '#D97706'
                    : primaryAccentHex;

              const midX = (from.x + peer.x) / 2;
              const midY = (from.y + peer.y) / 2;

              const resolvedTransport = !peer.onlineNearby
                ? options.dtn
                  ? 'DTN Store & Forward'
                  : 'Offline'
                : bleJammed
                  ? options.wifiChannel
                    ? 'Wi-Fi UDP :47474'
                    : options.wifiDirectChannel
                      ? 'Wi-Fi Direct :47475'
                      : 'Degraded Radio'
                  : peer.transport;

              return (
                <g key={`link-${peer.id}`}>
                  <line
                    x1={from.x}
                    y1={from.y}
                    x2={peer.x}
                    y2={peer.y}
                    stroke={strokeColor}
                    strokeWidth={isHovered ? 1.3 : isDirect ? 0.65 : 0.45}
                    strokeDasharray={!peer.onlineNearby || !isDirect ? '1.8 1.4' : undefined}
                    opacity={isHovered ? 1 : peer.onlineNearby ? 0.85 : 0.4}
                    style={{ transition: 'stroke-width 150ms ease-out, opacity 150ms ease-out' }}
                  />
                  {/* Generous invisible hit-target line for effortless hover tooltips */}
                  <line
                    x1={from.x}
                    y1={from.y}
                    x2={peer.x}
                    y2={peer.y}
                    stroke="transparent"
                    strokeWidth="4.8"
                    className="cursor-pointer"
                    onMouseEnter={() =>
                      setHoveredLink({
                        peerId: peer.id,
                        fromLabel,
                        toLabel: `@${peer.id}`,
                        hops: peer.hops,
                        linkQuality: peer.linkQuality,
                        transport: resolvedTransport,
                        online: peer.onlineNearby,
                        midX,
                        midY,
                      })
                    }
                    onMouseLeave={() =>
                      setHoveredLink((curr) => (curr?.peerId === peer.id ? null : curr))
                    }
                  />
                </g>
              );
            })}

            {/* Animated packet travel along multi-hop paths */}
            {activePulses.map((pulse) => {
              if (pulse.path.length < 2) return null;
              const points = pulse.path.map((id) => getNodeCoords(id));
              const start = points[0];
              const end = points[points.length - 1];
              return (
                <g key={pulse.id} className="pointer-events-none">
                  <line
                    x1={start.x}
                    y1={start.y}
                    x2={end.x}
                    y2={end.y}
                    stroke={pulse.color}
                    strokeWidth="1.1"
                    opacity="0.7"
                  />
                  <circle cx={end.x} cy={end.y} r="4.5" fill="none" stroke={pulse.color} strokeWidth="0.7">
                    <animate attributeName="r" from="2" to="7" dur="0.9s" repeatCount="indefinite" />
                    <animate attributeName="opacity" from="0.9" to="0" dur="0.9s" repeatCount="indefinite" />
                  </circle>
                </g>
              );
            })}

            {/* Peer Nodes */}
            {peers.map((peer) => {
              const isLeaf = peer.batteryPercent < 20 && options.adaptive;
              const fill = !peer.onlineNearby
                ? '#334155'
                : peer.keyRevoked
                  ? '#DC2626'
                  : isLeaf
                    ? '#B45309'
                    : nodeFillHex;
              return (
                <g
                  key={peer.id}
                  onClick={() => onTogglePeerReachability(peer.id)}
                  className="cursor-pointer"
                >
                  <circle
                    cx={peer.x}
                    cy={peer.y}
                    r="4.2"
                    fill={fill}
                    stroke="#E2E8F0"
                    strokeWidth="0.5"
                  />
                  <text
                    x={peer.x}
                    y={peer.y + 0.9}
                    textAnchor="middle"
                    fill="#FFFFFF"
                    fontSize="2.7"
                    fontWeight="600"
                  >
                    {peer.name.slice(0, 2).toUpperCase()}
                  </text>
                  <text
                    x={peer.x}
                    y={peer.y + 7.5}
                    textAnchor="middle"
                    fill="#E2E8F0"
                    fontSize="2.8"
                    fontWeight="600"
                  >
                    @{peer.id}
                  </text>
                  <text
                    x={peer.x}
                    y={peer.y + 10.7}
                    textAnchor="middle"
                    fill="#94A3B8"
                    fontSize="2.2"
                    fontFamily="JetBrains Mono, monospace"
                  >
                    {isLeaf ? `Leaf ${peer.batteryPercent}%` : `${peer.batteryPercent}% bat`}
                  </text>
                </g>
              );
            })}

            {/* Center Me Node */}
            <g>
              <circle cx={meNode.x} cy={meNode.y} r="5.2" fill={nodeFillHex} stroke={meStrokeHex} strokeWidth="0.9" />
              <text
                x={meNode.x}
                y={meNode.y + 1}
                textAnchor="middle"
                fill="#FFFFFF"
                fontSize="2.9"
                fontWeight="700"
              >
                ME
              </text>
              <text
                x={meNode.x}
                y={meNode.y + 8.6}
                textAnchor="middle"
                fill={meStrokeHex}
                fontSize="2.8"
                fontWeight="600"
              >
                @{myUserId}
              </text>
            </g>
          </svg>

          {/* Animated Connection Line Hover Tooltip */}
          <div
            className={`pointer-events-none absolute z-20 -translate-x-1/2 -translate-y-full pb-2 transition-all duration-150 ease-out ${
              hoveredLink
                ? 'opacity-100 scale-100 translate-y-[-100%]'
                : 'opacity-0 scale-95 translate-y-[-90%]'
            }`}
            style={{
              left: `${hoveredLink?.midX ?? 50}%`,
              top: `${hoveredLink?.midY ?? 50}%`,
            }}
          >
            {hoveredLink && (
              <div className="bg-slate-900/95 backdrop-blur-sm border border-slate-700 text-slate-100 rounded-lg px-3 py-2 shadow-xl min-w-[172px]">
                <div className="flex items-center justify-between gap-3 text-[11px] font-semibold">
                  <span className="font-mono text-slate-200">
                    {hoveredLink.fromLabel} ↔ {hoveredLink.toLabel}
                  </span>
                  <span
                    className={`font-mono tabular-nums ${
                      hoveredLink.online ? 'text-sky-300' : 'text-amber-300'
                    }`}
                  >
                    {hoveredLink.hops} {hoveredLink.hops === 1 ? 'hop' : 'hops'}
                  </span>
                </div>
                <div className="mt-1.5 flex items-center justify-between gap-2 text-[11px] text-slate-300 font-mono tabular-nums">
                  <span>Link Quality</span>
                  <span className="font-semibold text-white">
                    {hoveredLink.online ? `${hoveredLink.linkQuality}%` : 'DTN Queue'}
                  </span>
                </div>
                <div className="mt-1 h-1 w-full bg-slate-800 rounded-full overflow-hidden">
                  <div
                    className={`h-full transition-all duration-150 ${
                      hoveredLink.linkQuality >= 75
                        ? isDeepBlue
                          ? 'bg-blue-400'
                          : 'bg-teal-400'
                        : hoveredLink.linkQuality > 0
                          ? 'bg-amber-400'
                          : 'bg-slate-500'
                    }`}
                    style={{ width: `${hoveredLink.online ? hoveredLink.linkQuality : 20}%` }}
                  />
                </div>
                <div className="mt-1.5 text-[10px] text-slate-400 font-mono">
                  {hoveredLink.transport}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Bottom-left subtle legend */}
        <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-400 font-mono">
          <span>E2E: Double Ratchet + ML-KEM-768 + X25519</span>
          <span>Zone: w4z9g · Adaptive: {options.adaptive ? 'ON' : 'OFF'} · DTN: {options.dtn ? 'ON' : 'OFF'}</span>
        </div>
      </div>

      {/* Peer quick controls + Live MeshClient Counters */}
      <div className="p-4 border-t border-slate-200 bg-slate-50 space-y-3">
        <div className="grid grid-cols-4 gap-3 text-center">
          <div className="bg-white border border-slate-200 rounded-lg py-2 px-2">
            <div className="text-[11px] text-slate-500">Peers Nearby</div>
            <div className="text-base font-semibold text-slate-900 tabular-nums font-mono">
              {peers.filter((p) => p.onlineNearby).length}
            </div>
          </div>
          <div className="bg-white border border-slate-200 rounded-lg py-2 px-2">
            <div className="text-[11px] text-slate-500">Sent</div>
            <div className="text-base font-semibold text-slate-900 tabular-nums font-mono">
              {sentCount}
            </div>
          </div>
          <div className="bg-white border border-slate-200 rounded-lg py-2 px-2">
            <div className="text-[11px] text-slate-500">Delivered</div>
            <div
              className={`text-base font-semibold tabular-nums font-mono ${
                isDeepBlue ? 'text-[#1E3A5F]' : 'text-[#0F766E]'
              }`}
            >
              {deliveredCount}
            </div>
          </div>
          <div className="bg-white border border-slate-200 rounded-lg py-2 px-2">
            <div className="text-[11px] text-slate-500">DTN Pending</div>
            <div className="text-base font-semibold text-amber-700 tabular-nums font-mono">
              {pendingCount}
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 pt-1">
          <span className="text-xs text-slate-600 font-medium">Simulate Node States:</span>
          {peers.map((p) => (
            <button
              key={p.id}
              type="button"
              onClick={() => onTriggerBatteryDrop(p.id)}
              className="px-2.5 py-1 text-xs rounded-md border border-slate-200 bg-white hover:bg-slate-100 text-slate-700 flex items-center gap-1 whitespace-nowrap shrink-0"
              title="Toggle low-battery Leaf Mode (<20%)"
            >
              <BatteryLow className="w-3 h-3 text-amber-600" />
              {p.id}: {p.batteryPercent}%
            </button>
          ))}
          <span className="text-[11px] text-slate-500 ml-auto flex items-center gap-1">
            <ShieldCheck className={`w-3.5 h-3.5 ${isDeepBlue ? 'text-[#1E3A5F]' : 'text-[#0F766E]'}`} />
            Flood protection active
          </span>
        </div>
      </div>
    </div>
  );
};
