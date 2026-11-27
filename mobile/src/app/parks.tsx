import { Text, View } from 'react-native';
import { api } from '@/api/client';
import { Badge, Card, ErrorBox, go, H1, Header, Loading, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

export default function Parks() {
  const { lang } = useAuth();
  const parks = useApi(() => api.parks(lang), [lang]);
  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>Нацпарки</H1>
        <Small>Индекс загруженности 0–100: брони туров, отметки туристов и пробки на дороге. Обновляется каждые 15 минут.</Small>
        {parks.loading ? <Loading /> : parks.error ? <ErrorBox error={parks.error} onRetry={parks.reload} /> : parks.data?.map((p) => (
          <Card key={p.id} onPress={() => go(`/park/${p.id}`)} style={{ gap: 10 }}>
            <Row style={{ justifyContent: 'space-between' }}>
              <Text style={{ fontWeight: '700', fontSize: 16, color: C.ink, flex: 1 }}>🌲 {p.name}</Text>
              <Badge level={p.level} />
            </Row>
            <View style={{ height: 8, borderRadius: 4, backgroundColor: C.line }}>
              <View style={{ height: 8, borderRadius: 4, width: `${Math.max(4, p.loadIndex)}%`, backgroundColor: p.level === 'HIGH' ? C.danger : p.level === 'MEDIUM' ? C.warning : C.success }} />
            </View>
            <Small>{p.loadIndex}/100 сейчас · комфортно до {p.comfortCapacity} человек</Small>
          </Card>
        ))}
      </Screen>
    </View>
  );
}
