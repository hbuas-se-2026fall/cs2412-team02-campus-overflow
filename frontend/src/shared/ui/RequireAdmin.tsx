import { Spin, Result, Button } from 'antd';
import type { ReactNode } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/state/authStore';

/**
 * 仅允许 ADMIN 访问的路由守卫。
 *
 * <p>未登录 → 去登录页并带上 from；已登录但不是管理员 → 403，不暴露管理接口。</p>
 */
export function RequireAdmin({ children }: { children: ReactNode }) {
  const status = useAuthStore((state) => state.status);
  const user = useAuthStore((state) => state.user);
  const location = useLocation();
  const navigate = useNavigate();

  if (status === 'loading') {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', padding: 80 }}>
        <Spin />
      </div>
    );
  }

  if (status !== 'authenticated') {
    return (
      <Navigate to="/login" replace state={{ from: `${location.pathname}${location.search}` }} />
    );
  }

  if (user?.role !== 'ADMIN') {
    return (
      <Result
        status="403"
        title="403"
        subTitle="仅管理员可以访问管理后台。"
        extra={
          <Button type="primary" onClick={() => navigate('/questions')}>
            返回问题列表
          </Button>
        }
      />
    );
  }

  return <>{children}</>;
}
