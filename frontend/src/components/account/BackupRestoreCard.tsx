import { useRef, useState, type ReactNode } from 'react';
import { AlertTriangle, ArchiveRestore, Download, FileJson, Loader2, Upload, X } from 'lucide-react';
import {
  BACKUP_MAX_BYTES, backupApi, countEntries, type BackupCounts, type BackupPreview, type BackupRestoreResult,
} from '../../api/backup';
import { errorMessage } from '../../api/client';
import { useNovels } from '../../auth/NovelContext';
import { invalidateEditorSettings } from '../../lib/editorSettings';
import { FormAlert } from '../auth/Field';
import AccountCard, { primaryBtn, secondaryBtn, type Msg } from './AccountCard';

const fmtSize = (n: number) =>
  n >= 1024 * 1024 ? `${(n / 1024 / 1024).toFixed(1)}MB` : `${Math.max(1, Math.round(n / 1024))}KB`;

function fmtDate(iso: string | null): string {
  if (!iso) return '알 수 없음';
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleString('ko-KR');
}

function CountTable({ title, counts, tone = 'normal' }: { title: string; counts: BackupCounts; tone?: 'normal' | 'muted' }) {
  const rows = countEntries(counts);
  if (rows.length === 0) return null;
  return (
    <div>
      <p className="text-[11px] font-semibold text-slate-600 dark:text-slate-300 mb-1">{title}</p>
      <dl className="grid grid-cols-2 sm:grid-cols-3 gap-x-4 gap-y-0.5 text-[11px]">
        {rows.map(([label, n]) => (
          <div key={label} className="flex justify-between gap-2">
            <dt className={tone === 'muted' ? 'text-slate-400' : 'text-slate-500 dark:text-slate-400'}>{label}</dt>
            <dd className="tabular-nums font-semibold">{n.toLocaleString('ko-KR')}</dd>
          </div>
        ))}
      </dl>
    </div>
  );
}

function NameList({ title, names }: { title: string; names: string[] }) {
  if (names.length === 0) return null;
  const shown = names.slice(0, 20);
  return (
    <p className="text-[11px] text-slate-600 dark:text-slate-300">
      <span className="font-semibold">{title}</span> ({names.length}개): {shown.join(', ')}
      {names.length > shown.length && ` 외 ${names.length - shown.length}개`}
    </p>
  );
}

function Notes({ title, items, icon }: { title: string; items: string[]; icon?: ReactNode }) {
  if (items.length === 0) return null;
  return (
    <div>
      <p className="text-[11px] font-semibold text-slate-600 dark:text-slate-300 mb-0.5 flex items-center gap-1">{icon}{title}</p>
      <ul className="list-disc pl-4 text-[11px] text-slate-500 dark:text-slate-400 space-y-0.5 max-h-40 overflow-y-auto">
        {items.map((w, i) => <li key={i}>{w}</li>)}
      </ul>
    </div>
  );
}

