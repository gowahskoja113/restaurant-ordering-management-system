import type { NotificationMessage } from '@restaurant/shared'
import { Client } from '@stomp/stompjs'
import { useEffect, useEffectEvent, useState } from 'react'

interface Options {
  topics: string[]
  /** JWT của nhân viên; khách để trống. */
  token?: string | null
  onMessage: (message: NotificationMessage) => void
  /** Gọi mỗi lần (re)connect: có thể đã lỡ sự kiện trong lúc mất kết nối, nên cần tải lại dữ liệu. */
  onConnect: () => void
}

/** Lắng nghe sự kiện STOMP, tự kết nối lại khi mất mạng. Trả về trạng thái kết nối. */
export function useRealtime({ topics, token, onMessage, onConnect }: Options) {
  const [connected, setConnected] = useState(false)
  const handleMessage = useEffectEvent(onMessage)
  const handleConnect = useEffectEvent(onConnect)
  const topicKey = topics.join(',')

  useEffect(() => {
    if (!topicKey) return
    const client = new Client({
      brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 3_000,
      onConnect: () => {
        setConnected(true)
        for (const topic of topicKey.split(',')) {
          client.subscribe(topic, (frame) => handleMessage(JSON.parse(frame.body) as NotificationMessage))
        }
        handleConnect()
      },
      onWebSocketClose: () => setConnected(false),
    })
    client.activate()
    return () => {
      void client.deactivate()
    }
  }, [topicKey, token])

  return connected
}
