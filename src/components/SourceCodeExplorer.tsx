import React, { useMemo, useState } from 'react';
import { Copy, Check, FileCode, Search, Folder } from 'lucide-react';
import { androidProjectFiles } from '../data/androidProjectFiles';

export const SourceCodeExplorer: React.FC = () => {
  const [selectedPath, setSelectedPath] = useState<string>(
    androidProjectFiles.find((f) => f.path.endsWith('MeshEngineManager.java'))?.path ||
      androidProjectFiles[0]?.path ||
      ''
  );
  const [searchQuery, setSearchQuery] = useState('');
  const [copied, setCopied] = useState(false);

  const filteredFiles = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return androidProjectFiles;
    return androidProjectFiles.filter(
      (f) => f.path.toLowerCase().includes(q) || f.content.toLowerCase().includes(q)
    );
  }, [searchQuery]);

  const activeFile = useMemo(
    () => androidProjectFiles.find((f) => f.path === selectedPath) || filteredFiles[0],
    [selectedPath, filteredFiles]
  );

  const handleCopy = () => {
    if (!activeFile) return;
    navigator.clipboard.writeText(activeFile.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl overflow-hidden grid grid-cols-1 lg:grid-cols-12 min-h-[640px]">
      {/* File Tree Sidebar */}
      <div className="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-slate-200 flex flex-col bg-slate-50">
        <div className="p-3 border-b border-slate-200">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search Java, XML, Gradle files..."
              className="w-full pl-9 pr-3 py-2 text-xs bg-white border border-slate-200 rounded-lg focus:outline-none focus:border-[#14532D]"
            />
          </div>
          <div className="mt-2 text-[11px] text-slate-500 tabular-nums">
            {filteredFiles.length} files in com.herabarman.meshnet
          </div>
        </div>

        <div className="flex-1 overflow-y-auto max-h-[560px] p-2 space-y-0.5">
          {filteredFiles.map((file) => {
            const isSelected = activeFile?.path === file.path;
            return (
              <button
                key={file.path}
                type="button"
                onClick={() => setSelectedPath(file.path)}
                className={`w-full text-left px-2.5 py-2 rounded-lg text-xs flex items-start gap-2 transition-colors ${
                  isSelected
                    ? 'bg-[#14532D] text-white'
                    : 'text-slate-700 hover:bg-slate-200/60'
                }`}
              >
                <FileCode className="w-3.5 h-3.5 mt-0.5 shrink-0 opacity-80" />
                <div className="min-w-0 flex-1">
                  <div className="font-medium truncate">{file.name}</div>
                  <div
                    className={`text-[10px] truncate flex items-center gap-1 ${
                      isSelected ? 'text-green-100' : 'text-slate-400'
                    }`}
                  >
                    <Folder className="w-2.5 h-2.5 shrink-0" />
                    <span className="truncate">{file.folder}</span>
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Code Viewer Pane */}
      <div className="lg:col-span-8 flex flex-col bg-slate-950 text-slate-100">
        {activeFile ? (
          <>
            <div className="px-4 py-3 border-b border-slate-800 flex items-center justify-between gap-4 bg-slate-900">
              <div className="min-w-0">
                <div className="text-xs font-mono text-slate-200 truncate">
                  android-app/{activeFile.path}
                </div>
                <div className="text-[11px] text-slate-400 tabular-nums mt-0.5">
                  {activeFile.content.split('\n').length} lines · {activeFile.language.toUpperCase()}
                </div>
              </div>
              <button
                type="button"
                onClick={handleCopy}
                className="px-3 py-1.5 text-xs font-medium bg-slate-800 hover:bg-slate-700 text-slate-100 rounded-lg border border-slate-700 flex items-center gap-1.5 whitespace-nowrap shrink-0"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-green-400" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copied ? 'Copied' : 'Copy File'}</span>
              </button>
            </div>
            <div className="flex-1 overflow-auto p-4 max-h-[580px]">
              <pre className="text-xs font-mono leading-relaxed text-slate-200 whitespace-pre">
                <code>{activeFile.content}</code>
              </pre>
            </div>
          </>
        ) : (
          <div className="p-8 text-sm text-slate-400">No matching files found.</div>
        )}
      </div>
    </div>
  );
};
