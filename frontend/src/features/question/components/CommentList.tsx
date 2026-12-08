import { Space, Tag, Typography } from 'antd';
import type { CommentView } from '@/api/contracts';
import { MentionText } from '@/shared/ui/MentionText';
import { formatDateTime } from '@/shared/lib/datetime';

export interface CommentListProps {
  comments: CommentView[];
  emptyText?: string;
}

function roleLabel(role: string): string {
  if (role === 'TEACHER') {
    return '教师';
  }
  if (role === 'TA') {
    return '助教';
  }
  if (role === 'ADMIN') {
    return '管理员';
  }
  return '学生';
}

function roleColor(role: string): string {
  if (role === 'TEACHER') {
    return 'gold';
  }
  if (role === 'TA') {
    return 'blue';
  }
  return 'default';
}

export function CommentList({ comments, emptyText }: CommentListProps) {
  if (comments.length === 0) {
    return (
      <Typography.Text type="secondary" style={{ fontSize: 13 }}>
        {emptyText ?? '还没有评论'}
      </Typography.Text>
    );
  }

  return (
    <Space direction="vertical" size={8} style={{ width: '100%' }}>
      {comments.map((comment) => (
        <div key={comment.id} style={{ background: '#fafafa', borderRadius: 8, padding: '8px 12px' }}>
          <Space size={8} wrap>
            <Typography.Text strong style={{ fontSize: 13 }}>
              {comment.author.displayName}
            </Typography.Text>
            <Tag color={roleColor(comment.author.role)} style={{ marginInlineEnd: 0 }}>
              {roleLabel(comment.author.role)}
            </Tag>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>
              {formatDateTime(comment.createdAt)}
            </Typography.Text>
          </Space>
          <div style={{ marginTop: 4, fontSize: 13, whiteSpace: 'pre-wrap' }}>
            <MentionText text={comment.body} />
          </div>
        </div>
      ))}
    </Space>
  );
}
