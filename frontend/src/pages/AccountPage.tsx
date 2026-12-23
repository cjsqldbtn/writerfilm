import { useCallback, useEffect, useState, type FormEvent, type ReactNode } from 'react';
import { KeyRound, Loader2, LogOut, RefreshCw, Save, Target, UserCircle2, type LucideIcon } from 'lucide-react';
import { authApi } from '../api/auth';
import { errorMessage } from '../api/client';
import {
  MIN_DAILY_COUNT_MAX, MIN_DAILY_COUNT_MIN, settingsApi, type MemberSettings,
} from '../api/settings';
import { useAuth } from '../auth/AuthContext';
import { useNovels } from '../auth/NovelContext';
import Field, { FormAlert } from '../components/auth/Field';
import PresetSettingsCard from '../components/preview/PresetSettingsCard';
import AutosaveSettingsCard from '../components/account/AutosaveSettingsCard';
import BackupRestoreCard from '../components/account/BackupRestoreCard';
import EditorSettingsCard from '../components/account/EditorSettingsCard';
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

      <WritingSettingsCard />

      <EditorSettingsCard />

      <AutosaveSettingsCard />

      <PresetSettingsCard />

      <BackupRestoreCard />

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

type BoolKey = 'countSpaces' | 'includeDeadlineDay' | 'excludeWeekends';

const TOGGLES: { key: BoolKey; label: string; desc: string }[] = [
  {
    key: 'countSpaces',
    label: '공백 포함 글자 수 계산',
    desc: '켜면 띄어쓰기·줄바꿈을 포함해 글자 수를 셉니다. 변경하면 전체 원고의 글자 수를 다시 계산합니다.',
  },
  {
    key: 'includeDeadlineDay',
    label: '마감일 당일을 집필 가능일에 포함',
    desc: '켜면 마감일 당일도 일일 목표 계산의 집필 가능일로 셉니다. 끄면 마감 전날까지 완료하도록 계산합니다.',
  },
  {
    key: 'excludeWeekends',
    label: '주말 제외',
    desc: '토·일을 휴식일로 처리합니다(일정에 별도로 등록한 집필일은 예외). 변경해도 지난 날짜의 일정은 현재 상태로 고정됩니다.',
  },
];

