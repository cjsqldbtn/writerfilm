import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3, BookOpen, Building2, CalendarDays, ClipboardList, Globe2, LayoutGrid, LogOut, Mail, Menu, Moon, PanelLeftClose, PanelLeftOpen, PenLine, PenTool, Sun, UserCog, Users, Wallet, X,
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
  {
    group: '출판사 관리',
    items: [
      { to: '/publishers', label: '출판사 · 계약', icon: Building2 },
      { to: '/mails', label: '메일 정리함', icon: Mail },
      { to: '/settlements', label: '정산 관리', icon: Wallet },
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
  '/publishers': '출판사 · 계약',
  '/mails': '메일 정리함',
  '/settlements': '정산 관리',
  '/account': '계정 · 집필 설정',
};

const COLLAPSED_KEY = 'writerfilm.sidebarCollapsed';

export default function AppLayout() {
  const { member, logout } = useAuth();
  const { novels, selected, select } = useNovels();
  const location = useLocation();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [dark, setDark] = useState(() => localStorage.getItem('writerfilm.theme') === 'dark');
  /** v4.5: 넓은 화면(lg 이상)에서 사이드바를 아이콘만 보이게 접는다. 모바일 서랍 메뉴는 항상 펼친 모양 */
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem(COLLAPSED_KEY) === '1');
  useEffect(() => {
    localStorage.setItem(COLLAPSED_KEY, collapsed ? '1' : '0');
  }, [collapsed]);
  /** 접힌 상태에서만 숨길 요소 (lg 이상) */
  const wide = collapsed ? 'lg:hidden' : '';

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
        className={`fixed lg:static z-40 inset-y-0 left-0 w-64 ${collapsed ? 'lg:w-16' : ''} shrink-0 flex flex-col transition-[width,transform] bg-slate-100 dark:bg-slate-925 border-r border-slate-200/80 dark:border-slate-800 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div
          className={`h-14 px-4 flex items-center justify-between border-b border-slate-200/80 dark:border-slate-800 ${
            collapsed ? 'lg:px-0 lg:justify-center' : ''
          }`}
        >
          <span className={`font-serif font-bold text-[15px] tracking-tight whitespace-nowrap ${wide}`}>집필 관리</span>
          <button className="lg:hidden p-1" onClick={() => setMobileOpen(false)} aria-label="메뉴 닫기">
            <X className="w-4 h-4" />
          </button>
          <button
            className="hidden lg:inline-flex p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
            onClick={() => setCollapsed((c) => !c)}
            aria-label={collapsed ? '사이드바 펼치기' : '사이드바 접기'}
            aria-expanded={!collapsed}
            title={collapsed ? '사이드바 펼치기' : '사이드바 접기'}
          >
            {collapsed ? <PanelLeftOpen className="w-4 h-4" /> : <PanelLeftClose className="w-4 h-4" />}
          </button>
        </div>

        {/* 접힌 상태: 현재 작품 카드 대신 작품 아이콘 (작품 관리로 이동) */}
        {collapsed && (
          <div className="hidden lg:flex justify-center py-3">
            <button
              onClick={() => navigate('/novels')}
              className="w-9 h-9 rounded-xl bg-white dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800 flex items-center justify-center text-xs font-bold text-indigo-600 dark:text-indigo-400"
              title={selected ? `현재 작품: ${selected.title}${progress == null ? '' : ` (${progress}%)`}` : '작품 관리'}
              aria-label={selected ? `현재 작품: ${selected.title}` : '작품 관리'}
            >
              {selected ? selected.title.charAt(0) : <BookOpen className="w-4 h-4" />}
            </button>
          </div>
        )}

        <div className={`p-3 ${wide}`}>
          <div className="p-3 rounded-xl bg-white dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800">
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

        <nav className={`flex-1 overflow-y-auto overflow-x-hidden px-2.5 py-1.5 space-y-3 ${collapsed ? 'lg:px-2' : ''}`}>
          {NAV.map((g, i) => (
            <div key={i} className="space-y-0.5">
              {g.group && (
                <>
                  <div className={`px-2.5 py-1.5 text-[11px] font-semibold tracking-wide text-slate-400 dark:text-slate-500 whitespace-nowrap ${wide}`}>
                    {g.group}
                  </div>
                  {collapsed && <div className="hidden lg:block mx-2 mb-1.5 border-t border-slate-200/80 dark:border-slate-800" />}
                </>
              )}
              {g.items.map(({ to, label, icon: Icon, end }) => (
                <NavLink
                  key={to}
                  to={to}
                  end={end}
                  title={collapsed ? label : undefined}
                  aria-label={collapsed ? label : undefined}
                  className={({ isActive }) =>
                    `w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-xs font-medium transition-all ${
                      collapsed ? 'lg:justify-center lg:px-0' : ''
                    } ${
                      isActive
                        ? 'bg-white text-indigo-700 ring-1 ring-slate-200 dark:bg-slate-850 dark:text-indigo-300 dark:ring-slate-800 font-semibold'
                        : 'text-slate-600 dark:text-slate-400 hover:bg-slate-200/60 dark:hover:bg-slate-850'
                    }`
                  }
                >
                  <Icon className="w-4 h-4 shrink-0" />
                  <span className={`truncate ${wide}`}>{label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="p-3 border-t border-slate-200/80 dark:border-slate-800 space-y-2">
          <div
            className={`flex items-center gap-2.5 p-2 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/60 dark:border-slate-800 ${
              collapsed ? 'lg:flex-col lg:gap-1.5 lg:p-1.5' : ''
            }`}
          >
            <div
              className="w-7 h-7 rounded-lg bg-indigo-600 text-white flex items-center justify-center font-bold text-xs shrink-0"
              title={collapsed ? `${member?.penName} 작가` : undefined}
            >
              {member?.penName.charAt(0)}
            </div>
            <p className={`flex-1 text-xs font-bold truncate ${wide}`}>{member?.penName} 작가</p>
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
        <header className="h-14 px-4 lg:px-6 bg-slate-50 dark:bg-slate-950 border-b border-slate-200/80 dark:border-slate-800 flex items-center justify-between shrink-0">
          <div className="flex items-center gap-3 min-w-0">
            <button onClick={() => setMobileOpen(true)} className="lg:hidden p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="메뉴 열기">
              <Menu className="w-5 h-5" />
            </button>
            <h2 className="font-serif text-[15px] font-bold tracking-tight truncate">{title}</h2>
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
