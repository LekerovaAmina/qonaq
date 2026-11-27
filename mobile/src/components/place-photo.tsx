import { useEffect, useState } from 'react';
import { Image, Text, View, type StyleProp, type ViewStyle } from 'react-native';
import { storage } from '@/lib/auth';
import { C } from '@/lib/theme';

// Фото не лежат в приложении (чтобы оно мало весило): берём превью из Википедии
// по запросу и кэшируем только ССЫЛКУ. Саму картинку кэширует система.
const mem = new Map<string, string | null>();

async function wikiThumb(query: string, width: number): Promise<string | null> {
  const key = `qonaq.photo.${width}.${query}`;
  if (mem.has(key)) return mem.get(key)!;
  const cached = storage.get(key);
  if (cached !== null && cached !== undefined) { const v = cached || null; mem.set(key, v); return v; }
  try {
    const url = 'https://ru.wikipedia.org/w/api.php?action=query&format=json&origin=*'
      + '&generator=search&gsrlimit=1&prop=pageimages&piprop=thumbnail'
      + `&pithumbsize=${width}&gsrsearch=${encodeURIComponent(query)}`;
    const res = await fetch(url);
    if (!res.ok) return null;
    const json = await res.json();
    const pages = json?.query?.pages ? Object.values(json.query.pages) as { thumbnail?: { source: string } }[] : [];
    const src = pages[0]?.thumbnail?.source ?? null;
    mem.set(key, src); storage.set(key, src ?? '');
    return src;
  } catch { return null; }
}

export function PlacePhoto({ query, url, emoji, style, width = 400 }: {
  query?: string; url?: string; emoji: string; style?: StyleProp<ViewStyle>; width?: number;
}) {
  const [src, setSrc] = useState<string | null>(url ?? null);
  useEffect(() => {
    let alive = true;
    if (!url && query) wikiThumb(query, width).then((s) => alive && setSrc(s));
    return () => { alive = false; };
  }, [query, url, width]);
  return (
    <View style={[{ backgroundColor: C.primarySoft, overflow: 'hidden', alignItems: 'center', justifyContent: 'center' }, style]}>
      {src ? <Image source={{ uri: src }} style={{ position: 'absolute', top: 0, left: 0, right: 0, bottom: 0 }} resizeMode="cover" />
        : <Text style={{ fontSize: 26 }}>{emoji}</Text>}
    </View>
  );
}
