import { useLocalSearchParams } from 'expo-router';
import { useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { api, formatKzt } from '@/api/client';
import type { OfflinePack } from '@/api/types';
import { Button, Card, Col, H1, Notice, replace, Row, Small } from '@/components/q';
import { useAuth, storage } from '@/lib/auth';
import { formatDate } from '@/lib/format';
import { C } from '@/lib/theme';

export default function Success() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { user, lang } = useAuth();
  const [pack, setPack] = useState<OfflinePack | null>(null);

  // Сразу сохраняем офлайн-пакет на устройство
  useEffect(() => {
    api.offlinePack(id, lang).then((p) => { setPack(p); storage.setJson(`qonaq.offline.${id}`, p); }).catch(() => {});
  }, [id, lang]);

  return (
    <View style={{ flex: 1, backgroundColor: C.bg, padding: 24, gap: 16 }}>
      <View style={{ height: 40 }} />
      <View style={{ alignSelf: 'center', width: 96, height: 96, borderRadius: 48, backgroundColor: C.successSoft, alignItems: 'center', justifyContent: 'center' }}>
        <Text style={{ fontSize: 48, color: C.success }}>✓</Text>
      </View>
      <H1 center>Оплачено!</H1>
      <Small center>Бронь подтверждена. Чек и детали отправили на {user?.email}</Small>
      {pack ? (
        <Card style={{ gap: 8 }}>
          <Row style={{ justifyContent: 'space-between' }}><Small>Номер брони</Small><Small color={C.ink}>QN-{id.slice(0, 4).toUpperCase()}</Small></Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Что</Small><Small color={C.ink}>{pack.booking.experienceTitle}</Small></Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Когда</Small><Small color={C.ink}>{formatDate(pack.booking.startsAt)}</Small></Row>
          <Row style={{ justifyContent: 'space-between' }}><Small>Оплачено</Small><Small color={C.ink}>{formatKzt(pack.booking.amountTiyn)}</Small></Row>
        </Card>
      ) : null}
      <Notice tone="success" icon="📥" text={pack ? 'Бронь, маршрут и разговорник сохранены — работают без интернета' : 'Сохраняем бронь для офлайна…'} />
      <View style={{ flex: 1 }} />
      <Col gap={10}>
        <Button title="Открыть бронь" onPress={() => replace(`/booking/${id}`)} />
        <Button type="secondary" title="Написать гиду" onPress={() => replace(`/chat/${id}`)} />
      </Col>
    </View>
  );
}
