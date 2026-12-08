import { useState } from 'react';
import { Alert, Card, List, Segmented, Space, Tag, Typography } from 'antd';
import {
  LEADERBOARD_PERIODS,
  type LeaderboardPeriod,
} from '@/features/reputation/api/leaderboardApi';
import { useLeaderboard } from '@/features/reputation/hooks/useLeaderboard';
import { useAuthStore } from '@/features/auth/state/authStore';

const MEDAL_COLORS = ['#f5a623', '#b8bcc4', '#cd7f32'];

export function LeaderboardPage() {
  const [period, setPeriod] = useState<LeaderboardPeriod>('week');
  const leaderboard = useLeaderboard(period);
  const currentUserId = useAuthStore((state) => state.user?.id);

  const entries = leaderboard.data ?? [];

  return (
    <Card
      title="排行榜"
      extra={
        <Segmented
          options={LEADERBOARD_PERIODS.map((item) => ({ label: item.label, value: item.value }))}
          value={period}
          onChange={(value) => setPeriod(value as LeaderboardPeriod)}
        />
      }
    >
      {leaderboard.isError ? (
        <Alert
          type="error"
          showIcon
          message="排行榜加载失败"
          description={leaderboard.error?.message ?? '请稍后重试'}
        />
      ) : null}
      <List
        loading={leaderboard.isPending}
        dataSource={entries}
        locale={{ emptyText: '暂无排行数据' }}
        renderItem={(entry) => {
          const isMe = currentUserId !== undefined && entry.userId === currentUserId;
          const medal = MEDAL_COLORS[entry.rank - 1];
          return (
            <List.Item>
              <Space size={16} style={{ width: '100%' }}>
                <Typography.Text
                  strong
                  style={{
                    display: 'inline-block',
                    width: 36,
                    textAlign: 'center',
                    fontSize: 16,
                    color: medal ?? undefined,
                  }}
                >
                  {entry.rank}
                </Typography.Text>
                <Space size={8} style={{ flex: 1 }}>
                  <Typography.Text strong={isMe}>{entry.displayName}</Typography.Text>
                  {entry.verified ? <Tag color="blue">已认证</Tag> : null}
                  {isMe ? <Tag color="green">我</Tag> : null}
                </Space>
                <Typography.Text type="secondary">{entry.score} 分</Typography.Text>
              </Space>
            </List.Item>
          );
        }}
      />
    </Card>
  );
}
