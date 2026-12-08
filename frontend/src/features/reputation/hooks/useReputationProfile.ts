import { useQuery } from '@tanstack/react-query';
import { fetchReputationProfile } from '../api/reputationApi';

export const reputationKeys = {
  all: ['reputation'] as const,
  profile: (userId: number) => [...reputationKeys.all, 'profile', userId] as const,
};

export function useReputationProfile(userId: number) {
  return useQuery({
    queryKey: reputationKeys.profile(userId),
    queryFn: () => fetchReputationProfile(userId),
    enabled: Number.isInteger(userId) && userId > 0,
  });
}
