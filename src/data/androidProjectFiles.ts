import JSZip from 'jszip';

export interface AndroidFileEntry {
  path: string;
  name: string;
  folder: string;
  language: 'java' | 'xml' | 'gradle' | 'properties' | 'md' | 'pro' | 'yml';
  content: string;
}

const rawModules = import.meta.glob(
  ['/android-app/**/*', '!/android-app/**/*.jar', '!/android-app/**/*.png', '!/android-app/**/build/**'],
  {
    query: '?raw',
    import: 'default',
    eager: true,
  }
) as Record<string, string>;

const rawWorkflowModules = import.meta.glob('/android-app/.github/**/*', {
  query: '?raw',
  import: 'default',
  eager: true,
}) as Record<string, string>;

const binaryAssetModules = import.meta.glob(
  ['/android-app/**/*.jar', '/android-app/**/*.png'],
  {
    query: '?url',
    import: 'default',
    eager: true,
  }
) as Record<string, string>;

function detectLanguage(path: string): AndroidFileEntry['language'] {
  if (path.endsWith('.java')) return 'java';
  if (path.endsWith('.xml')) return 'xml';
  if (path.endsWith('.gradle')) return 'gradle';
  if (path.endsWith('.properties')) return 'properties';
  if (path.endsWith('.pro')) return 'pro';
  if (path.endsWith('.yml') || path.endsWith('.yaml')) return 'yml';
  return 'md';
}

export const androidProjectFiles: AndroidFileEntry[] = Object.entries({
  ...rawModules,
  ...rawWorkflowModules,
})
  .map(([fullPath, content]) => {
    const cleanPath = fullPath.replace(/^\/android-app\//, '');
    const parts = cleanPath.split('/');
    const name = parts[parts.length - 1];
    const folder = parts.length > 1 ? parts.slice(0, -1).join('/') : 'root';
    return {
      path: cleanPath,
      name,
      folder,
      language: detectLanguage(cleanPath),
      content,
    };
  })
  .sort((a, b) => a.path.localeCompare(b.path));

export async function downloadAndroidProjectZip(): Promise<void> {
  const zip = new JSZip();
  const root = zip.folder('MeshNet-Android');
  if (!root) return;

  for (const file of androidProjectFiles) {
    const isExecutable = file.path === 'gradlew';
    root.file(file.path, file.content, isExecutable ? { unixPermissions: '755' } : undefined);
  }

  for (const [fullPath, assetUrl] of Object.entries(binaryAssetModules)) {
    const cleanPath = fullPath.replace(/^\/android-app\//, '');
    const res = await fetch(assetUrl);
    if (res.ok) {
      const buf = await res.arrayBuffer();
      root.file(cleanPath, buf);
    }
  }

  const blob = await zip.generateAsync({ type: 'blob', platform: 'UNIX' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'MeshNet-Android-v1.0.2.zip';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}
