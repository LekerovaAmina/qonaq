import { useState } from 'react';
import { Text, View } from 'react-native';
import { api, formatKzt } from '@/api/client';
import type { Booking } from '@/api/types';
import { Badge, Button, Card, Chips, go, H1, Loading, Notice, Row, Screen, Small } from '@/components/q';
import { storage } from '@/lib/auth';
import { formatDate, plural, typeColor, typeEmoji } from '@/lib/format';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

export default function Bookings() {
  const [tab, setTab] = useState('upcoming');
  // Без сети показываем последний сохранённый список
  const list = useApi(async () => {
    try {
      const data = await api.myBookings();
      storage.setJson('qonaq.bookings', data);
      return { data, offline: false };
    } catch {
      return { data: storage.getJson<Booking[]>('qonaq.bookings') ?? [], offline: true };
    }
  }, []);

  const all = list.data?.data ?? [];
  const now = Date.now();
  const shown = all.filter((b) => b.status !== 'CANCELLED' && (tab === 'upcoming'
    ? b.status !== 'COMPLETED' && new Date(b.startsAt).getTime() > now - 6 * 3600e3
    : b.status === 'COMPLETED' || new Date(b.startsAt).getTime() <= now - 6 * 3600e3));

  return (
    <Screen tab>
      <H1>Мои брони</H1>
      {list.data?.offline ? <Notice tone="dark" icon="📶" text="Нет сети — показываем сохранённые брони" /> : null}
      <Chips items={[{ key: 'upcoming', label: 'Предстоящие' }, { key: 'past', label: 'Прошедшие' }]} value={tab} onChange={setTab} />
      {list.loading ? <Loading /> : shown.length === 0 ? (
        <Card style={{ gap: 10, alignItems: 'center' }}>
          <Text style={{ fontSize: 40 }}>🎫</Text>
          <Small center>Здесь появятся ваши ужины и туры</Small>
          <Button small title="Найти впечатление" onPress={() => go('/experiences')} style={{ alignSelf: 'stretch' }} />
        </Card>
      ) : shown.map((b) => <BookingCard key={b.id} b={b} />)}
    </Screen>
  );
}

function BookingCard({ b }: { b: Booking }) {
  const saved = !!storage.get(`qonaq.offline.${b.id}`);
  const status =
    b.status === 'PENDING' ? <Badge tone="warning" label="Ждёт оплаты" /> :
    b.status === 'CONFIRMED' ? <Badge tone="success" label="Оплачено" /> :
    b.status === 'COMPLETED' ? <Badge tone="ink" label="Завершено" /> : null;
  return (
    <Card style={{ gap: 10 }} onPress={() => (b.status === 'PENDING' ? go(`/pay/${b.id}`) : go(`/booking/${b.id}`))}>
      <Row gap={12} style={{ alignItems: 'flex-start' }}>
        <View style={{ width: 56, height: 56, borderRadius: 14, backgroundColor: typeColor[b.experienceType], alignItems: 'center', justifyContent: 'center' }}>
          <Text style={{ fontSize: 28 }}>{typeEmoji[b.experienceType]}</Text>
        </View>
        <View style={{ flex: 1, gap: 4 }}>
          <Text style={{ fontWeight: '700', fontSize: 15, color: C.ink }}>{b.experienceTitle}</Text>
          <Small>{formatDate(b.startsAt)} · {plural(b.guests, 'гость', 'гостя', 'гостей')} · {formatKzt(b.amountTiyn)}</Small>
          {status}
        </View>
      </Row>
      {b.status === 'CONFIRMED' && saved ? <Small color={C.success}>📥 Доступно без интернета</Small> : null}
      {b.status === 'PENDING' ? <Button small type="gold" title={`Оплатить ${formatKzt(b.amountTiyn)}`} onPress={() => go(`/pay/${b.id}`)} /> : null}
      {b.status === 'COMPLETED' ? <Button small type="secondary" title="Оставить отзыв" onPress={() => go(`/review/${b.id}`)} /> : null}
    </Card>
  );
}
