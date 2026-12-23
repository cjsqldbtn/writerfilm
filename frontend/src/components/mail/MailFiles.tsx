import { useRef, useState, type ChangeEvent, type DragEvent } from 'react';
import { Download, FileText, Loader2, Paperclip, Trash2, Upload } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { FILE_RULES, fileSizeText, mailApi, precheckFiles, type MailFile } from '../../api/mails';
import { dateTimeText } from './mailUi';

interface Props {
  mailId: number;
  files: MailFile[];
  onChanged: (files: MailFile[]) => void;
}

/** 첨부 파일: 여러 파일 업로드(끌어다 놓기 포함), 파일별 내려받기·삭제 */
export default function MailFiles({ mailId, files, onChanged }: Props) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [progress, setProgress] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [dragOver, setDragOver] = useState(false);

  const upload = async (picked: File[]) => {
    if (picked.length === 0) return;
    const problems = precheckFiles(picked, files.length);
    if (problems.length > 0) {
      setError(problems.join('\n'));
      return;
    }
    setError(null);
    setProgress(0);
    try {
      const res = await mailApi.upload(mailId, picked, setProgress);
      onChanged(res.files);
    } catch (err) {
      setError(errorMessage(err, '파일을 올리지 못했습니다.'));
    } finally {
      setProgress(null);
      if (inputRef.current) inputRef.current.value = '';
    }
  };

  const onPick = (e: ChangeEvent<HTMLInputElement>) => upload(Array.from(e.target.files ?? []));
  const onDrop = (e: DragEvent) => {
    e.preventDefault();
    setDragOver(false);
    if (progress == null) upload(Array.from(e.dataTransfer.files));
  };

  const download = async (f: MailFile) => {
    setBusyId(f.mailFileId);
    setError(null);
    try {
      await mailApi.download(f);
    } catch (err) {
      setError(err instanceof Error ? err.message : '파일을 내려받지 못했습니다.');
    } finally {
      setBusyId(null);
    }
  };

  const remove = async (f: MailFile) => {
    if (!window.confirm(`'${f.originalFileName}' 파일을 삭제할까요?`)) return;
    setBusyId(f.mailFileId);
    setError(null);
    try {
      await mailApi.removeFile(f.mailFileId);
      onChanged(files.filter((x) => x.mailFileId !== f.mailFileId));
    } catch (err) {
      setError(errorMessage(err, '파일을 삭제하지 못했습니다.'));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <section className="space-y-2">
      <h4 className="text-xs font-bold flex items-center gap-1.5">
        <Paperclip className="w-3.5 h-3.5" /> 첨부 파일 {files.length}개
      </h4>
      <div
        onDragOver={(e) => {
          e.preventDefault();
          setDragOver(true);
        }}
        onDragLeave={() => setDragOver(false)}
        onDrop={onDrop}
        className={`rounded-xl border-2 border-dashed px-3 py-4 text-center transition-colors ${
          dragOver ? 'border-indigo-400 bg-indigo-50/60 dark:bg-indigo-950/40' : 'border-slate-200 dark:border-slate-700'
        }`}
      >
        <input ref={inputRef} type="file" multiple accept={FILE_RULES.extensions.map((x) => `.${x}`).join(',')} onChange={onPick} className="hidden" />
        <button
          type="button"
          onClick={() => inputRef.current?.click()}
          disabled={progress != null}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
        >
          {progress != null ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Upload className="w-3.5 h-3.5" />}
          {progress != null ? `올리는 중 ${progress}%` : '파일 선택 또는 끌어다 놓기'}
        </button>
        <p className="mt-1.5 text-[10px] text-slate-400">
          {FILE_RULES.extensions.join(', ')} · 파일당 최대 20MB · 한 번에 {FILE_RULES.maxPerUpload}개까지
        </p>
      </div>
      {error && (
        <p role="alert" className="text-xs text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 rounded-lg px-3 py-2 whitespace-pre-line break-keep">
          {error}
        </p>
      )}
      {files.length > 0 && (
        <ul className="divide-y divide-slate-100 dark:divide-slate-800 rounded-xl border border-slate-200 dark:border-slate-800">
          {files.map((f) => (
            <li key={f.mailFileId} className="px-3 py-2 flex items-center gap-2 text-xs">
              <FileText className="w-4 h-4 shrink-0 text-slate-400" />
              <div className="min-w-0 flex-1">
                <p className="font-semibold truncate" title={f.originalFileName}>
                  {f.originalFileName}
                </p>
                <p className="text-[10px] text-slate-400">
                  {fileSizeText(f.fileSize)} · {dateTimeText(f.uploadedAt)}
                </p>
              </div>
              <button
                onClick={() => download(f)}
                disabled={busyId === f.mailFileId}
                className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
                aria-label={`${f.originalFileName} 내려받기`}
                title="내려받기"
              >
                {busyId === f.mailFileId ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Download className="w-3.5 h-3.5" />}
              </button>
              <button
                onClick={() => remove(f)}
                disabled={busyId === f.mailFileId}
                className="p-1.5 rounded-lg text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/50 disabled:opacity-50"
                aria-label={`${f.originalFileName} 삭제`}
                title="삭제"
              >
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
