import { api } from '@/api/axios';

export interface Bounty {
  id: number;
  questionId: number;
  sponsorId: number;
  sponsorName: string;
  points: number;
  status: string;
  createdAt: string;
  expiresAt: string;
  winnerId?: number | null;
  answerId?: number | null;
}

export interface OpenBountyInput {
  points: number;
  days: number;
}

/** 问题最近一次悬赏；没有悬赏时后端返回 204。 */
export async function fetchLatestBounty(questionId: number): Promise<Bounty | null> {
  const res = await api.get<Bounty>(`/v1/questions/${questionId}/bounty`, {
    validateStatus: (status) => status === 200 || status === 204,
  });
  return res.status === 204 ? null : res.data;
}

/** 课程管理者发起悬赏（POST /api/v1/questions/{id}/bounty）。 */
export async function openBounty(questionId: number, input: OpenBountyInput): Promise<number> {
  const res = await api.post<{ id: number }>(`/v1/questions/${questionId}/bounty`, input);
  return res.data.id;
}
