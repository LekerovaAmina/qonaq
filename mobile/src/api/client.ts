// Клиент API Qonaq. Адрес бэкенда — в .env: EXPO_PUBLIC_API_URL=http://192.168.1.5:8080/api/v1
import type * as T from './types';

const BASE_URL = process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080/api/v1';
/** Корень сервера (для /uploads и WebSocket) */
export const SERVER_URL = BASE_URL.replace(/\/api\/v1\/?$/, '');
/** Фото с сервера: относительный путь /uploads/... → полный адрес */
export const fileUrl = (u?: string | null) => (!u ? undefined : u.startsWith('http') ? u : `${SERVER_URL}${u}`);
export const wsUrl = () => (token ? `${SERVER_URL.replace(/^http/, 'ws')}/ws?token=${encodeURIComponent(token)}` : null);

let token: string | null = null;
export const setToken = (t: string | null) => {
  token = t;
};

export class ApiRequestError extends Error {
  constructor(public status: number, public code: string, message: string) {
    super(message);
  }
}

async function request<R>(path: string, options: RequestInit = {}): Promise<R> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string>),
  };
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(`${BASE_URL}${path}`, { ...options, headers });
  if (!res.ok) {
    let err: T.ApiError = { code: 'HTTP_' + res.status, message: res.statusText };
    try {
      err = await res.json();
    } catch {}
    throw new ApiRequestError(res.status, err.code, err.message);
  }
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as R;
}

const get = <R>(path: string) => request<R>(path);
const put = <R>(path: string, body?: unknown) => request<R>(path, { method: 'PUT', body: JSON.stringify(body) });
const post = <R>(path: string, body?: unknown, headers?: Record<string, string>) =>
  request<R>(path, { method: 'POST', body: body === undefined ? undefined : JSON.stringify(body), headers });

/** Простой UUID v4 для Idempotency-Key и clientUuid офлайн-действий */
export const uuid = () =>
  'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });

/** Тиыны → "10 000 ₸" */
export const formatKzt = (tiyn: number) => `${Math.round(tiyn / 100).toLocaleString('ru-RU')} ₸`;

