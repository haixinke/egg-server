import { ref, onUnmounted } from 'vue'

type MessageHandler = (data: unknown) => void

export function useWebSocket(url: string) {
  const connected = ref(false)
  const reconnecting = ref(false)
  let ws: WebSocket | null = null
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null
  let heartbeatTimer: ReturnType<typeof setInterval> | null = null
  let reconnectAttempts = 0
  const maxReconnectInterval = 30000
  const handlers = new Map<string, Set<MessageHandler>>()

  function connect() {
    if (ws && ws.readyState === WebSocket.OPEN) return

    ws = new WebSocket(url)

    ws.onopen = () => {
      connected.value = true
      reconnecting.value = false
      reconnectAttempts = 0
      startHeartbeat()
    }

    ws.onclose = () => {
      connected.value = false
      stopHeartbeat()
      scheduleReconnect()
    }

    ws.onerror = () => {
      ws?.close()
    }

    ws.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data)
        const type = data.type as string
        const set = handlers.get(type)
        if (set) {
          set.forEach((handler) => handler(data))
        }
      } catch {
        // ignore non-JSON messages
      }
    }
  }

  function disconnect() {
    clearTimeout(reconnectTimer!)
    reconnectTimer = null
    stopHeartbeat()
    if (ws) {
      ws.onclose = null
      ws.close()
      ws = null
    }
    connected.value = false
  }

  function scheduleReconnect() {
    if (reconnectAttempts >= 10) {
      reconnecting.value = false
      return
    }
    reconnecting.value = true
    const delay = Math.min(1000 * Math.pow(2, reconnectAttempts), maxReconnectInterval)
    reconnectAttempts++
    reconnectTimer = setTimeout(connect, delay)
  }

  function startHeartbeat() {
    heartbeatTimer = setInterval(() => {
      if (ws?.readyState === WebSocket.OPEN) {
        ws.send(JSON.stringify({ type: 'ping', timestamp: Date.now() }))
      }
    }, 30000)
  }

  function stopHeartbeat() {
    clearInterval(heartbeatTimer!)
    heartbeatTimer = null
  }

  function send(data: unknown) {
    if (ws?.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify(data))
    }
  }

  function on(type: string, handler: MessageHandler) {
    if (!handlers.has(type)) {
      handlers.set(type, new Set())
    }
    handlers.get(type)!.add(handler)
  }

  function off(type: string, handler: MessageHandler) {
    handlers.get(type)?.delete(handler)
  }

  onUnmounted(() => {
    disconnect()
  })

  return { connected, reconnecting, connect, disconnect, send, on, off }
}
