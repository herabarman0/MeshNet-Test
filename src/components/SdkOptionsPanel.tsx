import React, { useState } from 'react';
import { Copy, Check } from 'lucide-react';
import { MeshOptionsState } from '../types/mesh';

interface SdkOptionsPanelProps {
  options: MeshOptionsState;
  onChange: (next: MeshOptionsState) => void;
}

const OPTION_METADATA: {
  key: keyof Omit<MeshOptionsState, 'spillBudgetBytesPerSec' | 'uiTheme'>;
  title: string;
  desc: string;
}[] = [
  {
    key: 'dtn',
    title: 'opt.dtn (Data Mule / Store & Forward)',
    desc: 'পাশ দিয়ে যাওয়ার সময় অন্যের বার্তা বহন করে সংযোগবিহীন জায়গাতেও পৌঁছে দেয়।',
  },
  {
    key: 'adaptive',
    title: 'opt.adaptive (Smart Routing & Leaf Mode)',
    desc: 'লিংকের মান, ব্যাটারি ও চলাচল দেখে রুট বাছে; কম ব্যাটারির ফোনকে লিফ মোডে রাখে।',
  },
  {
    key: 'bulk',
    title: 'opt.bulk (Fast Bulk Channel)',
    desc: 'সরাসরি প্রতিবেশীকে ১৬ KB+ ডেটা দ্রুত পথে (Nearby File / Wi-Fi Direct) পাঠায়।',
  },
  {
    key: 'spill',
    title: 'opt.spill (Congestion Overflow)',
    desc: 'ভিড়ে সাধারণ রেডিও ভরে গেলে বাড়তি ডেটা দ্রুত পথে সরিয়ে নেয়।',
  },
  {
    key: 'wifiChannel',
    title: 'opt.wifiChannel (UDP :47474)',
    desc: 'একই Wi-Fi বা হটস্পটে দ্বিতীয় UDP রেডিও চ্যানেল চালু রাখে (জ্যাম-প্রতিরোধ)।',
  },
  {
    key: 'wifiDirectChannel',
    title: 'opt.wifiDirectChannel (Port :47475)',
    desc: 'Wi-Fi Direct গ্রুপকে অতিরিক্ত ব্যাকআপ চ্যানেল হিসেবে ব্যবহার করে।',
  },
  {
    key: 'enhanceReceivedPhotos',
    title: 'opt.enhanceReceivedPhotos',
    desc: 'রিসিভ করা সংকুচিত ছবি স্বয়ংক্রিয়ভাবে বড় ও ধারালো করে দেখায়।',
  },
  {
    key: 'maskTraffic',
    title: 'opt.maskTraffic (Padding)',
    desc: 'মেসেজের প্রকৃত দৈর্ঘ্য লুকাতে ট্র্যাফিক প্যাডিং যোগ করে।',
  },
  {
    key: 'lostPhone',
    title: 'opt.lostPhone (Lost Phone Finder)',
    desc: '১৫ মিনিটের ঘোরানো বিকন ও অ্যান্টি-স্টকিং সুরক্ষাসহ হারানো ফোন খোঁজার সুবিধা।',
  },
  {
    key: 'miniApps',
    title: 'opt.miniApps',
    desc: 'গেম, কুইজ বা অফলাইন মার্কেট ধরনের মিনি-অ্যাপ হোস্ট করে।',
  },
  {
    key: 'signedMiniApps',
    title: 'opt.signedMiniApps',
    desc: 'ডিজিটাল সই ছাড়া আনভেরিফায়েড মিনি-অ্যাপ বাতিল করে।',
  },
  {
    key: 'direct',
    title: 'opt.direct (Online STUN/UDP)',
    desc: 'ইন্টারনেট থাকলে সরাসরি UDP (STUN + hole punching) পথ যুক্ত করে।',
  },
  {
    key: 'backgroundService',
    title: 'MeshService Foreground Relay',
    desc: 'অ্যাপ বন্ধ থাকলেও ব্যাকগ্রাউন্ডে কাছের ফোনের মেসেজ রিলে চালু রাখে।',
  },
];

