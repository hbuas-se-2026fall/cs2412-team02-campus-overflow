import api from '@/api/axios';

const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';

export interface BadgeView {
  code: string;
  name: string;
  description: string;
  awardedAt: string;
}

export interface ReputationProfile {
  userId: number;
  displayName: string;
  reputation: number;
  availablePoints: number | null;
  frozenPoints: number | null;
  badges: BadgeView[];
}

const MOCK_PROFILE: ReputationProfile = {
  userId: 1,
  displayName: '演示用户',
  reputation: 35,
  availablePoints: 20,
  frozenPoints: 0,
  badges: [
    { code: 'FIRST_STEP', name: '初来乍到', description: '发布第一个问题或回答', awardedAt: new Date().toISOString() },
    { code: 'FIRST_ACCEPTED', name: '初次被采纳', description: '回答第一次被采纳', awardedAt: new Date().toISOString() },
  ],
};

export async function fetchReputationProfile(userId: number): Promise<ReputationProfile> {
  if (USE_MOCK) {
    await new Promise((resolve) => setTimeout(resolve, 160));
    return { ...MOCK_PROFILE, userId };
  }
  const res = await api.get<ReputationProfile>(`/v1/users/${userId}/reputation`);
  return res.data;
}
