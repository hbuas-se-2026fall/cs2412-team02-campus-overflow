import { useQuery } from '@tanstack/react-query';
import { fetchLeaderboard, type LeaderboardPeriod } from '../api/leaderboardApi';

export const leaderboardKeys = {
  all: ['leaderboard'] as const,
  list: (period: LeaderboardPeriod) => [...leaderboardKeys.all, period] as const,
};

export function useLeaderboard(period: LeaderboardPeriod) {
  return useQuery({
    queryKey: leaderboardKeys.list(period),
    queryFn: () => fetchLeaderboard(period, 20),
  });
}
