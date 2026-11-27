import { useLocalSearchParams } from 'expo-router';
import { useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { api, ApiRequestError, formatKzt, uuid } from '@/api/client';
import type { LoadLevel } from '@/api/types';
import {
  Badge, back, Body, Button, Caption, Card, ErrorBox, H2, H3, Label, Loading, Notice, replace, Row, Screen, Small,
} from '@/components/q';
import { useAuth } from '@/lib/auth';
import { duration, formatDay, formatTime, plural, typeColor, typeEmoji, typeLabel } from '@/lib/format';
import { C, shadow } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

export default function ExperienceScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { lang, user } = useAuth();
  const exp = useApi(() => api.experience(id, lang), [id, lang]);
  const reviews = useApi(() => api.reviews(id), [id]);
  const [slotId, setSlotId] = useState<string | null>(null);
  const [guests, setGuests] = useState(2);
  const [booking, setBooking] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [forecast, setForecast] = useState<Record<string, LoadLevel>>({});

  // Для туров в парк — прогноз загруженности по дням
  useEffect(() => {
    const parkId = exp.data?.card.parkId;
    if (!parkId) return;
    api.parkLoad(parkId, lang).then((l) => {
      const m: Record<string, LoadLevel> = {};
      l.forecast.forEach((f) => (m[f.date] = f.level));
      setForecast(m);
    }).catch(() => {});
  }, [exp.data?.card.parkId, lang]);

  useEffect(() => {
    if (exp.data && !slotId && exp.data.slots.length) setSlotId(exp.data.slots[0].id);
  }, [exp.data, slotId]);

  if (exp.loading) return <Loading />;
  if (exp.error || !exp.data) return <View style={{ padding: 20 }}><ErrorBox error={exp.error ?? 'Не найдено'} onRetry={exp.reload} /></View>;

  const { card, description, includes, slots, route } = exp.data;
  const slot = slots.find((s) => s.id === slotId);
  const maxGuests = slot ? slot.seatsLeft : card.maxGuests;

  const book = async () => {
    if (!slot) return;
    if (!user) { replace('/login'); return; }
    setError(null);
    setBooking(true);
    try {
      const b = await api.createBooking(slot.id, Math.min(guests, maxGuests), uuid());
      replace(`/pay/${b.id}`);
    } catch (e) {
      setError(e instanceof ApiRequestError ? e.message : 'Нет связи с сервером');
      exp.reload();
    } finally {
      setBooking(false);
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Screen padded={false} footer={
        <Row gap={14}>
          <View>
            <H3>{formatKzt(card.pricePerGuestTiyn * guests)}</H3>
            <Caption>{plural(guests, 'гость', 'гостя', 'гостей')}</Caption>
          </View>
          <Button title="Забронировать" onPress={book} loading={booking} disabled={!slot || maxGuests < 1} style={{ flex: 1 }} />
        </Row>
      }>
        <View style={[s.hero, { backgroundColor: typeColor[card.type] }]}>
          <Pressable onPress={() => back()} style={s.back}><Text style={{ fontSize: 22 }}>‹</Text></Pressable>
          <Text style={{ fontSize: 110 }}>{typeEmoji[card.type]}</Text>
        </View>
        <View style={s.body}>
          <Caption color={C.primary}>{typeLabel[card.type].toUpperCase()} · {card.city.toUpperCase()}</Caption>
          <H2>{card.title}</H2>
          <Row gap={14}>
            <Small>⏱ {duration(card.durationMin)}</Small>
            <Small>👥 до {card.maxGuests}</Small>
            {card.languages ? <Small>🌐 {card.languages}</Small> : null}
            {card.ratingAvg ? <Small>★ {card.ratingAvg}</Small> : null}
          </Row>

          <Card style={{ flexDirection: 'row', gap: 12, alignItems: 'center' }}>
            <View style={s.avatar}><Text style={{ fontWeight: '800', color: C.primary }}>{card.host.fullName.charAt(0)}</Text></View>
            <View style={{ flex: 1 }}>
              <Label>{card.host.fullName}</Label>
              <Small>{card.host.verified ? '✅ профиль проверен' : 'ждёт проверки'}</Small>
            </View>
          </Card>
          {card.host.bio ? <Body color={C.ink2}>{card.host.bio}</Body> : null}
          {description ? <Body>{description}</Body> : null}
          {user && user.role === 'TOURIST' ? <ReportHost hostId={card.host.id} experienceId={card.id} /> : null}
          {includes ? <Notice tone="primary" icon="🎁" text={`Включено: ${includes}`} /> : null}

          <H3>Выберите дату</H3>
          {slots.length === 0 ? <Small>Свободных дат пока нет</Small> : (
            <View style={s.slots}>
              {slots.map((sl) => {
                const active = sl.id === slotId;
                const level = forecast[sl.startsAt.slice(0, 10)];
                return (
                  <Pressable key={sl.id} onPress={() => setSlotId(sl.id)} disabled={sl.seatsLeft === 0}
                    style={[s.slot, active && s.slotActive, sl.seatsLeft === 0 && { opacity: 0.4 }]}>
                    <Text style={{ fontWeight: '700', color: C.ink }}>{formatDay(sl.startsAt)}</Text>
                    <Caption>{formatTime(sl.startsAt)} · {plural(sl.seatsLeft, 'место', 'места', 'мест')}</Caption>
                    {level ? <Badge level={level} /> : null}
                  </Pressable>
                );
              })}
            </View>
          )}

          <Card style={{ flexDirection: 'row', alignItems: 'center' }}>
            <View style={{ flex: 1 }}>
              <Label>Гости</Label>
              <Small>свободно {plural(maxGuests, 'место', 'места', 'мест')}</Small>
            </View>
            <Row gap={16}>
              <Pressable onPress={() => setGuests((g) => Math.max(1, g - 1))} style={[s.step, { backgroundColor: C.primarySoft }]}><Text style={[s.stepT, { color: C.primary }]}>−</Text></Pressable>
              <H3>{guests}</H3>
              <Pressable onPress={() => setGuests((g) => Math.min(maxGuests, g + 1))} style={[s.step, { backgroundColor: C.primary }]}><Text style={[s.stepT, { color: '#fff' }]}>+</Text></Pressable>
            </Row>
          </Card>
          {error ? <Notice tone="danger" icon="⚠️" text={error} /> : null}

          {route.length > 0 ? (
            <>
              <H3>Маршрут</H3>
              <View>
                {route.map((r, i) => (
                  <Row key={r.orderNo} gap={12} style={{ alignItems: 'flex-start' }}>
                    <View style={{ alignItems: 'center' }}>
                      <View style={[s.dot, { backgroundColor: r.linkedExperienceId ? C.accent : C.primary }]} />
                      {i < route.length - 1 ? <View style={s.line} /> : null}
                    </View>
                    <Body style={{ marginTop: -4, flex: 1 }}>{r.title}{r.linkedExperienceId ? ' 🍲' : ''}</Body>
                  </Row>
                ))}
              </View>
            </>
          ) : null}

          <Small>Бесплатная отмена за 48 часов, позже — возврат 50%. Гид или хозяин получит деньги только после встречи.</Small>

          {reviews.data && reviews.data.length > 0 ? (
            <>
              <H3>Отзывы</H3>
              {reviews.data.map((r) => (
                <Card key={r.id} style={{ gap: 4 }}>
                  <Row style={{ justifyContent: 'space-between' }}><Label>{r.authorName}</Label><Text style={{ color: C.accent }}>{'★'.repeat(r.rating)}</Text></Row>
                  {r.text ? <Body>{r.text}</Body> : null}
                </Card>
              ))}
            </>
          ) : null}
        </View>
      </Screen>
    </View>
  );
}

const s = StyleSheet.create({
  hero: { height: 240, alignItems: 'center', justifyContent: 'center' },
  back: { position: 'absolute', top: 16, left: 16, width: 40, height: 40, borderRadius: 20, backgroundColor: '#fff', alignItems: 'center', justifyContent: 'center', ...shadow },
  body: { marginTop: -24, borderTopLeftRadius: 24, borderTopRightRadius: 24, backgroundColor: C.bg, padding: 20, gap: 14 },
  avatar: { width: 44, height: 44, borderRadius: 22, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  slots: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  slot: { width: '31.5%', backgroundColor: C.surface, borderRadius: 14, padding: 10, gap: 4, borderWidth: 1, borderColor: C.line },
  slotActive: { borderColor: C.primary, borderWidth: 2, backgroundColor: C.primarySoft },
  step: { width: 36, height: 36, borderRadius: 18, alignItems: 'center', justifyContent: 'center' },
  stepT: { fontSize: 20, fontWeight: '700' },
  dot: { width: 12, height: 12, borderRadius: 6 },
  line: { width: 2, height: 28, backgroundColor: C.line },
});

const REASONS: { key: 'RUDE' | 'NOT_AS_DESCRIBED' | 'NO_SHOW' | 'UNSAFE' | 'OTHER'; label: string }[] = [
  { key: 'NOT_AS_DESCRIBED', label: 'Не как в описании' }, { key: 'RUDE', label: 'Грубость' },
  { key: 'NO_SHOW', label: 'Не пришёл' }, { key: 'UNSAFE', label: 'Небезопасно' }, { key: 'OTHER', label: 'Другое' },
];

/** Жалоба на хозяина: после 3+ жалоб админ видит его красным и может заблокировать */
function ReportHost({ hostId, experienceId }: { hostId: string; experienceId: string }) {
  const [open, setOpen] = useState(false);
  const [done, setDone] = useState<string | null>(null);
  if (done) return <Notice tone="success" icon="✅" text={done} />;
  if (!open) return <Pressable onPress={() => setOpen(true)}><Small color={C.danger}>⚑ Пожаловаться на хозяина</Small></Pressable>;
  return (
    <Card style={{ gap: 8 }}>
      <Label>Что случилось?</Label>
      {REASONS.map((r) => (
        <Button key={r.key} small type="secondary" title={r.label} onPress={async () => {
          try { await api.reportHost(hostId, r.key, experienceId); setDone('Жалоба отправлена модератору. Спасибо!'); }
          catch (e) { setDone(e instanceof ApiRequestError ? e.message : 'Нет связи — попробуйте позже'); }
        }} />
      ))}
    </Card>
  );
}
