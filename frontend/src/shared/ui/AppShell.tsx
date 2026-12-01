import { useState } from 'react';
import { Badge, Button, Layout, Menu, Typography } from 'antd';
import type { MenuProps } from 'antd';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useUnreadCount } from '@/features/notification/hooks/useNotifications';
import { APP_NAME } from '@/shared/lib/app';

const { Header, Sider, Content } = Layout;

export function AppShell() {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [collapsed, setCollapsed] = useState(false);
  const unreadQuery = useUnreadCount();
  const unread = unreadQuery.data ?? 0;

  const selectedKey = pathname.startsWith('/search')
    ? '/search'
    : pathname.startsWith('/notifications')
      ? '/notifications'
      : pathname.startsWith('/questions/new')
        ? '/questions/new'
        : '/questions';

  const menuItems: MenuProps['items'] = [
    { key: '/questions', label: '问题列表' },
    { key: '/search', label: '搜索问题' },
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
  ];

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header style={{ display: 'flex', alignItems: 'center', gap: 16, paddingInline: 24 }}>
        <Typography.Title level={4} style={{ margin: 0, color: '#fff', whiteSpace: 'nowrap' }}>
          {APP_NAME}
        </Typography.Title>
        <Typography.Text style={{ color: 'rgba(255, 255, 255, 0.65)' }}>校园技术问答</Typography.Text>
        <div style={{ flex: 1 }} />
        <Button type="primary" onClick={() => navigate('/questions/new')}>
          我要提问
        </Button>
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
