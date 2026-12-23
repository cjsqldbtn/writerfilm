import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Inbox, Paperclip, Plus } from 'lucide-react';
import { errorMessage } from '../api/client';
import {
  DIRECTION_LABEL,
  EMPTY_FILTERS,
  MAIL_TYPE_LABEL,
  PROCESS_STATUSES,
  PROCESS_STATUS_LABEL,
  mailApi,
  type Mail,
  type MailFilters,
  type MailPage,
  type ProcessStatus,
} from '../api/mails';
import { publisherApi, type Publisher } from '../api/publishers';
import { useNovels } from '../auth/NovelContext';
import { StateBox } from '../components/dashboard/Card';
import MailDetailDrawer from '../components/mail/MailDetailDrawer';
import MailFilterBar from '../components/mail/MailFilterBar';
import MailFormModal from '../components/mail/MailFormModal';
import { MAIL_TYPE_BADGE, PROCESS_STATUS_BADGE, dateTimeText } from '../components/mail/mailUi';

const PAGE_SIZE = 20;

/** URL 쿼리(?novelId=, ?publisherId=)로 시작 필터를 정한다 (작품 화면·출판사 화면에서 넘어올 때) */
function filtersFromQuery(params: URLSearchParams): MailFilters {
  const novelId = params.get('novelId') ?? '';
  const publisherId = params.get('publisherId') ?? '';
  return {
    ...EMPTY_FILTERS,
    novelId: novelId === 'none' || /^\d+$/.test(novelId) ? novelId : '',
    publisherId: /^\d+$/.test(publisherId) ? publisherId : '',
  };
}

