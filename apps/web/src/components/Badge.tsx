import type { ReactNode } from 'react'
import type { Tone } from '../lib/labels.ts'

const TONES: Record<Tone, string> = {
  neutral: 'bg-slate-100 text-slate-700',
  waiting: 'bg-amber-100 text-amber-900',
  working: 'bg-sky-100 text-sky-900',
  ready: 'bg-leaf-700 text-white',
  done: 'bg-leaf-100 text-leaf-800',
  danger: 'bg-chili-50 text-chili-700',
}

export function Badge({ tone, children }: { tone: Tone; children: ReactNode }) {
  return (
    <span className={`inline-flex shrink-0 items-center rounded-md px-2 py-1 text-xs font-semibold ${TONES[tone]}`}>
      {children}
    </span>
  )
}
