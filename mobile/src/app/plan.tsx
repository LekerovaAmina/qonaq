import { Pressable, Text, View } from 'react-native';
import { useLocalSearchParams } from 'expo-router';
import { api } from '@/api/client';
import { PlacePhoto } from '@/components/place-photo';
import { Badge, Body, Caption, Card, ErrorBox, go, H1, Header, Label, Loading, Row, Screen, SectionHeader, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

const EMOJI = { NATURE: '🏔️', CITY_SIGHT: '🏙️', MONUMENT: '🏛️' } as const;

function dayLabel(iso: string) {
  const d = new Date(iso + 'T00:00:00');
  const today = new Date(); today.setHours(0, 0, 0, 0);
  const diff = Math.round((d.getTime() - today.getTime()) / 86400000);
  if (diff === 0) return 'сегодня';
  if (diff === 1) return 'завтра';
  return d.toLocaleDateString('ru-RU', { weekday: 'short', day: 'numeric', month: 'short' });
}

/** AI-планировщик «Куда дальше»: погода + людность + праздники + расстояние */
export default function PlanScreen() {
  const { from } = useLocalSearchParams<{ from?: string }>();
  const { lang } = useAuth();
  const plan = useApi(() => api.plan(lang, from), [lang, from]);

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <View style={{ gap: 4 }}>
          <Small>{plan.data?.fromName ? `Вы здесь: ${plan.data.fromName}` : 'Вы в Алматы'}</Small>
          <H1>Куда дальше?</H1>
        </View>
        {plan.loading ? <Loading /> : plan.error || !plan.data ? <ErrorBox error={plan.error ?? ''} onRetry={plan.reload} /> : (
          <>
            <Card style={{ gap: 8, backgroundColor: C.primarySoft }}>
              <Row gap={8}>
                <Text style={{ fontSize: 18 }}>✨</Text>
                <Label>{plan.data.aiUsed ? 'Совет AI' : 'Совет Qonaq'}</Label>
              </Row>
              <Body>{plan.data.aiText}</Body>
              <Caption>Учитываем погоду, загруженность парков, каникулы, праздники и пробки 2ГИС</Caption>
            </Card>

            <SectionHeader title="Лучшие варианты на 3 дня" />
            {plan.data.suggestions.map((s, i) => (
              <Pressable key={s.placeId} onPress={() => go(`/map?place=${s.placeId}`)}>
                <Card style={{ gap: 10 }}>
                  <Row gap={12} style={{ alignItems: 'flex-start' }}>
                    <PlacePhoto query={s.photoQuery} emoji={EMOJI[s.type]} width={200} style={{ width: 76, height: 76, borderRadius: 14 }} />
                    <View style={{ flex: 1, gap: 3 }}>
                      <Text style={{ fontWeight: '800', color: C.ink, fontSize: 16 }}>{i + 1}. {s.name}</Text>
                      <Small>{s.cityName} · {s.distanceKm} км · лучше {dayLabel(s.bestDay)}</Small>
                      <Row gap={6} style={{ flexWrap: 'wrap' }}>
                        <Badge level={s.crowdIndex < 40 ? 'LOW' : s.crowdIndex < 70 ? 'MEDIUM' : 'HIGH'} label={`людей ${s.crowdIndex}/100`} />
                        {s.weather ? <Badge tone="primary" label={s.weather} /> : null}
                        {s.holiday ? <Badge tone="warning" label={`🎉 ${s.holiday}`} /> : null}
                      </Row>
                    </View>
                    <Text style={{ fontSize: 20, fontWeight: '800', color: C.primary }}>{s.score}</Text>
                  </Row>
                  {s.reasons.length ? <Small>• {s.reasons.join('\n• ')}</Small> : null}
                </Card>
              </Pressable>
            ))}

            {plan.data.holidays.length ? <SectionHeader title="🎉 Скоро праздники" /> : null}
            {plan.data.holidays.map((h) => (
              <Card key={h.name + h.date} style={{ gap: 4 }}>
                <Row style={{ justifyContent: 'space-between' }}>
                  <Text style={{ fontWeight: '800', color: C.ink }}>{h.name}</Text>
                  <Badge tone="warning" label={h.inDays === 0 ? 'сегодня' : `через ${h.inDays} дн.`} />
                </Row>
                <Small>{h.where} · {h.what}</Small>
              </Card>
            ))}
          </>
        )}
      </Screen>
    </View>
  );
}
