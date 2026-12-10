import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { fetchLatestBounty, openBounty, type OpenBountyInput } from '../api/bountyApi';

export function useBounty(questionId: number) {
  return useQuery({
    queryKey: ['bounty', questionId],
    queryFn: () => fetchLatestBounty(questionId),
    enabled: questionId > 0,
    staleTime: 10_000,
  });
}

export function useOpenBounty(questionId: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (input: OpenBountyInput) => openBounty(questionId, input),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['bounty', questionId] });
    },
  });
}
