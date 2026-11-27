import type { ExperienceType, LoadLevel } from '@/api/types';

export const typeLabel: Record<ExperienceType, string> = {
  HOME_DINNER: 'Ужин в семье',
  MASTERCLASS: 'Мастер-класс',
  TOUR: 'Тур',
};

export const typeEmoji: Record<ExperienceType, string> = {
  HOME_DINNER: '🍲',
  MASTERCLASS: '🫓',
  TOUR: '🏔️',
};

export const typeColor: Record<ExperienceType, string> = {
  HOME_DINNER: '#FFE7C2',
  MASTERCLASS: '#EFE4FF',
  TOUR: '#D7EFF5',
};

export const levelLabel: Record<LoadLevel, string> = { LOW: 'Свободно', MEDIUM: 'Средне', HIGH: 'Много людей' };

export const formatDate = (iso: string) =>
  new Date(iso).toLocaleString('ru-RU', { weekday: 'short', day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' });

export const formatDay = (iso: string) =>
  new Date(iso).toLocaleDateString('ru-RU', { weekday: 'short', day: 'numeric' });

export const formatTime = (iso: string) => new Date(iso).toLocaleTimeString('ru-RU', { hour: '2-digit', minute: '2-digit' });

export const duration = (min: number) => (min >= 60 ? `${Math.round(min / 6) / 10} ч`.replace('.0', '') : `${min} мин`);

export const plural = (n: number, one: string, few: string, many: string) => {
  const m10 = n % 10, m100 = n % 100;
  if (m10 === 1 && m100 !== 11) return `${n} ${one}`;
  if (m10 >= 2 && m10 <= 4 && (m100 < 10 || m100 >= 20)) return `${n} ${few}`;
  return `${n} ${many}`;
};
