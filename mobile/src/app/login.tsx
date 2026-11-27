import { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { api, ApiRequestError } from '@/api/client';
import { Button, Caption, Card, go, H1, Header, Input, Notice, replace, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';

const DEMO = [
  ['li.wei@demo.kz', 'Турист (中文)'],
  ['anna@demo.kz', 'Турист (English)'],
  ['erlan@demo.kz', 'Гид'],
  ['aigul@demo.kz', 'Хозяйка ужина'],
  ['admin@demo.kz', 'Админ'],
];

export default function Login() {
  const { signIn } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const submit = async (e = email, p = password) => {
    setError(null);
    setLoading(true);
    try {
      const r = await api.login(e.trim(), p);
      signIn(r.token, r.user);
      replace(r.user.role === 'TOURIST' ? '/' : r.user.role === 'ADMIN' ? '/admin' : '/host');
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Нет связи с сервером. Бэкенд запущен?');
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen footer={<Button title="Войти" loading={loading} onPress={() => submit()} />}>
        <H1>С возвращением!</H1>
        <Small>Войдите по почте и паролю</Small>
        <Input label="Почта" value={email} onChangeText={setEmail} placeholder="you@mail.com" autoCapitalize="none" keyboardType="email-address" />
        <Input label="Пароль" value={password} onChangeText={setPassword} placeholder="••••••••" secureTextEntry onSubmitEditing={() => submit()} />
        <Button type="ghost" small title="Забыли пароль?" onPress={() => go('/forgot')} style={{ alignSelf: 'flex-end' }} />
        {error ? <Notice tone="danger" icon="⚠️" text={error} /> : null}
        <Row gap={4} style={{ justifyContent: 'center' }}>
          <Small>Нет аккаунта?</Small>
          <Pressable onPress={() => go('/register')}><Text style={{ color: C.primary, fontWeight: '700', fontSize: 13 }}>Зарегистрироваться</Text></Pressable>
        </Row>
        <Card style={{ gap: 8, marginTop: 8 }}>
          <Caption>ДЕМО-АККАУНТЫ · пароль demo1234</Caption>
          {DEMO.map(([mail, who]) => (
            <Pressable key={mail} onPress={() => { setEmail(mail); setPassword('demo1234'); submit(mail, 'demo1234'); }}>
              <Row style={{ justifyContent: 'space-between', paddingVertical: 4 }}>
                <Text style={{ color: C.primary, fontWeight: '600' }}>{mail}</Text>
                <Small>{who}</Small>
              </Row>
            </Pressable>
          ))}
        </Card>
      </Screen>
    </View>
  );
}
