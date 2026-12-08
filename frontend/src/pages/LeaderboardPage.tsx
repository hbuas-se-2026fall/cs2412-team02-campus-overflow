import { useState } from 'react';
import { Alert, Card, List, Segmented, Space, Tag, Typography } from 'antd';
import { LEADERBOARD_PERIODS, type LeaderboardPeriod } from '@/features/reputation/api/leaderboardApi';
import { useLeaderboard } from '@/features/reputation/hooks/useLeaderboard';
import { useAuthStore } from '@/features/auth/state/authStore';

<<<<<<< HEAD
const PERIODS = [
  ['week', '本周'],
  ['month', '本月'],
  ['term', '本学期'],
  ['all', '总榜'],
] as const;
=======
const MEDAL_COLORS = ['#f5a623', '#b8bcc4', '#cd7f32'];
>>>>>>> develop

export function LeaderboardPage() {
  const [period, setPeriod] = useState<LeaderboardPeriod>('week');
  const leaderboard = useLeaderboard(period);
  const currentUserId = useAuthStore((state) => state.user?.id);

<<<<<<< HEAD
  useEffect(() => {
    api
      .leaderboard(period)
      .then(setRows)
      .catch(() => setRows([]));
  }, [period]);

  return (
    <div className="form-page">
      <h1>声誉排行榜</h1>
      <div className="tabs">
        {PERIODS.map(([value, label]) => (
          <button
            key={value}
            className={period === value ? 'active' : ''}
            onClick={() => setPeriod(value)}
          >
            {label}
          </button>
        ))}
      </div>
      <table className="board">
        <thead>
          <tr>
            <th>名次</th>
            <th>用户</th>
            <th>声誉</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.userId}>
              <td>{r.rank}</td>
              <td>
                {r.displayName}
                {r.verified && (
                  <span className="verified" title="已认证">
                    ✔
                  </span>
                )}
              </td>
              <td>{r.score}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {rows.length === 0 && <p className="muted">这个周期还没有数据。</p>}
    </div>
=======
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
>>>>>>> develop
  );
}
