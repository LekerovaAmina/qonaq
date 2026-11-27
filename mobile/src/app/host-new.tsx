import { useLocalSearchParams } from 'expo-router';
import * as ImagePicker from 'expo-image-picker';
import { useEffect, useState } from 'react';
import { Image, Pressable, Text, View } from 'react-native';
import { api, ApiRequestError, fileUrl } from '@/api/client';
import type { ExperienceType } from '@/api/types';
import { Body, Button, Card, Chips, H1, Header, Input, Label, Notice, replace, Row, Screen, Small } from '@/components/q';
import { formatDate } from '@/lib/format';
import { useAuth } from '@/lib/auth';
import { C } from '@/lib/theme';

const CITIES: Record<string, { lat: number; lng: number }> = {
  'Алматы': { lat: 43.238, lng: 76.945 }, 'Астана': { lat: 51.128, lng: 71.43 }, 'Шымкент': { lat: 42.315, lng: 69.586 },
  'Туркестан': { lat: 43.297, lng: 68.251 }, 'Тараз': { lat: 42.9, lng: 71.366 }, 'Актау': { lat: 43.651, lng: 51.16 },
};
const TIMES = ['10:00', '13:00', '16:00', '19:00'];

function nextDays(n: number) {
  return Array.from({ length: n }, (_, i) => { const d = new Date(); d.setDate(d.getDate() + i + 1); d.setHours(0, 0, 0, 0); return d; });
}

