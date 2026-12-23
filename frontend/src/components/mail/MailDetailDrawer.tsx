import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { Loader2, Pencil, Trash2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  DIRECTION_LABEL,
  MAIL_TYPE_LABEL,
  PROCESS_STATUSES,
  PROCESS_STATUS_LABEL,
  mailApi,
  type Mail,
  type ProcessStatus,
} from '../../api/mails';
import MailFiles from './MailFiles';
import { MAIL_TYPE_BADGE, PROCESS_STATUS_BADGE, dateTimeText } from './mailUi';

interface Props {
  mailId: number;
  /** 바깥에서 메일을 고친 뒤 다시 불러오게 하는 값 */
  refreshKey: number;
  onClose: () => void;
  onEdit: (m: Mail) => void;
  /** 처리 상태·첨부 수가 바뀌었거나 삭제됨 (목록 갱신용) */
  onChanged: () => void;
}

/** 메일 기록 상세 (오른쪽 서랍): 처리 상태 빠른 변경, 첨부 파일, 수정·삭제 */
export default function MailDetailDrawer({ mailId, refreshKey, onClose, onEdit, onChanged }: Props) {
  const [mail, setMail] = useState<Mail | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError(null);
    try {
      setMail(await mailApi.get(mailId));
    } catch (err) {
      setMail(null);
      setError(errorMessage(err, '메일 기록을 불러오지 못했습니다.'));
    }
  }, [mailId]);

  useEffect(() => {
    load();
  }, [load, refreshKey]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const setStatus = async (s: ProcessStatus) => {
    if (!mail || mail.processStatus === s) return;
    setBusy(true);
    setError(null);
    try {
      setMail(await mailApi.setStatus(mail.mailId, s));
      onChanged();
    } catch (err) {
      setError(errorMessage(err, '처리 상태를 바꾸지 못했습니다.'));
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    if (!mail) return;
    const files = mail.fileCount > 0 ? `\n첨부 파일 ${mail.fileCount}개도 함께 삭제됩니다.` : '';
    if (!window.confirm(`'${mail.subject}' 메일 기록을 삭제할까요?${files}`)) return;
    setBusy(true);
    try {
      await mailApi.remove(mail.mailId);
      onChanged();
      onClose();
    } catch (err) {
      setError(errorMessage(err, '메일 기록을 삭제하지 못했습니다.'));
      setBusy(false);
    }
  };

  const row = (label: string, value: ReactNode) => (
    <div className="grid grid-cols-[88px_1fr] gap-2 text-xs">
      <dt className="text-slate-500 dark:text-slate-400">{label}</dt>
      <dd className="min-w-0 break-all">{value}</dd>
    </div>
  );

  return (
    <div className="fixed inset-0 z-40 flex justify-end bg-black/30" onClick={onClose}>
      <aside
        role="dialog"
        aria-modal="true"
        aria-label="메일 기록 상세"
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-lg h-full bg-white dark:bg-slate-900 border-l border-slate-200 dark:border-slate-800 shadow-xl flex flex-col"
      >
        <div className="px-5 py-4 flex items-center justify-between gap-2 border-b border-slate-100 dark:border-slate-800">
          <h3 className="font-bold text-sm truncate">{mail?.subject ?? '메일 기록'}</h3>
          <div className="flex items-center gap-1 shrink-0">
            {mail && (
              <>
                <button onClick={() => onEdit(mail)} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="수정" title="수정">
                  <Pencil className="w-4 h-4" />
                </button>
                <button onClick={remove} disabled={busy} className="p-1.5 rounded-lg text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/50 disabled:opacity-50" aria-label="삭제" title="삭제">
                  <Trash2 className="w-4 h-4" />
                </button>
              </>
            )}
            <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto p-5 space-y-5">
          {error && (
            <p role="alert" className="text-xs text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 rounded-lg px-3 py-2">
              {error}
            </p>
          )}
          {!mail && !error && (
            <div className="py-16 flex justify-center text-slate-400">
              <Loader2 className="w-5 h-5 animate-spin" />
            </div>
          )}
          {mail && (
            <>
              <div className="flex flex-wrap gap-1.5">
                <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded ${MAIL_TYPE_BADGE[mail.mailType]}`}>{MAIL_TYPE_LABEL[mail.mailType]}</span>
                {mail.direction && (
                  <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
                    {DIRECTION_LABEL[mail.direction]}
                  </span>
                )}
                {mail.publisherContracted && <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-emerald-600 text-white">계약 출판사</span>}
              </div>

              <div>
                <p className="text-[11px] font-semibold text-slate-500 dark:text-slate-400 mb-1.5">처리 상태</p>
                <div className="flex flex-wrap gap-1.5">
                  {PROCESS_STATUSES.map((s) => (
                    <button
                      key={s}
                      onClick={() => setStatus(s)}
                      disabled={busy}
                      aria-pressed={mail.processStatus === s}
                      className={`px-3 py-1.5 rounded-lg text-xs font-semibold border disabled:opacity-60 ${
                        mail.processStatus === s ? PROCESS_STATUS_BADGE[s] : 'border-slate-200 dark:border-slate-700 text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800'
                      }`}
                    >
                      {PROCESS_STATUS_LABEL[s]}
                    </button>
                  ))}
                </div>
              </div>

              <dl className="space-y-2">
                {row('출판사', mail.publisherName)}
                {row(
                  '작품',
                  mail.novelId == null ? (
                    <span className="text-slate-400">작품 공통</span>
                  ) : (
                    <>
                      {mail.novelTitle}
                      {mail.novelDeleted && <span className="ml-1 text-[10px] text-slate-400">(삭제된 작품)</span>}
                    </>
                  ),
                )}
                {row('담당자', mail.contactName || '-')}
                {row('이메일 주소', mail.emailAddress || '-')}
                {row('메일 일시', dateTimeText(mail.mailAt))}
                {row('등록일시', dateTimeText(mail.createdAt))}
              </dl>

              {mail.memo && (
                <div>
                  <p className="text-[11px] font-semibold text-slate-500 dark:text-slate-400 mb-1">메모</p>
                  <p className="text-xs whitespace-pre-wrap break-words rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-100 dark:border-slate-800 px-3 py-2">{mail.memo}</p>
                </div>
              )}

              <MailFiles
                mailId={mail.mailId}
                files={mail.files ?? []}
                onChanged={(files) => {
                  setMail({ ...mail, files, fileCount: files.length });
                  onChanged();
                }}
              />
            </>
          )}
        </div>
      </aside>
    </div>
  );
}
