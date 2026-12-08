import { useState } from 'react';
import { Alert, App as AntdApp, Button, Card, Col, Divider, Input, Row, Space, Spin, Typography } from 'antd';
import { useNavigate, useParams } from 'react-router-dom';
import { AnswerList } from '@/features/question/components/AnswerList';
import { CommentList } from '@/features/question/components/CommentList';
import { RelatedQuestionsCard } from '@/features/question/components/RelatedQuestionsCard';
import { TagList } from '@/features/question/components/TagList';
import { useQuestionDetail } from '@/features/question/hooks/useQuestionDetail';
import {
  useAcceptAnswer,
  useCastVote,
  usePostComment,
  useSubmitAnswer,
} from '@/features/question/hooks/useQuestionActions';
import { useAuthStore } from '@/features/auth/state/authStore';
import { formatDateTime } from '@/shared/lib/datetime';

export function QuestionDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const status = useAuthStore((state) => state.status);
  const questionId = Number(id ?? '');
  const isValidId = Number.isInteger(questionId) && questionId > 0;
  const detailQuery = useQuestionDetail(isValidId ? questionId : 0);
  const vote = useCastVote(questionId);
  const submitAnswer = useSubmitAnswer(questionId);
  const acceptAnswer = useAcceptAnswer(questionId);
  const postComment = usePostComment(questionId);
  const [answerDraft, setAnswerDraft] = useState('');
  const [commentDraft, setCommentDraft] = useState('');

<<<<<<< HEAD
  const load = useCallback(() => {
    api
      .question(questionId)
      .then(setQ)
      .catch((e) => setError(e.message));
  }, [questionId]);

  useEffect(() => {
    load();
    api
      .related(questionId)
      .then(setRelated)
      .catch(() => undefined);
  }, [load, questionId]);

  const act = (fn: () => Promise<unknown>) =>
    fn()
      .then(load)
      .catch((e) => setError(e.message));
