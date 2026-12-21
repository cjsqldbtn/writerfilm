import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { Feather, Loader2, LogIn, RefreshCw, UserPlus } from 'lucide-react';
import { authApi } from '../api/auth';
import { errorMessage, errorStatus } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Field, { FormAlert } from '../components/auth/Field';
import {
  LOGIN_ID_MAX, PEN_NAME_MAX, validateLoginId, validatePassword, validatePenName,
} from '../components/auth/validation';

type Mode = 'checking' | 'statusError' | 'setup' | 'login';

const primaryBtn =
  'w-full inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-semibold shadow-sm transition-colors disabled:opacity-60 disabled:cursor-not-allowed';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [mode, setMode] = useState<Mode>('checking');
  const [statusError, setStatusError] = useState('');
  const [notice, setNotice] = useState('');

  const checkStatus = useCallback(() => {
    setMode('checking');
    authApi
      .setupStatus()
      .then((s) => setMode(s.initialized ? 'login' : 'setup'))
      .catch((e) => {
        setStatusError(errorMessage(e, '서버 상태를 확인하지 못했습니다.'));
        setMode('statusError');
      });
  }, []);

  useEffect(checkStatus, [checkStatus]);

  const onLoggedIn = () => navigate('/', { replace: true });

  return (
    <div className="min-h-screen flex items-center justify-center px-4 py-10 bg-[#F8FAFC] dark:bg-slate-950 text-slate-900 dark:text-slate-100">
      <div className="w-full max-w-sm">
        <div className="flex flex-col items-center mb-6">
          <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-indigo-600 to-violet-600 text-white flex items-center justify-center shadow-sm mb-3">
            <Feather className="w-6 h-6" />
          </div>
          <h1 className="text-lg font-bold tracking-tight">웹소설 집필 관리</h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            {mode === 'setup' ? '처음 사용하시는군요. 계정을 설정해 주세요.' : '집필 공간에 로그인하세요.'}
          </p>
        </div>

        <div className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-sm p-6">
          {mode === 'checking' && (
            <div className="py-8 flex flex-col items-center gap-2 text-sm text-slate-400">
              <Loader2 className="w-5 h-5 animate-spin" />
              서버 상태 확인 중…
            </div>
          )}

          {mode === 'statusError' && (
            <div className="space-y-4">
              <FormAlert kind="error">{statusError}</FormAlert>
              <button type="button" className={primaryBtn} onClick={checkStatus}>
                <RefreshCw className="w-4 h-4" /> 다시 시도
              </button>
            </div>
          )}

          {mode === 'setup' && (
            <SetupForm
              onDone={onLoggedIn}
              onAlreadyInitialized={(message) => {
                setNotice(message);
                setMode('login');
              }}
              login={login}
            />
          )}

          {mode === 'login' && <LoginForm notice={notice} onDone={onLoggedIn} login={login} />}
        </div>
      </div>
    </div>
  );
}

interface FormProps {
  login: (loginId: string, password: string) => Promise<void>;
  onDone: () => void;
}

function LoginForm({ login, onDone, notice }: FormProps & { notice: string }) {
  const [loginId, setLoginId] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!loginId.trim()) return setError('아이디를 입력해 주세요.');
    if (!password) return setError('비밀번호를 입력해 주세요.');
    setError('');
    setBusy(true);
    try {
      await login(loginId.trim(), password);
      onDone();
    } catch (err) {
      setError(errorMessage(err, '로그인에 실패했습니다.'));
      setBusy(false);
    }
  };

  return (
    <form onSubmit={submit} className="space-y-4" noValidate>
      <h2 className="text-sm font-bold">로그인</h2>
      {notice && !error && <FormAlert kind="success">{notice}</FormAlert>}
      {error && <FormAlert kind="error">{error}</FormAlert>}
      <Field
        id="login-id" label="아이디" autoComplete="username" autoFocus
        value={loginId} onChange={(e) => setLoginId(e.target.value)} disabled={busy}
      />
      <Field
        id="login-password" label="비밀번호" type="password" autoComplete="current-password"
        value={password} onChange={(e) => setPassword(e.target.value)} disabled={busy}
      />
      <button type="submit" className={primaryBtn} disabled={busy}>
        {busy ? <Loader2 className="w-4 h-4 animate-spin" /> : <LogIn className="w-4 h-4" />}
        로그인
      </button>
    </form>
  );
}

function SetupForm({ login, onDone, onAlreadyInitialized }: FormProps & { onAlreadyInitialized: (message: string) => void }) {
  const [loginId, setLoginId] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [penName, setPenName] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const invalid = validateLoginId(loginId) ?? validatePassword(password, confirm) ?? validatePenName(penName);
    if (invalid) return setError(invalid);
    setError('');
    setBusy(true);
    const id = loginId.trim();
    try {
      await authApi.setup({ loginId: id, password, penName: penName.trim() });
    } catch (err) {
      if (errorStatus(err) === 409) return onAlreadyInitialized('이미 계정이 설정되어 있습니다. 로그인해 주세요.');
      setError(errorMessage(err, '계정 설정에 실패했습니다.'));
      setBusy(false);
      return;
    }
    try {
      await login(id, password);
      onDone();
    } catch {
      // 계정은 만들어졌으므로 로그인 화면으로 넘긴다
      onAlreadyInitialized('계정이 설정되었습니다. 로그인해 주세요.');
    }
  };

  return (
    <form onSubmit={submit} className="space-y-4" noValidate>
      <div>
        <h2 className="text-sm font-bold">최초 계정 설정</h2>
        <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">
          개인 집필용 시스템이라 회원가입 없이 계정을 한 번만 설정합니다.
        </p>
      </div>
      {error && <FormAlert kind="error">{error}</FormAlert>}
      <Field
        id="setup-id" label="아이디" autoComplete="username" autoFocus maxLength={LOGIN_ID_MAX}
        value={loginId} onChange={(e) => setLoginId(e.target.value)} disabled={busy}
        hint="50자(50바이트) 이하"
      />
      <Field
        id="setup-password" label="비밀번호" type="password" autoComplete="new-password"
        value={password} onChange={(e) => setPassword(e.target.value)} disabled={busy}
        hint="8자 이상"
      />
      <Field
        id="setup-confirm" label="비밀번호 확인" type="password" autoComplete="new-password"
        value={confirm} onChange={(e) => setConfirm(e.target.value)} disabled={busy}
      />
      <Field
        id="setup-penname" label="필명" maxLength={PEN_NAME_MAX}
        value={penName} onChange={(e) => setPenName(e.target.value)} disabled={busy}
        hint="최대 20바이트 (영문 20자, 한글 약 6자)"
      />
      <button type="submit" className={primaryBtn} disabled={busy}>
        {busy ? <Loader2 className="w-4 h-4 animate-spin" /> : <UserPlus className="w-4 h-4" />}
        계정 만들고 시작하기
      </button>
    </form>
  );
}
