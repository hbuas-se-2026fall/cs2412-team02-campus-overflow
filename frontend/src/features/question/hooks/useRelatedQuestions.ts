import { useQuery } from '@tanstack/react-query';
import { fetchRelatedQuestions } from '../api/relatedApi';

export function useRelatedQuestions(questionId: number, limit: number = 5) {
  return useQuery({
    queryKey: ['questions', 'related', questionId, limit],
    queryFn: () => fetchRelatedQuestions(questionId, limit),
    enabled: questionId > 0,
  });
}
