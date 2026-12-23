import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import type { Novel } from '../../api/novels';
import {
  DIRECTIONS,
  DIRECTION_LABEL,
  MAIL_LIMITS,
  MAIL_TYPES,
  MAIL_TYPE_LABEL,
  PROCESS_STATUSES,
  PROCESS_STATUS_LABEL,
  mailApi,
  type Mail,
  type MailDirection,
  type MailType,
  type ProcessStatus,
} from '../../api/mails';
import { EMAIL_PATTERN, utf8Bytes, type Publisher } from '../../api/publishers';
import ModalShell from '../publisher/ModalShell';
import { inputCls, labelCls } from '../publisher/publisherUi';
import { nowLocalInput, toLocalInput } from './mailUi';

interface Props {
  /** 수정할 메일 기록 (없으면 새 기록) */
  mail: Mail | null;
  publishers: Publisher[];
  novels: Novel[];
  /** 새 기록의 기본 출판사·작품 (필터에서 고른 값) */
  defaults: { publisherId: number | null; novelId: number | null };
  onClose: () => void;
  onSaved: (m: Mail, created: boolean) => void;
}

function Counter({ value, max }: { value: string; max: number }) {
  const bytes = utf8Bytes(value.trim());
  return <span className={`text-[10px] ${bytes > max ? 'text-rose-600 font-bold' : 'text-slate-400'}`}>{bytes}/{max}바이트</span>;
}

