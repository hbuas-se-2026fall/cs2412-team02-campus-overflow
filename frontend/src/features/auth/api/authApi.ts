import api from '@/api/axios';

const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';

const MOCK_KEY = 'campusoverflow.auth.user';

export interface CurrentUser {
  id: number;
  username: string;
  displayName: string;
  email?: string;
  role: string;
  verified: boolean;
  college?: string | null;
  className?: string | null;
}

export interface LoginPayload {
  username: string;
  password: string;
}

export interface RegisterPayload {
  username: string;
  displayName: string;
  email: string;
  password: string;
  college?: string;
  className?: string;
}

function readMockUser(): CurrentUser | null {
  const raw = localStorage.getItem(MOCK_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as CurrentUser;
  } catch {
    return null;
  }
}

function writeMockUser(user: CurrentUser): CurrentUser {
  localStorage.setItem(MOCK_KEY, JSON.stringify(user));
  return user;
}

export function clearMockUser(): void {
  localStorage.removeItem(MOCK_KEY);
}

export async function currentUser(): Promise<CurrentUser | null> {
  if (USE_MOCK) return readMockUser();
  try {
    const res = await api.get<CurrentUser>('/v1/auth/me', { skipAuthRedirect: true });
    return res.data;
  } catch {
    return null;
  }
}

export async function login(payload: LoginPayload): Promise<CurrentUser> {
  if (USE_MOCK) {
    return writeMockUser({
      id: 1,
      username: payload.username,
      displayName: payload.username === '2023001' ? '小明' : payload.username,
      email: `${payload.username}@campus.edu.cn`,
      role: 'STUDENT',
      verified: true,
      college: '计算机工程学院',
      className: '计科2301',
    });
  }
  await api.get('/v1/auth/csrf');
  const res = await api.post<CurrentUser>('/v1/auth/login', payload);
  return res.data;
}

export async function register(payload: RegisterPayload): Promise<number> {
  if (USE_MOCK) {
    writeMockUser({
      id: 1,
      username: payload.username,
      displayName: payload.displayName,
      email: payload.email,
      role: 'STUDENT',
      verified: false,
      college: payload.college ?? null,
      className: payload.className ?? null,
    });
    return 1;
  }
  await api.get('/v1/auth/csrf');
  const res = await api.post<{ id: number }>('/v1/auth/register', payload);
  return res.data.id;
}

export async function logout(): Promise<void> {
  try {
    if (!USE_MOCK) {
      await api.post('/v1/auth/logout');
    }
  } finally {
    clearMockUser();
  }
}
