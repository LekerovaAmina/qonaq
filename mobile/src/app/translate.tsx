import { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { api } from '@/api/client';
import type { Lang } from '@/api/types';
import { Button, Caption, Card, go, H1, Header, Input, Label, Notice, Row, Screen, Small } from '@/components/q';
import { speak } from '@/lib/speech';
import { C } from '@/lib/theme';

const LANGS: { key: Lang; label: string }[] = [
  { key: 'zh', label: '中文' }, { key: 'en', label: 'English' }, { key: 'ru', label: 'Русский' }, { key: 'kk', label: 'Қазақша' },
];
const SPEECH: Record<Lang, string> = { zh: 'zh-CN', en: 'en-US', ru: 'ru-RU', kk: 'kk-KZ' };

/** Переводчик: любое направление zh / en / ru / kk. Онлайн — Claude, офлайн — разговорник */
export default function Translate() {
  const [from, setFrom] = useState<Lang>('zh');
  const [to, setTo] = useState<Lang>('kk');
  const [text, setText] = useState('');
  const [out, setOut] = useState<{ text: string | null; engine: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const [offline, setOffline] = useState(false);

  const run = async () => {
    if (!text.trim()) return;
    setBusy(true); setOffline(false);
    try { setOut(await api.translate(text.trim(), from, to)); }
    catch { setOffline(true); setOut(null); }
    finally { setBusy(false); }
  };
  const swap = () => { setFrom(to); setTo(from); setOut(null); };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>Переводчик</H1>
        <Small>Китайский, английский, русский и казахский — в любую сторону.</Small>
        <Card style={{ gap: 12 }}>
          <LangRow value={from} onChange={(l) => { setFrom(l); setOut(null); }} />
          <Row style={{ justifyContent: 'center' }}>
            <Pressable onPress={swap} style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' }}>
              <Text style={{ fontSize: 20, color: C.primary }}>⇅</Text>
            </Pressable>
          </Row>
          <LangRow value={to} onChange={(l) => { setTo(l); setOut(null); }} />
        </Card>
        <Input label="Текст" value={text} onChangeText={setText} multiline placeholder={from === 'zh' ? '请问洗手间在哪里？' : 'Где ближайший туалет?'} style={{ minHeight: 90 }} />
        <Button title="Перевести" loading={busy} onPress={run} />
        {out?.text ? (
          <Card style={{ gap: 10, backgroundColor: C.primarySoft }}>
            <Text style={{ fontSize: 22, fontWeight: '700', color: C.ink }}>{out.text}</Text>
            <Row style={{ justifyContent: 'space-between' }}>
              <Caption>{out.engine === 'claude' ? '✨ Перевёл Claude AI' : out.engine === 'phrasebook' ? '📖 Из разговорника (работает быстро)' : ''}</Caption>
              <Button small type="secondary" title="🔊 Озвучить" onPress={() => speak(out.text!, SPEECH[to])} />
            </Row>
          </Card>
        ) : out ? <Notice tone="warning" icon="📡" text="AI-перевод сейчас недоступен. Попробуйте фразу из разговорника — он работает без интернета." /> : null}
        {offline ? <Notice tone="warning" icon="📴" text="Нет интернета. Без сети работает разговорник с готовыми фразами." /> : null}
        <Button type="ghost" title="📖 Разговорник (офлайн)" onPress={() => go('/phrasebook')} />
        <Caption>Офлайн: пакет готовых фраз ~200 КБ. Перевод любого текста без интернета — в планах (модель весит сотни МБ).</Caption>
      </Screen>
    </View>
  );
}

function LangRow({ value, onChange }: { value: Lang; onChange: (l: Lang) => void }) {
  return (
    <View style={{ flexDirection: 'row', gap: 6 }}>
      {LANGS.map((l) => (
        <Pressable key={l.key} onPress={() => onChange(l.key)} style={{ flex: 1, paddingVertical: 10, borderRadius: 14, alignItems: 'center', backgroundColor: value === l.key ? C.primary : C.bg }}>
          <Text style={{ fontWeight: '700', fontSize: 13, color: value === l.key ? '#fff' : C.ink }}>{l.label}</Text>
        </Pressable>
      ))}
    </View>
  );
}
