import { Stack } from 'expo-router';
import { Platform, StyleSheet, View } from 'react-native';
import { AuthProvider } from '@/lib/auth';
import { C } from '@/lib/theme';

/**
 * В браузере показываем приложение колонкой шириной с телефон по центру экрана,
 * на телефоне — на весь экран.
 */
export default function RootLayout() {
  return (
    <AuthProvider>
      <View style={s.outer}>
        <View style={s.phone}>
          <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: C.bg }, animation: 'slide_from_right' }} />
        </View>
      </View>
    </AuthProvider>
  );
}

const s = StyleSheet.create({
  outer: { flex: 1, backgroundColor: Platform.OS === 'web' ? '#DCE7F1' : C.bg, alignItems: 'center' },
  phone: {
    flex: 1, width: '100%', maxWidth: Platform.OS === 'web' ? 440 : undefined, backgroundColor: C.bg, overflow: 'hidden',
    ...(Platform.OS === 'web' ? { boxShadow: '0 0 60px rgba(61,110,153,0.18)' } : null),
  },
});