export const api = {
  // ---- Авторизация ----
  login: (email: string, password: string) => post<T.AuthResponse>('/auth/login', { email, password }),
  register: (data: { email: string; password: string; fullName: string; role: T.Role; language: T.Lang }) =>
    post<T.AuthResponse>('/auth/register', data),
  me: () => get<T.User>('/users/me'),

  // ---- Карта Казахстана ----
  places: (lang: T.Lang, type?: T.PlaceType, cityId?: string) => {
    const q = new URLSearchParams({ lang });
    if (type) q.set('type', type);
    if (cityId) q.set('cityId', cityId);
    return get<T.Place[]>(`/places?${q}`);
  },
  place: (id: string, lang: T.Lang) => get<T.Place>(`/places/${id}?lang=${lang}`),
  cities: (lang: T.Lang) => get<T.City[]>(`/cities?lang=${lang}`),
  cityPlaces: (cityId: string, lang: T.Lang, type?: T.PlaceType) =>
    get<T.Place[]>(`/cities/${cityId}/places?lang=${lang}${type ? `&type=${type}` : ''}`),

  // ---- Правила и разговорник ----
  rules: (lang: T.Lang, category?: T.RuleCategory) =>
    get<T.TravelRule[]>(`/rules?lang=${lang}${category ? `&category=${category}` : ''}`),
  phrasebook: () => get<T.Phrase[]>('/phrasebook'),

  // ---- Нацпарки ----
  plan: (lang: T.Lang, fromPlaceId?: string) =>
    get<T.Plan>(`/planner/next?lang=${lang}${fromPlaceId ? `&fromPlaceId=${fromPlaceId}` : ''}`),
  parkAdvice: (parkId: string, lang: T.Lang) => get<T.ParkAdvice>(`/planner/park/${parkId}?lang=${lang}`),
  parks: (lang: T.Lang) => get<T.Park[]>(`/parks?lang=${lang}`),
  parkLoad: (id: string, lang: T.Lang) => get<T.ParkLoad>(`/parks/${id}/load?lang=${lang}`),
  checkin: (parkId: string, clientUuid = uuid()) => post<void>(`/parks/${parkId}/checkins`, { clientUuid }),
  reportIssue: (parkId: string, data: { type: 'TRASH' | 'TOILET' | 'OTHER'; comment?: string; photoUrl?: string; lat?: number; lng?: number }, clientUuid = uuid()) =>
    post(`/parks/${parkId}/issues`, { clientUuid, ...data }),

  // ---- Каталог ----
  experiences: (lang: T.Lang, filters: { type?: T.ExperienceType; city?: string; parkId?: string } = {}) => {
    const q = new URLSearchParams({ lang });
    Object.entries(filters).forEach(([k, v]) => v && q.set(k, v));
    return get<T.ExperienceCard[]>(`/experiences?${q}`);
  },
  experience: (id: string, lang: T.Lang) => get<T.ExperienceDetail>(`/experiences/${id}?lang=${lang}`),
  reviews: (experienceId: string) =>
    get<{ id: string; rating: number; text?: string; authorName: string; createdAt: string }[]>(`/experiences/${experienceId}/reviews`),

  // ---- Бронь и оплата ----
  createBooking: (slotId: string, guests: number, idempotencyKey = uuid()) =>
    post<T.Booking>('/bookings', { slotId, guests }, { 'Idempotency-Key': idempotencyKey }),
  myBookings: () => get<T.Booking[]>('/bookings/my'),
  cancelBooking: (id: string) => post<T.Booking>(`/bookings/${id}/cancel`),
  completeBooking: (id: string) => post<{ bookingId: string; hostAmountTiyn: number; commissionTiyn: number }>(`/bookings/${id}/complete`),
  pay: (bookingId: string, method: T.PaymentMethod) => post<T.Payment>(`/payments/${bookingId}/pay`, { method }),
  paymentStatus: (bookingId: string) => get<T.Payment>(`/payments/${bookingId}`),
  offlinePack: (bookingId: string, lang: T.Lang) => get<T.OfflinePack>(`/bookings/${bookingId}/offline-pack?lang=${lang}`),
  myEarnings: () => get<T.Earnings>('/payouts/my'),

  // ---- Чат и отзывы ----
  messages: (bookingId: string, since?: string) =>
    get<T.ChatMessage[]>(`/chats/${bookingId}/messages${since ? `?since=${encodeURIComponent(since)}` : ''}`),
  sendMessage: (bookingId: string, text: string) => post<T.ChatMessage>(`/chats/${bookingId}/messages`, { text }),
  review: (bookingId: string, rating: number, text?: string) => post('/reviews', { bookingId, rating, text }),

  // ---- Хозяин / гид ----
  myExperiences: (lang: T.Lang) => get<T.ExperienceCard[]>(`/experiences/my?lang=${lang}`),
  createExperience: (data: T.NewExperience) => post<T.ExperienceDetail>('/experiences', data),
  addSlot: (experienceId: string, startsAt: string, seats: number) => post(`/experiences/${experienceId}/slots`, { startsAt, seats }),
  setPayout: (details: string) => put<T.User>('/users/me/payout', { details }),

  // ---- Жалобы и админка ----
  reportHost: (hostId: string, reason: T.ReportReason, experienceId?: string, comment?: string) =>
    post('/reports', { hostId, experienceId, reason, comment }),
  adminHosts: () => get<T.HostRow[]>('/admin/hosts'),
  adminReports: () => get<T.ReportRow[]>('/admin/reports'),
  adminPending: () => get<T.User[]>('/admin/verifications'),
  adminApprove: (userId: string) => post(`/admin/verifications/${userId}/approve`),
  adminBlock: (userId: string, reason?: string) => post(`/admin/users/${userId}/block`, { reason }),
  adminUnblock: (userId: string) => post(`/admin/users/${userId}/unblock`),
  adminIssues: () => get<T.ParkIssueRow[]>('/admin/issues'),
  adminResolveIssue: (id: string) => request(`/admin/issues/${id}`, { method: 'PATCH', body: JSON.stringify({ status: 'RESOLVED' }) }),

  adminPayouts: () => get<T.PayoutRow[]>('/admin/payouts'),
  adminMarkPaid: (id: string) => post(`/admin/payouts/${id}/paid`),

  // ---- Почта и пароль ----
  verifyEmail: (code: string) => post<T.User>('/auth/verify-email', { code }),
  resendCode: () => post<{ sent: boolean; devCode?: string }>('/auth/resend-code'),
  forgotPassword: (email: string) => post<{ sent: boolean; devCode?: string }>('/auth/forgot-password', { email }),
  resetPassword: (email: string, code: string, newPassword: string) => post('/auth/reset-password', { email, code, newPassword }),
  pushToken: (t: string) => post('/users/me/push-token', { token: t }),

  // ---- Анкеты: редактирование, фото ----
  updateExperience: (id: string, data: T.NewExperience) => put<T.ExperienceDetail>(`/experiences/${id}`, data),
  deleteSlot: (id: string, slotId: string) => request(`/experiences/${id}/slots/${slotId}`, { method: 'DELETE' }),
  upload: async (uri: string, mime = 'image/jpeg') => {
    const form = new FormData();
    if (uri.startsWith('blob:') || uri.startsWith('data:')) {
      const blob = await (await fetch(uri)).blob();
      form.append('file', blob, 'photo.' + (blob.type.split('/')[1] || 'jpg'));
    } else {
      form.append('file', { uri, name: 'photo.jpg', type: mime } as unknown as Blob);
    }
    const res = await fetch(`${BASE_URL}/uploads`, { method: 'POST', body: form, headers: token ? { Authorization: `Bearer ${token}` } : {} });
    if (!res.ok) { const e = await res.json().catch(() => ({})); throw new ApiRequestError(res.status, e.code ?? 'UPLOAD', e.message ?? 'Не удалось загрузить фото'); }
    return (await res.json()) as { url: string };
  },

  // ---- Админ: отзывы и статистика ----
  adminReviews: () => get<T.ReviewRow[]>('/admin/reviews'),
  adminHideReview: (id: string, hide: boolean) => post(`/admin/reviews/${id}/${hide ? 'hide' : 'unhide'}`),
  adminStats: () => get<T.Stats>('/admin/stats'),

  // ---- Переводчик ----
  translate: (text: string, from: T.Lang, to: T.Lang) => post<{ text: string | null; engine: string }>('/translate', { text, from, to }),
};

/**
 * Ждём подтверждения оплаты: опрос раз в секунду, максимум 20 секунд.
 * Возвращает итоговый платёж (HELD — успех).
 */
export async function waitForPayment(bookingId: string, timeoutMs = 20000): Promise<T.Payment> {
  const started = Date.now();
  for (;;) {
    const p = await api.paymentStatus(bookingId);
    if (p.status !== 'PENDING' || Date.now() - started > timeoutMs) return p;
    await new Promise((r) => setTimeout(r, 1000));
  }
}
