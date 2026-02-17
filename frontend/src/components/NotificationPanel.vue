<template>
  <div class="notification-panel">
    <div class="panel-header">
      <h3>Bildirimler</h3>
      <button v-if="store.notifications.length > 0" @click="store.notifications = []" class="clear-btn">Temizle</button>
    </div>
    <div class="notification-list">
      <div v-if="store.notifications.length === 0" class="empty-state">
        Henüz bildirim yok.
      </div>
      <transition-group name="list">
        <div v-for="(notification, index) in store.notifications" :key="index" class="notification-item" :class="getTypeClass(notification.type)">
          <div class="notification-icon">
            <span v-if="notification.type === 'SPEED'">⚠️</span>
            <span v-else-if="notification.type === 'STOP'">🛑</span>
            <span v-else-if="notification.type === 'FINISH'">🏁</span>
            <span v-else>ℹ️</span>
          </div>
          <div class="notification-content">
            <div class="notification-message">{{ notification.message }}</div>
            <div class="notification-meta">
              <span class="plate">{{ notification.plateNumber }}</span>
              <span class="time">{{ formatTime(notification.timestamp) }}</span>
            </div>
          </div>
        </div>
      </transition-group>
    </div>
  </div>
</template>

<script setup>
import { useVehicleStore } from '../stores/vehicleStore'

const store = useVehicleStore()

const getTypeClass = (type) => {
  switch (type) {
    case 'SPEED': return 'type-speed'
    case 'STOP': return 'type-stop'
    case 'FINISH': return 'type-finish'
    default: return 'type-info'
  }
}

const formatTime = (timestamp) => {
  if (!timestamp) return ''
  return new Date(timestamp).toLocaleTimeString('tr-TR', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
}
</script>

<style scoped>
.notification-panel {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 320px;
  max-height: 400px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  z-index: 1000;
  pointer-events: auto;
}

.panel-header {
  padding: 12px 16px;
  background: #f8f9fa;
  border-bottom: 1px solid #e9ecef;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.panel-header h3 {
  font-size: 14px;
  font-weight: 600;
  color: #495057;
  margin: 0;
}

.clear-btn {
  font-size: 11px;
  color: #6c757d;
  background: none;
  border: none;
  cursor: pointer;
  text-decoration: underline;
}

.notification-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.empty-state {
  padding: 20px;
  text-align: center;
  color: #adb5bd;
  font-size: 13px;
}

.notification-item {
  display: flex;
  gap: 10px;
  padding: 10px;
  margin-bottom: 8px;
  background: white;
  border-radius: 8px;
  border-left: 4px solid #ced4da;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
}

.notification-item:last-child {
  margin-bottom: 0;
}

.type-speed { border-left-color: #e74c3c; background: #fff5f5; }
.type-stop { border-left-color: #f1c40f; background: #fef9e7; }
.type-finish { border-left-color: #27ae60; background: #e8f8f5; }

.notification-icon {
  font-size: 18px;
  display: flex;
  align-items: flex-start;
  padding-top: 2px;
}

.notification-content {
  flex: 1;
}

.notification-message {
  font-size: 13px;
  color: #333;
  margin-bottom: 4px;
  line-height: 1.4;
}

.notification-meta {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #888;
}

.plate {
  font-weight: 600;
  background: #eee;
  padding: 1px 4px;
  border-radius: 3px;
}

/* List Transitions */
.list-enter-active,
.list-leave-active {
  transition: all 0.3s ease;
}
.list-enter-from,
.list-leave-to {
  opacity: 0;
  transform: translateX(30px);
}
</style>
