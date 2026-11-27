import { Redirect } from 'expo-router';
import { Image, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { api } from '@/api/client';
import { ExperienceCard } from '@/components/experience-card';
import { PlacePhoto } from '@/components/place-photo';
import type { Place } from '@/api/types';
import { Badge, Caption, Card, ErrorBox, go, GradientCard, H1, Loading, Row, Screen, SectionHeader, Small } from '@/components/q';
import { useAuth } from '@/lib/auth';
import { C, TILE, shadow } from '@/lib/theme';
import { useApi } from '@/lib/useApi';

/** Главная в стиле Yandex Go: сетка сервисов-плиток, ниже — парки и рекомендации */
export default function Home() {
  const { user, ready, lang } = useAuth();
  const parks = useApi(() => api.parks(lang), [lang]);
  const feed = useApi(() => api.experiences(lang), [lang]);
  const places = useApi(() => api.places(lang), [lang]);

  if (!ready) return null;
  if (!user) return <Redirect href={"/welcome" as never} />;
  if (user.role === 'HOST' || user.role === 'GUIDE') return <Redirect href={"/host" as never} />;
  if (user.role === 'ADMIN') return <Redirect href={"/admin" as never} />;

  const kolsai = parks.data?.find((p) => p.name.includes('Кольсай') || p.name.includes('Kolsai'));
  const firstName = user.fullName.split(' ')[0];

  return (
    <Screen tab>
      {/* Шапка */}
      <Row style={{ justifyContent: 'space-between' }}>
        <Pressable onPress={() => go('/map')} style={s.city}>
          <Text style={{ fontSize: 14 }}>📍</Text>
          <Text style={{ fontWeight: '700', color: C.ink }}>Казахстан</Text>
          <Text style={{ color: C.ink2 }}>▾</Text>
        </Pressable>
        <Pressable onPress={() => go('/profile')} style={s.avatar}>
          <Text style={{ fontWeight: '800', color: C.primary }}>{firstName.charAt(0)}</Text>
        </Pressable>
      </Row>
      <View>
        <Small>Сәлем, {firstName}!</Small>
        <H1>Куда поедем?</H1>
      </View>
      <Pressable onPress={() => go('/map')} style={s.search}>
        <Text style={{ fontSize: 16 }}>🔍</Text>
        <Text style={{ color: C.ink2, fontSize: 15 }}>Озеро, город или ужин…</Text>
      </Pressable>

      {user.emailVerified === false ? (
        <Card onPress={() => go('/verify')} style={{ backgroundColor: C.warningSoft }}>
          <Text style={{ fontWeight: '700', color: C.warning }}>📧 Подтвердите почту, чтобы бронировать →</Text>
        </Card>
      ) : null}
      {/* AI-планировщик */}
      <GradientCard onPress={() => go('/plan')} style={{ flexDirection: 'row', alignItems: 'center', gap: 12 }}>
        <View style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: '#ffffff33', alignItems: 'center', justifyContent: 'center' }}><Text style={{ fontSize: 24 }}>✨</Text></View>
        <View style={{ flex: 1 }}>
          <Text style={{ fontWeight: '800', color: '#fff', fontSize: 16 }}>Куда поехать сейчас?</Text>
          <Text style={{ color: '#ffffffdd', fontSize: 13 }}>AI учтёт погоду, толпы и праздники</Text>
        </View>
        <View style={{ backgroundColor: '#ffffff33', borderRadius: 14, paddingHorizontal: 12, paddingVertical: 6 }}><Text style={{ color: '#fff', fontWeight: '700' }}>План ↗</Text></View>
      </GradientCard>

      {/* Сервисы */}
      <View style={{ flexDirection: 'row', gap: 10 }}>
        <Tile big title="Ужины у семей" sub="Бешбармак дома у казахов" emoji="🍲" img={IMG.dinner} color={TILE.dinner} onPress={() => go('/experiences?type=HOME_DINNER')} />
        <View style={{ flex: 1, gap: 10 }}>
          <Tile title="Туры" sub="с местным гидом" emoji="🏔️" img={IMG.tour} color={TILE.tour} onPress={() => go('/experiences?type=TOUR')} />
          <Tile title="Мастер-классы" emoji="🫓" img={IMG.master} color={TILE.master} onPress={() => go('/experiences?type=MASTERCLASS')} />
        </View>
      </View>
      <View style={{ flexDirection: 'row', gap: 10 }}>
        <Tile title="Карта" sub="природа и памятники" emoji="🗺️" img={IMG.map} color={TILE.map} onPress={() => go('/map')} />
        <Tile title="Нацпарки" sub={kolsai ? `Кольсай ${kolsai.loadIndex}/100` : 'загруженность'} emoji="🌲" img={IMG.parks} color={TILE.parks} onPress={() => go('/parks')} />
        <Tile title="Правила" sub="штрафы и обычаи" emoji="📖" img={IMG.rules} color={TILE.rules} onPress={() => go('/rules')} />
      </View>
      <View style={{ flexDirection: 'row', gap: 10 }}>
        <Tile title="Переводчик" sub="中文 · EN · RU · KZ" emoji="💬" img={IMG.translate} color={TILE.phrases} onPress={() => go('/translate')} />
        <Tile title="Мои брони" sub="работают без сети" emoji="🎫" img={IMG.bookings} color={TILE.bookings} onPress={() => go('/bookings')} />
      </View>
      <View style={{ flexDirection: 'row', gap: 10 }}>
        <Tile title="Проезд" sub="Onay и Avtobys" emoji="🚌" img={IMG.transport} color={TILE.map} onPress={() => go('/transport')} />
        <Tile title="Интернет" sub="eSIM и SIM-карты" emoji="📶" img={IMG.internet} color={TILE.master} onPress={() => go('/connect')} />
      </View>

      {/* Загруженность парков */}
      <SectionHeader title="Нацпарки сейчас" action="Все" onAction={() => go('/parks')} />
      {parks.loading ? <Loading /> : parks.error ? <ErrorBox error={parks.error} onRetry={parks.reload} /> : (
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 10, paddingBottom: 6 }}>
          {parks.data?.map((p) => (
            <Card key={p.id} onPress={() => go(`/park/${p.id}`)} style={{ width: 170, gap: 6 }}>
              <Text style={{ fontWeight: '700', color: C.ink }} numberOfLines={1}>{p.name}</Text>
              <Row gap={4} style={{ alignItems: 'flex-end' }}>
                <Text style={{ fontSize: 24, fontWeight: '800', color: C.ink }}>{p.loadIndex}</Text>
                <Caption style={{ marginBottom: 4 }}>/100</Caption>
              </Row>
              <Badge level={p.level} />
            </Card>
          ))}
        </ScrollView>
      )}

      {/* Памятники и природа с фото */}
      <PlaceRail title="🏛️ Памятники истории" type="MONUMENT" items={places.data?.filter((p) => p.type === 'MONUMENT')} />
      <PlaceRail title="🏔️ Природа Казахстана" type="NATURE" items={places.data?.filter((p) => p.type === 'NATURE')} />

      {/* Рекомендации */}
      <SectionHeader title="Рекомендуем" action="Все" onAction={() => go('/experiences')} />
      {feed.loading ? <Loading /> : feed.error ? <ErrorBox error={feed.error} onRetry={feed.reload} /> : (
        <View style={{ gap: 14 }}>
          {feed.data?.slice(0, 4).map((e) => <ExperienceCard key={e.id} item={e} />)}
        </View>
      )}
    </Screen>
  );
}

