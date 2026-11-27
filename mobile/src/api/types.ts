// Типы ответов бэкенда Qonaq (см. backend/README.md)

export type Lang = 'en' | 'zh' | 'ru' | 'kk';
export type Role = 'TOURIST' | 'HOST' | 'GUIDE' | 'ADMIN';

export interface User {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  language: Lang;
  phone?: string;
  city?: string;
  bio?: string;
  avatarUrl?: string;
  verified: boolean;
  blocked?: boolean;
  blockedReason?: string;
  payoutDetails?: string;
  emailVerified?: boolean;
}

export interface AuthResponse {
  token: string;
  user: User;
  devCode?: string | null;
}

export type PlaceType = 'NATURE' | 'CITY_SIGHT' | 'MONUMENT';

export interface Place {
  id: string;
  type: PlaceType;
  name: string;
  description?: string;
  tip?: string;
  cityId?: string;
  cityName?: string;
  region?: string;
  distanceFromCityKm?: number;
  photoUrl?: string;
  photoQuery?: string;
  unesco: boolean;
  lat: number;
  lng: number;
  parkId?: string;
}

export interface City {
  id: string;
  name: string;
  description?: string;
  lat: number;
  lng: number;
}

export type RuleCategory = 'LAW' | 'CUSTOM' | 'TABLE' | 'PRACTICAL';

export interface TravelRule {
  id: string;
  category: RuleCategory;
  isDo: boolean;
  title: string;
  body: string;
  fineMrp?: number;
  fineKzt?: number;
  repeatFineMrp?: number;
  repeatFineKzt?: number;
  legalRef?: string;
  sourceUrl?: string;
}

export interface Phrase {
  key: string;
  kk: string;
  translit: string;
  ru: string;
  en: string;
  zh: string;
  audio: string;
}

export type LoadLevel = 'LOW' | 'MEDIUM' | 'HIGH';

export interface Park {
  id: string;
  name: string;
  lat: number;
  lng: number;
  comfortCapacity: number;
  loadIndex: number;
  level: LoadLevel;
  updatedAt: string;
}

export interface ParkLoad {
  parkId: string;
  name: string;
  loadIndex: number;
  level: LoadLevel;
  trafficFactor?: number;
  bookingsCount: number;
  checkinsCount: number;
  updatedAt: string;
  trafficFromTwoGis: boolean;
  forecast: { date: string; loadIndex: number; level: LoadLevel }[];
}

export type ExperienceType = 'HOME_DINNER' | 'MASTERCLASS' | 'TOUR';

export interface ExperienceCard {
  id: string;
  type: ExperienceType;
  title: string;
  city: string;
  approxLat: number;
  approxLng: number;
  pricePerGuestTiyn: number;
  maxGuests: number;
  durationMin: number;
  languages?: string;
  photoUrl?: string;
  parkId?: string;
  ratingAvg?: number;
  ratingCount: number;
  host: { id: string; fullName: string; avatarUrl?: string; bio?: string; verified: boolean };
}

export interface Slot {
  id: string;
  startsAt: string;
  seatsTotal: number;
  seatsLeft: number;
}

export interface RouteStop {
  orderNo: number;
  title: string;
  lat: number;
  lng: number;
  placeId?: string;
  linkedExperienceId?: string;
}

export interface ExperienceDetail {
  card: ExperienceCard;
  description?: string;
  includes?: string;
  slots: Slot[];
  route: RouteStop[];
}

export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'COMPLETED' | 'CANCELLED';
export type PaymentStatus = 'PENDING' | 'HELD' | 'RELEASED' | 'PAID_OUT' | 'REFUNDED' | 'FAILED' | 'EXPIRED';
export type PaymentMethod = 'CARD' | 'ALIPAY' | 'WECHAT';

export interface Booking {
  id: string;
  experienceId: string;
  experienceTitle: string;
  experienceType: ExperienceType;
  city: string;
  startsAt: string;
  guests: number;
  amountTiyn: number;
  status: BookingStatus;
  expiresAt: string;
  paymentStatus?: PaymentStatus;
  touristId: string;
  touristName?: string;
}

export interface Payment {
  id: string;
  bookingId: string;
  method?: PaymentMethod;
  amountTiyn: number;
  refundAmountTiyn?: number;
  status: PaymentStatus;
}

export interface OfflinePack {
  booking: Booking;
  meetingPoint?: string;
  lat: number;
  lng: number;
  hostName: string;
  hostPhone?: string;
  includes?: string;
  route: { orderNo: number; title: string; lat: number; lng: number }[];
  mapBounds: { minLat: number; minLng: number; maxLat: number; maxLng: number };
  phrasebook: Phrase[];
  keyRules: TravelRule[];
  emergencyNumbers: string[];
  generatedAt: string;
}

export interface ChatMessage {
  id: string;
  senderId: string;
  mine: boolean;
  text: string;
  original: string;
  langOriginal: string;
  translated: boolean;
  createdAt: string;
}

export interface Earnings {
  paidTiyn: number;
  pendingTiyn: number;
  payouts: { id: string; bookingId: string; hostAmountTiyn: number; commissionTiyn: number; status: 'PENDING' | 'PAID' }[];
}

export interface ApiError {
  code: string;
  message: string;
}

export interface PlanSuggestion {
  placeId: string; name: string; type: PlaceType; cityName?: string; photoQuery?: string;
  bestDay: string; score: number; crowdIndex: number; weather?: string; distanceKm: number;
  reasons: string[]; holiday?: string;
}
export interface PlanHoliday { name: string; what: string; date: string; inDays: number; where: string }
export interface Plan { fromName?: string; suggestions: PlanSuggestion[]; holidays: PlanHoliday[]; aiText: string; aiUsed: boolean }
export interface ParkDay { date: string; loadIndex: number; weather?: string; score: number }
export interface ParkAdvice { parkName: string; todayIndex: number; bestDay?: ParkDay; days: ParkDay[]; aiText: string; aiUsed: boolean }

export interface HostRow { id: string; fullName: string; email: string; role: Role; city?: string; verified: boolean; blocked: boolean;
  blockedReason?: string; reports: number; experiences: number; payoutDetails?: string; alert: boolean }
export interface ReportRow { id: string; hostId: string; hostName: string; reporterName: string; experienceTitle?: string; reason: string; comment?: string; createdAt: string }
export interface ParkIssueRow { id: string; parkName?: string; type: string; comment?: string; status: string; createdAt: string }
export interface PayoutRow { id: string; bookingId: string; hostAmountTiyn: number; commissionTiyn: number; status: string }
export type ReportReason = 'RUDE' | 'NOT_AS_DESCRIBED' | 'NO_SHOW' | 'UNSAFE' | 'OTHER';
export interface NewExperience {
  type: ExperienceType; title: string; titleEn?: string; description?: string; descriptionEn?: string; city: string;
  lat: number; lng: number; meetingPoint?: string; pricePerGuestTiyn: number; maxGuests: number; durationMin: number;
  languages?: string; includes?: string; parkId?: string; photoUrl?: string;
}

export interface ReviewRow { id: string; experienceTitle: string; authorName: string; rating: number; text?: string; hidden: boolean; createdAt: string }
export interface Stats {
  tourists: number; hosts: number; bookings: number; guests: number; gmvTiyn: number;
  touristsByLanguage: { key: string; value: number }[]; guestsByCity: { key: string; value: number }[];
  parks: { name: string; loadNow?: number; loadAvg7d?: number; checkins30d: number; issuesOpen: number; trash: number; toilet: number }[];
}
