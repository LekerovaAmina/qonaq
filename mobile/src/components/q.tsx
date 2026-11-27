// Базовые UI-компоненты Qonaq (повторяют компоненты из Figma)
import React from 'react';
import { router, usePathname } from 'expo-router';
import {
  ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, TextInput, View,
  type StyleProp, type TextInputProps, type TextStyle, type ViewStyle,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import type { LoadLevel } from '@/api/types';
import { C, GRAD, R, shadow } from '@/lib/theme';
import { levelLabel } from '@/lib/format';

/** Навигация по строковому пути (typedRoutes включены, поэтому приводим тип) */
export const go = (path: string) => router.push(path as never);
export const replace = (path: string) => router.replace(path as never);
export const back = (fallback = '/') => (router.canGoBack() ? router.back() : replace(fallback));

// ---------- Текст ----------
type TP = { children: React.ReactNode; style?: StyleProp<TextStyle>; color?: string; numberOfLines?: number; center?: boolean };
const mk = (base: TextStyle) => ({ children, style, color, numberOfLines, center }: TP) => (
  <Text numberOfLines={numberOfLines} style={[base, color ? { color } : null, center ? { textAlign: 'center' } : null, style]}>{children}</Text>
);
export const H1 = mk({ fontSize: 28, lineHeight: 34, fontWeight: '800', color: C.ink });
export const H2 = mk({ fontSize: 22, lineHeight: 28, fontWeight: '800', color: C.ink });
export const H3 = mk({ fontSize: 18, lineHeight: 24, fontWeight: '700', color: C.ink });
export const Body = mk({ fontSize: 15, lineHeight: 22, color: C.ink });
export const Small = mk({ fontSize: 13, lineHeight: 18, color: C.ink2 });
export const Label = mk({ fontSize: 15, lineHeight: 20, fontWeight: '600', color: C.ink });
export const Caption = mk({ fontSize: 11, lineHeight: 14, fontWeight: '600', color: C.ink2 });

// ---------- Кнопка ----------
type BtnType = 'primary' | 'secondary' | 'gold' | 'ghost' | 'danger';
const BTN: Record<BtnType, { bg: string; fg: string }> = {
  primary: { bg: C.primary, fg: '#fff' },
  secondary: { bg: C.primarySoft, fg: C.primary },
  gold: { bg: C.accent, fg: C.ink },
  ghost: { bg: 'transparent', fg: C.primary },
  danger: { bg: C.dangerSoft, fg: C.danger },
};
export function Button({ title, onPress, type = 'primary', loading, disabled, style, small }: {
  title: string; onPress?: () => void; type?: BtnType; loading?: boolean; disabled?: boolean; style?: StyleProp<ViewStyle>; small?: boolean;
}) {
  const t = BTN[type];
  if (type === 'primary') {
    return (
      <Pressable onPress={loading || disabled ? undefined : onPress} style={({ pressed }) => [{ opacity: disabled ? 0.5 : pressed ? 0.88 : 1, borderRadius: small ? 14 : 18, overflow: 'hidden' }, style]}>
        <LinearGradient colors={GRAD} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={[s.btn, small && s.btnSmall, { borderRadius: 0 }]}>
          {loading ? <ActivityIndicator color="#fff" /> : <Text style={[s.btnText, small && { fontSize: 13 }, { color: '#fff' }]}>{title}</Text>}
        </LinearGradient>
      </Pressable>
    );
  }
  return (
    <Pressable
      onPress={loading || disabled ? undefined : onPress}
      style={({ pressed }) => [s.btn, small && s.btnSmall, { backgroundColor: t.bg, opacity: disabled ? 0.5 : pressed ? 0.85 : 1 }, style]}>
      {loading ? <ActivityIndicator color={t.fg} /> : <Text style={[s.btnText, small && { fontSize: 13 }, { color: t.fg }]}>{title}</Text>}
    </Pressable>
  );
}

// ---------- Контейнеры ----------
export const Card = ({ children, style, onPress }: { children: React.ReactNode; style?: StyleProp<ViewStyle>; onPress?: () => void }) =>
  onPress ? (
    <Pressable onPress={onPress} style={({ pressed }) => [s.card, { opacity: pressed ? 0.9 : 1 }, style]}>{children}</Pressable>
  ) : (
    <View style={[s.card, style]}>{children}</View>
  );

/** Акцентная градиентная карточка (как «Recommended» на референсе) */
export const GradientCard = ({ children, style, onPress }: { children: React.ReactNode; style?: StyleProp<ViewStyle>; onPress?: () => void }) => (
  <Pressable onPress={onPress} style={({ pressed }) => [{ borderRadius: 24, overflow: 'hidden', opacity: pressed ? 0.92 : 1 }, shadow]}>
    <LinearGradient colors={GRAD} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={[{ padding: 18, gap: 8 }, style]}>{children}</LinearGradient>
  </Pressable>
);

export const Row = ({ children, style, gap = 8 }: { children: React.ReactNode; style?: StyleProp<ViewStyle>; gap?: number }) => (
  <View style={[{ flexDirection: 'row', alignItems: 'center', gap }, style]}>{children}</View>
);

export const Col = ({ children, style, gap = 8 }: { children: React.ReactNode; style?: StyleProp<ViewStyle>; gap?: number }) => (
  <View style={[{ gap }, style]}>{children}</View>
);

export function Chip({ label, active, onPress }: { label: string; active?: boolean; onPress?: () => void }) {
  return (
    <Pressable onPress={onPress} style={[s.chip, active ? { backgroundColor: C.primary, borderColor: C.primary } : null]}>
      <Text style={[s.chipText, { color: active ? '#fff' : C.ink }]}>{label}</Text>
    </Pressable>
  );
}

export function Chips({ items, value, onChange }: { items: { key: string; label: string }[]; value: string; onChange: (k: string) => void }) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>
      {items.map((i) => <Chip key={i.key} label={i.label} active={i.key === value} onPress={() => onChange(i.key)} />)}
    </ScrollView>
  );
}

