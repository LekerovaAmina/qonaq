/** Озвучка фразы: в браузере через Web Speech API (если есть голос), на телефоне — без звука */
export function speak(text: string, lang = 'kk-KZ') {
  try {
    const synth = (globalThis as { speechSynthesis?: SpeechSynthesis }).speechSynthesis;
    if (!synth || typeof SpeechSynthesisUtterance === 'undefined') return;
    const u = new SpeechSynthesisUtterance(text);
    const voices = synth.getVoices();
    u.voice = voices.find((v) => v.lang.startsWith('kk')) ?? voices.find((v) => v.lang.startsWith('ru')) ?? null;
    u.lang = u.voice?.lang ?? lang;
    synth.cancel();
    synth.speak(u);
  } catch {}
}
