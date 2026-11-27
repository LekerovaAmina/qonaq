import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { View } from 'react-native';
import { api } from '@/api/client';
import type { ExperienceType } from '@/api/types';
import { ExperienceCard } from '@/components/experience-card';
import { Chips, ErrorBox, H1, Header, Loading, Screen, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

const TYPES = [
  { key: 'ALL', label: 'Всё' },
  { key: 'HOME_DINNER', label: 'Ужины' },
  { key: 'TOUR', label: 'Туры' },
  { key: 'MASTERCLASS', label: 'Мастер-классы' },
];
const TITLES: Record<string, string> = { ALL: 'Впечатления', HOME_DINNER: 'Ужины у семей', TOUR: 'Туры', MASTERCLASS: 'Мастер-классы' };

export default function Experiences() {
  const params = useLocalSearchParams<{ type?: string; parkId?: string }>();
  const { lang } = useAuth();
  const [type, setType] = useState(params.type ?? 'ALL');
  const list = useApi(
    () => api.experiences(lang, { type: type === 'ALL' ? undefined : (type as ExperienceType), parkId: params.parkId }),
    [type, lang, params.parkId],
  );

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen>
        <H1>{TITLES[type]}</H1>
        <Small>Проверенные хозяева и гиды. Точный адрес — после оплаты.</Small>
        <Chips items={TYPES} value={type} onChange={setType} />
        {list.loading ? <Loading /> : list.error ? <ErrorBox error={list.error} onRetry={list.reload} /> : (
          <View style={{ gap: 14 }}>
            {list.data?.length === 0 ? <Small>Пока ничего нет</Small> : null}
            {list.data?.map((e) => <ExperienceCard key={e.id} item={e} />)}
          </View>
        )}
      </Screen>
    </View>
  );
}
