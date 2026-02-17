import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'

class WebSocketService {
  constructor() {
    this.client = null
    this.connected = false
    this.listeners = []
    this.connectionListeners = []
    this.vehicleAddedListeners = []
    this.vehicleRemovedListeners = []
    this.notificationListeners = []
  }

  /**
   * WebSocket baglantisini baslatir
   */
  connect() {
    const wsUrl = `${window.location.protocol}//${window.location.hostname}:8080/ws`

    this.client = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      debug: () => { }
    })

    this.client.onConnect = () => {
      console.log('WebSocket connected')
      this.connected = true
      this._notifyConnectionListeners(true)

      // Arac konum guncellemelerine subscribe ol
      this.client.subscribe('/topic/vehicle-location', (message) => {
        try {
          const data = JSON.parse(message.body)
          this._notifyListeners(data)
        } catch (e) {
          console.error('Error parsing WebSocket message:', e)
        }
      })

      // Arac ekleme bildirimlerine subscribe ol
      this.client.subscribe('/topic/vehicle-added', (message) => {
        try {
          const data = JSON.parse(message.body)
          this.vehicleAddedListeners.forEach(cb => cb(data))
        } catch (e) {
          console.error('Error parsing vehicle-added message:', e)
        }
      })

      // Arac silme bildirimlerine subscribe ol
      this.client.subscribe('/topic/vehicle-removed', (message) => {
        try {
          const data = JSON.parse(message.body)
          this.vehicleRemovedListeners.forEach(cb => cb(data))
        } catch (e) {
          console.error('Error parsing vehicle-removed message:', e)
        }
      })

      // Bildirimlere subscribe ol
      this.client.subscribe('/topic/notifications', (message) => {
        try {
          const data = JSON.parse(message.body)
          this.notificationListeners.forEach(cb => cb(data))
        } catch (e) {
          console.error('Error parsing notification message:', e)
        }
      })
    }

    this.client.onDisconnect = () => {
      console.log('WebSocket disconnected')
      this.connected = false
      this._notifyConnectionListeners(false)
    }

    this.client.onStompError = (frame) => {
      console.error('STOMP error:', frame.headers['message'])
      this.connected = false
      this._notifyConnectionListeners(false)
    }

    this.client.activate()
  }

  /**
   * Konum guncelleme listener'i ekler
   */
  onLocationUpdate(callback) {
    this.listeners.push(callback)
    return () => {
      this.listeners = this.listeners.filter(l => l !== callback)
    }
  }

  /**
   * Arac ekleme listener'i ekler
   */
  onVehicleAdded(callback) {
    this.vehicleAddedListeners.push(callback)
  }

  /**
   * Arac silme listener'i ekler
   */
  onVehicleRemoved(callback) {
    this.vehicleRemovedListeners.push(callback)
  }

  /**
   * Bildirim listener'i ekler
   */
  onNotification(callback) {
    this.notificationListeners.push(callback)
  }

  /**
   * Baglanti durumu listener'i ekler
   */
  onConnectionChange(callback) {
    this.connectionListeners.push(callback)
    return () => {
      this.connectionListeners = this.connectionListeners.filter(l => l !== callback)
    }
  }

  _notifyListeners(data) {
    this.listeners.forEach(callback => {
      try {
        callback(data)
      } catch (e) {
        console.error('Error in location listener:', e)
      }
    })
  }

  _notifyConnectionListeners(status) {
    this.connectionListeners.forEach(callback => {
      try {
        callback(status)
      } catch (e) {
        console.error('Error in connection listener:', e)
      }
    })
  }

  /**
   * Baglanti durumunu dondurur
   */
  isConnected() {
    return this.connected
  }

  /**
   * Baglantiyi kapatir
   */
  disconnect() {
    if (this.client) {
      this.client.deactivate()
    }
  }
}

// Singleton instance
export default new WebSocketService()
