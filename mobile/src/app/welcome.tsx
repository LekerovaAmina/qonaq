import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { Lang } from '@/api/types';
import { Body, Button, go, H1, Row, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C, TILE } from '@/lib/theme';

const LANGS: { key: Lang; name: string; sub: string }[] = [
  { key: 'en', name: 'English', sub: 'English' },
  { key: 'zh', name: '中文', sub: 'Chinese' },
  { key: 'ru', name: 'Русский', sub: 'Russian' },
  { key: 'kk', name: 'Қазақша', sub: 'Kazakh' },
];

const FEATURES = [
  ['🍲', 'Ужины у казахских семей', 'Бешбармак, баурсаки и истории за дастарханом', TILE.dinner],
  ['🏔️', 'Туры и загруженность парков', 'Кольсай, Каинды, Чарын — когда свободнее', TILE.tour],
  ['📶', 'Работает без интернета', 'Бронь, карта и разговорник в горах', TILE.bookings],
  ['💬', 'Без языкового барьера', 'Чат с автопереводом и правила страны', TILE.phrases],
] as const;

export default function Welcome() {
  const { lang, setLang } = useAuth();
  const [step, setStep] = useState<'intro' | 'lang'>('intro');

  if (step === 'lang') {
    return (
      <View style={{ flex: 1, backgroundColor: C.bg, padding: 24, gap: 14 }}>
        <View style={{ height: 30 }} />
        <Text style={{ fontSize: 44 }}>🌐</Text>
        <H1>Выберите язык</H1>
        <Small>Choose language · 选择语言 · Тілді таңдаңыз</Small>
        <View style={{ gap: 10, marginTop: 8 }}>
          {LANGS.map((l) => (
            <Pressable key={l.key} onPress={() => setLang(l.key)} style={[s.lang, lang === l.key && s.langActive]}>
              <View style={{ flex: 1 }}>
                <Text style={{ fontSize: 16, fontWeight: '700', color: C.ink }}>{l.name}</Text>
                <Small>{l.sub}</Small>
              </View>
              {lang === l.key ? <Text style={{ fontSize: 18, color: C.primary }}>✓</Text> : null}
            </Pressable>
          ))}
        </View>
        <Small>Язык описаний мест и автоперевода в чате. Можно поменять в профиле.</Small>
        <View style={{ flex: 1 }} />
        <Button title="Продолжить" onPress={() => go('/register')} />
      </View>
    );
  }

  return (
    <View style={{ flex: 1, backgroundColor: C.primary }}>
      <View style={{ padding: 28, paddingTop: 60, gap: 10 }}>
        <Row gap={10}>
          <View style={s.logo}><Text style={{ fontSize: 26 }}>🍲</Text></View>
          <Text style={{ fontSize: 34, fontWeight: '800', color: '#fff' }}>Qonaq</Text>
        </Row>
        <Text style={{ fontSize: 22, fontWeight: '700', color: '#fff' }}>Казахстан глазами местных</Text>
      </View>
      <View style={{ flex: 1 }} />
      <View style={s.sheet}>
        {FEATURES.map(([emoji, title, sub, color]) => (
          <Row key={title} gap={14} style={{ alignItems: 'flex-start' }}>
            <View style={[s.fIcon, { backgroundColor: color }]}><Text style={{ fontSize: 20 }}>{emoji}</Text></View>
            <View style={{ flex: 1 }}>
              <Text style={{ fontSize: 15, fontWeight: '700', color: C.ink }}>{title}</Text>
              <Small>{sub}</Small>
            </View>
          </Row>
        ))}
        <Button type="gold" title="Начать" onPress={() => setStep('lang')} style={{ marginTop: 6 }} />
        <Row style={{ justifyContent: 'center' }} gap={4}>
          <Body color={C.ink2} style={{ fontSize: 13 }}>Уже есть аккаунт?</Body>
          <Pressable onPress={() => go('/login')}><Text style={{ color: C.primary, fontWeight: '700', fontSize: 13 }}>Войти</Text></Pressable>
        </Row>
      </View>
    </View>
  );
}

const s = StyleSheet.create({
  logo: { width: 48, height: 48, borderRadius: 16, backgroundColor: C.accent, alignItems: 'center', justifyContent: 'center' },
  sheet: { backgroundColor: C.surface, borderTopLeftRadius: 28, borderTopRightRadius: 28, padding: 24, gap: 16 },
  fIcon: { width: 44, height: 44, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  lang: { flexDirection: 'row', alignItems: 'center', backgroundColor: C.surface, borderRadius: 16, padding: 16, borderWidth: 1, borderColor: C.line },
  langActive: { backgroundColor: C.primarySoft, borderColor: C.primary, borderWidth: 2 },
});