/** 백업 및 복원: 전체 백업 JSON 내려받기, 백업 파일 검사 후 추가 복원 */
export default function BackupRestoreCard() {
  const { reload: reloadNovels } = useNovels();
  const inputRef = useRef<HTMLInputElement>(null);
  const [downloading, setDownloading] = useState(false);
  const [downloadMsg, setDownloadMsg] = useState<Msg>(null);

  const [file, setFile] = useState<File | null>(null);
  const [checking, setChecking] = useState(false);
  const [preview, setPreview] = useState<BackupPreview | null>(null);
  const [restoreSettings, setRestoreSettings] = useState(false);
  const [restoring, setRestoring] = useState(false);
  const [result, setResult] = useState<BackupRestoreResult | null>(null);
  const [msg, setMsg] = useState<Msg>(null);

  const download = async () => {
    setDownloading(true);
    setDownloadMsg(null);
    try {
      const name = await backupApi.download();
      setDownloadMsg({ kind: 'success', text: `${name} 파일을 내려받았습니다.` });
    } catch (err) {
      setDownloadMsg({ kind: 'error', text: errorMessage(err, '백업 파일을 만들지 못했습니다.') });
    } finally {
      setDownloading(false);
    }
  };

  const reset = () => {
    setFile(null);
    setPreview(null);
    setResult(null);
    setRestoreSettings(false);
    setMsg(null);
    if (inputRef.current) inputRef.current.value = '';
  };

  const choose = async (f: File | undefined) => {
    reset();
    if (!f) return;
    if (f.size > BACKUP_MAX_BYTES) {
      setMsg({ kind: 'error', text: `백업 파일이 너무 큽니다. (${fmtSize(f.size)}, 최대 ${fmtSize(BACKUP_MAX_BYTES)})` });
      return;
    }
    setFile(f);
    setChecking(true);
    try {
      setPreview(await backupApi.preview(f));
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, '백업 파일을 확인하지 못했습니다.') });
    } finally {
      setChecking(false);
    }
  };

  const restore = async () => {
    if (!file || !preview) return;
    const novels = preview.counts.novels ?? 0;
    const lines = [
      `백업 파일의 내용을 현재 계정에 추가할까요?`,
      '',
      `- 작품 ${novels}개를 새 작품으로 추가합니다 (작품 목록 맨 위).`,
      '- 기존 작품·설정은 지우거나 덮어쓰지 않습니다. 같은 파일을 두 번 복원하면 작품이 두 번 추가됩니다.',
    ];
    if (restoreSettings && preview.settingsIncluded) lines.push('- 집필·에디터 설정을 백업 파일의 값으로 바꿉니다.');
    if (!window.confirm(lines.join('\n'))) return;

    setRestoring(true);
    setMsg(null);
    try {
      const r = await backupApi.restore(file, restoreSettings && preview.settingsIncluded);
      setResult(r);
      setPreview(null);
      setMsg({ kind: 'success', text: '복원을 마쳤습니다.' });
      reloadNovels().catch(() => undefined);
      if (r.settingsRestored) invalidateEditorSettings().catch(() => undefined);
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, '복원하지 못했습니다. 아무것도 바뀌지 않았습니다.') });
    } finally {
      setRestoring(false);
    }
  };

  const busy = checking || restoring;

  return (
    <AccountCard
      icon={ArchiveRestore}
      title="백업 및 복원"
      desc="작품·원고·스토리보드·캐릭터·세계관·출판사 기록과 설정을 JSON 파일 하나로 내려받고, 그 파일로 되살립니다."
    >
      <div className="space-y-5">
        <div className="space-y-2">
          {downloadMsg && <FormAlert kind={downloadMsg.kind}>{downloadMsg.text}</FormAlert>}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              삭제하지 않은 모든 작품과 계정 설정이 담깁니다. 메일 첨부 파일 본문은 포함되지 않습니다.
            </p>
            <button type="button" className={`${primaryBtn} shrink-0`} onClick={download} disabled={downloading}>
              {downloading ? <Loader2 className="w-4 h-4 animate-spin" /> : <Download className="w-4 h-4" />}
              전체 백업 내려받기
            </button>
          </div>
        </div>

        <div className="border-t border-slate-200 dark:border-slate-800 pt-4 space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <p className="text-xs font-semibold">백업 파일로 복원</p>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
                복원은 <b>추가 복원</b>입니다. 파일의 작품은 새 작품으로 추가되고, 기존 데이터는 지우거나 덮어쓰지 않습니다.
              </p>
            </div>
            <input
              ref={inputRef} type="file" accept=".json,application/json" className="hidden"
              onChange={(e) => void choose(e.target.files?.[0])}
            />
            <button type="button" className={`${secondaryBtn} shrink-0`} disabled={busy} onClick={() => inputRef.current?.click()}>
              {checking ? <Loader2 className="w-4 h-4 animate-spin" /> : <Upload className="w-4 h-4" />}
              백업 파일 선택
            </button>
          </div>

          {msg && <FormAlert kind={msg.kind}>{msg.text}</FormAlert>}

          {file && (preview || checking) && (
            <div className="rounded-xl border border-slate-200 dark:border-slate-800 p-4 space-y-3">
              <div className="flex items-start justify-between gap-2">
                <p className="text-xs font-semibold flex items-center gap-1.5 break-all">
                  <FileJson className="w-4 h-4 text-indigo-500 shrink-0" /> {file.name}
                  <span className="font-normal text-slate-400">({fmtSize(file.size)})</span>
                </p>
                <button type="button" className="text-slate-400 hover:text-slate-600" onClick={reset} disabled={busy} aria-label="선택 취소">
                  <X className="w-4 h-4" />
                </button>
              </div>

              {checking && <p className="text-[11px] text-slate-500">파일을 확인하는 중입니다… (아직 아무것도 저장하지 않습니다)</p>}

              {preview && (
                <>
                  <p className="text-[11px] text-slate-500 dark:text-slate-400">
                    백업 시각 {fmtDate(preview.exportedAt)} · 형식 버전 {preview.formatVersion}
                  </p>
                  {countEntries(preview.counts).length === 0 && !preview.settingsIncluded ? (
                    <p className="text-[11px] text-slate-500">복원할 내용이 없습니다.</p>
                  ) : (
                    <CountTable title="추가될 항목" counts={preview.counts} />
                  )}
                  <CountTable title="파일 안 중복·끊긴 참조로 건너뛸 항목" counts={preview.skipped} tone="muted" />
                  <div className="space-y-1">
                    <NameList title="이미 있는 이름이라 건너뛸 미리보기 프리셋" names={preview.presetConflicts} />
                    <NameList title="이미 있는 이름이라 건너뛸 캐릭터 속성 양식" names={preview.templateConflicts} />
                    <NameList title="같은 이름의 기존 출판사로 합칠 출판사" names={preview.publisherMerges} />
                    {preview.presetOverflow > 0 && (
                      <p className="text-[11px] text-slate-600 dark:text-slate-300">
                        미리보기 프리셋 개수 제한 때문에 {preview.presetOverflow}개를 건너뜁니다.
                      </p>
                    )}
                  </div>
                  <Notes title="확인할 내용" items={preview.warnings} icon={<AlertTriangle className="w-3.5 h-3.5 text-amber-500" />} />
                  <Notes title="백업에 포함되지 않는 항목" items={preview.notIncluded} />

                  <label
                    htmlFor="backup-restore-settings"
                    className={`flex items-start gap-3 p-3 rounded-xl border border-slate-200 dark:border-slate-800 ${
                      preview.settingsIncluded ? 'cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/50' : 'opacity-60'
                    }`}
                  >
                    <input
                      id="backup-restore-settings" type="checkbox" className="mt-0.5 w-4 h-4 accent-indigo-600 shrink-0"
                      checked={restoreSettings && preview.settingsIncluded}
                      disabled={busy || !preview.settingsIncluded}
                      onChange={(e) => setRestoreSettings(e.target.checked)}
                    />
                    <span>
                      <span className="block text-xs font-semibold">설정도 복원</span>
                      <span className="block text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
                        {preview.settingsIncluded
                          ? '집필 목표·글자 수 기준·에디터·자동 저장 설정을 파일의 값으로 바꿉니다. 글자 수 기준이 바뀌면 전체 원고 글자 수를 다시 계산합니다.'
                          : '이 백업 파일에는 복원할 수 있는 설정이 없습니다.'}
                      </span>
                    </span>
                  </label>

                  <div className="flex justify-end gap-2">
                    <button type="button" className={secondaryBtn} onClick={reset} disabled={busy}>취소</button>
                    <button type="button" className={primaryBtn} onClick={restore} disabled={busy}>
                      {restoring ? <Loader2 className="w-4 h-4 animate-spin" /> : <ArchiveRestore className="w-4 h-4" />}
                      복원하기
                    </button>
                  </div>
                </>
              )}
            </div>
          )}

          {result && (
            <div className="rounded-xl border border-emerald-200 dark:border-emerald-900 bg-emerald-50/50 dark:bg-emerald-950/20 p-4 space-y-3">
              {countEntries(result.created).length === 0 ? (
                <p className="text-[11px] text-slate-500">새로 추가된 항목이 없습니다.</p>
              ) : (
                <CountTable title="추가된 항목" counts={result.created} />
              )}
              <CountTable title="건너뛴 항목" counts={result.skipped} tone="muted" />
              {result.mergedPublishers > 0 && (
                <p className="text-[11px] text-slate-600 dark:text-slate-300">
                  기존 출판사로 합친 출판사 {result.mergedPublishers}개
                </p>
              )}
              <p className="text-[11px] text-slate-600 dark:text-slate-300">
                설정: {result.settingsRestored ? '백업 파일의 값으로 복원했습니다.' : '바꾸지 않았습니다.'}
              </p>
              <Notes title="참고" items={result.warnings} icon={<AlertTriangle className="w-3.5 h-3.5 text-amber-500" />} />
              <div className="flex justify-end">
                <button type="button" className={secondaryBtn} onClick={reset}>닫기</button>
              </div>
            </div>
          )}
        </div>
      </div>
    </AccountCard>
  );
}
