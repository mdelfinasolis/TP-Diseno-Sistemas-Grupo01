/** Alerta auditiva: sonido corto generado en el navegador cuando hay errores. */
export function emitirAlertaAuditiva(): void {
  try {
    const Contexto = window.AudioContext ?? (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    const contexto = new Contexto();
    const oscilador = contexto.createOscillator();
    const volumen = contexto.createGain();
    oscilador.type = "square";
    oscilador.frequency.value = 880;
    volumen.gain.setValueAtTime(0.08, contexto.currentTime);
    volumen.gain.exponentialRampToValueAtTime(0.0001, contexto.currentTime + 0.25);
    oscilador.connect(volumen).connect(contexto.destination);
    oscilador.start();
    oscilador.stop(contexto.currentTime + 0.25);
  } catch {
    /* el navegador no permite reproducir sonido */
  }
}
