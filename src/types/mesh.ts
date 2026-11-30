export type UiTheme = 'teal' | 'deep_blue';

export interface MeshOptionsState {
  dtn: boolean;
  adaptive: boolean;
  bulk: boolean;
  spill: boolean;
  spillBudgetBytesPerSec: number;
  wifiChannel: boolean;
  wifiDirectChannel: boolean;
  maskTraffic: boolean;
  enhanceReceivedPhotos: boolean;
  lostPhone: boolean;
  miniApps: boolean;
  signedMiniApps: boolean;
  direct: boolean;
  backgroundService: boolean;
  uiTheme: UiTheme;
}

export const DEFAULT_MESH_OPTIONS: MeshOptionsState = {
  dtn: true,
  adaptive: true,
  bulk: true,
  spill: true,
  spillBudgetBytesPerSec: 40000,
  wifiChannel: true,
  wifiDirectChannel: true,
  maskTraffic: false,
  enhanceReceivedPhotos: true,
  lostPhone: true,
  miniApps: true,
  signedMiniApps: false,
  direct: false,
  backgroundService: true,
  uiTheme: 'teal',
};

export interface SimPeer {
  id: string;
  name: string;
  onlineNearby: boolean;
  linkQuality: number;
  batteryPercent: number;
  hops: number;
  transport: 'BLE/Nearby' | 'Wi-Fi UDP :47474' | 'Wi-Fi Direct :47475' | 'DTN Store';
  fingerprint: string;
  keyChanged: boolean;
  keyRevoked: boolean;
  autoDiscovered?: boolean;
  x: number;
  y: number;
}

export interface SimMessage {
  id: string;
  peerId: string;
  outgoing: boolean;
  type: 'TEXT' | 'SOS' | 'PHOTO' | 'LARGE';
  text: string;
  timestamp: number;
  highPriority?: boolean;
  status: 'pending' | 'sent' | 'seen';
  hopsUsed: number;
  sizeLabel?: string;
}

export interface SimGroup {
  id: string;
  name: string;
  isChannel: boolean;
  members: string[];
  messages: {
    opId: string;
    author: string;
    text: string;
    timestamp: number;
    reactions: Record<string, number>;
  }[];
}

export interface SimAlert {
  id: string;
  type: 'SOS' | 'WARNING' | 'PIN' | 'INFO';
  text: string;
  area: string;
  lat: number;
  lon: number;
  official: boolean;
  timestamp: number;
}

export interface PacketPulse {
  id: string;
  path: string[];
  label: string;
  color: string;
  createdAt: number;
}
