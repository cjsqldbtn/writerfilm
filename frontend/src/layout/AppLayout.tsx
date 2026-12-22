import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3, BookOpen, CalendarDays, ClipboardList, Globe2, LayoutGrid, LogOut, Menu, Moon, PenLine, PenTool, Sun, UserCog, Users, X,
  type LucideIcon,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { useNovels } from '../auth/NovelContext';

interface NavItem { to: string; label: string; icon: LucideIcon; end?: boolean }

const NAV: { group: string | null; items: NavItem[] }[] = [
  { group: null, items: [{ to: '/', label: '대시보드 (통합 요약)', icon: LayoutGrid, end: true }] },
  {
    group: '작품 및 집필',
    items: [
      { to: '/novels', label: '작품 · 회차 관리', icon: BookOpen },
      { to: '/editor', label: '집필 에디터', icon: PenTool },
      { to: '/storyboard', label: '회차별 스토리보드', icon: ClipboardList },
    ],
  },
  {
    group: '설정 관리',
    items: [
      { to: '/characters', label: '캐릭터 시트 & 양식', icon: Users },
      { to: '/world', label: '세계관 시트', icon: Globe2 },
    ],
  },
  {
    group: '일정 및 통계',
    items: [
      { to: '/calendar', label: '집필 일정 달력 & 휴식일', icon: CalendarDays },
      { to: '/stats', label: '일별·작품별 집필 통계', icon: BarChart3 },
    ],
  },
  { group: '환경 설정', items: [{ to: '/account', label: '계정 · 집필 설정', icon: UserCog }] },
];

const TITLES: Record<string, string> = {
  '/': '대시보드',
  '/novels': '작품 · 회차 관리',
  '/editor': '집필 에디터',
  '/storyboard': '회차별 스토리보드',
  '/characters': '캐릭터 시트 & 양식',
  '/world': '세계관 시트',
  '/calendar': '집필 일정 달력 & 휴식일',
  '/stats': '일별·작품별 집필 통계',
  '/account': '계정 · 집필 설정',
};

export default function AppLayout() {
  const { member, logout } = useAuth();
  const { novels, selected, select } = useNovels();
  const location = useLocation();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [dark, setDark] = useState(() => localStorage.getItem('writerfilm.theme') === 'dark');

  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark);
    localStorage.setItem('writerfilm.theme', dark ? 'dark' : 'light');
  }, [dark]);

  useEffect(() => setMobileOpen(false), [location.pathname]);

  const title = TITLES['/' + (location.pathname.split('/')[1] ?? '')] ?? '';
  const progress = selected?.progressRate ?? null;

  return (
    <div className="h-screen flex bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100 font-sans">
      {mobileOpen && <div className="fixed inset-0 bg-black/30 z-30 lg:hidden" onClick={() => setMobileOpen(false)} />}
      <aside
        className={`fixed lg:static z-40 inset-y-0 left-0 w-64 shrink-0 flex flex-col bg-white dark:bg-slate-900 border-r border-slate-200/80 dark:border-slate-800 transition-transform ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="h-14 px-4 flex items-center justify-between border-b border-slate-200/80 dark:border-slate-800">
          <span className="font-bold text-sm">✒️ 집필 관리</span>
          <button className="lg:hidden p-1" onClick={() => setMobileOpen(false)} aria-label="메뉴 닫기">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-3">
          <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800">
            <div className="text-[11px] text-slate-500 dark:text-slate-400 mb-1">현재 선택 작품</div>
            {novels.length === 0 ? (
              <button className="text-xs font-semibold text-indigo-600" onClick={() => navigate('/novels')}>
                + 첫 작품 만들기
              </button>
            ) : (
              <select
                value={selected?.novelId ?? ''}
                onChange={(e) => select(Number(e.target.value))}
                className="w-full bg-transparent font-bold text-xs focus:outline-none cursor-pointer truncate"
              >
                {novels.map((n) => (
                  <option key={n.novelId} value={n.novelId} className="dark:bg-slate-900">
                    {n.title}
                  </option>
                ))}
              </select>
            )}
            {selected && (
              <div className="mt-2.5 flex items-center gap-2">
                <div className="flex-1 h-1.5 bg-slate-200 dark:bg-slate-700 rounded-full overflow-hidden">
                  <div className="bg-indigo-600 h-full rounded-full" style={{ width: `${Math.min(progress ?? 0, 100)}%` }} />
                </div>
                <span className="text-[11px] font-bold text-indigo-600 dark:text-indigo-400">
                  {progress == null ? '목표 없음' : `${progress}%`}
                </span>
              </div>
            )}
          </div>
        </div>

        <nav className="flex-1 overflow-y-auto px-2.5 py-1.5 space-y-3">
          {NAV.map((g, i) => (
            <div key={i} className="space-y-0.5">
              {g.group && (
                <div className="px-2.5 py-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500">
                  {g.group}
                </div>
              )}
              {g.items.map(({ to, label, icon: Icon, end }) => (
                <NavLink
                  key={to}
                  to={to}
                  end={end}
                  className={({ isActive }) =>
                    `w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-xs font-medium transition-all ${
                      isActive
                        ? 'bg-indigo-50 text-indigo-700 dark:bg-indigo-950/70 dark:text-indigo-300 font-semibold'
                        : 'text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800'
                    }`
                  }
                >
                  <Icon className="w-4 h-4 shrink-0" />
                  <span className="truncate">{label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="p-3 border-t border-slate-200/80 dark:border-slate-800 space-y-2">
          <div className="flex items-center gap-2.5 p-2 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/60 dark:border-slate-800">
            <div className="w-7 h-7 rounded-lg bg-indigo-600 text-white flex items-center justify-center font-bold text-xs shrink-0">
              {member?.penName.charAt(0)}
            </div>
            <p className="flex-1 text-xs font-bold truncate">{member?.penName} 작가</p>
            <button onClick={() => setDark((d) => !d)} className="p-1.5 rounded-lg hover:bg-slate-200 dark:hover:bg-slate-700" title="다크/라이트 모드">
              {dark ? <Sun className="w-3.5 h-3.5" /> : <Moon className="w-3.5 h-3.5" />}
            </button>
            <button onClick={logout} className="p-1.5 rounded-lg hover:bg-slate-200 dark:hover:bg-slate-700" title="로그아웃">
              <LogOut className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0 overflow-hidden">
        <header className="h-14 px-4 lg:px-6 bg-white/85 dark:bg-slate-900/85 backdrop-blur-md border-b border-slate-200/80 dark:border-slate-800 flex items-center justify-between shrink-0">
          <div className="flex items-center gap-3 min-w-0">
            <button onClick={() => setMobileOpen(true)} className="lg:hidden p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="메뉴 열기">
              <Menu className="w-5 h-5" />
            </button>
            <h2 className="text-sm font-bold truncate">{title}</h2>
          </div>
          <button
            onClick={() => navigate('/editor')}
            className="px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold flex items-center gap-1.5"
          >
            <PenLine className="w-3.5 h-3.5" />
            집필실 이동
          </button>
        </header>
        <main className="flex-1 overflow-y-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
