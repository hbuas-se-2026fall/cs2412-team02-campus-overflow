import { useEffect } from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/state/authStore';
import { LeaderboardPage } from '@/pages/LeaderboardPage';
import { LoginPage } from '@/pages/LoginPage';
import { NewQuestionPage } from '@/pages/NewQuestionPage';
import { NotificationsPage } from '@/pages/NotificationsPage';
import { ProfilePage } from '@/pages/ProfilePage';
import { QuestionDetailPage } from '@/pages/QuestionDetailPage';
import { QuestionListPage } from '@/pages/QuestionListPage';
import { RegisterPage } from '@/pages/RegisterPage';
import { SearchPage } from '@/pages/SearchPage';
import { AppShell } from '@/shared/ui/AppShell';
import { RequireAuth } from '@/shared/ui/RequireAuth';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

function AuthBootstrap() {
  const restore = useAuthStore((state) => state.restore);
  useEffect(() => {
<<<<<<< HEAD
    if (!me) return;
    const load = () =>
      api
        .unreadCount()
        .then((r) => setUnread(r.count))
        .catch(() => undefined);
    load();
    const timer = setInterval(load, 30_000);
    return () => clearInterval(timer);
  }, [me]);

  return (
    <header className="topbar">
      <Link className="brand" to="/">
        {APP_NAME}
      </Link>
      <nav>
        <Link to="/">问题</Link>
        <Link to="/leaderboard">排行榜</Link>
        {me && (
          <Link to="/notifications">
            通知{unread > 0 && <span className="badge">{unread}</span>}
          </Link>
        )}
      </nav>
      <div className="spacer" />
      {me ? (
        <div className="user">
          <span>{me.displayName}</span>
          <span className="role">{me.role}</span>
          <button onClick={() => logout().then(() => navigate('/'))}>退出</button>
        </div>
      ) : (
        <Link className="primary" to="/login">
          登录 / 注册
        </Link>
      )}
    </header>
  );
}

function RequireAuth({ children }: { children: JSX.Element }) {
  const { me, loading } = useAuth();
  if (loading) return <p className="muted">加载中…</p>;
  return me ? children : <Navigate to="/login" replace />;
=======
    void restore();
  }, [restore]);
  return null;
>>>>>>> develop
}

export function App() {
  return (
<<<<<<< HEAD
    <BrowserRouter>
      <AuthProvider>
        <Header />
        <main>
          <Routes>
            <Route path="/" element={<QuestionListPage />} />
            <Route path="/questions/:id" element={<QuestionDetailPage />} />
            <Route
              path="/ask"
              element={
                <RequireAuth>
                  <AskPage />
                </RequireAuth>
              }
            />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/leaderboard" element={<LeaderboardPage />} />
            <Route
              path="/notifications"
              element={
                <RequireAuth>
                  <NotificationsPage />
                </RequireAuth>
              }
            />
          </Routes>
        </main>
      </AuthProvider>
    </BrowserRouter>
=======
    <QueryClientProvider client={queryClient}>
      <AuthBootstrap />
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route element={<AppShell />}>
          <Route index element={<Navigate to="/questions" replace />} />
          <Route path="/questions" element={<QuestionListPage />} />
          <Route
            path="/questions/new"
            element={
              <RequireAuth>
                <NewQuestionPage />
              </RequireAuth>
            }
          />
          <Route path="/questions/:id" element={<QuestionDetailPage />} />
          <Route path="/search" element={<SearchPage />} />
          <Route path="/leaderboard" element={<LeaderboardPage />} />
          <Route
            path="/profile"
            element={
              <RequireAuth>
                <ProfilePage />
              </RequireAuth>
            }
          />
          <Route
            path="/notifications"
            element={
              <RequireAuth>
                <NotificationsPage />
              </RequireAuth>
            }
          />
          <Route path="*" element={<Navigate to="/questions" replace />} />
        </Route>
      </Routes>
    </QueryClientProvider>
>>>>>>> develop
  );
}
