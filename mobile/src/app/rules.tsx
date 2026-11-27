import { useState } from 'react';
import { Linking, Pressable, Text, View } from 'react-native';
import { api } from '@/api/client';
import type { RuleCategory } from '@/api/types';
import { Card, Chips, ErrorBox, H1, Label, Loading, Notice, Row, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

const TABS = [
  { key: 'LAW', label: '⚖️ Законы' },
  { key: 'CUSTOM', label: '🤝 Обычаи' },
  { key: 'TABLE', label: '🍽️ За столом' },
  { key: 'PRACTICAL', label: '🧭 Практика' },
];

export default function Rules() {
  const { lang } = useAuth();
  const [cat, setCat] = useState<RuleCategory>('LAW');
  const rules = useApi(() => api.rules(lang, cat), [lang, cat]);

  return (
    <Screen tab>
      <H1>Правила в Казахстане</H1>
      <Small>Что важно знать гостю: законы, обычаи и этикет за столом</Small>
      <Chips items={TABS} value={cat} onChange={(k) => setCat(k as RuleCategory)} />
      {cat === 'LAW' ? <Notice tone="primary" icon="ℹ️" text="Штрафы посчитаны по МРП 2026 года — 4 325 ₸" /> : null}
      {rules.loading ? <Loading /> : rules.error ? <ErrorBox error={rules.error} onRetry={rules.reload} /> : rules.data?.map((r) => (
        <Card key={r.id} style={{ flexDirection: 'row', gap: 12, alignItems: 'flex-start' }}>
          <View style={{ width: 40, height: 40, borderRadius: 12, alignItems: 'center', justifyContent: 'center', backgroundColor: r.isDo ? C.successSoft : C.dangerSoft }}>
            <Text style={{ fontSize: 18 }}>{r.isDo ? '✅' : '⛔'}</Text>
          </View>
          <View style={{ flex: 1, gap: 6 }}>
            <Label>{r.title}</Label>
            <Small>{r.body}</Small>
            <Row gap={8} style={{ flexWrap: 'wrap' }}>
              {r.fineKzt ? (
                <View style={{ backgroundColor: C.dangerSoft, borderRadius: 999, paddingHorizontal: 10, paddingVertical: 4 }}>
                  <Text style={{ color: C.danger, fontSize: 12, fontWeight: '700' }}>
                    {r.fineKzt.toLocaleString('ru-RU')} ₸{r.repeatFineKzt ? ` · повторно ${r.repeatFineKzt.toLocaleString('ru-RU')} ₸` : ''}
                  </Text>
                </View>
              ) : null}
              {r.legalRef ? <Small style={{ fontSize: 12 }}>{r.legalRef}</Small> : null}
              {r.sourceUrl ? <Pressable onPress={() => Linking.openURL(r.sourceUrl!)}><Text style={{ color: C.primary, fontSize: 12, fontWeight: '600' }}>источник</Text></Pressable> : null}
            </Row>
          </View>
        </Card>
      ))}
    </Screen>
  );
}
