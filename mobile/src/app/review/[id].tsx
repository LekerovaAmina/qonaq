import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { api, ApiRequestError } from '@/api/client';
import { Button, Chip, H1, Header, Input, Notice, replace, Row, Screen, Small } from '@/components/q';
import { C } from '@/lib/theme';

const TAGS = ['Вкусный ужин', 'Красивые места', 'Гид говорит по-английски', 'Пунктуально', 'Уютно'];
const LABELS = ['', 'Плохо', 'Так себе', 'Нормально', 'Хорошо', 'Отлично!'];

export default function Review() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [rating, setRating] = useState(5);
  const [tags, setTags] = useState<string[]>(['Вкусный ужин']);
  const [text, setText] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const submit = async () => {
    setLoading(true);
    setError(null);
    try {
      const full = [tags.join(', '), text].filter(Boolean).join('. ');
      await api.review(id, rating, full || undefined);
      replace('/bookings');
    } catch (e) {
      setError(e instanceof ApiRequestError ? e.message : 'Нет связи с сервером');
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header title="Отзыв" />
      <Screen footer={<Button title="Опубликовать" onPress={submit} loading={loading} />}>
        <H1 center>Как прошла поездка?</H1>
        <Row gap={8} style={{ justifyContent: 'center' }}>
          {[1, 2, 3, 4, 5].map((n) => (
            <Pressable key={n} onPress={() => setRating(n)}><Text style={{ fontSize: 40, color: n <= rating ? C.accent : C.line }}>★</Text></Pressable>
          ))}
        </Row>
        <Small center color={C.warning}>{LABELS[rating]}</Small>
        <Small>Что понравилось</Small>
        <Row style={{ flexWrap: 'wrap' }}>
          {TAGS.map((t) => <Chip key={t} label={t} active={tags.includes(t)} onPress={() => setTags((v) => (v.includes(t) ? v.filter((x) => x !== t) : [...v, t]))} />)}
        </Row>
        <Input label="Ваш отзыв" value={text} onChangeText={setText} placeholder="Расскажите, что запомнилось" multiline />
        {error ? <Notice tone="danger" icon="⚠️" text={error} /> : null}
      </Screen>
    </View>
  );
}
