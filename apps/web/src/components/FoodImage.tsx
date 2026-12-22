import { Soup } from 'lucide-react'
import { useState } from 'react'

export function FoodImage({ src, className = '' }: { src: string | null; className?: string }) {
  const [failedSrc, setFailedSrc] = useState<string | null>(null)
  if (!src || failedSrc === src) {
    return (
      <div className={`grid place-items-center bg-leaf-50 text-leaf-600/50 ${className}`} aria-hidden>
        <Soup className="size-8" strokeWidth={1.5} />
      </div>
    )
  }
  return (
    <img
      src={src}
      alt=""
      loading="lazy"
      onError={() => setFailedSrc(src)}
      className={`object-cover ${className}`}
    />
  )
}
