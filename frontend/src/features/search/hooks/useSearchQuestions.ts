import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { fetchSearch, type SearchQuery } from '../api/searchApi';

export function useSearchQuestions(query: SearchQuery) {
  return useQuery({
    queryKey: ['search', 'questions', query],
    queryFn: () => fetchSearch(query),
    placeholderData: keepPreviousData,
  });
}