/** 집필 목표 및 스트릭 기준 (GET/PUT /api/members/me/settings) */
function WritingSettingsCard() {
  const { reload: reloadNovels } = useNovels();
  const [saved, setSaved] = useState<MemberSettings | null>(null);
  const [minDaily, setMinDaily] = useState('');
  const [flags, setFlags] = useState<Record<BoolKey, boolean>>({
    countSpaces: true,
    includeDeadlineDay: true,
    excludeWeekends: false,
  });
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<Msg>(null);

  const apply = (s: MemberSettings) => {
    setSaved(s);
    setMinDaily(String(s.minDailyCount));
    setFlags({ countSpaces: s.countSpaces, includeDeadlineDay: s.includeDeadlineDay, excludeWeekends: s.excludeWeekends });
  };

  const load = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      apply(await settingsApi.get());
    } catch (err) {
      setLoadError(errorMessage(err, '집필 설정을 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const minDailyTrim = minDaily.trim();
  const changed =
    saved != null &&
    (minDailyTrim !== String(saved.minDailyCount) ||
      flags.countSpaces !== saved.countSpaces ||
      flags.includeDeadlineDay !== saved.includeDeadlineDay ||
      flags.excludeWeekends !== saved.excludeWeekends);

  const save = async (e: FormEvent) => {
    e.preventDefault();
    if (!saved) return;
    if (!/^\d+$/.test(minDailyTrim)) {
      return setMsg({ kind: 'error', text: '하루 최소 글자 수는 0 이상의 정수로 입력해 주세요.' });
    }
    const value = Number(minDailyTrim);
    if (value < MIN_DAILY_COUNT_MIN || value > MIN_DAILY_COUNT_MAX) {
      return setMsg({
        kind: 'error',
        text: `하루 최소 글자 수는 ${MIN_DAILY_COUNT_MIN} ~ ${MIN_DAILY_COUNT_MAX.toLocaleString('ko-KR')}자 사이여야 합니다.`,
      });
    }
    const spacesChanged = flags.countSpaces !== saved.countSpaces;
    const weekendChanged = flags.excludeWeekends !== saved.excludeWeekends;
    const notes: string[] = [];
    if (spacesChanged) notes.push('- 글자 수 기준이 바뀌어 전체 원고의 글자 수를 다시 계산합니다.');
    if (weekendChanged) notes.push('- 지난 날짜의 일정은 현재 상태로 고정되고, 오늘 이후 일정에만 적용됩니다.');
    if (notes.length > 0 && !window.confirm(`설정을 저장할까요?\n\n${notes.join('\n')}`)) return;

    setBusy(true);
    setMsg(null);
    try {
      const updated = await settingsApi.update({ minDailyCount: value, ...flags });
      apply(updated);
      setMsg({
        kind: 'success',
        text: spacesChanged ? '설정을 저장하고 전체 원고 글자 수를 다시 계산했습니다.' : '집필 설정을 저장했습니다.',
      });
      // 글자 수·일정 기준이 바뀌면 작품 진행률도 달라진다
      if (spacesChanged || weekendChanged || flags.includeDeadlineDay !== saved.includeDeadlineDay) {
        reloadNovels().catch(() => undefined);
      }
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, '집필 설정을 저장하지 못했습니다.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <Card icon={Target} title="집필 목표 및 스트릭 기준" desc="일일 목표 계산, 글자 수 집계, 스트릭 판정에 쓰이는 기준입니다.">
      {loading ? (
        <div className="py-6 flex justify-center text-slate-400">
          <Loader2 className="w-5 h-5 animate-spin" />
        </div>
      ) : loadError || !saved ? (
        <div className="py-4 text-center space-y-2">
          <p className="text-xs text-rose-600 dark:text-rose-400">{loadError ?? '집필 설정을 불러오지 못했습니다.'}</p>
          <button
            type="button"
            onClick={load}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
          </button>
        </div>
      ) : (
        <form onSubmit={save} className="space-y-4" noValidate>
          {msg && <FormAlert kind={msg.kind}>{msg.text}</FormAlert>}
          <Field
            id="settings-min-daily" label="하루 최소 글자 수 (스트릭 인정 기준)" type="number" inputMode="numeric"
            min={MIN_DAILY_COUNT_MIN} max={MIN_DAILY_COUNT_MAX} step={1}
            value={minDaily} onChange={(e) => setMinDaily(e.target.value)} disabled={busy}
            hint={`하루에 추가한 글자 수가 이 값 이상이면 집필일로 인정해 스트릭이 이어집니다. (${MIN_DAILY_COUNT_MIN} ~ ${MIN_DAILY_COUNT_MAX.toLocaleString('ko-KR')}자)`}
          />
          <div className="space-y-2">
            {TOGGLES.map((t) => (
              <label
                key={t.key}
                htmlFor={`settings-${t.key}`}
                className="flex items-start gap-3 p-3 rounded-xl border border-slate-200 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/50 cursor-pointer"
              >
                <input
                  id={`settings-${t.key}`}
                  type="checkbox"
                  className="mt-0.5 w-4 h-4 accent-indigo-600 shrink-0"
                  checked={flags[t.key]}
                  disabled={busy}
                  onChange={(e) => setFlags((f) => ({ ...f, [t.key]: e.target.checked }))}
                />
                <span>
                  <span className="block text-xs font-semibold">{t.label}</span>
                  <span className="block text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{t.desc}</span>
                </span>
              </label>
            ))}
          </div>
          <div className="flex justify-end">
            <button type="submit" className={primaryBtn} disabled={busy || !changed}>
              {busy ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
              설정 저장
            </button>
          </div>
        </form>
      )}
    </Card>
  );
}
