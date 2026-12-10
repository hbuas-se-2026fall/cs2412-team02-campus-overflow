import { useEffect, useState } from 'react';
import { Avatar, Badge, Button, Dropdown, Layout, Menu, Space, Typography } from 'antd';
import type { MenuProps } from 'antd';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/state/authStore';
import { useUnreadCount } from '@/features/notification/hooks/useNotifications';
import { APP_NAME } from '@/shared/lib/app';

const { Header, Sider, Content } = Layout;

export function AppShell() {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [collapsed, setCollapsed] = useState(false);
  const status = useAuthStore((state) => state.status);
  const user = useAuthStore((state) => state.user);
  const logout = useAuthStore((state) => state.logout);
  const clear = useAuthStore((state) => state.clear);
  const unreadQuery = useUnreadCount(status === 'authenticated');
  const unread = unreadQuery.data ?? 0;

  useEffect(() => {
    const onUnauthorized = (event: Event) => {
      const detail = (event as CustomEvent<{ from?: string }>).detail;
      // 会话过期：先清登录态，避免 LoginPage 看到 authenticated 又把用户弹回去
      clear();
      navigate('/login', { replace: true, state: { from: detail?.from ?? '/questions' } });
    };
    window.addEventListener('campusoverflow:unauthorized', onUnauthorized);
    return () => window.removeEventListener('campusoverflow:unauthorized', onUnauthorized);
  }, [navigate, clear]);

  const selectedKey = pathname.startsWith('/courses')
    ? '/courses'
    : pathname.startsWith('/admin')
      ? '/admin'
      : pathname.startsWith('/search')
        ? '/search'
        : pathname.startsWith('/leaderboard')
          ? '/leaderboard'
          : pathname.startsWith('/notifications')
            ? '/notifications'
            : pathname.startsWith('/questions/new')
              ? '/questions/new'
              : '/questions';

  const menuItems: MenuProps['items'] = [
    { key: '/questions', label: '问题列表' },
    { key: '/courses', label: '课程' },
    { key: '/search', label: '搜索问题' },
    { key: '/leaderboard', label: '排行榜' },
    {
      key: '/notifications',
      label: (
        <span>
          通知中心
          {unread > 0 ? <Badge count={unread} size="small" style={{ marginLeft: 8 }} /> : null}
        </span>
      ),
    },
    { key: '/questions/new', label: '我要提问' },
    ...(user?.role === 'ADMIN' ? [{ key: '/admin', label: '管理后台' }] : []),
  ];

  const userMenu: MenuProps = {
    items: [
      { key: '/profile', label: '我的主页' },
      { type: 'divider' },
      { key: 'logout', label: '退出登录' },
    ],
    onClick: async ({ key }) => {
      if (key === 'logout') {
        await logout();
        navigate('/login', { replace: true });
        return;
      }
      navigate(key);
    },
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header style={{ display: 'flex', alignItems: 'center', gap: 16, paddingInline: 24 }}>
        <Typography.Title level={4} style={{ margin: 0, color: '#fff', whiteSpace: 'nowrap' }}>
          {APP_NAME}
        </Typography.Title>
        <Typography.Text style={{ color: 'rgba(255, 255, 255, 0.65)' }}>
          校园技术问答
        </Typography.Text>
        <div style={{ flex: 1 }} />
        {status === 'authenticated' && user ? (
          <Space size={12}>
            <Button type="primary" onClick={() => navigate('/questions/new')}>
              我要提问
            </Button>
            <Dropdown menu={userMenu} placement="bottomRight">
              <Button type="text" style={{ color: '#fff' }}>
                <Space size={8}>
                  <Avatar size="small" style={{ background: '#1677ff' }}>
                    {user.displayName.slice(0, 1)}
                  </Avatar>
                  {user.displayName}
                </Space>
              </Button>
            </Dropdown>
          </Space>
        ) : (
          <Space size={12}>
            <Button onClick={() => navigate('/login')}>登录</Button>
            <Button type="primary" onClick={() => navigate('/register')}>
              注册
            </Button>
          </Space>
        )}
      </Header>
      <Layout>
        <Sider
          theme="light"
          width={208}
          collapsible
          collapsed={collapsed}
          onCollapse={setCollapsed}
        >
          <Menu
            mode="inline"
            selectedKeys={[selectedKey]}
            items={menuItems}
            style={{ height: '100%', borderInlineEnd: 0 }}
            onClick={({ key }) => navigate(key)}
          />
        </Sider>
        <Content style={{ padding: 24 }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