export const SdkOptionsPanel: React.FC<SdkOptionsPanelProps> = ({ options, onChange }) => {
  const [copied, setCopied] = useState(false);

  const javaSnippet = `MeshNet.Options opt = new MeshNet.Options();
opt.dtn = ${options.dtn};
opt.adaptive = ${options.adaptive};
opt.bulk = ${options.bulk};
opt.spill = ${options.spill};
opt.spillBudgetBytesPerSec = ${options.spillBudgetBytesPerSec};
opt.wifiChannel = ${options.wifiChannel};
opt.wifiChannelPort = 47474;
opt.wifiDirectChannel = ${options.wifiDirectChannel};
opt.wifiDirectPort = 47475;
opt.maskTraffic = ${options.maskTraffic};
opt.enhanceReceivedPhotos = ${options.enhanceReceivedPhotos};
opt.lostPhone = ${options.lostPhone};
opt.miniApps = ${options.miniApps};
opt.signedMiniApps = ${options.signedMiniApps};
opt.direct = ${options.direct};

// UI Theme Preference ("deep_green" or "deep_blue")
configStore.setUiTheme("${options.uiTheme}");

MeshNet mesh = MeshNet.start(this, me, listener, null, null, opt);`;

  const handleCopy = () => {
    navigator.clipboard.writeText(javaSnippet);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <div className="lg:col-span-7 bg-white border border-slate-200 rounded-xl divide-y divide-slate-200">
        <div className="p-4 flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-900">
              MeshNet.Options Live Configuration
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Toggle features to sync with the interactive simulator and Java code generator.
            </p>
          </div>
          <div className="flex items-center gap-2 text-xs">
            <label className="text-slate-600">Spill Budget (B/s):</label>
            <input
              type="number"
              value={options.spillBudgetBytesPerSec}
              onChange={(e) =>
                onChange({ ...options, spillBudgetBytesPerSec: Number(e.target.value) || 40000 })
              }
              className="w-24 px-2 py-1 border border-slate-200 rounded font-mono text-xs tabular-nums"
            />
          </div>
        </div>

        <div className="px-4 py-3 flex flex-wrap items-center justify-between gap-4 bg-slate-50/60">
          <div>
            <div className="text-sm font-medium text-slate-900">
              UI Theme Option (চোখের আরামদায়ক কালার থিম)
            </div>
            <div className="text-xs text-slate-500 mt-0.5">
              Choose between Deep Green (#14532D) or soothing low-glare Deep Blue (#1E3A5F) across Android &amp; Studio.
            </div>
          </div>
          <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-lg">
            <button
              type="button"
              onClick={() => onChange({ ...options, uiTheme: 'deep_green' })}
              className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                options.uiTheme === 'deep_green'
                  ? 'bg-[#14532D] text-white'
                  : 'text-slate-700 hover:text-slate-900'
              }`}
            >
              Deep Green
            </button>
            <button
              type="button"
              onClick={() => onChange({ ...options, uiTheme: 'deep_blue' })}
              className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                options.uiTheme === 'deep_blue'
                  ? 'bg-[#1E3A5F] text-white'
                  : 'text-slate-700 hover:text-slate-900'
              }`}
            >
              Deep Blue
            </button>
          </div>
        </div>

        {OPTION_METADATA.map((item) => {
          const checked = options[item.key];
          return (
            <label
              key={item.key}
              className="px-4 py-3 flex items-center justify-between gap-4 hover:bg-slate-50 cursor-pointer"
            >
              <div className="min-w-0">
                <div className="text-sm font-medium text-slate-900 font-mono">{item.title}</div>
                <div className="text-xs text-slate-500 mt-0.5">{item.desc}</div>
              </div>
              <input
                type="checkbox"
                checked={checked}
                onChange={(e) => onChange({ ...options, [item.key]: e.target.checked })}
                className={`w-4 h-4 shrink-0 ${
                  options.uiTheme === 'deep_blue' ? 'accent-[#1E3A5F]' : 'accent-[#14532D]'
                }`}
              />
            </label>
          );
        })}
      </div>

      <div className="lg:col-span-5 bg-slate-950 text-slate-100 rounded-xl overflow-hidden border border-slate-800">
        <div className="px-4 py-3 bg-slate-900 border-b border-slate-800 flex items-center justify-between">
          <span className="text-xs font-mono text-slate-200">Generated Java Config</span>
          <button
            type="button"
            onClick={handleCopy}
            className="px-3 py-1.5 text-xs font-medium bg-slate-800 hover:bg-slate-700 rounded-lg border border-slate-700 flex items-center gap-1.5"
          >
            {copied ? <Check className="w-3.5 h-3.5 text-green-400" /> : <Copy className="w-3.5 h-3.5" />}
            <span>{copied ? 'Copied' : 'Copy'}</span>
          </button>
        </div>
        <pre className="p-4 text-xs font-mono leading-relaxed text-green-200 overflow-x-auto">
          <code>{javaSnippet}</code>
        </pre>
      </div>
    </div>
  );
};