/** 메일 정리함 (설계서 5.10): 출판사별 메일 기록과 첨부 파일을 모아 관리하는 개인 기록 공간 */
export default function MailsPage() {
  const { novels } = useNovels();
  const [searchParams] = useSearchParams();
  const queryKey = searchParams.toString();
  const [filters, setFilters] = useState<MailFilters>(() => filtersFromQuery(searchParams));
  const [page, setPage] = useState(1);
  const [data, setData] = useState<MailPage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [rowError, setRowError] = useState<string | null>(null);
  const [publishers, setPublishers] = useState<Publisher[]>([]);
  const [openId, setOpenId] = useState<number | null>(null);
  const [form, setForm] = useState<Mail | 'new' | null>(null);
  const [detailKey, setDetailKey] = useState(0);

  // 다른 화면에서 쿼리를 바꿔 들어오면 필터를 다시 정한다 (처음 한 번은 초기 상태로 이미 반영됨)
  const firstQuery = useRef(true);
  useEffect(() => {
    if (firstQuery.current) {
      firstQuery.current = false;
      return;
    }
    setFilters(filtersFromQuery(new URLSearchParams(queryKey)));
    setPage(1);
  }, [queryKey]);

  useEffect(() => {
    publisherApi
      .list()
      .then(setPublishers)
      .catch(() => setPublishers([]));
  }, []);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await mailApi.list(filters, page, PAGE_SIZE));
    } catch (err) {
      setError(errorMessage(err, '메일 기록을 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, [filters, page]);

  useEffect(() => {
    load();
  }, [load]);

  const changeFilters = (f: MailFilters) => {
    setFilters(f);
    setPage(1);
  };

  const quickStatus = async (m: Mail, s: ProcessStatus) => {
    setRowError(null);
    try {
      const updated = await mailApi.setStatus(m.mailId, s);
      setData((d) => (d ? { ...d, items: d.items.map((x) => (x.mailId === m.mailId ? { ...x, processStatus: updated.processStatus } : x)) } : d));
      if (openId === m.mailId) setDetailKey((k) => k + 1);
    } catch (err) {
      setRowError(errorMessage(err, '처리 상태를 바꾸지 못했습니다.'));
    }
  };

  const formDefaults = useMemo(
    () => ({
      publisherId: filters.publisherId ? Number(filters.publisherId) : null,
      novelId: filters.novelId && filters.novelId !== 'none' ? Number(filters.novelId) : null,
    }),
    [filters.publisherId, filters.novelId],
  );

  const total = data?.total ?? 0;
  const lastPage = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const filtered = JSON.stringify(filters) !== JSON.stringify(EMPTY_FILTERS);

  return (
    <div className="p-4 lg:p-7 max-w-6xl mx-auto space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-lg font-bold flex items-center gap-2">
            <Inbox className="w-5 h-5 text-indigo-500" /> 메일 정리함
          </h1>
          <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
            외부 메일에서 주고받은 내용과 관련 파일을 출판사·작품별로 정리합니다. 메일을 직접 보내거나 받지는 않습니다.
          </p>
        </div>
        <button onClick={() => setForm('new')} className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white">
          <Plus className="w-3.5 h-3.5" /> 메일 기록 추가
        </button>
      </div>

      <MailFilterBar value={filters} publishers={publishers} novels={novels} onChange={changeFilters} />

      {rowError && (
        <div role="alert" className="flex items-start justify-between gap-3 text-xs text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 border border-rose-200/70 dark:border-rose-900 rounded-lg px-3 py-2">
          <span>{rowError}</span>
          <button onClick={() => setRowError(null)} className="shrink-0 font-semibold hover:underline">
            닫기
          </button>
        </div>
      )}

      {loading && !data ? (
        <StateBox loading />
      ) : error ? (
        <StateBox error={error} onRetry={load} />
      ) : !data || data.items.length === 0 ? (
        <div className="py-16 text-center text-sm text-slate-500">
          {filtered ? '조건에 맞는 메일 기록이 없습니다.' : '아직 메일 기록이 없습니다. 출판사와 주고받은 메일을 기록해 보세요.'}
        </div>
      ) : (
        <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card overflow-hidden">
          <div className="px-4 py-2.5 text-[11px] text-slate-500 dark:text-slate-400 border-b border-slate-100 dark:border-slate-800">
            {total.toLocaleString('ko-KR')}건 {loading && '· 불러오는 중…'}
          </div>
          <ul className="divide-y divide-slate-100 dark:divide-slate-800">
            {data.items.map((m) => (
              <li key={m.mailId} className={`flex flex-wrap sm:flex-nowrap items-center gap-3 px-4 py-3 ${openId === m.mailId ? 'bg-indigo-50/50 dark:bg-indigo-950/30' : ''}`}>
                <button onClick={() => setOpenId(m.mailId)} className="min-w-0 flex-1 text-left group">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded ${MAIL_TYPE_BADGE[m.mailType]}`}>{MAIL_TYPE_LABEL[m.mailType]}</span>
                    {m.direction && <span className="text-[10px] text-slate-500 dark:text-slate-400">{DIRECTION_LABEL[m.direction]}</span>}
                    <span className={`text-sm font-semibold truncate group-hover:text-indigo-600 dark:group-hover:text-indigo-400 ${m.processStatus === 'UNREAD' ? '' : 'font-medium'}`}>
                      {m.subject}
                    </span>
                    {m.fileCount > 0 && (
                      <span className="inline-flex items-center gap-0.5 text-[10px] text-slate-500">
                        <Paperclip className="w-3 h-3" />
                        {m.fileCount}
                      </span>
                    )}
                  </div>
                  <p className="mt-0.5 text-[11px] text-slate-500 dark:text-slate-400 truncate">
                    <span className="font-semibold text-slate-600 dark:text-slate-300">{m.publisherName}</span>
                    {m.publisherContracted && <span className="ml-1 text-[10px] font-bold text-emerald-600 dark:text-emerald-400">계약</span>}
                    {' · '}
                    {m.novelId == null ? '작품 공통' : `${m.novelTitle ?? ''}${m.novelDeleted ? ' (삭제된 작품)' : ''}`}
                    {m.contactName && ` · ${m.contactName}`}
                    {m.emailAddress && ` · ${m.emailAddress}`}
                  </p>
                </button>
                <span className="text-[11px] text-slate-500 dark:text-slate-400 shrink-0 tabular-nums" title={m.mailAt ? '메일 일시' : '등록일시 (메일 일시 없음)'}>
                  {dateTimeText(m.mailAt ?? m.createdAt)}
                </span>
                <select
                  value={m.processStatus}
                  onChange={(e) => quickStatus(m, e.target.value as ProcessStatus)}
                  aria-label="처리 상태"
                  className={`shrink-0 text-[11px] font-semibold px-2 py-1 rounded-lg border ${PROCESS_STATUS_BADGE[m.processStatus]}`}
                >
                  {PROCESS_STATUSES.map((s) => (
                    <option key={s} value={s}>
                      {PROCESS_STATUS_LABEL[s]}
                    </option>
                  ))}
                </select>
              </li>
            ))}
          </ul>
          {lastPage > 1 && (
            <div className="px-4 py-3 flex items-center justify-center gap-3 border-t border-slate-100 dark:border-slate-800 text-xs">
              <button
                onClick={() => setPage((p) => Math.max(1, p - 1))}
                disabled={page <= 1}
                className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
                aria-label="이전 페이지"
              >
                <ChevronLeft className="w-3.5 h-3.5" />
              </button>
              <span className="tabular-nums">
                {page} / {lastPage}
              </span>
              <button
                onClick={() => setPage((p) => Math.min(lastPage, p + 1))}
                disabled={page >= lastPage}
                className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
                aria-label="다음 페이지"
              >
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
        </div>
      )}

      {openId != null && (
        <MailDetailDrawer
          mailId={openId}
          refreshKey={detailKey}
          onClose={() => setOpenId(null)}
          onEdit={(m) => setForm(m)}
          onChanged={load}
        />
      )}
      {form && (
        <MailFormModal
          mail={form === 'new' ? null : form}
          publishers={publishers}
          novels={novels}
          defaults={formDefaults}
          onClose={() => setForm(null)}
          onSaved={(m, created) => {
            setForm(null);
            load();
            if (created) setOpenId(m.mailId);
            else setDetailKey((k) => k + 1);
          }}
        />
      )}
    </div>
  );
}
