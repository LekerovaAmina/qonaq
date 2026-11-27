import { useLocalSearchParams } from 'expo-router';
import { useCallback, useEffect, useRef, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { api, wsUrl } from '@/api/client';
import type { ChatMessage } from '@/api/types';
import { Caption, Header, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';

const QUICK: Record<string, string[]> = {
  zh: ['我在哪里和您见面？', '我会晚到十分钟', '谢谢！'],
  en: ['Where should I meet you?', 'I am 10 minutes late', 'Thank you!'],
  ru: ['Где вас встретить?', 'Я опаздываю на 10 минут', 'Спасибо!'],
  kk: ['Сізді қай жерден күтіп алайын?', 'Мен 10 минут кешігемін', 'Рахмет!'],
};

/** Чат внутри брони: опрос раз в 3 секунды, сообщения собеседника — в переводе */
export default function Chat() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { user } = useAuth();
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [text, setText] = useState('');
  const [error, setError] = useState<string | null>(null);
  const scroll = useRef<{ scrollToEnd: (o?: { animated?: boolean }) => void } | null>(null);

  const load = useCallback(() => {
    api.messages(id).then((m) => { setMessages(m); setError(null); }).catch((e) => setError(e.message));
  }, [id]);

  // WebSocket: сервер сам сообщает о новом сообщении. Если сокет недоступен — запасной опрос раз в 10 с.
  const [live, setLive] = useState(false);
  useEffect(() => {
    load();
    let ws: WebSocket | null = null;
    let closed = false;
    const connect = () => {
      const url = wsUrl();
      if (!url) return;
      ws = new WebSocket(url);
      ws.onopen = () => setLive(true);
      ws.onmessage = (e) => {
        try { const ev = JSON.parse(String(e.data)); if (ev.type === 'message' && ev.bookingId === id) load(); } catch {}
      };
      ws.onclose = () => { setLive(false); if (!closed) setTimeout(connect, 3000); };
    };
    connect();
    const t = setInterval(load, 10000);
    return () => { closed = true; ws?.close(); clearInterval(t); };
  }, [load, id]);

  const send = async (value = text) => {
    const v = value.trim();
    if (!v) return;
    setText('');
    try {
      const m = await api.sendMessage(id, v);
      setMessages((prev) => [...prev, m]);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Не отправлено');
    }
  };

  const quick = QUICK[user?.language ?? 'ru'] ?? QUICK.ru;

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header title="Чат" right={<Caption color={live ? C.success : C.ink2}>{live ? "● онлайн" : "○ подключаемся"} · 🌐 перевод</Caption>} />
      <ScrollView ref={scroll as never} style={{ flex: 1 }} contentContainerStyle={{ padding: 16, gap: 10 }} onContentSizeChange={() => scroll.current?.scrollToEnd({ animated: true })}>
        {messages.length === 0 ? <Small center>Напишите хозяину или гиду — сообщение переведётся на его язык</Small> : null}
        {messages.map((m) => (
          <View key={m.id} style={[s.bubble, m.mine ? s.mine : s.theirs]}>
            <Text style={{ color: m.mine ? '#fff' : C.ink, fontSize: 15 }}>{m.text}</Text>
            {m.translated ? <Caption style={{ marginTop: 4 }}>переведено · {m.original}</Caption> : null}
          </View>
        ))}
        {error ? <Small color={C.danger}>{error}</Small> : null}
      </ScrollView>
      <View style={s.composer}>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>
          {quick.map((q) => (
            <Pressable key={q} onPress={() => send(q)} style={s.quick}><Text style={{ fontSize: 13, color: C.ink }}>{q}</Text></Pressable>
          ))}
        </ScrollView>
        <View style={{ flexDirection: 'row', gap: 10, alignItems: 'center' }}>
          <TextInput value={text} onChangeText={setText} onSubmitEditing={() => send()} placeholder="Сообщение…" placeholderTextColor={C.ink2} style={s.input} />
          <Pressable onPress={() => send()} style={s.send}><Text style={{ color: '#fff', fontSize: 18 }}>➤</Text></Pressable>
        </View>
      </View>
    </View>
  );
}

const s = StyleSheet.create({
  bubble: { maxWidth: '80%', paddingHorizontal: 14, paddingVertical: 10, borderRadius: 18 },
  mine: { alignSelf: 'flex-end', backgroundColor: C.primary, borderBottomRightRadius: 4 },
  theirs: { alignSelf: 'flex-start', backgroundColor: C.surface, borderBottomLeftRadius: 4 },
  composer: { backgroundColor: C.surface, padding: 12, gap: 10, borderTopWidth: 1, borderTopColor: C.line },
  quick: { borderWidth: 1, borderColor: C.line, borderRadius: 999, paddingHorizontal: 12, paddingVertical: 7 },
  input: { flex: 1, backgroundColor: C.bg, borderRadius: 999, paddingHorizontal: 16, paddingVertical: 12, fontSize: 15, color: C.ink },
  send: { width: 44, height: 44, borderRadius: 22, backgroundColor: C.primary, alignItems: 'center', justifyContent: 'center' },
});
