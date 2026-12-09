import { api } from '@/api/axios';

export interface AdminUser {
  id: number;
  maskedUsername: string;
  displayName: string;
  role: string;
  verified: boolean;
  college?: string | null;
  className?: string | null;
  createdAt: string;
}

interface AdminUserPage {
  items: AdminUser[];
  total: number;
  page: number;
  size: number;
}

export interface CreateStaffPayload {
  username: string;
  displayName: string;
  email: string;
  password: string;
  role: 'TEACHER' | 'TA';
  college?: string;
}

/** 待认证学生（GET /api/v1/admin/users?verified=false）。 */
export async function fetchPendingUsers(): Promise<AdminUser[]> {
  const res = await api.get<AdminUserPage>('/v1/admin/users', {
    params: { verified: false, page: 1, size: 50 },
  });
  return res.data.items;
}

/** 认证学生（POST /api/v1/admin/users/{id}/verify）。 */
export async function verifyUser(userId: number): Promise<void> {
  await api.post(`/v1/admin/users/${userId}/verify`);
}

/** 禁用账号并清理会话（POST /api/v1/admin/users/{id}/disable，PB-40）。 */
export async function disableUser(userId: number): Promise<void> {
  await api.post(`/v1/admin/users/${userId}/disable`);
}

/** 创建教职工账号（POST /api/v1/admin/users）。 */
export async function createStaff(payload: CreateStaffPayload): Promise<number> {
  const res = await api.post<{ id: number }>('/v1/admin/users', payload);
  return res.data.id;
}
