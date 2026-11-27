import { Image, Pressable, StyleSheet, Text, View } from 'react-native';
import type { ExperienceCard as Card } from '@/api/types';
import { fileUrl, formatKzt } from '@/api/client';
import { C, shadow } from '@/lib/theme';
import { duration, typeColor, typeEmoji, typeLabel } from '@/lib/format';
import { go } from './q';

export function ExperienceCard({ item, compact }: { item: Card; compact?: boolean }) {
  return (
    <Pressable onPress={() => go(`/experience/${item.id}`)} style={({ pressed }) => [s.card, compact && { width: 240 }, { opacity: pressed ? 0.9 : 1 }]}>
      <View style={[s.photo, { backgroundColor: typeColor[item.type], height: compact ? 110 : 150 }]}>
        {item.photoUrl ? <Image source={{ uri: fileUrl(item.photoUrl) }} style={StyleSheet.absoluteFill} resizeMode="cover" /> : null}
        <View style={s.tag}><Text style={s.tagText}>{typeLabel[item.type]}</Text></View>
        {item.photoUrl ? null : <Text style={{ fontSize: compact ? 48 : 64, position: 'absolute', right: 16, bottom: 8 }}>{typeEmoji[item.type]}</Text>}
      </View>
      <View style={{ padding: 14, gap: 4 }}>
        <Text style={s.title} numberOfLines={2}>{item.title}</Text>
        <Text style={s.meta} numberOfLines={1}>
          {item.ratingAvg ? `★ ${item.ratingAvg} · ` : ''}{item.host.fullName} · {item.city} · {duration(item.durationMin)}
        </Text>
        <Text style={s.price}>{formatKzt(item.pricePerGuestTiyn)} <Text style={s.meta}>/ гость</Text></Text>
      </View>
    </Pressable>
  );
}

const s = StyleSheet.create({
  card: { backgroundColor: C.surface, borderRadius: 24, overflow: 'hidden', ...shadow },
  photo: { justifyContent: 'flex-start', padding: 12 },
  tag: { alignSelf: 'flex-start', backgroundColor: '#fff', borderRadius: 999, paddingHorizontal: 10, paddingVertical: 4 },
  tagText: { fontSize: 11, fontWeight: '700', color: C.primary },
  title: { fontSize: 17, fontWeight: '700', color: C.ink, lineHeight: 22 },
  meta: { fontSize: 13, color: C.ink2, fontWeight: '400' },
  price: { fontSize: 15, fontWeight: '700', color: C.ink, marginTop: 2 },
});
