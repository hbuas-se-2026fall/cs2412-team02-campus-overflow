import { Alert, Avatar, Card, Col, Descriptions, Empty, List, Row, Space, Spin, Tag, Typography } from 'antd';
import { useAuthStore } from '@/features/auth/state/authStore';
import { useReputationProfile } from '@/features/reputation/hooks/useReputationProfile';
import { formatDateTime } from '@/shared/lib/datetime';

export function ProfilePage() {
  const user = useAuthStore((state) => state.user);
  const userId = user?.id ?? 0;
  const profile = useReputationProfile(userId);

  if (user === null) {
    return <Alert type="warning" showIcon message="请先登录后查看个人主页" />;
  }

  if (profile.isPending) {
    return (
      <div style={{ padding: 48, textAlign: 'center' }}>
        <Spin size="large" />
      </div>
    );
  }

  if (profile.isError) {
    return (
      <Alert
        type="error"
        showIcon
        message="加载个人主页失败"
        description={profile.error?.message ?? '请稍后重试'}
      />
    );
  }

  const data = profile.data;
  if (data === undefined) return null;

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Card>
        <Space size={20} align="start">
          <Avatar size={64} style={{ background: '#1677ff', fontSize: 24 }}>
            {data.displayName.slice(0, 1)}
          </Avatar>
          <Space direction="vertical" size={4}>
            <Typography.Title level={4} style={{ margin: 0 }}>
              {data.displayName}
            </Typography.Title>
            <Typography.Text type="secondary">
              {user.username}
              {user.role === undefined ? '' : ` · ${user.role}`}
            </Typography.Text>
            <Space size={8}>
              <Tag color="gold">声誉 {data.reputation}</Tag>
              {data.availablePoints === null ? null : (
                <Tag color="blue">可用积分 {data.availablePoints}</Tag>
              )}
              {data.frozenPoints === null ? null : (
                <Tag color="purple">冻结积分 {data.frozenPoints}</Tag>
              )}
            </Space>
          </Space>
        </Space>
      </Card>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={16}>
          <Card title={`我的徽章（${data.badges.length}）`}>
            {data.badges.length === 0 ? (
              <Empty description="还没有获得徽章，去提问或回答吧" />
            ) : (
              <List
                dataSource={data.badges}
                renderItem={(badge) => (
                  <List.Item>
                    <List.Item.Meta
                      avatar={<Avatar shape="square" size={48} style={{ background: '#f5a623' }}>徽</Avatar>}
                      title={
                        <Space size={8}>
                          <Typography.Text strong>{badge.name}</Typography.Text>
                          <Tag>{badge.code}</Tag>
                        </Space>
                      }
                      description={
                        <Space direction="vertical" size={2}>
                          <Typography.Text type="secondary">{badge.description}</Typography.Text>
                          <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                            获得于 {formatDateTime(badge.awardedAt)}
                          </Typography.Text>
                        </Space>
                      }
                    />
                  </List.Item>
                )}
              />
            )}
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card title="说明">
            <Descriptions column={1} size="small">
              <Descriptions.Item label="徽章来源">提问、回答被采纳、获得教师认证等行为自动发放</Descriptions.Item>
              <Descriptions.Item label="通知">获得徽章时会收到 BADGE_AWARDED 站内通知</Descriptions.Item>
              <Descriptions.Item label="数据接口">GET /api/v1/users/{'{'}userId{'}'}/reputation</Descriptions.Item>
            </Descriptions>
          </Card>
        </Col>
      </Row>
    </Space>
  );
}
