import { lazy, Suspense, type ReactNode } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import { NovelProvider } from './auth/NovelContext';
import AppLayout from './layout/AppLayout';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import NovelsPage from './pages/NovelsPage';
import CalendarPage from './pages/CalendarPage';
import StatsPage from './pages/StatsPage';
import AccountPage from './pages/AccountPage';

// 에디터(TipTap)는 용량이 커서 에디터 화면에 들어갈 때만 불러온다.
const EditorPage = lazy(() => import('./pages/EditorPage'));

// 2단계 화면도 들어갈 때만 불러온다.
const StoryboardPage = lazy(() => import('./pages/StoryboardPage'));
const CharactersPage = lazy(() => import('./pages/CharactersPage'));
const WorldPage = lazy(() => import('./pages/WorldPage'));

// 4단계 화면 (v4.6)
const PublishersPage = lazy(() => import('./pages/PublishersPage'));
const MailsPage = lazy(() => import('./pages/MailsPage'));
const SettlementsPage = lazy(() => import('./pages/SettlementsPage'));

function Lazy({ children }: { children: ReactNode }) {
  return <Suspense fallback={<div className="p-6 text-sm text-slate-400">불러오는 중…</div>}>{children}</Suspense>;
}

const editor = (
  <Suspense fallback={<div className="p-6 text-sm text-slate-400">에디터 불러오는 중…</div>}>
    <EditorPage />
  </Suspense>
);

export default function App() {
  const { member, loading } = useAuth();

  if (loading) {
    return <div className="h-screen flex items-center justify-center text-sm text-slate-400">불러오는 중…</div>;
  }

  if (!member) {
    return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  return (
    <NovelProvider>
      <Routes>
        <Route element={<AppLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="novels" element={<NovelsPage />} />
          <Route path="editor" element={editor} />
          <Route path="editor/:chapterId" element={editor} />
          <Route path="storyboard" element={<Lazy><StoryboardPage /></Lazy>} />
          <Route path="characters" element={<Lazy><CharactersPage /></Lazy>} />
          <Route path="world" element={<Lazy><WorldPage /></Lazy>} />
          <Route path="publishers" element={<Lazy><PublishersPage /></Lazy>} />
          <Route path="mails" element={<Lazy><MailsPage /></Lazy>} />
          <Route path="settlements" element={<Lazy><SettlementsPage /></Lazy>} />
          <Route path="calendar" element={<CalendarPage />} />
          <Route path="stats" element={<StatsPage />} />
          <Route path="account" element={<AccountPage />} />
        </Route>
        <Route path="login" element={<Navigate to="/" replace />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </NovelProvider>
  );
}