/** Создание анкеты: «Приходите на тёплый ужин», мастер-класс или тур (для гида) + даты */
export default function HostNew() {
  const { id } = useLocalSearchParams<{ id?: string }>();
  const editing = !!id;
  const { user, lang } = useAuth();
  const [photo, setPhoto] = useState<string | undefined>();
  const [uploading, setUploading] = useState(false);
  const [slots, setSlots] = useState<{ id: string; startsAt: string; seatsTotal: number; seatsLeft: number }[]>([]);
  const isGuide = user?.role === 'GUIDE';
  const [type, setType] = useState<ExperienceType>(isGuide ? 'TOUR' : 'HOME_DINNER');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [city, setCity] = useState('Алматы');
  const [meeting, setMeeting] = useState('');
  const [price, setPrice] = useState('12000');
  const [guests, setGuests] = useState('6');
  const [duration, setDuration] = useState('150');
  const [languages, setLanguages] = useState('ru,kk,en');
  const [includes, setIncludes] = useState('');
  const [days, setDays] = useState<number[]>(id ? [] : [1, 3]);
  const [time, setTime] = useState('19:00');
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const dates = nextDays(10);

  // Редактирование: подставляем текущие данные анкеты
  useEffect(() => {
    if (!id) return;
    api.experience(id, lang).then((d) => {
      const c = d.card;
      setType(c.type); setTitle(c.title); setDescription(d.description ?? ''); setCity(CITIES[c.city] ? c.city : 'Алматы');
      setPrice(String(Math.round(c.pricePerGuestTiyn / 100))); setGuests(String(c.maxGuests)); setDuration(String(c.durationMin));
      setLanguages(c.languages ?? ''); setIncludes(d.includes ?? ''); setPhoto(c.photoUrl ?? undefined); setSlots(d.slots);
    }).catch(() => {});
  }, [id, lang]);

  const pickPhoto = async () => {
    const r = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], quality: 0.7, allowsEditing: true, aspect: [4, 3] });
    if (r.canceled || !r.assets?.[0]) return;
    setUploading(true); setErr(null);
    try { const u = await api.upload(r.assets[0].uri, r.assets[0].mimeType ?? 'image/jpeg'); setPhoto(u.url); }
    catch (e) { setErr(e instanceof ApiRequestError ? e.message : 'Не удалось загрузить фото'); }
    finally { setUploading(false); }
  };
  const removeSlot = async (slotId: string) => {
    try { await api.deleteSlot(id!, slotId); setSlots(slots.filter((x) => x.id !== slotId)); }
    catch (e) { setErr(e instanceof ApiRequestError ? e.message : 'Нет связи'); }
  };

  const submit = async () => {
    setErr(null);
    if (title.trim().length < 5) return setErr('Название — минимум 5 символов');
    if (!editing && !days.length) return setErr('Выберите хотя бы одну дату');
    setBusy(true);
    try {
      const c = CITIES[city];
      const body = {
        type, title: title.trim(), description: description.trim() || undefined, city, lat: c.lat, lng: c.lng,
        meetingPoint: meeting.trim() || undefined, pricePerGuestTiyn: Math.round(Number(price) * 100),
        maxGuests: Number(guests), durationMin: Number(duration), languages, includes: includes.trim() || undefined, photoUrl: photo,
      };
      const e = editing ? await api.updateExperience(id!, body) : await api.createExperience(body);
      const [hh, mm] = time.split(':').map(Number);
      for (const i of days) {
        const d = new Date(dates[i]); d.setHours(hh, mm, 0, 0);
        await api.addSlot(e.card.id, d.toISOString(), Number(guests));
      }
      replace('/host');
    } catch (e) {
      setErr(e instanceof ApiRequestError ? e.message : 'Нет связи с сервером');
    } finally { setBusy(false); }
  };

  const types = isGuide
    ? [{ key: 'TOUR', label: '🏔️ Тур' }]
    : [{ key: 'HOME_DINNER', label: '🍲 Ужин дома' }, { key: 'MASTERCLASS', label: '🫓 Мастер-класс' }];

  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <Header />
      <Screen footer={<Button title={editing ? 'Сохранить' : 'Опубликовать'} loading={busy} onPress={submit} />}>
        <H1>{editing ? 'Изменить анкету' : isGuide ? 'Новый тур' : 'Новая анкета'}</H1>
        <Small>{editing ? 'Менять можно, пока никто не забронировал. Если бронь уже есть — договоритесь с гостями в чате.' : 'Гости увидят её в ленте после того, как администратор проверит ваш профиль.'}</Small>
        <Pressable onPress={pickPhoto} style={{ height: 180, borderRadius: 22, overflow: 'hidden', backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center', borderWidth: 2, borderColor: '#CFE6F7', borderStyle: 'dashed' }}>
          {photo ? <Image source={{ uri: fileUrl(photo) }} style={{ position: 'absolute', top: 0, left: 0, right: 0, bottom: 0 }} resizeMode="cover" /> : null}
          <View style={{ backgroundColor: '#ffffffdd', borderRadius: 14, paddingHorizontal: 14, paddingVertical: 8 }}>
            <Text style={{ color: C.primary, fontWeight: '700' }}>{uploading ? 'Загружаем…' : photo ? '📷 Заменить фото' : '📷 Добавить фото'}</Text>
          </View>
        </Pressable>
        <Chips items={types} value={type} onChange={(k) => setType(k as ExperienceType)} />
        <Input label="Название" value={title} onChangeText={setTitle} placeholder={isGuide ? 'Кольсай и Каинды за один день' : 'Приходите на тёплый ужин: бешбармак в кругу семьи'} />
        <Input label="Описание" value={description} onChangeText={setDescription} multiline placeholder="Кто вы, что приготовите, как проходит вечер" style={{ minHeight: 90 }} />
        <Label>Город</Label>
        <Chips items={Object.keys(CITIES).map((k) => ({ key: k, label: k }))} value={city} onChange={setCity} />
        <Input label="Место встречи (точный адрес гость увидит после оплаты)" value={meeting} onChangeText={setMeeting} placeholder="мкр. Самал-2, у ТЦ" />
        <Row gap={10}>
          <View style={{ flex: 1 }}><Input label="Цена, ₸ / гость" value={price} onChangeText={setPrice} keyboardType="numeric" /></View>
          <View style={{ flex: 1 }}><Input label="Гостей макс." value={guests} onChangeText={setGuests} keyboardType="numeric" /></View>
        </Row>
        <Row gap={10}>
          <View style={{ flex: 1 }}><Input label="Длительность, мин" value={duration} onChangeText={setDuration} keyboardType="numeric" /></View>
          <View style={{ flex: 1 }}><Input label="Языки" value={languages} onChangeText={setLanguages} /></View>
        </Row>
        <Input label="Что входит" value={includes} onChangeText={setIncludes} placeholder="Бешбармак, баурсаки, чай" />

        {editing && slots.length ? (
          <Card style={{ gap: 8 }}>
            <Label>Текущие даты</Label>
            {slots.map((sl) => (
              <Row key={sl.id} style={{ justifyContent: 'space-between' }}>
                <Small>{formatDate(sl.startsAt)} · мест {sl.seatsLeft}/{sl.seatsTotal}</Small>
                {sl.seatsLeft === sl.seatsTotal ? <Button small type="danger" title="Удалить" onPress={() => removeSlot(sl.id)} /> : <Small>есть брони</Small>}
              </Row>
            ))}
          </Card>
        ) : null}
        <Card style={{ gap: 10 }}>
          <Label>{editing ? 'Добавить даты' : 'Даты'}</Label>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
            {dates.map((d, i) => {
              const on = days.includes(i);
              return (
                <Pressable key={i} onPress={() => setDays(on ? days.filter((x) => x !== i) : [...days, i])}
                  style={{ paddingHorizontal: 12, paddingVertical: 8, borderRadius: 14, backgroundColor: on ? C.primary : C.primarySoft }}>
                  <Text style={{ color: on ? '#fff' : C.primary, fontWeight: '700', fontSize: 13 }}>
                    {d.toLocaleDateString('ru-RU', { weekday: 'short', day: 'numeric', month: 'short' })}
                  </Text>
                </Pressable>
              );
            })}
          </View>
          <Label>Время</Label>
          <Chips items={TIMES.map((t) => ({ key: t, label: t }))} value={time} onChange={setTime} />
        </Card>
        {err ? <Notice tone="danger" icon="⚠️" text={err} /> : null}
        <Body> </Body>
      </Screen>
    </View>
  );
}
