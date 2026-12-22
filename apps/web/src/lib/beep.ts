let context: AudioContext | undefined

/** Tiếng báo ngắn khi có order mới. Trình duyệt chỉ cho phát sau khi người dùng đã bấm vào trang. */
export function beep() {
  context ??= new AudioContext()
  if (context.state === 'suspended') void context.resume()
  const start = context.currentTime
  for (const [offset, frequency] of [
    [0, 880],
    [0.18, 1175],
  ]) {
    const oscillator = context.createOscillator()
    const gain = context.createGain()
    oscillator.frequency.value = frequency
    gain.gain.setValueAtTime(0.25, start + offset)
    gain.gain.exponentialRampToValueAtTime(0.001, start + offset + 0.16)
    oscillator.connect(gain).connect(context.destination)
    oscillator.start(start + offset)
    oscillator.stop(start + offset + 0.18)
  }
}
