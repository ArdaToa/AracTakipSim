<template>
  <div class="app">
    <!-- Header -->
    <header class="app-header">
      <div class="header-left">
        <div class="logo">
          <span class="logo-icon">&#9670;</span>
          <span class="logo-text">Araç Konum Simülasyonu</span>
        </div>
      </div>
      <div class="header-right">
        <div class="connection-status" :class="{ connected: store.wsConnected }">
          <span class="status-dot"></span>
          {{ store.wsConnected ? 'Canlı Bağlantı' : 'Bağlantı Bekleniyor...' }}
        </div>
      </div>
    </header>

    <!-- Dashboard Stats -->
    <Dashboard />

    <!-- Main Content -->
    <div class="main-content">
      <!-- Sidebar - Vehicle List -->
      <aside class="sidebar">
        <VehicleList @openAddModal="showAddModal = true" />
      </aside>

      <!-- Add Vehicle Modal -->
      <AddVehicleModal :visible="showAddModal" @close="showAddModal = false" />

      <!-- Map -->
      <main class="map-area">
        <MapView />
        <NotificationPanel />
        <RouteEditorPanel />
      </main>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useVehicleStore } from './stores/vehicleStore'
import MapView from './components/MapView.vue'
import VehicleList from './components/VehicleList.vue'
import Dashboard from './components/Dashboard.vue'
import AddVehicleModal from './components/AddVehicleModal.vue'
import NotificationPanel from './components/NotificationPanel.vue'
import RouteEditorPanel from './components/RouteEditorPanel.vue'

const store = useVehicleStore()
const showAddModal = ref(false)

onMounted(async () => {
  // Araclari yukle
  await store.fetchVehicles()
  // Rotalari yukle
  await store.fetchRoutes()
  // Son konumlari yukle
  await store.fetchLatestLocations()
  // WebSocket baglantisini baslat
  store.initWebSocket()
})

onUnmounted(() => {
  store.cleanup()
})
</script>

<style>
/* Global Reset */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Segoe UI', system-ui, -apple-system, sans-serif;
  background: #f0f2f5;
  color: #333;
  overflow: hidden;
  height: 100vh;
}

#app {
  height: 100vh;
}
</style>

<style scoped>
.app {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}

/* Header */
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  height: 56px;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 100%);
  color: white;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-icon {
  font-size: 22px;
  color: #667eea;
}

.logo-text {
  font-size: 17px;
  font-weight: 600;
  letter-spacing: -0.3px;
}

.header-right {
  display: flex;
  align-items: center;
}

.connection-status {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #aaa;
  padding: 6px 14px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 20px;
}

.connection-status.connected {
  color: #6dd5b0;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #e74c3c;
}

.connection-status.connected .status-dot {
  background: #27ae60;
  animation: blink 2s infinite;
}

/* Main Content */
.main-content {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.sidebar {
  width: 320px;
  flex-shrink: 0;
  border-right: 1px solid #e8ecf1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.map-area {
  flex: 1;
  display: flex;
  position: relative;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}
</style>
