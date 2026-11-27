import { useState } from 'react';
import { Linking, View } from 'react-native';
import { Body, Button, Card, Chips, H1, H3, Header, Notice, Screen, Small } from '@/components/q';
import { C } from '@/lib/theme';

type Way = { system: string; how: string[]; url: string; note?: string };
const CITIES: Record<string, Way> = {
  ALMATY: {
    system: 'Onay',
    how: ['Скачайте приложение Onay и откройте виртуальную карту', 'Пополните её с банковской карты в приложении', 'В автобусе приложите телефон или отсканируйте QR', 'Пластиковую карту можно купить в аэропорту и на вокзале Алматы-1'],
    url: 'https://onay.kz',
    note: 'В Алматы постепенно запускают и Avtobys — с оплатой банковской картой и Apple/Google Pay.',
  },
  ASTANA: {
    system: 'Avtobys',
    how: ['Приложите банковскую карту Visa/Mastercard или телефон к терминалу', 'Или скачайте Avtobys и оплатите по QR в салоне', 'Туристическую транспортную карту продают в аэропорту'],
    url: 'https://avtobys.kz',
  },
  OTHER: {
    system: 'Avtobys',
    how: ['Скачайте Avtobys, зарегистрируйтесь по номеру телефона', 'Пополните кошелёк банковской картой', 'В автобусе: QR, NFC или номер транспорта'],
    url: 'https://avtobys.kz',
    note: 'Avtobys работает более чем в 20 городах Казахстана.',
  },
};

/** Проезд: наличные в автобусах не принимают — подсказываем, как платить в этом городе */
export default function Transport() {
  const [city, setCity] = useState('ALMATY');
  const w = CITIES[city];
  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>Как оплатить проезд</H1>
        <Notice tone="warning" icon="💵" text="Наличные в автобусах не принимают. Выберите город — покажем, как платить." />
        <Chips items={[{ key: 'ALMATY', label: 'Алматы' }, { key: 'ASTANA', label: 'Астана' }, { key: 'OTHER', label: 'Другие города' }]} value={city} onChange={setCity} />
        <Card style={{ gap: 10 }}>
          <H3>Система: {w.system}</H3>
          {w.how.map((h, i) => <Body key={h}>{i + 1}. {h}</Body>)}
          {w.note ? <Small>{w.note}</Small> : null}
          <Button title={`Открыть ${w.system}`} onPress={() => Linking.openURL(w.url)} />
        </Card>
        <Small>В планах: партнёрство с Avtobys и Onay — покупка билета прямо в Qonaq.</Small>
      </Screen>
    </View>
  );
}
