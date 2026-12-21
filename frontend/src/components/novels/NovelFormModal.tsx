import { useState, type FormEvent } from 'react';
import { X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { NOVEL_STATUS_LABEL, novelApi, type Novel, type NovelStatus } from '../../api/novels';

interface Props {
  /** 수정할 작품 (없으면 새 작품 생성) */
  novel: Novel | null;
  onClose: () => void;
  onSaved: (novel: Novel) => void;
}

const STATUSES = Object.keys(NOVEL_STATUS_LABEL) as NovelStatus[];
const TITLE_MAX = 200;
const TARGET_MAX = 999_999_999_999;

const inputCls =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500';

export default function NovelFormModal({ novel, onClose, onSaved }: Props) {
  const [title, setTitle] = useState(novel?.title ?? '');
  const [target, setTarget] = useState(novel ? String(novel.targetWordCount) : '100000');
  const [deadline, setDeadline] = useState(novel?.deadline ?? '');
  const [status, setStatus] = useState<NovelStatus>(novel?.status ?? 'PLANNING');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const trimmed = title.trim();
    if (!trimmed) return setError('작품 제목을 입력해 주세요.');
    if (trimmed.length > TITLE_MAX) return setError(`작품 제목은 ${TITLE_MAX}자 이하여야 합니다.`);
    const targetNum = target.trim() === '' ? NaN : Number(target);
    if (!Number.isInteger(targetNum) || targetNum < 0) return setError('목표 글자 수는 0 이상의 정수여야 합니다.');
    if (targetNum > TARGET_MAX) return setError('목표 글자 수가 너무 큽니다.');

    setSaving(true);
    setError(null);
    try {
      const body = { title: trimmed, targetWordCount: targetNum, deadline: deadline || null, status };
      const saved = novel ? await novelApi.update(novel.novelId, body) : await novelApi.create(body);
      onSaved(saved);
    } catch (err) {
      setError(errorMessage(err, '작품을 저장하지 못했습니다.'));
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4" onClick={onClose}>
      <form
        onSubmit={submit}
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <h3 className="font-bold text-sm">{novel ? '작품 정보 수정' : '새 작품 만들기'}</h3>
          <button type="button" onClick={onClose} className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-4">
          <label className="block">
            <span className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">작품 제목</span>
            <input
              autoFocus
              value={title}
              maxLength={TITLE_MAX}
              onChange={(e) => setTitle(e.target.value)}
              className={inputCls}
              placeholder="예: 회귀한 검사의 두 번째 인생"
            />
          </label>

          <label className="block">
            <span className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">목표 글자 수</span>
            <input
              type="number"
              min={0}
              step={1}
              value={target}
              onChange={(e) => setTarget(e.target.value)}
              className={inputCls}
            />
            <span className="block mt-1 text-[11px] text-slate-400">0으로 두면 목표 미설정으로 처리되어 진행률과 일일 목표를 계산하지 않습니다.</span>
          </label>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <label className="block">
              <span className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">마감일 (선택)</span>
              <div className="flex gap-1.5">
                <input type="date" value={deadline} onChange={(e) => setDeadline(e.target.value)} className={inputCls} />
                {deadline && (
                  <button
                    type="button"
                    onClick={() => setDeadline('')}
                    className="px-2 text-xs text-slate-500 hover:text-red-600 shrink-0"
                    title="마감일 지우기"
                  >
                    지우기
                  </button>
                )}
              </div>
            </label>
            <label className="block">
              <span className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">상태</span>
              <select value={status} onChange={(e) => setStatus(e.target.value as NovelStatus)} className={inputCls}>
                {STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {NOVEL_STATUS_LABEL[s]}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {error && (
            <p className="text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 rounded-lg px-3 py-2">{error}</p>
          )}
        </div>

        <div className="px-5 py-4 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 rounded-lg text-xs font-semibold text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            취소
          </button>
          <button
            type="submit"
            disabled={saving}
            className="px-4 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
          >
            {saving ? '저장 중…' : novel ? '저장' : '만들기'}
          </button>
        </div>
      </form>
    </div>
  );
}
