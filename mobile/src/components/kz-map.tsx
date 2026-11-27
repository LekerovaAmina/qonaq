// Телефон: офлайн-карта Казахстана (без интернета и без тяжёлых библиотек карт)
import type { Place } from '@/api/types';
import { OfflineMap } from './offline-map';

export function KzMap(props: { places: Place[]; selectedId?: string | null; onSelect: (id: string) => void; height: number }) {
  return <OfflineMap {...props} note="🗺️ Карта работает офлайн · нажмите на точку" />;
}
