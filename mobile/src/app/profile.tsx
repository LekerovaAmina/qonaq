import { Redirect } from 'expo-router';
import { Pressable, Text, View } from 'react-native';
import type { Lang } from '@/api/types';
import { Card, Chips, go, H2, Label, replace, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C, TILE } from '@/lib/theme';

const LANGS = [
  { key: 'ru', label: 'Русский' },
  { key: 'en', label: 'English' },
  { key: 'zh', label: '中文' },
  { key: 'kk', label: 'Қазақша' },
];

export default function Profile() {
  const { user, lang, setLang, signOut } = useAuth();
  if (!user) return <Redirect href={'/welcome' as never} />;

  const items: [string, string, string, () => void][] = [
    ['🎫', 'Мои брони', 'работают без сети', () => go('/bookings')],
    ['📖', 'Правила в Казахстане', 'законы и обычаи', () => go('/rules')],
    ['💬', 'Разговорник', '10 фраз', () => go('/phrasebook')],
    ['🌲', 'Нацпарки', 'загруженность', () => go('/parks')],
    ['🆘', 'Экстренные номера', '112 · 102 · 103', () => go('/rules')],
  ];

  return (
    <Screen tab>
      <View style={{ alignItems: 'center', gap: 6, paddingTop: 10 }}>
        <View style={{ width: 84, height: 84, borderRadius: 42, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' }}>
          <Text style={{ fontSize: 34, fontWeight: '800', color: C.primary }}>{user.fullName.charAt(0)}</Text>
        </View>
        <H2>{user.fullName}</H2>
        <Small>{user.email}</Small>
      </View>
      <Label>Язык описаний и перевода</Label>
      <Chips items={LANGS} value={lang} onChange={(k) => setLang(k as Lang)} />
      <Card style={{ padding: 0, overflow: 'hidden' }}>
        {items.map(([icon, title, sub, onPress], i) => (
          <Pressable key={title} onPress={onPress}>
            <Row gap={12} style={{ padding: 16, borderBottomWidth: i < items.length - 1 ? 1 : 0, borderBottomColor: C.line }}>
              <Text style={{ fontSize: 18 }}>{icon}</Text>
              <Text style={{ flex: 1, fontSize: 15, color: C.ink }}>{title}</Text>
              <Small>{sub}</Small>
              <Text style={{ color: C.ink2 }}>›</Text>
            </Row>
          </Pressable>
        ))}
      </Card>
      <Card style={{ backgroundColor: TILE.dinner, flexDirection: 'row', gap: 12, alignItems: 'center' }} onPress={() => go('/register')}>
        <Text style={{ fontSize: 30 }}>🍲</Text>
        <View style={{ flex: 1 }}>
          <Label>Принимайте гостей</Label>
          <Small>Зарабатывайте на ужинах и турах для туристов</Small>
        </View>
      </Card>
      <Pressable onPress={() => { signOut(); replace('/welcome'); }} style={{ alignItems: 'center', padding: 12 }}>
        <Text style={{ color: C.danger, fontWeight: '700' }}>Выйти из аккаунта</Text>
      </Pressable>
    </Screen>
  );
}
