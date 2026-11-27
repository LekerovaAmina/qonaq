import { useState } from 'react';
import { View } from 'react-native';
import { api, ApiRequestError } from '@/api/client';
import { Body, Button, H1, Header, Input, Notice, replace, Screen } from '@/components/q';
import { C } from '@/lib/theme';

/** Сброс пароля: email → код из письма → новый пароль */
export default function Forgot() {
  const [step, setStep] = useState<1 | 2>(1);
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [pass, setPass] = useState('');
  const [dev, setDev] = useState<string | undefined>();
  const [msg, setMsg] = useState<{ t: string; tone: 'danger' | 'success' } | null>(null);
  const [busy, setBusy] = useState(false);

  const send = async () => {
    setBusy(true); setMsg(null);
    try { const r = await api.forgotPassword(email.trim()); setDev(r.devCode); setStep(2); }
    catch (e) { setMsg({ t: e instanceof ApiRequestError ? e.message : 'Нет связи', tone: 'danger' }); }
    finally { setBusy(false); }
  };
  const reset = async () => {
    setBusy(true); setMsg(null);
    try { await api.resetPassword(email.trim(), code.trim(), pass); setMsg({ t: 'Пароль изменён — войдите с новым паролем', tone: 'success' }); setTimeout(() => replace('/login'), 1200); }
    catch (e) { setMsg({ t: e instanceof ApiRequestError ? e.message : 'Нет связи', tone: 'danger' }); }
    finally { setBusy(false); }
  };

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen footer={step === 1
        ? <Button title="Получить код" loading={busy} onPress={send} disabled={!email.includes('@')} />
        : <Button title="Сменить пароль" loading={busy} onPress={reset} disabled={code.length !== 6 || pass.length < 6} />}>
        <H1>Сброс пароля</H1>
        {step === 1 ? (
          <>
            <Body>Введите почту — пришлём код для сброса.</Body>
            <Input label="Почта" value={email} onChangeText={setEmail} autoCapitalize="none" keyboardType="email-address" placeholder="you@mail.com" />
          </>
        ) : (
          <>
            <Body>Если такая почта есть, мы отправили на неё код.</Body>
            {dev ? <Notice tone="warning" icon="🧪" text={`Демо-режим: код ${dev}`} /> : null}
            <Input label="Код из письма" value={code} onChangeText={(t) => setCode(t.replace(/\D/g, '').slice(0, 6))} keyboardType="number-pad" />
            <Input label="Новый пароль (минимум 6 символов)" value={pass} onChangeText={setPass} secureTextEntry />
          </>
        )}
        {msg ? <Notice tone={msg.tone} text={msg.t} /> : null}
      </Screen>
    </View>
  );
}
