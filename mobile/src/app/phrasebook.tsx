import { Pressable, Text, View } from 'react-native';
import { api } from '@/api/client';
import { Button, Caption, Card, ErrorBox, go, H1, Header, Loading, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { speak } from '@/lib/speech';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

export default function Phrasebook() {
  const { lang } = useAuth();
  const list = useApi(() => api.phrasebook(), []);
  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>Разговорник</H1>
        <Button type="secondary" title="🌐 Перевести свой текст (AI)" onPress={() => go('/translate')} />
        <Small>Нажмите на фразу, чтобы услышать. Разговорник сохраняется вместе с бронью и работает без сети.</Small>
        {list.loading ? <Loading /> : list.error ? <ErrorBox error={list.error} onRetry={list.reload} /> : list.data?.map((p) => (
          <Pressable key={p.key} onPress={() => speak(p.kk)}>
            <Card style={{ flexDirection: 'row', alignItems: 'center', gap: 12 }}>
              <View style={{ flex: 1, gap: 2 }}>
                <Text style={{ fontSize: 18, fontWeight: '700', color: C.ink }}>{p.kk}</Text>
                <Caption>{p.translit}</Caption>
                <Small color={C.ink}>{lang === 'zh' ? `${p.zh} · ${p.ru}` : lang === 'en' ? p.en : p.ru}</Small>
              </View>
              <Row style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: C.primarySoft, justifyContent: 'center' }}>
                <Text style={{ fontSize: 18 }}>🔊</Text>
              </Row>
            </Card>
          </Pressable>
        ))}
      </Screen>
    </View>
  );
}