const LV: Record<LoadLevel, { bg: string; fg: string }> = {
  LOW: { bg: C.successSoft, fg: C.success },
  MEDIUM: { bg: C.warningSoft, fg: C.warning },
  HIGH: { bg: C.dangerSoft, fg: C.danger },
};
export function Badge({ level, label, tone }: { level?: LoadLevel; label?: string; tone?: 'success' | 'warning' | 'danger' | 'primary' | 'ink' }) {
  const toneMap = { success: LV.LOW, warning: LV.MEDIUM, danger: LV.HIGH, primary: { bg: C.primarySoft, fg: C.primary }, ink: { bg: '#ECEEF1', fg: C.ink } };
  const c = level ? LV[level] : toneMap[tone ?? 'primary'];
  return (
    <View style={[s.badge, { backgroundColor: c.bg }]}>
      <View style={[s.dot, { backgroundColor: c.fg }]} />
      <Text style={[s.badgeText, { color: c.fg }]}>{label ?? (level ? levelLabel[level] : '')}</Text>
    </View>
  );
}

export function Input({ label, ...props }: TextInputProps & { label: string }) {
  const [focus, setFocus] = React.useState(false);
  return (
    <View style={{ gap: 6 }}>
      <Small>{label}</Small>
      <TextInput
        placeholderTextColor={C.ink2}
        {...props}
        onFocus={(e) => { setFocus(true); props.onFocus?.(e); }}
        onBlur={(e) => { setFocus(false); props.onBlur?.(e); }}
        style={[s.input, focus && { borderColor: C.primary, borderWidth: 2 }]}
      />
    </View>
  );
}

export const Notice = ({ text, tone = 'primary', icon }: { text: string; tone?: 'primary' | 'warning' | 'success' | 'danger' | 'dark'; icon?: string }) => {
  const m = { primary: [C.primarySoft, C.primary], warning: [C.warningSoft, C.warning], success: [C.successSoft, C.success], danger: [C.dangerSoft, C.danger], dark: [C.ink, '#fff'] }[tone];
  return (
    <View style={[s.notice, { backgroundColor: m[0] }]}>
      {icon ? <Text style={{ fontSize: 16 }}>{icon}</Text> : null}
      <Text style={{ color: m[1], fontSize: 13, fontWeight: '600', flex: 1, lineHeight: 18 }}>{text}</Text>
    </View>
  );
};

export const Loading = () => (
  <View style={{ padding: 40, alignItems: 'center' }}><ActivityIndicator color={C.primary} /></View>
);

export const ErrorBox = ({ error, onRetry }: { error: string; onRetry?: () => void }) => (
  <Card style={{ gap: 10, alignItems: 'flex-start' }}>
    <Label>Не получилось загрузить</Label>
    <Small>{error}. Проверьте, что бэкенд запущен на localhost:8080.</Small>
    {onRetry ? <Button small type="secondary" title="Повторить" onPress={onRetry} style={{ alignSelf: 'stretch' }} /> : null}
  </Card>
);

export const SectionHeader = ({ title, action, onAction }: { title: string; action?: string; onAction?: () => void }) => (
  <Row style={{ justifyContent: 'space-between', marginTop: 6 }}>
    <H3>{title}</H3>
    {action ? <Pressable onPress={onAction}><Text style={{ color: C.primary, fontWeight: '600', fontSize: 13 }}>{action}</Text></Pressable> : null}
  </Row>
);

// ---------- Экран ----------
export function Header({ title, onBack, right }: { title?: string; onBack?: () => void; right?: React.ReactNode }) {
  return (
    <Row style={s.header} gap={12}>
      <Pressable onPress={onBack ?? (() => back())} style={s.backBtn}><Text style={{ fontSize: 22, color: C.ink }}>‹</Text></Pressable>
      {title ? <H2 style={{ flex: 1 }} numberOfLines={1}>{title}</H2> : <View style={{ flex: 1 }} />}
      {right}
    </Row>
  );
}

