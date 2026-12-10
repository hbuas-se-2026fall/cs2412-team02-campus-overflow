import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../api/authApi', () => ({
    currentUser: vi.fn(),
    login: vi.fn(),
    logout: vi.fn(),
}));

import * as authApi from '../api/authApi';
import { useAuthStore } from './authStore';

const user = {
    id: 1,
    username: '2026001',
    displayName: '测试用户',
    role: 'STUDENT',
    verified: true,
};

describe('authStore', () => {
    beforeEach(() => {
        useAuthStore.setState({ status: 'anonymous', user: null });
        vi.clearAllMocks();
    });

    it('clear() 重置为 anonymous', () => {
        useAuthStore.setState({ status: 'authenticated', user });
        useAuthStore.getState().clear();
        expect(useAuthStore.getState().status).toBe('anonymous');
        expect(useAuthStore.getState().user).toBeNull();
    });

    it('login() 成功后为 authenticated', async () => {
        vi.mocked(authApi.login).mockResolvedValue(user);
        await useAuthStore.getState().login({
            username: '2026001',
            password: 'Campus2026',
        });
        expect(useAuthStore.getState().status).toBe('authenticated');
        expect(useAuthStore.getState().user?.username).toBe('2026001');
    });
});