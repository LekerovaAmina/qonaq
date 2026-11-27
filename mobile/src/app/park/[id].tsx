import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { api, uuid } from '@/api/client';
import { Badge, Body, Button, Caption, Card, ErrorBox, go, H1, H3, Header, Input, Label, Loading, Notice, Row, Screen, Small } from '@/components/q';
import { storage, useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

type Pending = { kind: 'checkin' | 'issue'; parkId: string; clientUuid: string; type?: 'TRASH' | 'TOILET' | 'OTHER'; comment?: string };

/** Офлайн-очередь: если сети нет, действие сохраняется и уходит позже с тем же clientUuid */
async function sendOrQueue(p: Pending) {
  try {
    if (p.kind === 'checkin') await api.checkin(p.parkId, p.clientUuid);
    else await api.reportIssue(p.parkId, { type: p.type!, comment: p.comment }, p.clientUuid);
    return true;
  } catch {
    const q = storage.getJson<Pending[]>('qonaq.outbox') ?? [];
    storage.setJson('qonaq.outbox', [...q, p]);
    return false;
  }
}

export default function Park() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { lang, user } = useAuth();
  const load = useApi(() => api.parkLoad(id, lang), [id, lang]);
  const advice = useApi(() => api.parkAdvice(id, lang), [id, lang]);
  const [msg, setMsg] = useState<{ text: string; tone: 'success' | 'warning' } | null>(null);
  const [issueOpen, setIssueOpen] = useState(false);
  const [issueType, setIssueType] = useState<'TRASH' | 'TOILET' | 'OTHER'>('TRASH');
  const [comment, setComment] = useState('');

  if (load.loading) return <Loading />;
  if (load.error || !load.data) return <View style={{ padding: 20 }}><Header /><ErrorBox error={load.error ?? ''} onRetry={load.reload} /></View>;
  const d = load.data;
  const max = Math.max(...d.forecast.map((f) => f.loadIndex), d.loadIndex, 1);
  const best = [...d.forecast].sort((a, b) => a.loadIndex - b.loadIndex)[0];
  const color = (lvl: string) => (lvl === 'HIGH' ? C.danger : lvl === 'MEDIUM' ? C.warning : C.success);

  const checkin = async () => {
    if (!user) return go('/login');
    const ok = await sendOrQueue({ kind: 'checkin', parkId: id, clientUuid: uuid() });
    setMsg(ok ? { text: 'Отметили: вы в парке. Спасибо, это помогает другим туристам!', tone: 'success' } : { text: 'Нет сети — отправим, когда появится связь', tone: 'warning' });
    load.reload();
  };
  const report = async () => {
    if (!user) return go('/login');
    const ok = await sendOrQueue({ kind: 'issue', parkId: id, clientUuid: uuid(), type: issueType, comment });
    setIssueOpen(false); setComment('');
    setMsg(ok ? { text: 'Жалоба отправлена администрации парка', tone: 'success' } : { text: 'Нет сети — жалоба сохранена и уйдёт позже', tone: 'warning' });
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>{d.name}</H1>
        <Card style={{ gap: 12 }}>
          <Row style={{ justifyContent: 'space-between' }}>
            <Row gap={4} style={{ alignItems: 'flex-end' }}>
              <Text style={{ fontSize: 40, fontWeight: '800', color: C.ink }}>{d.loadIndex}</Text>
              <Small style={{ marginBottom: 8 }}>/100 сейчас</Small>
            </Row>
            <Badge level={d.level} />
          </Row>
          <View style={{ height: 10, borderRadius: 5, backgroundColor: C.line }}>
            <View style={{ height: 10, borderRadius: 5, width: `${Math.max(3, d.loadIndex)}%`, backgroundColor: color(d.level) }} />
          </View>
          <Caption>
            Обновлено в {new Date(d.updatedAt).toLocaleTimeString('ru-RU', { hour: '2-digit', minute: '2-digit' })} · броней {d.bookingsCount} · отметок {d.checkinsCount}
            {d.trafficFromTwoGis ? ' · пробки 2ГИС' : ''}
          </Caption>
        </Card>

        {advice.data?.aiText ? (
          <Card style={{ gap: 6, backgroundColor: C.primarySoft }}>
            <Label>✨ {advice.data.aiUsed ? 'Совет AI' : 'Совет Qonaq'}: когда ехать</Label>
            <Body>{advice.data.aiText}</Body>
          </Card>
        ) : null}

        <Card style={{ gap: 12 }}>
          <Label>Прогноз на неделю</Label>
          <Row style={{ alignItems: 'flex-end', justifyContent: 'space-between', height: 130 }}>
            {d.forecast.map((f) => (
              <View key={f.date} style={{ alignItems: 'center', gap: 4, flex: 1 }}>
                <Caption>{f.loadIndex}</Caption>
                <View style={{ width: 24, height: Math.max(6, (f.loadIndex / max) * 90), borderRadius: 6, backgroundColor: color(f.level) }} />
                <Caption color={f.date === best.date ? C.ink : C.ink2}>{new Date(f.date).toLocaleDateString('ru-RU', { weekday: 'short' })}</Caption>
              </View>
            ))}
          </Row>
          <Notice tone="success" icon="✅" text={`Свободнее всего — ${new Date(best.date).toLocaleDateString('ru-RU', { weekday: 'long', day: 'numeric', month: 'long' })}`} />
        </Card>

        <Button title="Туры в этот парк" onPress={() => go(`/experiences?type=TOUR&parkId=${id}`)} />
        <Row gap={10}>
          <Button type="secondary" title="📍 Я в парке" onPress={checkin} style={{ flex: 1 }} />
          <Button type="secondary" title="Сообщить о проблеме" onPress={() => setIssueOpen((v) => !v)} style={{ flex: 1.3 }} />
        </Row>
        {msg ? <Notice tone={msg.tone} icon={msg.tone === 'success' ? '✅' : '📶'} text={msg.text} /> : null}

        {issueOpen ? (
          <Card style={{ gap: 12 }}>
            <H3>Что случилось?</H3>
            <Row gap={8}>
              {([['TRASH', '🗑️', 'Мусор'], ['TOILET', '🚻', 'Туалет'], ['OTHER', '⚠️', 'Другое']] as const).map(([k, e, l]) => (
                <Pressable key={k} onPress={() => setIssueType(k)} style={{ flex: 1, alignItems: 'center', gap: 4, padding: 12, borderRadius: 14, borderWidth: issueType === k ? 2 : 1, borderColor: issueType === k ? C.danger : C.line, backgroundColor: issueType === k ? C.dangerSoft : C.surface }}>
                  <Text style={{ fontSize: 22 }}>{e}</Text>
                  <Text style={{ fontSize: 13, fontWeight: '600', color: issueType === k ? C.danger : C.ink }}>{l}</Text>
                </Pressable>
              ))}
            </Row>
            <Input label="Комментарий" value={comment} onChangeText={setComment} placeholder="Например: полные баки у первого озера" />
            <Small>📍 Место определится по GPS. Нет сети — отправим позже.</Small>
            <Button title="Отправить в парк" onPress={report} />
          </Card>
        ) : null}
      </Screen>
    </View>
  );
}
