// Цвета Qonaq: светлый «стеклянный» стиль — голубой градиент, белые карточки, мягкие тени
export const C = {
  primary: '#2F8FD8',
  primary2: '#63C1EE',
  primarySoft: '#E6F3FC',
  accent: '#F5B935',
  accentSoft: '#FFF4D6',
  ink: '#16202B',
  ink2: '#6B7785',
  line: '#E3EAF1',
  bg: '#F1F5F9',
  surface: '#FFFFFF',
  glass: 'rgba(255,255,255,0.86)',
  success: '#22A06B',
  successSoft: '#E1F5EC',
  warning: '#D08A00',
  warningSoft: '#FFF2D9',
  danger: '#E0524B',
  dangerSoft: '#FDE7E6',
};

/** Градиент для главных карточек и кнопок (как на референсе) */
export const GRAD = ['#7CCBF2', '#3D9BE0'] as const;
export const GRAD_SOFT = ['#EAF6FD', '#F7FBFE'] as const;

export const R = { s: 12, m: 16, l: 22, xl: 28 };

export const shadow = {
  shadowColor: '#3D6E99',
  shadowOpacity: 0.1,
  shadowRadius: 20,
  shadowOffset: { width: 0, height: 8 },
  elevation: 4,
};

/** Цвета плиток сервисов на главной — мягкие пастельные в одной гамме */
export const TILE = {
  dinner: '#FFF1DC',
  tour: '#E3F2FC',
  master: '#EEEAFE',
  map: '#E3F5EE',
  parks: '#E6EEFD',
  rules: '#FDECEC',
  phrases: '#FFF6DA',
  bookings: '#EEF2F6',
};
