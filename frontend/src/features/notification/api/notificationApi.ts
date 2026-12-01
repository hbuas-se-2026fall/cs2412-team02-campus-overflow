import api from '@/api/axios';
import type { Page } from '@/api/contracts';

export interface NotificationItem {
  id: number;
  type: string;
  title: string;
  link: string;
  read: boolean;
  createdAt: string;
}

export const NOTIFICATION_PAGE_SIZE = 10;

const USE_MOCK = (import.meta.env.VITE_USE_MOCK ?? 'true') !== 'false';
const STORAGE_KEY = 'campusoverflow.lab6.notifications';
const DAY = 24 * 60 * 60 * 1000;

let cache: NotificationItem[] | null = null;

function isoBefore(days: number): string {
  return new Date(Date.now() - days * DAY).toISOString();
}

function seeds(): NotificationItem[] {
  return [
    {
      id: 1,
      type: 'MENTION',
      title: '赵敏 在评论中提到了你：@我 这个修法要不要加到 V4 迁移里？',
      link: '/questions/1',
      read: false,
      createdAt: isoBefore(0),
    },
    {
      id: 2,
      type: 'ANSWER',
      title: '孙琪 回答了你的问题《MySQL 索引失效的常见场景有哪些？》',
      link: '/questions/9',
      read: false,
      createdAt: isoBefore(1),
    },
    {
      id: 3,
      type: 'ACCEPTED',
      title: '你的回答被采纳，声誉 +15',
      link: '/questions/2',
      read: false,
      createdAt: isoBefore(2),
    },
    {
      id: 4,
      type: 'BADGE',
      title: '获得徽章「初露锋芒」：第一个回答被采纳',
      link: '/questions/2',
      read: true,
      createdAt: isoBefore(3),
    },
    {
      id: 5,
      type: 'ENDORSED',
      title: '陈知远（教师）认证了你的回答',
      link: '/questions/8',
      read: true,
      createdAt: isoBefore(5),
    },
    {
      id: 6,
      type: 'SYSTEM',
      title: 'Sprint 3 已开始，本周请完成投票、采纳、评论与通知功能联调',
      link: '/questions',
      read: true,
      createdAt: isoBefore(7),
    },
  ];
}

function save(items: NotificationItem[]): void {
  cache = items;
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
}

function load(): NotificationItem[] {
  if (cache !== null) {
    return cache;
  }
  const raw = window.localStorage.getItem(STORAGE_KEY);
  if (raw !== null) {
    try {
      const parsed = JSON.parse(raw) as NotificationItem[];
      if (Array.isArray(parsed) && parsed.length > 0) {
        cache = parsed;
        return cache;
      }
    } catch {
      window.localStorage.removeItem(STORAGE_KEY);
    }
  }
  const initial = seeds();
  save(initial);
  return initial;
}

function delay(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

export async function fetchNotifications(
  page: number = 1,
  size: number = NOTIFICATION_PAGE_SIZE,
): Promise<Page<NotificationItem>> {
  if (!USE_MOCK) {
    const response = await api.get<Page<NotificationItem>>('/v1/notifications', {
      params: { page, size },
    });
    return response.data;
  }

  await delay(180);
  const items = load();
  const start = (page - 1) * size;
  return {
    items: items.slice(start, start + size),
    total: items.length,
    page,
    size,
  };
}

export async function fetchUnreadCount(): Promise<number> {
  if (!USE_MOCK) {
    const response = await api.get<{ count: number }>('/v1/notifications/unread-count');
    return response.data.count;
  }

  await delay(120);
  return load().filter((item) => !item.read).length;
}

export async function markNotificationRead(id: number): Promise<void> {
  if (!USE_MOCK) {
    await api.post(`/v1/notifications/${id}/read`);
    return;
  }

  await delay(120);
  save(load().map((item) => (item.id === id ? { ...item, read: true } : item)));
}

export async function markAllNotificationsRead(): Promise<number> {
  if (!USE_MOCK) {
    const response = await api.post<{ updated: number }>('/v1/notifications/read-all');
    return response.data.updated;
  }

  await delay(140);
  const items = load();
  const updated = items.filter((item) => !item.read).length;
  save(items.map((item) => ({ ...item, read: true })));
  return updated;
}
