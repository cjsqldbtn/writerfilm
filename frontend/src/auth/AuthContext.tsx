import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { authApi, type Member } from '../api/auth';
import { errorMessage, errorStatus, tokenStore } from '../api/client';

interface AuthState {
  member: Member | null;
  /** 토큰 확인 중 */
  loading: boolean;
  login: (loginId: string, password: string) => Promise<void>;
  logout: () => void;
  setMember: (m: Member) => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [member, setMember] = useState<Member | null>(null);
  const [loading, setLoading] = useState(true);
  /** 시작 시 토큰 확인이 401이 아닌 이유(네트워크·서버 오류)로 실패했을 때의 메시지. 토큰은 지우지 않는다. */
  const [startupError, setStartupError] = useState<string | null>(null);

  const checkToken = useCallback(() => {
    if (!tokenStore.get()) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setStartupError(null);
    authApi
      .me()
      .then(setMember)
      .catch((err) => {
        // 토큰이 무효인 경우(401)만 로그아웃한다. 401은 client.ts 인터셉터가 이미 토큰을 지운다.
        if (errorStatus(err) === 401) tokenStore.clear();
        else setStartupError(errorMessage(err, '서버에 연결할 수 없습니다.'));
      })
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    checkToken();
  }, [checkToken]);

  useEffect(() => {
    const onExpired = () => setMember(null);
    window.addEventListener('auth:expired', onExpired);
    return () => window.removeEventListener('auth:expired', onExpired);
  }, []);

  const login = useCallback(async (loginId: string, password: string) => {
    setMember(await authApi.login({ loginId, password }));
  }, []);

  const logout = useCallback(() => {
    tokenStore.clear();
    setMember(null);
    setStartupError(null);
  }, []);

  if (startupError && !member && !loading) {
    return (
      <div className="h-screen flex items-center justify-center p-6 bg-[#F8FAFC] dark:bg-slate-950">
        <div className="text-center space-y-3 max-w-sm">
          <p className="text-sm font-semibold text-red-600 dark:text-red-400">로그인 정보를 확인하지 못했습니다.</p>
          <p className="text-xs text-slate-500 dark:text-slate-400">{startupError}</p>
          <div className="flex justify-center gap-2">
            <button
              type="button"
              onClick={checkToken}
              className="px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold"
            >
              다시 시도
            </button>
            <button
              type="button"
              onClick={logout}
              className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-600 dark:text-slate-300"
            >
              다시 로그인
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <AuthContext.Provider value={{ member, loading, login, logout, setMember }}>{children}</AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
