import api from '@/api/axios';
import type { QuestionDetail } from '@/api/contracts';
import { createSeedQuestions } from './mockQuestions';

export interface RelatedQuestionItem {
  id: number;
  title: string;
  answerCount: number;
  accepted: boolean;
  similarity: number;
}

const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';

function delay(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

function jaccard(left: string[], right: string[]): number {
  const rightTags = new Set(right);
  const intersection = left.filter((tag) => rightTags.has(tag)).length;
  const union = new Set([...left, ...right]).size;
  return union === 0 ? 0 : intersection / union;
}

export async function fetchRelatedQuestions(
  questionId: number,
  limit: number = 5,
): Promise<RelatedQuestionItem[]> {
  if (!USE_MOCK) {
    const response = await api.get<RelatedQuestionItem[]>(`/v1/questions/${questionId}/related`, {
      params: { limit },
    });
    return response.data;
  }

  await delay(160);
  const all: QuestionDetail[] = createSeedQuestions();
  const current = all.find((question) => question.id === questionId);
  if (current === undefined) {
    return [];
  }

  return all
    .filter((question) => question.id !== questionId)
    .map((question) => ({
      id: question.id,
      title: question.title,
      answerCount: question.answers.length,
      accepted: question.answers.some((answer) => answer.accepted),
      similarity: jaccard(current.tags, question.tags),
    }))
    .filter((item) => item.similarity > 0)
    .sort((left, right) => right.similarity - left.similarity)
    .slice(0, limit);
}
