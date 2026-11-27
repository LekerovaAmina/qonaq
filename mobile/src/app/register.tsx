import { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { api, ApiRequestError } from '@/api/client';
import type { Role } from '@/api/types';
import { Button, go, H1, Header, Input, Notice, replace, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';

export default function Register() {
  const { signIn, lang } = useAuth();
  const [role, setRole] = useState<Role>('TOURIST');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const submit = async () => {
    setError(null);
    if (!fullName.trim() || !email.includes('@') || password.length < 6) {
      setError('Заполните имя, почту и пароль (минимум 6 символов)');
      return;
    }
    setLoading(true);
    try {
      const r = await api.register({ email: email.trim(), password, fullName: fullName.trim(), role, language: lang });
      signIn(r.token, r.user);
      replace(r.devCode ? `/verify?dev=${r.devCode}` : '/verify');
    } catch (e) {
      setError(e instanceof ApiRequestError ? e.message : 'Нет связи с сервером');
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen footer={<Button title="Зарегистрироваться" loading={loading} onPress={submit} />}>
        <H1>Создать аккаунт</H1>
        <Small>Входите по почте — на неё придёт подтверждение брони и чек</Small>
        <Row gap={4} style={{ backgroundColor: C.surface, borderRadius: 14, padding: 4, borderWidth: 1, borderColor: C.line }}>
          {(['TOURIST', 'HOST', 'GUIDE'] as Role[]).map((r) => (
            <Pressable key={r} onPress={() => setRole(r)} style={{ flex: 1, paddingVertical: 10, borderRadius: 10, alignItems: 'center', backgroundColor: role === r ? C.primary : 'transparent' }}>
              <Text style={{ fontWeight: '700', fontSize: 13, color: role === r ? '#fff' : C.ink }}>{r === 'TOURIST' ? 'Я турист' : r === 'HOST' ? 'Принимаю гостей' : 'Я гид'}</Text>
            </Pressable>
          ))}
        </Row>
        <Input label="Имя" value={fullName} onChangeText={setFullName} placeholder="Wang Fang" />
        <Input label="Почта" value={email} onChangeText={setEmail} placeholder="you@mail.com" autoCapitalize="none" keyboardType="email-address" />
        <Input label="Пароль" value={password} onChangeText={setPassword} placeholder="минимум 6 символов" secureTextEntry />
        {role !== 'TOURIST' ? <Notice tone="warning" icon="🛡️" text="Профиль хозяина проверяет администратор — после этого ваши ужины появятся в ленте" /> : null}
        {error ? <Notice tone="danger" icon="⚠️" text={error} /> : null}
        <Row gap={4} style={{ justifyContent: 'center' }}>
          <Small>Уже есть аккаунт?</Small>
          <Pressable onPress={() => go('/login')}><Text style={{ color: C.primary, fontWeight: '700', fontSize: 13 }}>Войти</Text></Pressable>
        </Row>
      </Screen>
    </View>
  );
}
