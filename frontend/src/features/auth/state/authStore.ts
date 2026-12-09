import { create } from 'zustand';
import {
  currentUser,
  login as loginRequest,
  logout as logoutRequest,
  type CurrentUser,
  type LoginPayload,
} from '../api/authApi';

type AuthStatus = 'loading' | 'authenticated' | 'anonymous';

interface AuthState {
  status: AuthStatus;
  user: CurrentUser | null;
  restore: () => Promise<void>;
  login: (payload: LoginPayload) => Promise<CurrentUser>;
  logout: () => Promise<void>;
  clear: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  status: 'loading',
  user: null,
  restore: async () => {
    const user = await currentUser();
    set(user ? { status: 'authenticated', user } : { status: 'anonymous', user: null });
  },
  login: async (payload) => {
    const user = await loginRequest(payload);
    set({ status: 'authenticated', user });
    return user;
  },
  logout: async () => {
    await logoutRequest();
    set({ status: 'anonymous', user: null });
  },
  clear: () => set({ status: 'anonymous', user: null }),
}));
