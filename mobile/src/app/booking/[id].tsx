import { useLocalSearchParams } from 'expo-router';
import { Linking, Pressable, StyleSheet, Text, View } from 'react-native';
import { api, ApiRequestError } from '@/api/client';
import type { OfflinePack } from '@/api/types';
import { Badge, Body, Button, Caption, Card, ErrorBox, go, H2, H3, Header, Label, Loading, Notice, Row, Screen, Small } from '@/components/q';
import { speak } from '@/lib/speech';
import { storage, useAuth } from '@/lib/auth';
import { formatDate, plural } from '@/lib/format';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

/** Бронь, которая работает без интернета: сначала пробуем сеть, иначе — сохранённая копия */
export default function BookingScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { lang } = useAuth();
  const key = `qonaq.offline.${id}`;
  const pack = useApi(async () => {
    try {
      const p = await api.offlinePack(id, lang);
      storage.setJson(key, p);
      return { p, offline: false };
    } catch (e) {
      const saved = storage.getJson<OfflinePack>(key);
      if (saved) return { p: saved, offline: true };
      throw e instanceof ApiRequestError ? e : new Error('Нет сети и нет сохранённой копии');
    }
  }, [id, lang]);

  if (pack.loading) return <Loading />;
  if (pack.error || !pack.data) return <View style={{ padding: 20 }}><Header /><ErrorBox error={pack.error ?? ''} onRetry={pack.reload} /></View>;
  const { p, offline } = pack.data;
  const b = p.booking;

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header title="Ваша поездка" />
      <Screen>
        {offline
          ? <Notice tone="dark" icon="📶" text="Нет сети — всё нужное сохранено на телефоне" />
          : <Notice tone="success" icon="📥" text="Сохранено для офлайна — откроется даже в горах" />}
        <Card style={{ gap: 8 }}>
          <Row style={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <Label style={{ flex: 1 }}>{b.experienceTitle}</Label>
            <Badge tone={b.status === 'COMPLETED' ? 'ink' : 'success'} label={b.status === 'COMPLETED' ? 'Завершено' : 'Оплачено'} />
          </Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Дата</Small><Small color={C.ink}>{formatDate(b.startsAt)}</Small></Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Гости</Small><Small color={C.ink}>{plural(b.guests, 'гость', 'гостя', 'гостей')}</Small></Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Номер брони</Small><Small color={C.ink}>QN-{b.id.slice(0, 4).toUpperCase()}</Small></Row>
        </Card>

        <Card style={{ gap: 10 }}>
          <Caption>МЕСТО СБОРА</Caption>
          <Body>📍 {p.meetingPoint ?? '—'}</Body>
          <View style={s.map}>
            {p.route.map((r, i) => (
              <View key={r.orderNo} style={[s.mapDot, { left: `${8 + (i / Math.max(1, p.route.length - 1)) * 80}%`, top: `${30 + (i % 2) * 30}%`, backgroundColor: i === 0 ? C.primary : i === p.route.length - 1 ? C.accent : C.success }]} />
            ))}
            <Caption style={{ position: 'absolute', bottom: 8, left: 10 }}>Карта района сохранена · {p.route.length || 1} точек</Caption>
          </View>
        </Card>

        <Card style={{ flexDirection: 'row', alignItems: 'center', gap: 12 }}>
          <View style={s.avatar}><Text style={{ fontWeight: '800', color: C.primary }}>{p.hostName.charAt(0)}</Text></View>
          <View style={{ flex: 1 }}><Label>{p.hostName}</Label><Small>{p.hostPhone ?? ''}</Small></View>
          {p.hostPhone ? <Pressable onPress={() => Linking.openURL(`tel:${p.hostPhone}`)} style={s.call}><Text style={{ fontSize: 18 }}>📞</Text></Pressable> : null}
        </Card>
        <Button type="secondary" title="Чат с переводом" onPress={() => go(`/chat/${b.id}`)} />

        {p.route.length > 0 ? (
          <Card style={{ gap: 8 }}>
            <H3>Маршрут</H3>
            {p.route.map((r) => <Body key={r.orderNo}>{r.orderNo}. {r.title}</Body>)}
          </Card>
        ) : null}

        <Card style={{ gap: 10 }}>
          <Row style={{ justifyContent: 'space-between' }}><H3>Разговорник</H3><Pressable onPress={() => go('/phrasebook')}><Small color={C.primary}>все фразы</Small></Pressable></Row>
          {p.phrasebook.slice(0, 5).map((ph) => (
            <Pressable key={ph.key} onPress={() => speak(ph.kk)}>
              <Row style={{ justifyContent: 'space-between' }}>
                <View><Body>{ph.kk} · {lang === 'zh' ? ph.zh : lang === 'en' ? ph.en : ph.ru}</Body><Caption>{ph.translit}</Caption></View>
                <Text style={{ fontSize: 18 }}>🔊</Text>
              </Row>
            </Pressable>
          ))}
        </Card>

        <Card style={{ gap: 6 }}>
          <H3>Экстренные номера</H3>
          {p.emergencyNumbers.map((n) => <Small key={n} color={C.ink}>{n}</Small>)}
        </Card>
        <H2 style={{ fontSize: 18 }}>Важно знать</H2>
        {p.keyRules.slice(0, 4).map((r) => <Notice key={r.id} tone={r.isDo ? 'success' : 'warning'} icon={r.isDo ? '✅' : '⛔'} text={r.title + (r.fineKzt ? ` — штраф ${r.fineKzt.toLocaleString('ru-RU')} ₸` : '')} />)}
      </Screen>
    </View>
  );
}

const s = StyleSheet.create({
  map: { height: 120, borderRadius: 12, backgroundColor: '#E2ECEF', overflow: 'hidden' },
  mapDot: { position: 'absolute', width: 14, height: 14, borderRadius: 7, borderWidth: 2, borderColor: '#fff' },
  avatar: { width: 44, height: 44, borderRadius: 22, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  call: { width: 44, height: 44, borderRadius: 22, backgroundColor: C.successSoft, alignItems: 'center', justifyContent: 'center' },
});
