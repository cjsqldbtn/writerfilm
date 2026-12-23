import { useState, type FormEvent } from 'react';
import { errorMessage } from '../../api/client';
import {
  EMAIL_MAX_BYTES,
  EMAIL_PATTERN,
  PUBLISHER_NAME_MAX_BYTES,
  publisherApi,
  utf8Bytes,
  type Publisher,
} from '../../api/publishers';
import ModalShell from './ModalShell';
import { inputCls, labelCls } from './publisherUi';

interface Props {
  /** 수정할 출판사 (없으면 새로 만들기) */
  publisher: Publisher | null;
  onClose: () => void;
  onSaved: (p: Publisher) => void;
}

export default function PublisherFormModal({ publisher, onClose, onSaved }: Props) {
  const [name, setName] = useState(publisher?.publisherName ?? '');
  const [email, setEmail] = useState(publisher?.email ?? '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const n = name.trim();
    const m = email.trim();
    if (!n) return setError('출판사명을 입력해 주세요.');
    if (utf8Bytes(n) > PUBLISHER_NAME_MAX_BYTES) return setError('출판사명이 너무 깁니다. (한글 약 50자)');
    if (m && (utf8Bytes(m) > EMAIL_MAX_BYTES || !EMAIL_PATTERN.test(m))) return setError('이메일 형식이 올바르지 않습니다.');
    setBusy(true);
    setError(null);
    try {
      const body = { publisherName: n, email: m || null };
      onSaved(publisher ? await publisherApi.update(publisher.publisherId, body) : await publisherApi.create(body));
    } catch (err) {
      setError(errorMessage(err, '출판사를 저장하지 못했습니다.'));
      setBusy(false);
    }
  };

  return (
    <ModalShell title={publisher ? '출판사 정보 수정' : '출판사 추가'} onClose={onClose} onSubmit={submit} busy={busy} error={error}>
      <label className="block">
        <span className={labelCls}>출판사명</span>
        <input autoFocus value={name} onChange={(e) => setName(e.target.value)} className={inputCls} placeholder="예: 리디, 문피아, ○○출판사" />
      </label>
      <label className="block">
        <span className={labelCls}>대표 이메일 (선택)</span>
        <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} className={inputCls} placeholder="editor@example.com" />
        <span className="block mt-1 text-[11px] text-slate-400">담당자별 주소는 메일 기록마다 따로 저장합니다.</span>
      </label>
    </ModalShell>
  );
}
