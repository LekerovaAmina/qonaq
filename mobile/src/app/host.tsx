import { Redirect } from 'expo-router';
import { useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { api, ApiRequestError, formatKzt } from '@/api/client';
import { Badge, Button, Caption, Card, go, GradientCard, H1, H3, Input, Label, Loading, Notice, replace, Row, Screen, SectionHeader, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { formatDate, plural, typeEmoji } from '@/lib/format';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

/** Кабинет хозяина / гида: заработок, брони гостей, отметка «встреча состоялась» */
export default function Host() {
  const { user, lang, signOut, refresh } = useAuth();
  useEffect(() => { refresh(); }, [refresh]);
  const [payout, setPayout] = useState('');
  const [payoutSaved, setPayoutSaved] = useState(false);
  const earnings = useApi(() => api.myEarnings(), []);
  const bookings = useApi(() => api.myBookings(), []);
  const mine = useApi(() => api.myExperiences(lang), [lang]);
  const [msg, setMsg] = useState<string | null>(null);

  if (!user) return <Redirect href={'/welcome' as never} />;

  const complete = async (id: string) => {
    try {
      const r = await api.completeBooking(id);
      setMsg(`Встреча отмечена. Вам начислено ${formatKzt(r.hostAmountTiyn)} (комиссия ${formatKzt(r.commissionTiyn)})`);
      earnings.reload(); bookings.reload();
    } catch (e) {
      setMsg(e instanceof ApiRequestError ? e.message : 'Нет связи');
    }
  };
  const myExperiences = mine.data ?? [];
  const savePayout = async () => {
    if (payout.trim().length < 6) return;
    try { await api.setPayout(payout.trim()); setPayoutSaved(true); refresh(); } catch (e) { setMsg(e instanceof ApiRequestError ? e.message : 'Нет связи'); }
  };

  return (
    <Screen>
      <Row style={{ justifyContent: 'space-between' }}>
        <View>
          <Small>{user.role === 'GUIDE' ? 'Кабинет гида' : 'Кабинет хозяина'}</Small>
          <H1>Сәлем, {user.fullName.split(' ')[0]}!</H1>
        </View>
        <Button small type="ghost" title="Выйти" onPress={() => { signOut(); replace('/welcome'); }} />
      </Row>
      {user.emailVerified === false ? <Card onPress={() => go('/verify')} style={{ backgroundColor: C.warningSoft }}><Label>📧 Подтвердите почту — нажмите, чтобы ввести код</Label></Card> : null}
      {user.blocked ? <Notice tone="danger" icon="⛔" text={`Аккаунт заблокирован модератором: ${user.blockedReason ?? 'много жалоб'}. Создавать анкеты нельзя.`} />
        : !user.verified ? <Notice tone="warning" icon="🛡️" text="Профиль на проверке у администратора. После одобрения сможете публиковать анкеты." /> : null}

      <GradientCard>
        <Caption color="#EAF6FD">К ВЫПЛАТЕ</Caption>
        <Text style={{ fontSize: 30, fontWeight: '800', color: '#fff' }}>{earnings.data ? formatKzt(earnings.data.pendingTiyn) : '—'}</Text>
        <Row gap={24}>
          <View><Caption color="#C9D6DB">Выплачено</Caption><Text style={{ color: '#fff', fontWeight: '700' }}>{earnings.data ? formatKzt(earnings.data.paidTiyn) : '—'}</Text></View>
          <View><Caption color="#EAF6FD">Комиссия</Caption><Text style={{ color: '#fff', fontWeight: '700' }}>12%</Text></View>
        </Row>
      </GradientCard>

      <Button title={user.role === 'GUIDE' ? '＋ Создать тур' : '＋ Создать анкету «Приходите на ужин»'} disabled={!user.verified || user.blocked} onPress={() => go('/host-new')} />

      <Card style={{ gap: 8 }}>
        <Label>💳 Реквизиты для выплат</Label>
        {user.payoutDetails && !payout ? (
          <Row style={{ justifyContent: 'space-between' }}><Small>{user.payoutDetails}</Small><Button small type="ghost" title="Изменить" onPress={() => setPayout(user.payoutDetails ?? ' ')} /></Row>
        ) : (
          <>
            <Input label="Kaspi-номер или IBAN" value={payout} onChangeText={setPayout} placeholder="+7 777 123 45 67 или KZ..." />
            <Button small type="secondary" title="Сохранить" onPress={savePayout} />
          </>
        )}
        {payoutSaved ? <Small>Сохранено ✓</Small> : null}
        <Caption>В MVP выплату делает администратор вручную после встречи. Автовыплаты — после подключения банка.</Caption>
      </Card>
      {msg ? <Notice tone="success" icon="✅" text={msg} /> : null}

      <SectionHeader title="Брони гостей" />
      {bookings.loading ? <Loading /> : (bookings.data ?? []).length === 0 ? <Small>Пока броней нет</Small> : bookings.data!.map((b) => (
        <Card key={b.id} style={{ gap: 8 }}>
          <Row style={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <View style={{ flex: 1 }}>
              <Label>{b.touristName ?? 'Гость'} · {plural(b.guests, 'гость', 'гостя', 'гостей')}</Label>
              <Small>{typeEmoji[b.experienceType]} {b.experienceTitle}</Small>
              <Small>{formatDate(b.startsAt)}</Small>
            </View>
            <Badge tone={b.status === 'CONFIRMED' ? 'success' : b.status === 'COMPLETED' ? 'ink' : 'warning'}
              label={b.status === 'CONFIRMED' ? 'Оплачено' : b.status === 'COMPLETED' ? 'Завершено' : 'Ждёт оплаты'} />
          </Row>
          <Row gap={8}>
            <Button small type="secondary" title="💬 Чат" onPress={() => go(`/chat/${b.id}`)} style={{ flex: 1 }} />
            {b.status === 'CONFIRMED' ? <Button small title="Встреча состоялась" onPress={() => complete(b.id)} style={{ flex: 1.4 }} /> : null}
          </Row>
        </Card>
      ))}

      <SectionHeader title={user.role === 'GUIDE' ? 'Мои туры' : 'Мои ужины'} />
      {myExperiences.length === 0 ? <Small>Пока нет анкет — нажмите «Создать»</Small> : myExperiences.map((e) => (
        <Card key={e.id} onPress={() => go(`/experience/${e.id}`)} style={{ flexDirection: 'row', gap: 12, alignItems: 'center' }}>
          <Text style={{ fontSize: 26 }}>{typeEmoji[e.type]}</Text>
          <View style={{ flex: 1 }}><Label>{e.title}</Label><Small>{formatKzt(e.pricePerGuestTiyn)} / гость{e.ratingAvg ? ` · ★ ${e.ratingAvg}` : ''}</Small></View>
          <Button small type="secondary" title="Изменить" onPress={() => go(`/host-new?id=${e.id}`)} />
        </Card>
      ))}
    </Screen>
  );
}
