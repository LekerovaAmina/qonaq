import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { View } from 'react-native';
import { api, ApiRequestError } from '@/api/client';
import { Body, Button, H1, Input, Notice, replace, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';

/** Подтверждение почты 6-значным кодом */
export default function Verify() {
  const { dev } = useLocalSearchParams<{ dev?: string }>();
  const { user, refresh } = useAuth();
  const [code, setCode] = useState('');
  const [devCode, setDevCode] = useState(dev);
  const [msg, setMsg] = useState<{ t: string; tone: 'danger' | 'success' } | null>(null);
  const [busy, setBusy] = useState(false);
  const next = () => replace(user?.role === 'TOURIST' ? '/' : '/host');

  const submit = async () => {
    setBusy(true); setMsg(null);
    try { await api.verifyEmail(code.trim()); await refresh(); next(); }
    catch (e) { setMsg({ t: e instanceof ApiRequestError ? e.message : 'Нет связи', tone: 'danger' }); }
    finally { setBusy(false); }
  };
  const resend = async () => {
    try { const r = await api.resendCode(); setDevCode(r.devCode); setMsg({ t: 'Отправили новый код', tone: 'success' }); }
    catch (e) { setMsg({ t: e instanceof ApiRequestError ? e.message : 'Нет связи', tone: 'danger' }); }
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Screen footer={<Button title="Подтвердить" loading={busy} disabled={code.trim().length !== 6} onPress={submit} />}>
        <H1>Подтвердите почту</H1>
        <Body>Мы отправили 6-значный код на {user?.email ?? 'вашу почту'}. Без подтверждения нельзя бронировать и публиковать анкеты.</Body>
        <Input label="Код из письма" value={code} onChangeText={(t) => setCode(t.replace(/\D/g, '').slice(0, 6))} keyboardType="number-pad" placeholder="123456" />
        {devCode ? <Notice tone="warning" icon="🧪" text={`Демо-режим (почтовый сервер не подключён): код ${devCode}`} /> : null}
        {msg ? <Notice tone={msg.tone} text={msg.t} /> : null}
        <Button type="ghost" title="Отправить код ещё раз" onPress={resend} />
        <Button type="ghost" title="Позже" onPress={next} />
        <Small>Код действует 15 минут.</Small>
      </Screen>
    </View>
  );
}
