import { Redirect } from 'expo-router';

// Старый экран из шаблона Expo — перенаправляем на карту
export default function Explore() {
  return <Redirect href={'/map' as never} />;
}
