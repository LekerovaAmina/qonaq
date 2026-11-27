import { useCallback, useEffect, useMemo, useState } from 'react';
import { useLocalSearchParams } from 'expo-router';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { api } from '@/api/client';
import type { Place, PlaceType } from '@/api/types';
import { KzMap } from '@/components/kz-map';
import { PlacePhoto } from '@/components/place-photo';
import { Badge, Body, Button, Caption, Chips, ErrorBox, go, H2, Loading, Notice, Row, Small, TabBar } from '@/components/q';
import { storage, useAuth } from '@/lib/auth';
import { C, shadow } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

const TYPES = [
  { key: 'ALL', label: 'Всё' },
  { key: 'NATURE', label: '🏔️ Природа' },
  { key: 'CITY_SIGHT', label: '🏙️ Города' },
  { key: 'MONUMENT', label: '🏛️ Памятники' },
];
const TYPE_NAME: Record<PlaceType, string> = { NATURE: 'Природа', CITY_SIGHT: 'Место в городе', MONUMENT: 'Исторический памятник' };
const TYPE_EMOJI: Record<PlaceType, string> = { NATURE: '🏔️', CITY_SIGHT: '🏙️', MONUMENT: '🏛️' };

export default function MapScreen() {
  const { lang } = useAuth();
  const params = useLocalSearchParams<{ type?: string; place?: string }>();
  const [type, setType] = useState(params.type ?? 'ALL');
  const [cityId, setCityId] = useState('ALL');
  const [selected, setSelected] = useState<string | null>(params.place ?? null);
  useEffect(() => { if (params.place) setSelected(params.place); if (params.type) setType(params.type); }, [params.place, params.type]);
  // Места кэшируем на телефоне — карта и список работают без интернета
  const places = useApi(async () => {
    const key = `qonaq.places.${lang}`;
    try { const d = await api.places(lang); storage.setJson(key, d); return d; }
    catch (e) { const c = storage.getJson<Place[]>(key); if (c) return c; throw e; }
  }, [lang]);
  const cities = useApi(() => api.cities(lang), [lang]);
  const parks = useApi(() => api.parks(lang), [lang]);

  const shown = useMemo(() => (places.data ?? []).filter((p) =>
    (type === 'ALL' || p.type === type) && (cityId === 'ALL' || p.cityId === cityId)), [places.data, type, cityId]);
  const place = shown.find((p) => p.id === selected) ?? null;
  const onSelect = useCallback((id: string) => setSelected(id), []);

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <View style={s.top}>
        <H2>Карта Казахстана</H2>
        <Chips items={TYPES} value={type} onChange={(k) => { setType(k); setSelected(null); }} />
        <Chips
          items={[{ key: 'ALL', label: 'Все города' }, ...(cities.data ?? []).map((c) => ({ key: c.id, label: c.name }))]}
          value={cityId}
          onChange={(k) => { setCityId(k); setSelected(null); }}
        />
      </View>
      {places.loading ? <Loading /> : places.error ? <View style={{ padding: 20 }}><ErrorBox error={places.error} onRetry={places.reload} /></View> : (
        <>
          <KzMap places={shown} selectedId={selected} onSelect={onSelect} height={260} />
          <ScrollView style={{ flex: 1 }} contentContainerStyle={{ padding: 16, gap: 10 }}>
            {place ? <PlaceSheet place={place} parkLevel={parks.data?.find((pk) => pk.id === place.parkId)} onClose={() => setSelected(null)} onCity={(id) => { setCityId(id); setSelected(null); }} /> : (
              <>
                <Caption>{shown.length} МЕСТ · фото: Википедия</Caption>
                {shown.map((p) => (
                  <Pressable key={p.id} onPress={() => setSelected(p.id)} style={s.row}>
                    <PlacePhoto query={p.photoQuery} url={p.photoUrl} emoji={TYPE_EMOJI[p.type]} width={160} style={s.icon} />
                    <View style={{ flex: 1 }}>
                      <Text style={{ fontWeight: '700', color: C.ink }}>{p.name}{p.unesco ? '  · ЮНЕСКО' : ''}</Text>
                      <Small numberOfLines={1}>{p.cityName ?? p.region}{p.distanceFromCityKm ? ` · ${p.distanceFromCityKm} км` : ''}</Small>
                    </View>
                    <Text style={{ color: C.ink2 }}>›</Text>
                  </Pressable>
                ))}
              </>
            )}
          </ScrollView>
        </>
      )}
      <TabBar />
    </View>
  );
}

function PlaceSheet({ place, parkLevel, onClose, onCity }: {
  place: Place; parkLevel?: { loadIndex: number; level: 'LOW' | 'MEDIUM' | 'HIGH' }; onClose: () => void; onCity: (id: string) => void;
}) {
  return (
    <View style={s.sheet}>
      <PlacePhoto query={place.photoQuery} url={place.photoUrl} emoji={TYPE_EMOJI[place.type]} width={640} style={s.hero} />
      <Row style={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
        <View style={{ flex: 1, gap: 4 }}>
          <H2>{place.name}</H2>
          <Small>{TYPE_NAME[place.type]} · {place.region}{place.distanceFromCityKm ? ` · ${place.distanceFromCityKm} км от ${place.cityName}` : ''}</Small>
        </View>
        <Pressable onPress={onClose} style={s.close}><Text style={{ fontSize: 16, color: C.ink2 }}>✕</Text></Pressable>
      </Row>
      <Row gap={8}>
        {place.unesco ? <Badge tone="warning" label="ЮНЕСКО" /> : null}
        {parkLevel ? <Badge level={parkLevel.level} label={`Сейчас ${parkLevel.loadIndex}/100`} /> : null}
      </Row>
      {place.description ? <Body>{place.description}</Body> : null}
      {place.tip ? <Notice tone="warning" icon="💡" text={place.tip} /> : null}
      <Button type="gold" title="✨ Куда дальше отсюда?" onPress={() => go(`/plan?from=${place.id}`)} />
      {place.parkId ? (
        <Row gap={10}>
          <Button title="Туры сюда" onPress={() => go(`/experiences?type=TOUR&parkId=${place.parkId}`)} style={{ flex: 1 }} />
          <Button type="secondary" title="Загруженность" onPress={() => go(`/park/${place.parkId}`)} style={{ flex: 1 }} />
        </Row>
      ) : place.cityId ? (
        <Button type="secondary" title={`Все места: ${place.cityName}`} onPress={() => onCity(place.cityId!)} />
      ) : null}
    </View>
  );
}

const s = StyleSheet.create({
  top: { padding: 16, paddingBottom: 12, gap: 10, backgroundColor: C.bg },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, backgroundColor: C.surface, borderRadius: 16, padding: 10 },
  icon: { width: 64, height: 64, borderRadius: 14 },
  hero: { height: 180, borderRadius: 16, marginHorizontal: -6, marginTop: -6 },
  sheet: { backgroundColor: C.surface, borderRadius: 22, padding: 18, gap: 12, ...shadow },
  close: { width: 32, height: 32, borderRadius: 16, backgroundColor: C.bg, alignItems: 'center', justifyContent: 'center' },
});
