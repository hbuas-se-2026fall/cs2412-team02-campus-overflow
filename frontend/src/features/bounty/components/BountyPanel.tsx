import { useEffect, useState } from 'react';
import {
  App as AntdApp,
  Button,
  Card,
  Form,
  InputNumber,
  Modal,
  Select,
  Space,
  Tag,
  Typography,
} from 'antd';
import { useBounty, useOpenBounty } from '../hooks/useBounty';
import type { OpenBountyInput } from '../api/bountyApi';
import { formatDateTime } from '@/shared/lib/datetime';

const STATUS_LABEL: Record<string, string> = {
  OPEN: '悬赏中',
  AWARDED: '已结算',
  EXPIRED: '已过期',
  CLOSED: '已关闭',
};

function formatRemaining(ms: number): string {
  if (ms <= 0) return '已到期';
  const total = Math.floor(ms / 1000);
  const days = Math.floor(total / 86400);
  const hours = Math.floor((total % 86400) / 3600);
  const minutes = Math.floor((total % 3600) / 60);
  const seconds = total % 60;
  const pad = (value: number) => String(value).padStart(2, '0');
  const clock = `${pad(hours)}:${pad(minutes)}:${pad(seconds)}`;
  return days > 0 ? `${days} 天 ${clock}` : clock;
}

export interface BountyPanelProps {
  questionId: number;
  canManage: boolean;
  accepted: boolean;
}

/** 悬赏面板（PB-29）：课程管理者发起悬赏，所有人可见积分与倒计时。 */
export function BountyPanel({ questionId, canManage, accepted }: BountyPanelProps) {
  const { message } = AntdApp.useApp();
  const [form] = Form.useForm<OpenBountyInput>();
  const [modalOpen, setModalOpen] = useState(false);
  const [now, setNow] = useState(() => Date.now());
  const bountyQuery = useBounty(questionId);
  const open = useOpenBounty(questionId);

  const bounty = bountyQuery.data ?? null;
  const isOpen = bounty?.status === 'OPEN';

  useEffect(() => {
    if (!isOpen) return undefined;
    const timer = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [isOpen]);

  if (bountyQuery.isPending) {
    return canManage ? <Card size="small" loading /> : null;
  }
  if (!canManage && bounty === null) return null;

  const remaining = bounty === null ? 0 : new Date(bounty.expiresAt).getTime() - now;
  const canOpen = canManage && !accepted && !isOpen;

  const submit = (values: OpenBountyInput) => {
    open.mutate(values, {
      onSuccess: () => {
        message.success('悬赏已发起，积分已冻结');
        setModalOpen(false);
        form.resetFields();
      },
      onError: (err: unknown) => {
        message.error(err instanceof Error ? err.message : '发起悬赏失败');
      },
    });
  };

  return (
    <Card
      size="small"
      title="悬赏"
      extra={
        <Tag color={isOpen ? 'gold' : bounty === null ? 'default' : 'blue'}>
          {bounty === null ? '未发起' : (STATUS_LABEL[bounty.status] ?? bounty.status)}
        </Tag>
      }
    >
      <Space direction="vertical" size={8} style={{ width: '100%' }}>
        {bounty === null ? (
          <Typography.Text type="secondary">
            {canManage ? '暂无悬赏，可为这个问题发起积分悬赏。' : '暂无悬赏。'}
          </Typography.Text>
        ) : (
          <Space size={16} wrap>
            <Typography.Text>
              悬赏积分 <Typography.Text strong>{bounty.points}</Typography.Text>
            </Typography.Text>
            <Typography.Text type="secondary">
              截止 {formatDateTime(bounty.expiresAt)}
            </Typography.Text>
            {isOpen ? (
              <Typography.Text type="warning">剩余 {formatRemaining(remaining)}</Typography.Text>
            ) : null}
            <Typography.Text type="secondary">发起人 {bounty.sponsorName}</Typography.Text>
          </Space>
        )}

        {canOpen ? (
          <Button type="primary" size="small" onClick={() => setModalOpen(true)}>
            发起悬赏
          </Button>
        ) : null}
      </Space>

      <Modal
        title="发起悬赏"
        open={modalOpen}
        onCancel={() => {
          setModalOpen(false);
          form.resetFields();
        }}
        footer={null}
        width={420}
      >
        <Form
          form={form}
          layout="vertical"
          initialValues={{ points: 50, days: 7 }}
          onFinish={submit}
        >
          <Form.Item
            label="悬赏积分"
            name="points"
            rules={[{ required: true, message: '请输入悬赏积分' }]}
          >
            <InputNumber min={10} max={500} style={{ width: '100%' }} placeholder="10–500" />
          </Form.Item>
          <Form.Item label="有效期" name="days" rules={[{ required: true }]}>
            <Select
              options={Array.from({ length: 14 }, (_, index) => ({
                value: index + 1,
                label: `${index + 1} 天`,
              }))}
            />
          </Form.Item>
          <Typography.Paragraph type="secondary" style={{ fontSize: 12 }}>
            发起时冻结积分；回答被采纳后自动结算给回答者，到期未采纳自动退回。
          </Typography.Paragraph>
          <Space>
            <Button onClick={() => setModalOpen(false)}>取消</Button>
            <Button type="primary" htmlType="submit" loading={open.isPending}>
              确认发起
            </Button>
          </Space>
        </Form>
      </Modal>
    </Card>
  );
}
