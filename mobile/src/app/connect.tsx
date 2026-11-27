import { View } from 'react-native';
import { Badge, Body, Button, Card, go, H1, H3, Header, Notice, Row, Screen, SectionHeader, Small } from '@/components/q';
import { C } from '@/lib/theme';

/** Связь для туриста: eSIM до вылета, SIM в аэропорту, офлайн-режим */
export default function Connect() {
  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>Интернет в Казахстане</H1>
        <Small>Ваш оператор может не работать или роуминг будет дорогим — вот 3 способа остаться на связи.</Small>

        <SectionHeader title="1. eSIM до вылета" />
        <Card style={{ gap: 10 }}>
          <Row style={{ justifyContent: 'space-between' }}>
            <H3>Туристическая eSIM</H3>
            <Badge tone="warning" label="скоро" />
          </Row>
          <Body>Купите в Qonaq ещё дома — интернет включится сразу после посадки. Работает на сетях Beeline и Kcell.</Body>
          <Small>Ориентир: от ~$10 за 5 ГБ на 30 дней. Продажа через партнёров — подключаем после пилота.</Small>
          <Button type="secondary" title="Уведомить, когда появится" onPress={() => {}} />
        </Card>

        <SectionHeader title="2. SIM-карта в аэропорту" />
        <Card style={{ gap: 8 }}>
          <Body>В зале прилёта стойки Beeline, Kcell, Tele2 и Altel стоят рядом. Beeline работает круглосуточно.</Body>
          <Small>• Возьмите паспорт — SIM регистрируют на него{'\n'}• Попросите туристический пакет с интернетом{'\n'}• Tele2 обычно дешевле, Beeline и Kcell лучше ловят за городом</Small>
          <Button type="ghost" title="Показать фразу продавцу 💬" onPress={() => go('/phrasebook')} />
        </Card>

        <SectionHeader title="3. Без интернета" />
        <Notice tone="success" icon="📴" text="В горах связи может не быть. Брони, билеты, разговорник и правила в Qonaq работают офлайн — откройте их один раз при интернете." />
      </Screen>
    </View>
  );
}
