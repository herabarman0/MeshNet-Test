import React from 'react';
import { androidProjectFiles } from '../data/androidProjectFiles';

export const BuildGuidePanel: React.FC = () => {
  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <div className="lg:col-span-7 bg-white border border-slate-200 rounded-xl p-6 space-y-6">
        <div>
          <h2 className="text-xl font-bold text-slate-900">
            01. Android Studio-তে প্রজেক্ট বিল্ড ও চালানোর নিয়ম
          </h2>
          <p className="text-sm text-slate-600 mt-1">
            পুরো জাভা সোর্স কোড, Gradle কনফিগারেশন, Manifest পারমিশন এবং Material 3 লেআউটসহ প্রজেক্টটি সরাসরি বিল্ড করার জন্য প্রস্তুত।
          </p>
        </div>

        <ol className="space-y-4 text-sm text-slate-700 list-decimal list-inside">
          <li>
            <span className="font-semibold text-slate-900">ZIP ডাউনলোড ও আনজিপ করুন:</span>{' '}
            উপরে ডানদিকের <span className="font-medium text-teal-700">Download Project ZIP</span> বাটনে ক্লিক করে <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">MeshNet-Android-v1.0.1.zip</code> নামিয়ে আনজিপ করুন।
          </li>
          <li>
            <span className="font-semibold text-slate-900">Android Studio-তে ওপেন করুন:</span>{' '}
            File → Open থেকে <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">MeshNet-Android</code> ফোল্ডারটি সিলেক্ট করুন।
          </li>
          <li>
            <span className="font-semibold text-slate-900">Gradle SDK ও GitHub Packages কনফিগারেশন:</span>{' '}
            <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">settings.gradle</code> ফাইলে{' '}
            <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">https://maven.pkg.github.com/herabarman0/meshnet-lite</code>{' '}
            এবং <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">app/build.gradle</code> ফাইলে{' '}
            <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">
              implementation &quot;com.herabarman.meshnet:meshnet-coreengine-android:1.0.1&quot;
            </code>{' '}
            যুক্ত করা আছে। লোকাল বিল্ডের জন্য আপনার কম্পিউটারের{' '}
            <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">~/.gradle/gradle.properties</code> ফাইলে{' '}
            <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">gprToken=YOUR_GITHUB_TOKEN</code>{' '}
            এক লাইনে যোগ করুন।
          </li>
          <li>
            <span className="font-semibold text-slate-900">অফলাইন পরীক্ষা:</span>{' '}
            দুইটি বা তার বেশি Android ফোনে (API 26+) অ্যাপটি ইনস্টল করে Wi-Fi ও মোবাইল ডেটা বন্ধ রেখে Bluetooth, Location এবং Nearby Devices অনুমতি দিন—স্বয়ংক্রিয়ভাবে কাছের ফোন যুক্ত হয়ে E2E এনক্রিপ্টেড মেসেজ আদান-প্রদান শুরু হবে।
          </li>
          <li>
            <span className="font-semibold text-slate-900">GitHub Actions দিয়ে অটোমেটিক APK বিল্ড:</span>{' '}
            প্রজেক্টটিতে <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">.github/workflows/android.yml</code> ম্যাট্রিক্স ওয়ার্কফ্লো যুক্ত করা আছে। রিপোজিটরি Secrets-এ <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">GH_PACKAGES_TOKEN</code> যোগ করে (বা একই রিপোতে <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">GITHUB_TOKEN</code> দিয়ে) GitHub-এ push করলেই JDK 17 ও Gradle 8.7 দিয়ে স্বয়ংক্রিয়ভাবে <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">app-debug.apk</code> এবং <code className="font-mono text-xs bg-slate-100 px-1.5 py-0.5 rounded">app-release-unsigned.apk</code> তৈরি হয়ে Actions Artifacts-এ পাওয়া যাবে।
          </li>
        </ol>
      </div>

      <div className="lg:col-span-5 bg-white border border-slate-200 rounded-xl p-6 space-y-4">
        <h3 className="text-base font-semibold text-slate-900">
          02. Implemented SDK v1.0.1 Modules
        </h3>
        <div className="divide-y divide-slate-200 text-xs">
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">Core Engine &amp; Service</span>
            <span className="font-mono text-slate-600">MeshEngineManager.java</span>
          </div>
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">Text / SOS / Photo / Blob / PTT</span>
            <span className="font-mono text-slate-600">ChatActivity.java</span>
          </div>
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">Groups, Channels &amp; Reactions</span>
            <span className="font-mono text-slate-600">GroupChatActivity.java</span>
          </div>
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">Signed Emergency Alerts</span>
            <span className="font-mono text-slate-600">AlertsFragment.java</span>
          </div>
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">Cards, Fingerprints &amp; Revoke</span>
            <span className="font-mono text-slate-600">PeersFragment.java</span>
          </div>
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">Lost Phone, VoiceKit &amp; Diagnostics</span>
            <span className="font-mono text-slate-600">ToolsFragment.java</span>
          </div>
          <div className="py-2.5 flex justify-between gap-4">
            <span className="font-medium text-slate-900">All MeshNet.Options Switches</span>
            <span className="font-mono text-slate-600">SettingsActivity.java</span>
          </div>
        </div>
        <div className="pt-2 text-xs text-slate-500 tabular-nums">
          Total packaged project files: {androidProjectFiles.length}
        </div>
      </div>
    </div>
  );
};
