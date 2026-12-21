import { useState, type FormEvent, type ReactNode } from 'react';
import { KeyRound, Loader2, LogOut, Save, UserCircle2, type LucideIcon } from 'lucide-react';
import { authApi } from '../api/auth';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Field, { FormAlert } from '../components/auth/Field';
import { PEN_NAME_MAX, validatePassword, validatePenName } from '../components/auth/validation';

const primaryBtn =
  'inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold shadow-sm transition-colors disabled:opacity-60 disabled:cursor-not-allowed';

type Msg = { kind: 'error' | 'success'; text: string } | null;

function Card({ icon: Icon, title, desc, children }: { icon: LucideIcon; title: string; desc?: string; children: ReactNode }) {
  return (
    <section className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-sm p-5 sm:p-6">
      <div className="flex items-start gap-3 mb-5">
        <div className="w-9 h-9 rounded-lg bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
          <Icon className="w-4 h-4" />
        </div>
        <div>
          <h2 className="text-sm font-bold">{title}</h2>
          {desc && <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{desc}</p>}
        </div>
      </div>
      {children}
    </section>
  );
}

export default function AccountPage() {
  const { member, setMember, logout } = useAuth();

  // 필명
  const [penName, setPenName] = useState(member?.penName ?? '');
  const [penBusy, setPenBusy] = useState(false);
  const [penMsg, setPenMsg] = useState<Msg>(null);

  // 비밀번호
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [confirm, setConfirm] = useState('');
  const [pwBusy, setPwBusy] = useState(false);
  const [pwMsg, setPwMsg] = useState<Msg>(null);

  if (!member) return null;

  const penChanged = penName.trim() !== member.penName;

  const savePenName = async (e: FormEvent) => {
    e.preventDefault();
    const invalid = validatePenName(penName);
    if (invalid) return setPenMsg({ kind: 'error', text: invalid });
    setPenBusy(true);
    setPenMsg(null);
    try {
      const updated = await authApi.updatePenName(penName.trim());
      setMember(updated);
      setPenName(updated.penName);
      setPenMsg({ kind: 'success', text: '필명을 변경했습니다.' });
    } catch (err) {
      setPenMsg({ kind: 'error', text: errorMessage(err, '필명을 변경하지 못했습니다.') });
    } finally {
      setPenBusy(false);
    }
  };

  const changePassword = async (e: FormEvent) => {
    e.preventDefault();
    if (!current) return setPwMsg({ kind: 'error', text: '현재 비밀번호를 입력해 주세요.' });
    const invalid = validatePassword(next, confirm);
    if (invalid) return setPwMsg({ kind: 'error', text: invalid });
    if (next === current) return setPwMsg({ kind: 'error', text: '새 비밀번호가 현재 비밀번호와 같습니다.' });
    setPwBusy(true);
    setPwMsg(null);
    try {
      await authApi.changePassword(current, next);
      setCurrent('');
      setNext('');
      setConfirm('');
      setPwMsg({ kind: 'success', text: '비밀번호를 변경했습니다. 다음 로그인부터 새 비밀번호를 사용하세요.' });
    } catch (err) {
      setPwMsg({ kind: 'error', text: errorMessage(err, '비밀번호를 변경하지 못했습니다.') });
    } finally {
      setPwBusy(false);
    }
  };

  const onLogout = () => {
    if (window.confirm('로그아웃할까요?')) logout();
  };

  return (
    <div className="p-4 sm:p-6 max-w-2xl mx-auto space-y-5">
      <Card icon={UserCircle2} title="계정 정보" desc="로그인 아이디는 변경할 수 없습니다.">
        <dl className="grid grid-cols-[6rem_1fr] gap-y-2 text-sm mb-5">
          <dt className="text-slate-500 dark:text-slate-400 text-xs self-center">아이디</dt>
          <dd className="font-semibold break-all">{member.loginId}</dd>
          <dt className="text-slate-500 dark:text-slate-400 text-xs self-center">현재 필명</dt>
          <dd className="font-semibold break-all">{member.penName}</dd>
        </dl>
        <form onSubmit={savePenName} className="space-y-3" noValidate>
          {penMsg && <FormAlert kind={penMsg.kind}>{penMsg.text}</FormAlert>}
          <div className="flex flex-col sm:flex-row sm:items-end gap-3">
            <Field
              id="account-penname" label="필명 변경" className="flex-1" maxLength={PEN_NAME_MAX}
              value={penName} onChange={(e) => setPenName(e.target.value)} disabled={penBusy}
              hint="최대 20바이트 (영문 20자, 한글 약 6자)"
            />
            <button type="submit" className={`${primaryBtn} sm:mb-5`} disabled={penBusy || !penChanged}>
              {penBusy ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
              저장
            </button>
          </div>
        </form>
      </Card>

      <Card icon={KeyRound} title="비밀번호 변경" desc="새 비밀번호는 8자 이상이어야 합니다.">
        <form onSubmit={changePassword} className="space-y-3" noValidate>
          {pwMsg && <FormAlert kind={pwMsg.kind}>{pwMsg.text}</FormAlert>}
          <Field
            id="account-current" label="현재 비밀번호" type="password" autoComplete="current-password"
            value={current} onChange={(e) => setCurrent(e.target.value)} disabled={pwBusy}
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Field
              id="account-new" label="새 비밀번호" type="password" autoComplete="new-password"
              value={next} onChange={(e) => setNext(e.target.value)} disabled={pwBusy}
            />
            <Field
              id="account-confirm" label="새 비밀번호 확인" type="password" autoComplete="new-password"
              value={confirm} onChange={(e) => setConfirm(e.target.value)} disabled={pwBusy}
            />
          </div>
          <div className="flex justify-end">
            <button type="submit" className={primaryBtn} disabled={pwBusy}>
              {pwBusy ? <Loader2 className="w-4 h-4 animate-spin" /> : <KeyRound className="w-4 h-4" />}
              비밀번호 변경
            </button>
          </div>
        </form>
      </Card>

      <section className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-sm p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h2 className="text-sm font-bold">로그아웃</h2>
          <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">이 기기에 저장된 로그인 정보를 지웁니다.</p>
        </div>
        <button
          type="button"
          onClick={onLogout}
          className="inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg border border-rose-200 dark:border-rose-900 text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/40 text-xs font-semibold transition-colors"
        >
          <LogOut className="w-4 h-4" /> 로그아웃
        </button>
      </section>
    </div>
  );
}
