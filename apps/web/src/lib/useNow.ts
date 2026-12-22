import { useEffect, useState } from 'react'

/** Thời điểm hiện tại, tự cập nhật để hiển thị "x phút trước". */
export function useNow(intervalMs = 20_000) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), intervalMs)
    return () => clearInterval(id)
  }, [intervalMs])
  return now
}
