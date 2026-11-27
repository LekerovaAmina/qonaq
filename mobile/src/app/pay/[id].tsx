import { useLocalSearchParams } from 'expo-router';
import { useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { api, ApiRequestError, formatKzt, waitForPayment } from '@/api/client';
import type { Booking, PaymentMethod } from '@/api/types';
import { Button, Card, ErrorBox, H1, H3, Header, Label, Loading, Notice, replace, Row, Screen, Small } from '@/components/q';
import { formatDate, plural } from '@/lib/format';
import { C } from '@/lib/theme';

const METHODS: { key: PaymentMethod; name: string; sub: string; icon: string }[] = [
  { key: 'CARD', name: 'Банковская карта', sub: 'Visa, Mastercard, UnionPay', icon: '💳' },
  { key: 'ALIPAY', name: 'Alipay', sub: '支付宝', icon: '🅰️' },
  { key: 'WECHAT', name: 'WeChat Pay', sub: '微信支付', icon: '💚' },
];

export default function Pay() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [booking, setBooking] = useState<Booking | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [method, setMethod] = useState<PaymentMethod>('ALIPAY');
  const [paying, setPaying] = useState(false);
  const [left, setLeft] = useState(0);

  useEffect(() => {
    api.myBookings().then((list) => setBooking(list.find((b) => b.id === id) ?? null)).catch((e) => setError(e.message));
  }, [id]);

  // таймер «места держим 15 минут»
  useEffect(() => {
    if (!booking) return;
    const tick = () => setLeft(Math.max(0, Math.floor((new Date(booking.expiresAt).getTime() - Date.now()) / 1000)));
    tick();
    const t = setInterval(tick, 1000);
    return () => clearInterval(t);
  }, [booking]);

  const pay = async () => {
    setError(null);
    setPaying(true);
    try {
      await api.pay(id, method);
      const p = await waitForPayment(id);
      if (p.status === 'HELD') replace(`/success/${id}`);
      else setError(p.status === 'PENDING' ? 'Платёж ещё обрабатывается, проверьте в «Моих бронях»' : 'Оплата не прошла');
    } catch (e) {
      setError(e instanceof ApiRequestError ? e.message : 'Нет связи с сервером');
    } finally {
      setPaying(false);
    }
  };

  if (error && !booking) return <View style={{ padding: 20 }}><ErrorBox error={error} /></View>;
  if (!booking) return <Loading />;

  const mm = String(Math.floor(left / 60)).padStart(2, '0');
  const ss = String(left % 60).padStart(2, '0');

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header title="Оплата" />
      <Screen footer={<Button type="gold" title={`Оплатить ${formatKzt(booking.amountTiyn)}`} onPress={pay} loading={paying} disabled={left === 0} />}>
        <Card style={{ gap: 8 }}>
          <Label>{booking.experienceTitle}</Label>
          <Row style={{ justifyContent: 'space-between' }}><Small>Дата</Small><Small color={C.ink}>{formatDate(booking.startsAt)}</Small></Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Гости</Small><Small color={C.ink}>{plural(booking.guests, 'гость', 'гостя', 'гостей')}</Small></Row>
          <View style={{ height: 1, backgroundColor: C.line }} />
          <Row style={{ justifyContent: 'space-between' }}><Label>Итого</Label><H3>{formatKzt(booking.amountTiyn)}</H3></Row>
        </Card>
        {left > 0
          ? <Notice tone="warning" icon="⏱" text={`Места держим 15 минут · осталось ${mm}:${ss}`} />
          : <Notice tone="danger" icon="⏱" text="Время на оплату истекло — забронируйте снова" />}
        <H1 style={{ fontSize: 20 }}>Способ оплаты</H1>
        {METHODS.map((m) => {
          const active = m.key === method;
          return (
            <Pressable key={m.key} onPress={() => setMethod(m.key)} style={[s.method, active && s.methodActive]}>
              <Text style={{ fontSize: 22 }}>{m.icon}</Text>
              <View style={{ flex: 1 }}><Label>{m.name}</Label><Small>{m.sub}</Small></View>
              <View style={[s.radio, active && { borderColor: C.primary, borderWidth: 6 }]} />
            </Pressable>
          );
        })}
        {paying ? <Notice tone="primary" icon="🔄" text="Ждём подтверждения от платёжной системы…" /> : null}
        {error ? <Notice tone="danger" icon="⚠️" text={error} /> : null}
        <Small>✅ Гид получит деньги только после поездки. Отмена за 48 часов — полный возврат.</Small>
      </Screen>
    </View>
  );
}

const s = StyleSheet.create({
  method: { flexDirection: 'row', alignItems: 'center', gap: 12, backgroundColor: C.surface, padding: 16, borderRadius: 16, borderWidth: 1, borderColor: C.line },
  methodActive: { backgroundColor: C.primarySoft, borderColor: C.primary, borderWidth: 2 },
  radio: { width: 20, height: 20, borderRadius: 10, borderWidth: 2, borderColor: C.line, backgroundColor: '#fff' },
});