export function Screen({ children, tab, footer, padded = true, scroll = true, bg = C.bg }: {
  children: React.ReactNode; tab?: boolean; footer?: React.ReactNode; padded?: boolean; scroll?: boolean; bg?: string;
}) {
  const content = padded ? <View style={{ padding: 20, gap: 14, paddingBottom: 32 }}>{children}</View> : children;
  return (
    <View style={{ flex: 1, backgroundColor: bg }}>
      {scroll ? <ScrollView style={{ flex: 1 }} contentContainerStyle={{ flexGrow: 1 }}>{content}</ScrollView> : <View style={{ flex: 1 }}>{content}</View>}
      {footer ? <View style={s.footer}>{footer}</View> : null}
      {tab ? <TabBar /> : null}
    </View>
  );
}

const TABS = [
  { path: '/', icon: '🏠', label: 'Главная' },
  { path: '/map', icon: '🗺️', label: 'Карта' },
  { path: '/plan', icon: '✨', label: 'AI', center: true },
  { path: '/bookings', icon: '🎫', label: 'Брони' },
  { path: '/profile', icon: '👤', label: 'Профиль' },
];
export function TabBar() {
  const path = usePathname();
  return (
    <View style={s.tabWrap} pointerEvents="box-none">
      <View style={s.tabbar}>
        {TABS.map((t) => {
          const active = t.path === '/' ? path === '/' : path.startsWith(t.path);
          if (t.center) {
            return (
              <Pressable key={t.path} onPress={() => go(t.path)} style={s.centerTab}>
                <LinearGradient colors={GRAD} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={s.centerBtn}>
                  <Text style={{ fontSize: 24 }}>{t.icon}</Text>
                </LinearGradient>
              </Pressable>
            );
          }
          return (
            <Pressable key={t.path} onPress={() => replace(t.path)} style={s.tab}>
              <Text style={{ fontSize: 19, opacity: active ? 1 : 0.5 }}>{t.icon}</Text>
              <Text style={[s.tabText, { color: active ? C.primary : C.ink2 }]}>{t.label}</Text>
              {active ? <View style={s.tabDot} /> : null}
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const s = StyleSheet.create({
  btn: { height: 54, borderRadius: 18, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 20 },
  btnSmall: { height: 40, borderRadius: 12, paddingHorizontal: 14 },
  btnText: { fontSize: 15, fontWeight: '700' },
  card: { backgroundColor: C.surface, borderRadius: 22, padding: 16, borderWidth: 1, borderColor: '#EEF3F8', ...shadow },
  chip: { paddingHorizontal: 16, paddingVertical: 9, borderRadius: 999, backgroundColor: C.surface, borderWidth: 1, borderColor: C.line },
  chipText: { fontSize: 13, fontWeight: '600' },
  badge: { flexDirection: 'row', alignItems: 'center', gap: 6, alignSelf: 'flex-start', paddingHorizontal: 10, paddingVertical: 4, borderRadius: 999 },
  dot: { width: 7, height: 7, borderRadius: 4 },
  badgeText: { fontSize: 12, fontWeight: '700' },
  input: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.line, borderRadius: 16, paddingHorizontal: 16, paddingVertical: 14, fontSize: 15, color: C.ink },
  notice: { flexDirection: 'row', gap: 8, alignItems: 'center', padding: 12, borderRadius: 12 },
  header: { paddingHorizontal: 16, paddingTop: 14, paddingBottom: 6 },
  backBtn: { width: 40, height: 40, borderRadius: 20, backgroundColor: C.surface, alignItems: 'center', justifyContent: 'center', ...shadow },
  footer: { padding: 16, paddingBottom: 20, backgroundColor: C.glass, borderTopLeftRadius: 24, borderTopRightRadius: 24, ...shadow },
  tabWrap: { paddingHorizontal: 14, paddingBottom: 12, paddingTop: 4, backgroundColor: 'transparent' },
  tabbar: { flexDirection: 'row', justifyContent: 'space-around', alignItems: 'center', backgroundColor: C.glass, borderRadius: 30, paddingVertical: 8, borderWidth: 1, borderColor: '#FFFFFF', ...shadow },
  tab: { alignItems: 'center', gap: 2, minWidth: 56 },
  tabText: { fontSize: 11, fontWeight: '600' },
  tabDot: { width: 4, height: 4, borderRadius: 2, backgroundColor: C.primary, marginTop: 1 },
  centerTab: { marginTop: -26 },
  centerBtn: { width: 62, height: 62, borderRadius: 31, alignItems: 'center', justifyContent: 'center', borderWidth: 4, borderColor: '#F1F5F9', ...shadow },
});
