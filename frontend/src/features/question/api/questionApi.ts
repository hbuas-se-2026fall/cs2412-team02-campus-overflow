import type {
  AnswerView,
  CommentView,
  CreateQuestionRequest,
  CreatedResponse,
  Page,
  QuestionDetail,
  QuestionSummary,
  TagCount,
} from '@/api/contracts';
import { api } from '@/api/axios';
import { createSeedQuestions, findCourse } from './mockQuestions';

/** 默认走 mock；在 .env.local 写 VITE_USE_MOCK=false 即切真实后端 */
const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';

const STORAGE_KEY = 'campusoverflow.lab6.questions';
const CURRENT_AUTHOR = { id: 1, displayName: '我（演示账号）', role: 'STUDENT', verified: false };

export interface QuestionListQuery {
  page: number;
  pageSize: number;
  keyword?: string;
  tag?: string;
}

interface SearchHitResponse {
  questionId: number;
  title: string;
  snippet: string;
  tags: string[];
  courseId: number | null;
  author: QuestionSummary['author'];
  score: number;
  answerCount: number;
  accepted: boolean;
  bountyOpen: boolean;
  createdAt: string;
}

let cache: QuestionDetail[] | null = null;

function save(items: QuestionDetail[]): void {
  cache = items;
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
}

function load(): QuestionDetail[] {
  if (cache !== null) return cache;
  const raw = window.localStorage.getItem(STORAGE_KEY);
  if (raw !== null) {
    try {
      const parsed = JSON.parse(raw) as QuestionDetail[];
      if (Array.isArray(parsed) && parsed.length > 0) {
        cache = parsed;
        return cache;
      }
    } catch {
      window.localStorage.removeItem(STORAGE_KEY);
    }
  }
  const seeds = createSeedQuestions();
  save(seeds);
  return seeds;
}

