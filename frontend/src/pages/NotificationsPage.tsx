import { useState } from 'react';
import { Alert, Badge, Button, List, Space, Tag, Typography } from 'antd';
import { useNavigate } from 'react-router-dom';
import {
  NOTIFICATION_PAGE_SIZE,
  type NotificationItem,
} from '@/features/notification/api/notificationApi';
import {
  useMarkAllNotificationsRead,
  useMarkNotificationRead,
  useNotificationList,
  useUnreadCount,
} from '@/features/notification/hooks/useNotifications';
import { formatDateTime } from '@/shared/lib/datetime';

const TYPE_LABELS: Record<string, string> = {
  MENTION: '提到我',
  ANSWER: '新回答',
  ACCEPTED: '已采纳',
  ENDORSED: '教师认证',
  BADGE: '徽章',
  SYSTEM: '系统',
};

const TYPE_COLORS: Record<string, string> = {
  MENTION: 'blue',
  ANSWER: 'green',
  ACCEPTED: 'cyan',
  ENDORSED: 'gold',
  BADGE: 'purple',
  SYSTEM: 'default',
};

export function NotificationsPage() {
  const navigate = useNavigate();
  const [page, setPage] = useState(1);
  const listQuery = useNotificationList(page, NOTIFICATION_PAGE_SIZE);
  const unreadQuery = useUnreadCount();
  const markRead = useMarkNotificationRead();
  const markAllRead = useMarkAllNotificationsRead();

<<<<<<< HEAD
  const load = () =>
    api
      .notifications()
      .then((p) => setItems(p.items))
      .catch(() => undefined);
  useEffect(() => {
    load();
  }, []);
=======
  const openNotification = (item: NotificationItem) => {
    if (!item.read) {
      markRead.mutate(item.id);
    }
    navigate(item.link);
  };

  const total = listQuery.data?.total ?? 0;
  const unread = unreadQuery.data ?? 0;
>>>>>>> develop

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Space wrap style={{ width: '100%', justifyContent: 'space-between' }}>
        <Space size={8}>
          <Typography.Title level={3} style={{ margin: 0 }}>
            通知中心
          </Typography.Title>
          {unread > 0 ? <Badge count={unread} /> : null}
        </Space>
        <Button
          onClick={() => markAllRead.mutate()}
          loading={markAllRead.isPending}
          disabled={unread === 0}
        >
          全部标为已读
        </Button>
      </Space>

      {listQuery.isError ? (
        <Alert
          type="error"
          showIcon
          message="通知加载失败"
          description={listQuery.error?.message ?? '请稍后重试'}
        />
      ) : null}

      <List
        bordered
        loading={listQuery.isFetching}
        dataSource={listQuery.data?.items ?? []}
        locale={{ emptyText: '暂时没有新通知' }}
        pagination={{
          current: page,
          pageSize: NOTIFICATION_PAGE_SIZE,
          total,
          showSizeChanger: false,
          onChange: setPage,
          showTotal: (count) => `共 ${count} 条通知`,
        }}
        renderItem={(item) => (
          <List.Item
            key={item.id}
            onClick={() => openNotification(item)}
            style={{ cursor: 'pointer', background: item.read ? '#fff' : '#f0f7ff' }}
            actions={[
              <Typography.Text key="time" type="secondary" style={{ fontSize: 12 }}>
                {formatDateTime(item.createdAt)}
              </Typography.Text>,
            ]}
          >
            <Space size={10} align="start">
              <Badge status={item.read ? 'default' : 'processing'} />
              <Space direction="vertical" size={2}>
                <Space size={8} wrap>
                  <Tag color={TYPE_COLORS[item.type] ?? 'default'} style={{ marginInlineEnd: 0 }}>
                    {TYPE_LABELS[item.type] ?? item.type}
                  </Tag>
                  {item.read ? null : (
                    <Typography.Text type="danger" style={{ fontSize: 12 }}>
                      未读
                    </Typography.Text>
                  )}
                </Space>
                <Typography.Text strong={!item.read}>{item.title}</Typography.Text>
              </Space>
            </Space>
          </List.Item>
        )}
      />
    </Space>
  );
}