=======
  const requireLogin = (): boolean => {
    if (status === 'authenticated') return false;
    navigate('/login', { state: { from: `/questions/${questionId}` } });
    return true;
  };

  const onVoteQuestion = async (value: number) => {
    if (requireLogin()) return;
    const current = detailQuery.data?.myVote ?? 0;
    try {
      await vote.mutateAsync({ targetType: 'QUESTION', targetId: questionId, value: current === value ? 0 : value });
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
>>>>>>> develop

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
<<<<<<< HEAD
    <div className="layout">
      <article>
        <h1>{q.title}</h1>
        <p className="muted">
          {q.author.displayName} · {new Date(q.createdAt).toLocaleString('zh-CN')} · {q.viewCount}{' '}
          次浏览
          {q.course && <> · 课程 {q.course.name}</>}
        </p>

        <div className="post">
          <div className="votebox">
            <button
              disabled={!me}
              onClick={() => act(() => api.vote('QUESTION', q.id, q.myVote === 1 ? 0 : 1))}
            >
              ▲
            </button>
            <b>{q.score}</b>
            <button
              disabled={!me}
              onClick={() => act(() => api.vote('QUESTION', q.id, q.myVote === -1 ? 0 : -1))}
            >
              ▼
            </button>
          </div>
          <div className="body">
            {/* 正文由后端渲染并经 commonmark + OWASP Sanitizer 双重净化 */}
            <div dangerouslySetInnerHTML={{ __html: q.bodyHtml }} />
            <div className="tagrow">
              {q.tags.map((t) => (
                <span key={t} className="tag">
                  {t}
                </span>
              ))}
            </div>
            <CommentList
              comments={q.comments}
              targetType="QUESTION"
              targetId={q.id}
              onDone={load}
              canComment={!!me}
            />
            {canManage && (
              <button
                className="link"
                onClick={() => {
                  const points = Number(prompt('悬赏积分（10–500）', '50'));
                  if (points) act(() => api.bounty(q.id, points, 7));
                }}
              >
                发起悬赏
              </button>
            )}
          </div>
        </div>

        <h2>{q.answerCount} 个回答</h2>
        {q.answers.map((a) => (
          <div
            className={`post ${q.acceptedAnswerId === a.id ? 'is-accepted' : ''}`}
            key={a.id}
            id={`answer-${a.id}`}
          >
            <div className="votebox">
              <button
                disabled={!me}
                onClick={() => act(() => api.vote('ANSWER', a.id, a.myVote === 1 ? 0 : 1))}
              >
                ▲
              </button>
              <b>{a.score}</b>
              <button
                disabled={!me}
                onClick={() => act(() => api.vote('ANSWER', a.id, a.myVote === -1 ? 0 : -1))}
              >
                ▼
              </button>
              {q.acceptedAnswerId === a.id && (
                <span className="check-mark" title="已采纳">
                  ✔
                </span>
              )}
            </div>
            <div className="body">
              <div dangerouslySetInnerHTML={{ __html: a.bodyHtml }} />
              <p className="muted">
                {a.author.displayName}
                {a.endorsedBy && (
                  <span className="endorsed">教师认证 · {a.endorsedBy.displayName}</span>
                )}
                · {new Date(a.createdAt).toLocaleString('zh-CN')}
              </p>
              <div className="actions">
                {q.permissions.canAccept && !q.acceptedAnswerId && (
                  <button onClick={() => act(() => api.accept(q.id, a.id))}>采纳此回答</button>
                )}
                {canManage && !a.endorsedBy && (
                  <button onClick={() => act(() => api.endorse(a.id))}>教师认证</button>
                )}
              </div>
              <CommentList
                comments={a.comments}
                targetType="ANSWER"
                targetId={a.id}
                onDone={load}
                canComment={!!me}
              />
            </div>
          </div>
        ))}

        {me ? (
          <section className="answer-form">
            <h3>写回答</h3>
            <textarea
              rows={8}
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              placeholder="支持 Markdown，代码请使用 ``` 包裹"
            />
            <button
              className="primary"
              onClick={() =>
                act(async () => {
                  await api.answer(q.id, draft);
                  setDraft('');
                })
              }
            >
              提交回答
            </button>
          </section>
        ) : (
          <p className="muted">
            <Link to="/login">登录</Link>后可以回答与投票。
          </p>
        )}
        {error && <p className="error">{error}</p>}
      </article>

      <aside>
        <h3>相关问题</h3>
        <ul className="plain">
          {related.map((r) => (
            <li key={r.id}>
              <Link to={`/questions/${r.id}`}>{r.title}</Link>
            </li>
          ))}
          {related.length === 0 && <li className="muted">暂无</li>}
        </ul>
      </aside>
    </div>
  );
}

function CommentList({
  comments,
  targetType,
  targetId,
  onDone,
  canComment,
}: {
  comments: { id: number; author: { displayName: string }; body: string; createdAt: string }[];
  targetType: 'QUESTION' | 'ANSWER';
  targetId: number;
  onDone: () => void;
  canComment: boolean;
}) {
  const [text, setText] = useState('');
  const [open, setOpen] = useState(false);
  return (
    <div className="comments">
      {comments.map((c) => (
        <div className="comment" key={c.id}>
          <span>{c.body}</span>
          <span className="muted"> — {c.author.displayName}</span>
        </div>
      ))}
      {canComment &&
        (open ? (
          <div className="comment-form">
            <input
              value={text}
              onChange={(e) => setText(e.target.value)}
              placeholder="评论，可用 @昵称 提醒他人"
            />
            <button
              onClick={() =>
                api.comment(targetType, targetId, text).then(() => {
                  setText('');
                  setOpen(false);
                  onDone();
                })
              }
            >
              发表
            </button>
          </div>
        ) : (
          <button className="link" onClick={() => setOpen(true)}>
            添加评论
          </button>
        ))}
    </div>
=======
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
          <Button type="primary" loading={submitAnswer.isPending} onClick={() => void onSubmitAnswer()}>
            提交回答
          </Button>
        </Space>
      </Col>
      <Col xs={24} lg={7}>
        <RelatedQuestionsCard questionId={questionId} />
      </Col>
    </Row>
>>>>>>> develop
  );
}
