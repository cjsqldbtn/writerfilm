import { useEffect, useState, type FormEvent } from 'react';
import { RotateCcw, Search } from 'lucide-react';
import type { Novel } from '../../api/novels';
import {
  DIRECTIONS,
  DIRECTION_LABEL,
  EMPTY_FILTERS,
  MAIL_TYPES,
  MAIL_TYPE_LABEL,
  PROCESS_STATUSES,
  PROCESS_STATUS_LABEL,
  type MailFilters,
} from '../../api/mails';
import type { Publisher } from '../../api/publishers';

interface Props {
  value: MailFilters;
  publishers: Publisher[];
  novels: Novel[];
  onChange: (f: MailFilters) => void;
}

const sel =
  'w-full px-2.5 py-1.5 rounded-lg text-xs bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40';
const lab = 'block text-[10px] font-semibold text-slate-500 dark:text-slate-400 mb-1';

/** 메일 정리함 필터: 출판사, 작품(작품 공통 포함), 구분, 처리 상태, 수신/발신, 기간, 검색어, 계약 상태 */
export default function MailFilterBar({ value, publishers, novels, onChange }: Props) {
  const [q, setQ] = useState(value.q);
  useEffect(() => setQ(value.q), [value.q]);

  const set = <K extends keyof MailFilters>(k: K, v: MailFilters[K]) => onChange({ ...value, [k]: v });
  const search = (e: FormEvent) => {
    e.preventDefault();
    set('q', q.trim());
  };
  const knownNovel = !value.novelId || value.novelId === 'none' || novels.some((n) => String(n.novelId) === value.novelId);
  const knownPublisher = !value.publisherId || publishers.some((p) => String(p.publisherId) === value.publisherId);

  return (
    <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3">
      <form onSubmit={search} className="flex gap-2">
        <div className="relative flex-1">
          <Search className="w-3.5 h-3.5 absolute left-2.5 top-1/2 -translate-y-1/2 text-slate-400" />
          <input
            value={q}
            onChange={(e) => setQ(e.target.value)}
            maxLength={100}
            placeholder="출판사명, 이메일 주소, 담당자, 제목 검색"
            className="w-full pl-8 pr-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40"
          />
        </div>
        <button type="submit" className="px-3 py-2 rounded-lg text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white">
          검색
        </button>
        <button
          type="button"
          onClick={() => onChange(EMPTY_FILTERS)}
          className="inline-flex items-center gap-1 px-3 py-2 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
          title="필터 초기화"
        >
          <RotateCcw className="w-3.5 h-3.5" />
          <span className="hidden sm:inline">초기화</span>
        </button>
      </form>
      <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8 gap-2">
        <label className="col-span-2 sm:col-span-1 lg:col-span-1">
          <span className={lab}>출판사</span>
          <select value={value.publisherId} onChange={(e) => set('publisherId', e.target.value)} className={sel}>
            <option value="">전체</option>
            {!knownPublisher && <option value={value.publisherId}>선택한 출판사</option>}
            {publishers.map((p) => (
              <option key={p.publisherId} value={p.publisherId}>
                {p.publisherName}
              </option>
            ))}
          </select>
        </label>
        <label className="col-span-2 sm:col-span-1 lg:col-span-1">
          <span className={lab}>작품</span>
          <select value={value.novelId} onChange={(e) => set('novelId', e.target.value)} className={sel}>
            <option value="">전체</option>
            <option value="none">작품 공통</option>
            {!knownNovel && <option value={value.novelId}>선택한 작품</option>}
            {novels.map((n) => (
              <option key={n.novelId} value={n.novelId}>
                {n.title}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span className={lab}>메일 구분</span>
          <select value={value.mailType} onChange={(e) => set('mailType', e.target.value)} className={sel}>
            <option value="">전체</option>
            {MAIL_TYPES.map((t) => (
              <option key={t} value={t}>
                {MAIL_TYPE_LABEL[t]}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span className={lab}>처리 상태</span>
          <select value={value.processStatus} onChange={(e) => set('processStatus', e.target.value)} className={sel}>
            <option value="">전체</option>
            {PROCESS_STATUSES.map((s) => (
              <option key={s} value={s}>
                {PROCESS_STATUS_LABEL[s]}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span className={lab}>수신/발신</span>
          <select value={value.direction} onChange={(e) => set('direction', e.target.value)} className={sel}>
            <option value="">전체</option>
            {DIRECTIONS.map((d) => (
              <option key={d} value={d}>
                {DIRECTION_LABEL[d]}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span className={lab}>계약 상태</span>
          <select value={value.contractStatus} onChange={(e) => set('contractStatus', e.target.value as MailFilters['contractStatus'])} className={sel}>
            <option value="">전체</option>
            <option value="ACTIVE">협의 중·계약 중</option>
            <option value="ENDED">계약 종료</option>
            <option value="NONE">미계약</option>
          </select>
        </label>
        <label>
          <span className={lab}>시작일</span>
          <input type="date" value={value.from} max={value.to || undefined} onChange={(e) => set('from', e.target.value)} className={sel} />
        </label>
        <label>
          <span className={lab}>종료일</span>
          <input type="date" value={value.to} min={value.from || undefined} onChange={(e) => set('to', e.target.value)} className={sel} />
        </label>
      </div>
      <p className="text-[10px] text-slate-400">
        기간은 메일 일시(없으면 등록일) 기준입니다. 계약 상태는 작품을 고르면 그 작품의 계약만 기준으로 판단합니다.
      </p>
    </div>
  );
}
