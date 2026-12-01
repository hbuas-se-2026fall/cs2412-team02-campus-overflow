import api from '@/api/axios';
import type { Page, QuestionDetail } from '@/api/contracts';
import { createSeedQuestions } from '@/features/question/api/mockQuestions';

export type SearchSort = 'relevance' | 'newest' | 'active' | 'hot';

export interface SearchQuery {
  q?: string;
  tag?: string;
  sort?: SearchSort;
  unanswered?: boolean;
  bounty?: boolean;
  page?: number;
  size?: number;
}

export interface SearchAuthor {
  id: number;
  displayName: string;
  role: string;
  verified: boolean;
}

export interface SearchResultItem {
  id: number;
  title: string;
  excerpt: string;
  tags: string[];
  courseId?: number;
  author: SearchAuthor;
  score: number;
  answerCount: number;
  accepted: boolean;
  bountyOpen: boolean;
  createdAt: string;
}

export const SEARCH_PAGE_SIZE = 10;

const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';
const BOUNTY_QUESTION_IDS = [2, 5, 8];

function delay(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

function toItem(source: QuestionDetail): SearchResultItem {
  return {
    id: source.id,
    title: source.title,
    excerpt: source.body.replace(/\s+/g, ' ').slice(0, 120),
    tags: source.tags,
    courseId: source.course === undefined ? undefined : source.course.id,
    author: {
      id: source.author.id,
      displayName: source.author.displayName,
      role: source.author.role,
      verified: source.author.verified,
    },
    score: source.score,
    answerCount: source.answers.length,
    accepted: source.answers.some((answer) => answer.accepted),
    bountyOpen: BOUNTY_QUESTION_IDS.includes(source.id),
    createdAt: source.createdAt,
  };
}

function matches(
  item: SearchResultItem,
  keyword: string,
  tag: string | undefined,
  unanswered: boolean,
  bounty: boolean,
): boolean {
  if (tag !== undefined && tag !== '' && !item.tags.includes(tag)) {
    return false;
  }
  if (unanswered && item.answerCount > 0) {
    return false;
  }
  if (bounty && !item.bountyOpen) {
    return false;
  }
  if (keyword === '') {
    return true;
  }
  const haystack = `${item.title} ${item.excerpt} ${item.tags.join(' ')}`.toLowerCase();
  return haystack.includes(keyword);
}

function relevanceScore(item: SearchResultItem, keyword: string): number {
  const titleHits = item.title.toLowerCase().split(keyword).length - 1;
  const tagHit = item.tags.some((tag) => tag.toLowerCase().includes(keyword)) ? 1 : 0;
  return titleHits * 3 + tagHit;
}

function sortItems(items: SearchResultItem[], sort: SearchSort, keyword: string): SearchResultItem[] {
  const sorted = [...items];
  if (sort === 'hot') {
    return sorted.sort((left, right) => right.score - left.score);
  }
  if (sort === 'active') {
    return sorted.sort(
      (left, right) =>
        right.answerCount - left.answerCount ||
        Date.parse(right.createdAt) - Date.parse(left.createdAt),
    );
  }
  if (sort === 'newest' || keyword === '') {
    return sorted.sort((left, right) => Date.parse(right.createdAt) - Date.parse(left.createdAt));
  }
  return sorted.sort(
    (left, right) =>
      relevanceScore(right, keyword) - relevanceScore(left, keyword) || right.score - left.score,
  );
}

export async function fetchSearch(query: SearchQuery): Promise<Page<SearchResultItem>> {
  const page = query.page ?? 1;
  const size = query.size ?? SEARCH_PAGE_SIZE;

  if (!USE_MOCK) {
    const response = await api.get<Page<SearchResultItem>>('/v1/search/questions', {
      params: {
        q: query.q,
        tag: query.tag,
        sort: query.sort,
        unanswered: query.unanswered,
        bounty: query.bounty,
        page,
        size,
      },
    });
    return response.data;
  }

  await delay(220);
  const keyword = (query.q ?? '').trim().toLowerCase();
  const filtered = createSeedQuestions()
    .map(toItem)
    .filter((item) =>
      matches(item, keyword, query.tag, query.unanswered === true, query.bounty === true),
    );
  const sorted = sortItems(filtered, query.sort ?? 'relevance', keyword);
  const start = (page - 1) * size;

  return {
    items: sorted.slice(start, start + size),
    total: sorted.length,
    page,
    size,
  };
}
