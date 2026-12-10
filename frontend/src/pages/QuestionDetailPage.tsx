import { useState } from 'react';
import {
  Alert,
  App as AntdApp,
  Button,
  Card,
  Col,
  Divider,
  Input,
  Popconfirm,
  Row,
  Space,
  Spin,
  Typography,
} from 'antd';
import { useNavigate, useParams } from 'react-router-dom';
import { AnswerList } from '@/features/question/components/AnswerList';
import { BountyPanel } from '@/features/bounty/components/BountyPanel';
import { CommentList } from '@/features/question/components/CommentList';
import { RelatedQuestionsCard } from '@/features/question/components/RelatedQuestionsCard';
import { TagList } from '@/features/question/components/TagList';
import { useQuestionDetail } from '@/features/question/hooks/useQuestionDetail';
import {
  useAcceptAnswer,
  useCastVote,
  useDeleteAnswer,
  useDeleteQuestion,
  usePostComment,
  useSubmitAnswer,
} from '@/features/question/hooks/useQuestionActions';
import { useAuthStore } from '@/features/auth/state/authStore';
import { formatDateTime } from '@/shared/lib/datetime';

export function QuestionDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { message, modal } = AntdApp.useApp();
  const status = useAuthStore((state) => state.status);
  const user = useAuthStore((state) => state.user);
  const isAdmin = user?.role === 'ADMIN';
  const questionId = Number(id ?? '');
  const isValidId = Number.isInteger(questionId) && questionId > 0;
  const detailQuery = useQuestionDetail(isValidId ? questionId : 0);
  const vote = useCastVote(questionId);
  const submitAnswer = useSubmitAnswer(questionId);
  const acceptAnswer = useAcceptAnswer(questionId);
  const postComment = usePostComment(questionId);
  const removeQuestion = useDeleteQuestion(questionId);
  const removeAnswer = useDeleteAnswer(questionId);
  const [answerDraft, setAnswerDraft] = useState('');
  const [commentDraft, setCommentDraft] = useState('');

  const requireLogin = (): boolean => {
    if (status === 'authenticated') return false;
    navigate('/login', { state: { from: `/questions/${questionId}` } });
    return true;
  };

  const onVoteQuestion = async (value: number) => {
    if (requireLogin()) return;
    const current = detailQuery.data?.myVote ?? 0;
    try {
      await vote.mutateAsync({
        targetType: 'QUESTION',
        targetId: questionId,
        value: current === value ? 0 : value,
      });
    } catch (err) {
      message.error(err instanceof Error ? err.message : '投票失败');
    }
  };

  const onVoteAnswer = async (answerId: number, value: number) => {
    if (requireLogin()) return;
    try {
      await vote.mutateAsync({ targetType: 'ANSWER', targetId: answerId, value });
    } catch (err) {
      message.error(err instanceof Error ? err.message : '投票失败');
    }
  };

  const onAccept = async (answerId: number) => {
    if (requireLogin()) return;
    try {
      await acceptAnswer.mutateAsync(answerId);
      message.success('已采纳该回答');
    } catch (err) {
      message.error(err instanceof Error ? err.message : '采纳失败');
    }
  };

  const onSubmitAnswer = async () => {
    if (requireLogin()) return;
    const body = answerDraft.trim();
    if (body === '') {
      message.warning('回答内容不能为空');
      return;
    }
    try {
      await submitAnswer.mutateAsync(body);
      setAnswerDraft('');
      message.success('回答已发布');
    } catch (err) {
      message.error(err instanceof Error ? err.message : '发布失败');
    }
  };

  const onCommentQuestion = async () => {
    if (requireLogin()) return;
    const body = commentDraft.trim();
    if (body === '') return;
    try {
      await postComment.mutateAsync({ targetType: 'QUESTION', targetId: questionId, body });
      setCommentDraft('');
      message.success('评论已发布');
    } catch (err) {
      message.error(err instanceof Error ? err.message : '评论失败');
    }
  };

  const onCommentAnswer = async (answerId: number, body: string) => {
    if (requireLogin()) return;
    try {
      await postComment.mutateAsync({ targetType: 'ANSWER', targetId: answerId, body });
      message.success('评论已发布');
    } catch (err) {
      message.error(err instanceof Error ? err.message : '评论失败');
    }
  };

  const onDeleteQuestion = async () => {
    try {
      await removeQuestion.mutateAsync();
      message.success('问题已下架');
      navigate('/questions');
    } catch (err) {
      message.error(err instanceof Error ? err.message : '下架失败');
    }
  };

  const onDeleteAnswer = (answerId: number) => {
    modal.confirm({
      title: '下架这条回答？',
      content: '下架后普通用户将不再看到该回答。',
      okText: '下架',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await removeAnswer.mutateAsync(answerId);
          message.success('回答已下架');
        } catch (err) {
          message.error(err instanceof Error ? err.message : '下架失败');
        }
      },
    });
  };

  if (!isValidId) {
    return (
      <Alert
        type="warning"
        showIcon
        message="问题编号不合法"
        description={`无法识别的问题编号：${id ?? '空'}`}
        action={<Button onClick={() => navigate('/questions')}>返回列表</Button>}
      />
    );
  }

  if (detailQuery.isPending) {
    return (
      <div style={{ padding: 48, textAlign: 'center' }}>
        <Spin size="large" />
      </div>
    );
  }

  if (detailQuery.isError) {
    return (
      <Alert
        type="error"
        showIcon
        message="加载问题失败"
        description={detailQuery.error?.message ?? '请稍后重试'}
        action={<Button onClick={() => navigate('/questions')}>返回列表</Button>}
      />
    );
  }

  const question = detailQuery.data;
  if (question === undefined) return null;

  return (
    <Row gutter={[16, 16]}>
      <Col xs={24} lg={17}>
        <Space direction="vertical" size={16} style={{ width: '100%' }}>
          <Space wrap>
            <Button onClick={() => navigate('/questions')}>返回列表</Button>
            <Typography.Text type="secondary">
              {question.course === undefined
                ? '未关联课程'
                : `${question.course.code} ${question.course.name}`}
            </Typography.Text>
            {question.permissions.canDelete || isAdmin ? (
              <Popconfirm
                title="下架该问题？"
                description="下架后普通用户将不再看到该问题及其回答。"
                okText="下架"
                okButtonProps={{ danger: true }}
                cancelText="取消"
                onConfirm={() => void onDeleteQuestion()}
              >
                <Button size="small" danger loading={removeQuestion.isPending}>
                  删除问题
                </Button>
              </Popconfirm>
            ) : null}
          </Space>

          <Card>
            <Space direction="vertical" size={12} style={{ width: '100%' }}>
              <Typography.Title level={3} style={{ margin: 0 }}>
                {question.title}
              </Typography.Title>
              <Space size={12} wrap>
                <TagList tags={question.tags} />
                <Typography.Text type="secondary">{question.author.displayName}</Typography.Text>
                <Typography.Text type="secondary">
                  {formatDateTime(question.createdAt)}
                </Typography.Text>
                <Typography.Text type="secondary">浏览 {question.viewCount}</Typography.Text>
                <Space size={4}>
                  <Button
                    size="small"
                    type={question.myVote === 1 ? 'primary' : 'default'}
                    onClick={() => void onVoteQuestion(1)}
                  >
                    赞 {question.score}
                  </Button>
                  <Button
                    size="small"
                    danger={question.myVote === -1}
                    type={question.myVote === -1 ? 'primary' : 'default'}
                    onClick={() => void onVoteQuestion(-1)}
                  >
                    踩
                  </Button>
                </Space>
              </Space>
              <Typography.Paragraph style={{ marginBottom: 0, whiteSpace: 'pre-wrap' }}>
                {question.body}
              </Typography.Paragraph>
            </Space>
          </Card>

          <BountyPanel
            questionId={questionId}
            canManage={question.permissions.canManage}
            accepted={question.acceptedAnswerId !== undefined && question.acceptedAnswerId !== null}
          />

          <Divider orientation="left" style={{ margin: 0 }}>
            评论（{question.comments.length}）
          </Divider>
          <CommentList comments={question.comments} emptyText="还没有评论，来说两句吧" />
          <Space.Compact style={{ width: '100%' }}>
            <Input
              value={commentDraft}
              onChange={(event) => setCommentDraft(event.target.value)}
              placeholder="对这个问题发表评论（支持 @昵称）"
              maxLength={600}
              onPressEnter={onCommentQuestion}
            />
            <Button loading={postComment.isPending} onClick={onCommentQuestion}>
              发表评论
            </Button>
          </Space.Compact>

          <Divider orientation="left" style={{ margin: 0 }}>
            全部回答（{question.answers.length}）
          </Divider>
          <AnswerList
            answers={question.answers}
            canAccept={question.permissions.canAccept}
            onVote={(answerId, value) => void onVoteAnswer(answerId, value)}
            onAccept={(answerId) => void onAccept(answerId)}
            onComment={onCommentAnswer}
            canDelete={(answer) => isAdmin || answer.author.id === user?.id}
            onDelete={onDeleteAnswer}
          />

          <Divider orientation="left" style={{ margin: 0 }}>
            写回答
          </Divider>
          <Input.TextArea
            value={answerDraft}
            onChange={(event) => setAnswerDraft(event.target.value)}
            placeholder="分享你的思路，支持 Markdown"
            autoSize={{ minRows: 4, maxRows: 12 }}
            maxLength={30000}
          />
          <Button
            type="primary"
            loading={submitAnswer.isPending}
            onClick={() => void onSubmitAnswer()}
          >
            提交回答
          </Button>
        </Space>
      </Col>
      <Col xs={24} lg={7}>
        <RelatedQuestionsCard questionId={questionId} />
      </Col>
    </Row>
  );
}