function Tile({ title, sub, emoji, color, onPress, big, img }: { title: string; sub?: string; emoji: string; color: string; onPress: () => void; big?: boolean; img?: number }) {
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [s.tile, { backgroundColor: color, flex: big ? 1.15 : 1, minHeight: big ? 190 : 90, opacity: pressed ? 0.85 : 1 }]}>
      <Text style={[s.tileTitle, big && { fontSize: 19 }]}>{title}</Text>
      {sub ? <Text style={s.tileSub} numberOfLines={2}>{sub}</Text> : null}
      {img ? <Image source={img} style={big ? s.tileImgBig : s.tileImg} resizeMode="contain" />
        : <Text style={[s.tileEmoji, big && { fontSize: 72, right: 10, bottom: 6 }]}>{emoji}</Text>}
    </Pressable>
  );
}

// Иллюстрации категорий (3D, ~20 КБ каждая)
const IMG = {
  dinner: require('../../assets/images/tiles/dinner.png'),
  tour: require('../../assets/images/tiles/tour.png'),
  master: require('../../assets/images/tiles/master.png'),
  map: require('../../assets/images/tiles/map.png'),
  parks: require('../../assets/images/tiles/parks.png'),
  rules: require('../../assets/images/tiles/rules.png'),
  translate: require('../../assets/images/tiles/translate.png'),
  bookings: require('../../assets/images/tiles/bookings.png'),
  transport: require('../../assets/images/tiles/transport.png'),
  internet: require('../../assets/images/tiles/internet.png'),
};

const s = StyleSheet.create({
  city: { flexDirection: 'row', alignItems: 'center', gap: 6, backgroundColor: C.surface, paddingHorizontal: 12, paddingVertical: 8, borderRadius: 999, ...shadow },
  avatar: { width: 40, height: 40, borderRadius: 20, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  search: { flexDirection: 'row', alignItems: 'center', gap: 10, backgroundColor: C.surface, borderRadius: 16, paddingHorizontal: 16, paddingVertical: 14, ...shadow },
  ai: { flexDirection: 'row', alignItems: 'center', gap: 12, backgroundColor: C.primary, borderRadius: 20, padding: 16, ...shadow },
  tile: { borderRadius: 22, padding: 14, overflow: 'hidden' },
  tileTitle: { fontSize: 15, fontWeight: '800', color: C.ink },
  tileSub: { fontSize: 12, color: C.ink2, marginTop: 2, maxWidth: '75%' },
  tileEmoji: { position: 'absolute', right: 8, bottom: 4, fontSize: 38 },
  tileImg: { position: 'absolute', right: 0, bottom: -2, width: 54, height: 54 },
  tileImgBig: { position: 'absolute', right: 0, bottom: 0, width: 150, height: 150 },
});

function PlaceRail({ title, type, items }: { title: string; type: string; items?: Place[] }) {
  if (!items?.length) return null;
  return (
    <>
      <SectionHeader title={title} action="На карте" onAction={() => go(`/map?type=${type}`)} />
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 10, paddingBottom: 6 }}>
        {items.map((p) => (
          <Pressable key={p.id} onPress={() => go(`/map?type=${type}&place=${p.id}`)} style={{ width: 160, gap: 6 }}>
            <PlacePhoto query={p.photoQuery} url={p.photoUrl} emoji={type === 'MONUMENT' ? '🏛️' : '🏔️'} width={320} style={{ height: 110, borderRadius: 16 }} />
            <Text style={{ fontWeight: '700', color: C.ink }} numberOfLines={2}>{p.name}</Text>
            <Small numberOfLines={1}>{p.unesco ? 'ЮНЕСКО · ' : ''}{p.cityName ?? p.region}</Small>
          </Pressable>
        ))}
      </ScrollView>
    </>
  );
}
