import api from '@/api/axios';
import type { LeaderboardEntry } from '@/api/contracts';

const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';

export type LeaderboardPeriod = 'week' | 'month' | 'term' | 'all';

export const LEADERBOARD_PERIODS: { value: LeaderboardPeriod; label: string }[] = [
  { value: 'week', label: '本周' },
  { value: 'month', label: '本月' },
  { value: 'term', label: '本学期' },
  { value: 'all', label: '总榜' },
];

const BASE_ENTRIES: LeaderboardEntry[] = [
  { rank: 1, userId: 5, displayName: '小红', verified: true, score: 320 },
  { rank: 2, userId: 6, displayName: '小刚', verified: true, score: 280 },
  { rank: 3, userId: 4, displayName: '小明', verified: true, score: 245 },
  { rank: 4, userId: 9, displayName: '王老师', verified: true, score: 210 },
  { rank: 5, userId: 10, displayName: '李助教', verified: true, score: 180 },
  { rank: 6, userId: 11, displayName: '陈晓', verified: false, score: 150 },
  { rank: 7, userId: 12, displayName: '刘洋', verified: false, score: 120 },
  { rank: 8, userId: 13, displayName: '赵敏', verified: false, score: 90 },
];

const PERIOD_FACTOR: Record<LeaderboardPeriod, number> = {
  week: 0.25,
  month: 0.5,
  term: 0.8,
  all: 1,
};

function mockEntries(period: LeaderboardPeriod, limit: number): LeaderboardEntry[] {
  const factor = PERIOD_FACTOR[period];
  return BASE_ENTRIES.map((entry) => ({
    ...entry,
    score: Math.round(entry.score * factor),
  }))
    .sort((left, right) => right.score - left.score)
    .slice(0, limit)
    .map((entry, index) => ({ ...entry, rank: index + 1 }));
}

export async function fetchLeaderboard(
  period: LeaderboardPeriod,
  limit = 20,
): Promise<LeaderboardEntry[]> {
  if (USE_MOCK) {
    await new Promise((resolve) => setTimeout(resolve, 160));
    return mockEntries(period, limit);
  }
  const res = await api.get<LeaderboardEntry[]>('/v1/leaderboard', { params: { period, limit } });
  return res.data;
}