export default function MailFormModal({ mail, publishers, novels, defaults, onClose, onSaved }: Props) {
  const [publisherId, setPublisherId] = useState<string>(String(mail?.publisherId ?? defaults.publisherId ?? publishers[0]?.publisherId ?? ''));
  const [novelId, setNovelId] = useState<string>(mail ? (mail.novelId == null ? '' : String(mail.novelId)) : defaults.novelId == null ? '' : String(defaults.novelId));
  const [contactName, setContactName] = useState(mail?.contactName ?? '');
  const [emailAddress, setEmailAddress] = useState(
    mail?.emailAddress ?? publishers.find((p) => String(p.publisherId) === String(defaults.publisherId ?? publishers[0]?.publisherId))?.email ?? '',
  );
  const [mailType, setMailType] = useState<MailType>(mail?.mailType ?? 'SUBMISSION');
  const [direction, setDirection] = useState<MailDirection | ''>(mail ? (mail.direction ?? '') : 'OUT');
  const [subject, setSubject] = useState(mail?.subject ?? '');
  const [mailAt, setMailAt] = useState(mail ? toLocalInput(mail.mailAt) : nowLocalInput());
  const [processStatus, setProcessStatus] = useState<ProcessStatus>(mail?.processStatus ?? 'UNREAD');
  const [memo, setMemo] = useState(mail?.memo ?? '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // 연결된 작품이 삭제되었거나 목록에 없으면 선택지에 남긴다
  const keepNovel = mail && mail.novelId != null && !novels.some((n) => n.novelId === mail.novelId);

  const changePublisher = (id: string) => {
    const prev = publishers.find((p) => String(p.publisherId) === publisherId);
    const next = publishers.find((p) => String(p.publisherId) === id);
    // 이메일 주소를 비워 두었거나 이전 출판사의 대표 이메일 그대로면 새 출판사의 대표 이메일로 채운다
    if (!emailAddress.trim() || (prev?.email && emailAddress.trim() === prev.email)) setEmailAddress(next?.email ?? '');
    setPublisherId(id);
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!publisherId) return setError('출판사를 선택해 주세요.');
    if (!subject.trim()) return setError('제목을 입력해 주세요.');
    if (utf8Bytes(subject.trim()) > MAIL_LIMITS.subject) return setError('제목이 너무 깁니다. (한글 약 100자)');
    if (utf8Bytes(contactName.trim()) > MAIL_LIMITS.contactName) return setError('담당자가 너무 깁니다. (한글 약 33자)');
    const em = emailAddress.trim();
    if (em && (utf8Bytes(em) > MAIL_LIMITS.emailAddress || !EMAIL_PATTERN.test(em))) return setError('이메일 주소 형식이 올바르지 않습니다.');
    if (utf8Bytes(memo.trimEnd()) > MAIL_LIMITS.memo) return setError('메모가 너무 깁니다. (한글 약 666자)');
    setBusy(true);
    setError(null);
    try {
      const body = {
        publisherId: Number(publisherId),
        novelId: novelId ? Number(novelId) : null,
        contactName: contactName.trim() || null,
        emailAddress: em || null,
        mailType,
        direction: direction || null,
        subject: subject.trim(),
        mailAt: mailAt ? `${mailAt.length === 16 ? `${mailAt}:00` : mailAt}` : null,
        processStatus,
        memo: memo.trim() ? memo.trimEnd() : null,
      };
      const saved = mail ? await mailApi.update(mail.mailId, body) : await mailApi.create(body);
      onSaved(saved, !mail);
    } catch (err) {
      setError(errorMessage(err, '메일 기록을 저장하지 못했습니다.'));
      setBusy(false);
    }
  };

  if (publishers.length === 0) {
    return (
      <ModalShell title="메일 기록 추가" onClose={onClose}>
        <p className="text-sm text-slate-600 dark:text-slate-300">
          먼저 출판사를 등록해 주세요.{' '}
          <Link to="/publishers" className="font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
            출판사 · 계약으로 이동
          </Link>
        </p>
      </ModalShell>
    );
  }

  return (
    <ModalShell title={mail ? '메일 기록 수정' : '메일 기록 추가'} onClose={onClose} onSubmit={submit} busy={busy} error={error} width="lg">
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <label className="block">
          <span className={labelCls}>출판사</span>
          <select value={publisherId} onChange={(e) => changePublisher(e.target.value)} className={inputCls}>
            {publishers.map((p) => (
              <option key={p.publisherId} value={p.publisherId}>
                {p.publisherName}
              </option>
            ))}
          </select>
        </label>
        <label className="block">
          <span className={labelCls}>작품 연결</span>
          <select value={novelId} onChange={(e) => setNovelId(e.target.value)} className={inputCls}>
            <option value="">작품 공통 (연결 안 함)</option>
            {keepNovel && mail && (
              <option value={mail.novelId!}>
                {mail.novelTitle ?? '작품'}
                {mail.novelDeleted ? ' (삭제된 작품)' : ''}
              </option>
            )}
            {novels.map((n) => (
              <option key={n.novelId} value={n.novelId}>
                {n.title}
              </option>
            ))}
          </select>
        </label>
        <label className="block">
          <span className={labelCls}>
            담당자 또는 부서 (선택) <Counter value={contactName} max={MAIL_LIMITS.contactName} />
          </span>
          <input value={contactName} onChange={(e) => setContactName(e.target.value)} className={inputCls} placeholder="예: 김OO 편집자, 기획팀" />
        </label>
        <label className="block">
          <span className={labelCls}>발신자/수신자 이메일 (선택)</span>
          <input type="email" value={emailAddress} onChange={(e) => setEmailAddress(e.target.value)} className={inputCls} placeholder="editor@example.com" />
        </label>
      </div>

      <label className="block">
        <span className={labelCls}>
          제목 <Counter value={subject} max={MAIL_LIMITS.subject} />
        </span>
        <input autoFocus={!mail} value={subject} onChange={(e) => setSubject(e.target.value)} className={inputCls} placeholder="메일 제목 또는 기록 제목" />
      </label>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <label className="block">
          <span className={labelCls}>메일 구분</span>
          <select value={mailType} onChange={(e) => setMailType(e.target.value as MailType)} className={inputCls}>
            {MAIL_TYPES.map((t) => (
              <option key={t} value={t}>
                {MAIL_TYPE_LABEL[t]}
              </option>
            ))}
          </select>
        </label>
        <label className="block">
          <span className={labelCls}>수신/발신</span>
          <select value={direction} onChange={(e) => setDirection(e.target.value as MailDirection | '')} className={inputCls}>
            <option value="">선택 안 함</option>
            {DIRECTIONS.map((d) => (
              <option key={d} value={d}>
                {DIRECTION_LABEL[d]}
              </option>
            ))}
          </select>
        </label>
        <label className="block">
          <span className={labelCls}>처리 상태</span>
          <select value={processStatus} onChange={(e) => setProcessStatus(e.target.value as ProcessStatus)} className={inputCls}>
            {PROCESS_STATUSES.map((s) => (
              <option key={s} value={s}>
                {PROCESS_STATUS_LABEL[s]}
              </option>
            ))}
          </select>
        </label>
      </div>

      <label className="block">
        <span className={labelCls}>메일 일시 (선택)</span>
        <div className="flex gap-1.5">
          <input type="datetime-local" value={mailAt} onChange={(e) => setMailAt(e.target.value)} className={inputCls} />
          {mailAt && (
            <button type="button" onClick={() => setMailAt('')} className="px-2 text-xs text-slate-500 hover:text-rose-600 shrink-0">
              지우기
            </button>
          )}
        </div>
      </label>

      <label className="block">
        <span className={labelCls}>
          메모 (선택) <Counter value={memo} max={MAIL_LIMITS.memo} />
        </span>
        <textarea value={memo} onChange={(e) => setMemo(e.target.value)} rows={4} className={`${inputCls} resize-y`} placeholder="주고받은 내용 요약, 다음에 할 일 등" />
      </label>
      {!mail && <p className="text-[11px] text-slate-400">첨부 파일은 저장한 뒤 상세 화면에서 올릴 수 있습니다.</p>}
    </ModalShell>
  );
}
