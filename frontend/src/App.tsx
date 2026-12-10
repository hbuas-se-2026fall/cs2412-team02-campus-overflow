import { useEffect } from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/state/authStore';
import { AdminPage } from '@/pages/AdminPage';
import { CoursesPage } from '@/pages/CoursesPage';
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
import { RequireAdmin } from '@/shared/ui/RequireAdmin';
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
    void restore();
  }, [restore]);
  return null;
}

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthBootstrap />
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route element={<AppShell />}>
          <Route index element={<Navigate to="/questions" replace />} />
          <Route path="/courses" element={<CoursesPage />} />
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
            path="/admin"
            element={
              <RequireAdmin>
                <AdminPage />
              </RequireAdmin>
            }
          />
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
  );
}