function delay(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

function summaryOf(question: QuestionDetail): QuestionSummary {
  return {
    id: question.id,
    title: question.title,
    excerpt: question.body.replace(/\s+/g, ' ').slice(0, 120),
    tags: question.tags,
    courseId: question.course?.id,
    author: question.author,
    score: question.score,
    answerCount: question.answers.length,
    viewCount: question.viewCount,
    accepted: question.answers.some((answer) => answer.accepted),
    createdAt: question.createdAt,
  };
}

function matches(question: QuestionDetail, keyword: string, tag: string | undefined): boolean {
  if (tag !== undefined && !question.tags.includes(tag)) return false;
  if (keyword === '') return true;
  const haystack = `${question.title} ${question.body} ${question.tags.join(' ')}`.toLowerCase();
  return haystack.includes(keyword);
}

function toSummary(hit: SearchHitResponse): QuestionSummary {
  return {
    id: hit.questionId,
    title: hit.title,
    excerpt: hit.snippet,
    tags: hit.tags,
    courseId: hit.courseId ?? undefined,
    author: hit.author,
    score: hit.score,
    answerCount: hit.answerCount,
    viewCount: 0,
    accepted: hit.accepted,
    createdAt: hit.createdAt,
  };
}

export async function fetchQuestionList(query: QuestionListQuery): Promise<Page<QuestionSummary>> {
  if (USE_MOCK) {
    await delay(220);
    const keyword = (query.keyword ?? '').trim().toLowerCase();
    const filtered = load().filter((question) => matches(question, keyword, query.tag));
    const start = (query.page - 1) * query.pageSize;
    return {
      items: filtered.slice(start, start + query.pageSize).map(summaryOf),
      total: filtered.length,
      page: query.page,
      size: query.pageSize,
    };
  }
  const params = { page: query.page, size: query.pageSize };
  if ((query.keyword ?? '') !== '' || query.tag !== undefined) {
    const res = await api.get<Page<SearchHitResponse>>('/v1/search/questions', {
      params: { ...params, q: query.keyword, tag: query.tag },
    });
    return { ...res.data, items: res.data.items.map(toSummary) };
  }
  const res = await api.get<Page<QuestionSummary>>('/v1/questions', { params });
  return res.data;
}

export async function fetchQuestionDetail(id: number): Promise<QuestionDetail> {
  if (USE_MOCK) {
    await delay(180);
    const found = load().find((question) => question.id === id);
    if (found === undefined) throw new Error(`问题 #${id} 不存在或已被删除`);
    return found;
  }
  const res = await api.get<QuestionDetail>(`/v1/questions/${id}`);
  // 后端未关联课程时返回 "course": null，统一归一化为 undefined，避免详情页读取 null.code 崩溃
  return { ...res.data, course: res.data.course ?? undefined };
}

export async function fetchPopularTags(): Promise<TagCount[]> {
  if (USE_MOCK) {
    await delay(140);
    const counter = new Map<string, number>();
    for (const question of load()) {
      for (const tag of question.tags) {
        counter.set(tag, (counter.get(tag) ?? 0) + 1);
      }
    }
    return [...counter.entries()]
      .map(([name, questionCount]) => ({ name, questionCount }))
      .sort((left, right) => right.questionCount - left.questionCount)
      .slice(0, 10);
  }
  const res = await api.get<TagCount[]>('/v1/tags/popular', { params: { limit: 10 } });
  return res.data;
}

export async function createQuestion(input: CreateQuestionRequest): Promise<CreatedResponse> {
  if (USE_MOCK) {
    await delay(320);
    const items = load();
    const nextId = items.reduce((max, question) => Math.max(max, question.id), 0) + 1;
    const now = new Date().toISOString();
    const created: QuestionDetail = {
      id: nextId,
      title: input.title,
      body: input.body,
      bodyHtml: '',
      tags: input.tags,
      course: findCourse(input.courseId),
      author: CURRENT_AUTHOR,
      score: 0,
      answerCount: 0,
      viewCount: 0,
      acceptedAnswerId: undefined,
      myVote: 0,
      createdAt: now,
      updatedAt: now,
      permissions: { canEdit: true, canDelete: true, canAccept: true, canManage: false },
      comments: [],
      answers: [],
    };
    save([created, ...items]);
    return { id: created.id };
  }
  const res = await api.post<CreatedResponse>('/v1/questions', input);
  return res.data;
}

export async function castVote(
  targetType: 'QUESTION' | 'ANSWER',
  targetId: number,
  value: number,
): Promise<void> {
  if (USE_MOCK) {
    await delay(120);
    const items = load();
    save(
      items.map((question) => {
        if (targetType === 'QUESTION' && question.id === targetId) {
          return { ...question, score: question.score + (value - question.myVote), myVote: value };
        }
        const answers = question.answers.map((answer) => {
          if (targetType !== 'ANSWER' || answer.id !== targetId) return answer;
          return { ...answer, score: answer.score + (value - answer.myVote), myVote: value };
        });
        return { ...question, answers };
      }),
    );
    return;
  }
  await api.put('/v1/votes', { targetType, targetId, value });
}

export async function submitAnswer(questionId: number, body: string): Promise<{ id: number }> {
  if (USE_MOCK) {
    await delay(200);
    const items = load();
    const target = items.find((question) => question.id === questionId);
    if (target === undefined) throw new Error('问题不存在或已被删除');
    const nextId =
      items.reduce(
        (max, question) => Math.max(max, ...question.answers.map((answer) => answer.id), max),
        0,
      ) + 1;
    const now = new Date().toISOString();
    const answer: AnswerView = {
      id: nextId,
      body,
      bodyHtml: '',
      author: CURRENT_AUTHOR,
      score: 0,
      accepted: false,
      myVote: 0,
      canEdit: true,
      createdAt: now,
      updatedAt: now,
      comments: [],
    };
    save(
      items.map((question) =>
        question.id === questionId
          ? { ...question, answers: [...question.answers, answer] }
          : question,
      ),
    );
    return { id: nextId };
  }
  const res = await api.post<{ id: number }>(`/v1/questions/${questionId}/answers`, { body });
  return res.data;
}

export async function acceptAnswer(questionId: number, answerId: number): Promise<void> {
  if (USE_MOCK) {
    await delay(160);
    const items = load();
    save(
      items.map((question) =>
        question.id === questionId
          ? {
              ...question,
              acceptedAnswerId: answerId,
              answers: question.answers.map((answer) => ({
                ...answer,
                accepted: answer.id === answerId,
              })),
            }
          : question,
      ),
    );
    return;
  }
  await api.put(`/v1/questions/${questionId}/accepted-answer`, { answerId });
}

export async function postComment(
  targetType: 'QUESTION' | 'ANSWER',
  targetId: number,
  body: string,
  questionId: number,
): Promise<{ id: number }> {
  if (USE_MOCK) {
    await delay(160);
    const items = load();
    const commentId =
      items.reduce(
        (max, question) => Math.max(max, ...question.comments.map((comment) => comment.id), max),
        0,
      ) + Number(Date.now() % 100000);
    const comment: CommentView = {
      id: commentId,
      author: CURRENT_AUTHOR,
      body,
      createdAt: new Date().toISOString(),
    };
    save(
      items.map((question) => {
        if (question.id !== questionId) return question;
        if (targetType === 'QUESTION') {
          return { ...question, comments: [...question.comments, comment] };
        }
        return {
          ...question,
          answers: question.answers.map((answer) =>
            answer.id === targetId
              ? { ...answer, comments: [...answer.comments, comment] }
              : answer,
          ),
        };
      }),
    );
    return { id: commentId };
  }
  const res = await api.post<{ id: number }>('/v1/comments', { targetType, targetId, body });
  return res.data;
}

/** 删除问题（管理员或作者）：DELETE /api/v1/questions/{id}。 */
export async function deleteQuestion(questionId: number): Promise<void> {
  if (USE_MOCK) {
    await delay(120);
    save(load().filter((question) => question.id !== questionId));
    return;
  }
  await api.delete(`/v1/questions/${questionId}`);
}

/** 下架回答（管理员或作者）：DELETE /api/v1/answers/{id}。 */
export async function deleteAnswer(answerId: number): Promise<void> {
  if (USE_MOCK) {
    await delay(120);
    save(
      load().map((question) => ({
        ...question,
        answers: question.answers.filter((answer) => answer.id !== answerId),
      })),
    );
    return;
  }
  await api.delete(`/v1/answers/${answerId}`);
}
