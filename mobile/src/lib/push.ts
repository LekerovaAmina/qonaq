// Пуш-уведомления (Expo). Работают в собранном приложении (APK/IPA).
// В браузере и в Expo Go на Android пуши недоступны — тогда тихо ничего не делаем.
import * as Device from 'expo-device';
import * as Notifications from 'expo-notifications';
import { Platform } from 'react-native';
import Constants from 'expo-constants';
import { api } from '@/api/client';

export async function registerPush() {
  if (Platform.OS === 'web' || !Device.isDevice) return;
  try {
    Notifications.setNotificationHandler({
      handleNotification: async () => ({ shouldShowBanner: true, shouldShowList: true, shouldPlaySound: true, shouldSetBadge: false }),
    });
    const { status } = await Notifications.requestPermissionsAsync();
    if (status !== 'granted') return;
    const projectId = (Constants.expoConfig?.extra as { eas?: { projectId?: string } } | undefined)?.eas?.projectId;
    const token = (await Notifications.getExpoPushTokenAsync(projectId ? { projectId } : undefined)).data;
    await api.pushToken(token);
  } catch {
    // нет projectId (не собрано через EAS) или Expo Go — пропускаем
  }
}
