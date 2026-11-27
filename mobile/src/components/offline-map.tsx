// Офлайн-карта: контур Казахстана, города и точки мест — всё внутри приложения (~3 КБ), без интернета.
// Используется на телефоне и в вебе, когда нет сети.
import { useState } from 'react';
import { Text, View } from 'react-native';
import Svg, { Circle, G, Polygon, Text as SvgText } from 'react-native-svg';
import type { Place } from '@/api/types';
import { C } from '@/lib/theme';

// Упрощённая граница Казахстана (долгота, широта)
const BORDER: [number, number][] = [
  [46.7, 48.5], [47.5, 50.4], [50.8, 51.7], [52.6, 51.5], [55.7, 50.6], [58.4, 51.1], [61.4, 50.8], [61.0, 52.9], [60.7, 53.9],
  [65.2, 54.6], [68.9, 55.4], [70.8, 55.2], [73.4, 53.9], [76.5, 54.2], [77.8, 53.3], [80.0, 50.8], [83.4, 51.0], [85.2, 49.7],
  [87.3, 49.2], [85.5, 47.1], [83.0, 47.2], [82.3, 45.5], [80.2, 45.0], [80.4, 42.9], [78.9, 42.8], [76.0, 42.9], [74.2, 43.3],
  [71.8, 42.8], [70.9, 42.2], [69.1, 41.4], [68.6, 40.7], [66.0, 42.0], [65.8, 43.0], [61.6, 44.4], [58.6, 45.6], [56.0, 45.0],
  [55.9, 41.3], [53.0, 42.1], [52.4, 41.8], [52.8, 42.8], [51.3, 43.2], [50.3, 44.4], [51.3, 44.5], [51.0, 45.4], [53.0, 45.3],
  [53.1, 46.8], [49.1, 46.4],
];
const CITIES: [string, number, number][] = [
  ['Астана', 71.43, 51.13], ['Алматы', 76.95, 43.24], ['Шымкент', 69.59, 42.32], ['Туркестан', 68.25, 43.3],
  ['Актау', 51.16, 43.65], ['Караганда', 73.1, 49.8], ['Павлодар', 76.95, 52.29], ['Атырау', 51.92, 47.11],
  ['Актобе', 57.17, 50.28], ['Усть-Каменогорск', 82.61, 49.95], ['Кызылорда', 65.5, 44.85],
];
const COLORS: Record<string, string> = { NATURE: C.success, CITY_SIGHT: C.primary, MONUMENT: C.warning };
const W = 1000, H = 560, LNG = [45.5, 88.5], LAT = [40.2, 56];
const px = (lng: number) => ((lng - LNG[0]) / (LNG[1] - LNG[0])) * W;
const py = (lat: number) => (1 - (lat - LAT[0]) / (LAT[1] - LAT[0])) * H;

export function OfflineMap({ places, selectedId, onSelect, height, note }: {
  places: Place[]; selectedId?: string | null; onSelect: (id: string) => void; height: number; note?: string;
}) {
  const [w, setW] = useState(400);
  const r = w / W; // масштаб для радиусов точек
  return (
    <View style={{ height, backgroundColor: '#E4F0F8' }} onLayout={(e) => setW(e.nativeEvent.layout.width)}>
      <Svg width="100%" height="100%" viewBox={`0 0 ${W} ${H}`} preserveAspectRatio="xMidYMid meet">
        <Polygon points={BORDER.map(([x, y]) => `${px(x)},${py(y)}`).join(' ')} fill="#FFFFFF" stroke="#9CC3DE" strokeWidth={4} />
        {CITIES.map(([n, x, y]) => (
          <G key={n}>
            <Circle cx={px(x)} cy={py(y)} r={5} fill="#16202B" />
            <SvgText x={px(x) + 9} y={py(y) - 8} fontSize={22} fill="#4A5866" fontWeight="600">{n}</SvgText>
          </G>
        ))}
        {places.map((p) => {
          const sel = p.id === selectedId;
          return (
            <Circle key={p.id} cx={px(p.lng)} cy={py(p.lat)} r={sel ? 17 : 11} fill={COLORS[p.type]} stroke="#fff" strokeWidth={4}
              onPress={() => onSelect(p.id)} />
          );
        })}
      </Svg>
      <View style={{ position: 'absolute', left: 10, bottom: 8, backgroundColor: '#ffffffd9', borderRadius: 10, paddingHorizontal: 8, paddingVertical: 3 }}>
        <Text style={{ fontSize: 11, color: C.ink2, fontWeight: '600' }}>{note ?? '📴 Офлайн-карта · работает без интернета'}</Text>
      </View>
      {r < 0 ? null : null}
    </View>
  );
}
