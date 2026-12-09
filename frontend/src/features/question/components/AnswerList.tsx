import { useState } from 'react';
import { Button, Input, List, Space, Tag, Typography } from 'antd';
import type { AnswerView } from '@/api/contracts';
import { CommentList } from './CommentList';
import { formatDateTime } from '@/shared/lib/datetime';

export interface AnswerListProps {
  answers: AnswerView[];
  canAccept?: boolean;
  onVote?: (answerId: number, value: number) => void;
  onAccept?: (answerId: number) => void;
  onComment?: (answerId: number, body: string) => Promise<void> | void;
  canDelete?: (answer: AnswerView) => boolean;
  onDelete?: (answerId: number) => void;
}

interface AnswerItemProps {
  answer: AnswerView;
  canAccept: boolean;
  onVote?: (answerId: number, value: number) => void;
  onAccept?: (answerId: number) => void;
  onComment?: (answerId: number, body: string) => Promise<void> | void;
  canDelete?: (answer: AnswerView) => boolean;
  onDelete?: (answerId: number) => void;
}

function AnswerItem({
  answer,
  canAccept,
  onVote,
  onAccept,
  onComment,
  canDelete,
  onDelete,
}: AnswerItemProps) {
  const [draft, setDraft] = useState('');
  const [busy, setBusy] = useState(false);

  const send = async () => {
    const body = draft.trim();
    if (body === '' || onComment === undefined) return;
    setBusy(true);
    try {
      await onComment(answer.id, body);
      setDraft('');
    } finally {
      setBusy(false);
    }
  };

  return (
    <List.Item key={answer.id}>
      <Space direction="vertical" size={8} style={{ width: '100%' }}>
        <Space size={8} wrap>
          <Typography.Text strong>{answer.author.displayName}</Typography.Text>
          <Tag color="gold">得分 {answer.score}</Tag>
          {answer.accepted ? <Tag color="green">已采纳</Tag> : null}
          {answer.endorsedBy === undefined ? null : <Tag color="blue">教师认证</Tag>}
          <Typography.Text type="secondary">{formatDateTime(answer.createdAt)}</Typography.Text>
          <Space size={4}>
            <Button
              size="small"
              type={answer.myVote === 1 ? 'primary' : 'default'}
              onClick={() => onVote?.(answer.id, answer.myVote === 1 ? 0 : 1)}
            >
              赞
            </Button>
            <Button
              size="small"
              danger={answer.myVote === -1}
              type={answer.myVote === -1 ? 'primary' : 'default'}
              onClick={() => onVote?.(answer.id, answer.myVote === -1 ? 0 : -1)}
            >
              踩
            </Button>
            {canAccept && !answer.accepted && onAccept !== undefined ? (
              <Button size="small" type="dashed" onClick={() => onAccept(answer.id)}>
                采纳
              </Button>
            ) : null}
            {canDelete?.(answer) ? (
              <Button size="small" danger onClick={() => onDelete?.(answer.id)}>
                下架
              </Button>
            ) : null}
          </Space>
        </Space>
        <Typography.Paragraph style={{ marginBottom: 0, whiteSpace: 'pre-wrap' }}>
          {answer.body}
        </Typography.Paragraph>
        <CommentList comments={answer.comments} emptyText="这条回答还没有评论" />
        {onComment === undefined ? null : (
          <Space.Compact style={{ width: '100%' }}>
            <Input
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              placeholder="补充一句评论（支持 @昵称）"
              maxLength={600}
              onPressEnter={send}
            />
            <Button loading={busy} onClick={send}>
              评论
            </Button>
          </Space.Compact>
        )}
      </Space>
    </List.Item>
  );
}

export function AnswerList({
  answers,
  canAccept = false,
  onVote,
  onAccept,
  onComment,
  canDelete,
  onDelete,
}: AnswerListProps) {
  if (answers.length === 0) {
    return <Typography.Text type="secondary">还没有回答，先来看看别人的思路吧。</Typography.Text>;
  }

  return (
    <List
      bordered
      dataSource={answers}
      renderItem={(answer) => (
        <AnswerItem
          key={answer.id}
          answer={answer}
          canAccept={canAccept}
          onVote={onVote}
          onAccept={onAccept}
          onComment={onComment}
          canDelete={canDelete}
          onDelete={onDelete}
        />
      )}
    />
  );
}
