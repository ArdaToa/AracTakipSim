<template>
  <div class="vehicle-list">
    <div class="tabs">
      <button 
        class="tab-btn" 
        :class="{ active: activeTab === 'vehicles' }"
        @click="activeTab = 'vehicles'"
      >
        Araçlar
      </button>
      <button 
        class="tab-btn" 
        :class="{ active: activeTab === 'routes' }"
        @click="activeTab = 'routes'"
      >
        Rotalar
      </button>
    </div>

    <!-- Vehicles Tab -->
    <div v-if="activeTab === 'vehicles'" class="tab-content">
      <div class="list-header">
        <h3>Araçlar</h3>
        <div class="header-actions">
          <span class="badge">{{ store.vehiclesWithLocations.length }}</span>
          <button class="add-btn" @click="$emit('openAddModal')">+ Ekle</button>
        </div>
      </div>

      <div class="search-box">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="Plaka ile ara..."
          class="search-input"
        />
      </div>

      <div class="list-content">
        <div
          v-for="vehicle in filteredVehicles"
          :key="vehicle.id"
          class="vehicle-card"
          :class="{
            selected: store.selectedVehicleId === vehicle.id,
            'has-location': vehicle.location
          }"
          @click="store.selectVehicle(vehicle.id)"
        >
          <div class="vehicle-icon" :style="{ backgroundColor: getColor(vehicle.vehicleType) }">
            {{ getTypeIcon(vehicle.vehicleType) }}
          </div>
          <div class="vehicle-info">
            <div class="vehicle-plate">{{ vehicle.plateNumber }}</div>
            <div class="vehicle-type">{{ getTypeName(vehicle.vehicleType) }}</div>
            <div v-if="vehicle.location" class="vehicle-speed">
              {{ (vehicle.location.speed || 0).toFixed(1) }} km/h
            </div>
            <div v-else class="vehicle-no-data">Konum verisi yok</div>
            <div class="route-assign" @click.stop>
              <select
                :value="vehicle.route?.id || ''"
                @change="onRouteChange(vehicle.id, $event)"
                class="route-select"
                :title="vehicle.route?.name || 'Rota seçin'"
              >
                <option value="">Rota Yok</option>
                <option
                  v-for="route in store.routes"
                  :key="route.id"
                  :value="route.id"
                >
                  {{ route.name }}
                </option>
              </select>
            </div>
          </div>
          <button
            class="delete-btn"
            title="Aracı sil"
            @click.stop="confirmDeleteVehicle(vehicle)"
          >
            &times;
          </button>
        </div>

        <div v-if="filteredVehicles.length === 0" class="empty-state">
          Araç bulunamadı
        </div>
      </div>
    </div>

    <!-- Routes Tab -->
    <div v-if="activeTab === 'routes'" class="tab-content">
      <div class="list-header">
        <h3>Rotalar</h3>
        <div class="header-actions">
          <span class="badge">{{ store.routes.length }}</span>
          <button class="add-btn" @click="store.startRouteEditor()">+ Ekle</button>
        </div>
      </div>

      <div class="list-content">
        <div
          v-for="route in store.routes"
          :key="route.id"
          class="route-card"
        >
          <div class="route-info">
            <div class="route-name">{{ route.name }}</div>
            <div class="route-stops-count">
              {{ route.stops ? route.stops.length : 0 }} durak
            </div>
          </div>
          <div class="route-actions">
            <button class="edit-route-btn" title="Düzenle" @click="store.startRouteEditor(route.id)">
              &#9998;
            </button>
            <button class="delete-btn" title="Sil" @click="confirmDeleteRoute(route)">
              &times;
            </button>
          </div>
        </div>

        <div v-if="store.routes.length === 0" class="empty-state">
          Rota bulunamadı
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useVehicleStore } from '../stores/vehicleStore'

defineEmits(['openAddModal'])

const store = useVehicleStore()
const searchQuery = ref('')
const activeTab = ref('vehicles')

const filteredVehicles = computed(() => {
  if (!searchQuery.value) return store.vehiclesWithLocations
  const query = searchQuery.value.toLowerCase()
  return store.vehiclesWithLocations.filter(v =>
    v.plateNumber.toLowerCase().includes(query)
  )
})

function getColor(type) {
  const colors = {
    BUS: '#e74c3c',
    MINIBUS: '#3498db',
    TAXI: '#f39c12'
  }
  return colors[type] || '#95a5a6'
}

function getTypeIcon(type) {
  const icons = {
    BUS: 'B',
    MINIBUS: 'M',
    TAXI: 'T'
  }
  return icons[type] || '?'
}

function getTypeName(type) {
  const names = {
    BUS: 'Otobüs',
    MINIBUS: 'Minibüs',
    TAXI: 'Taksi'
  }
  return names[type] || type
}

async function onRouteChange(vehicleId, event) {
  const routeId = event.target.value ? parseInt(event.target.value) : null
  try {
    await store.assignRouteToVehicle(vehicleId, routeId)
  } catch (e) {
    alert('Rota atanırken hata oluştu')
  }
}

async function confirmDeleteVehicle(vehicle) {
  if (confirm(`"${vehicle.plateNumber}" aracını silmek istediğinize emin misiniz?`)) {
    try {
      await store.removeVehicle(vehicle.id)
    } catch (e) {
      alert('Araç silinirken hata oluştu')
    }
  }
}

async function confirmDeleteRoute(route) {
  if (confirm(`"${route.name}" rotasını silmek istediğinize emin misiniz?`)) {
    try {
      await store.deleteRouteById(route.id)
    } catch (e) {
      alert('Rota silinirken hata oluştu')
    }
  }
}
</script>

<style scoped>
.vehicle-list {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #ffffff;
}

.tabs {
  display: flex;
  border-bottom: 1px solid #e8ecf1;
}

.tab-btn {
  flex: 1;
  padding: 12px 16px;
  border: none;
  background: transparent;
  font-size: 13px;
  font-weight: 600;
  color: #888;
  cursor: pointer;
  transition: all 0.2s;
  border-bottom: 2px solid transparent;
}

.tab-btn:hover {
  color: #667eea;
}

.tab-btn.active {
  color: #667eea;
  border-bottom-color: #667eea;
}

.tab-content {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}

.list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #e8ecf1;
}

.list-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #1a1a2e;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.badge {
  background: #667eea;
  color: white;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.add-btn {
  background: #27ae60;
  color: white;
  border: none;
  padding: 5px 12px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.add-btn:hover {
  background: #219a52;
}

.search-box {
  padding: 12px 16px;
  border-bottom: 1px solid #e8ecf1;
}

.search-input {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  transition: border-color 0.2s;
}

.search-input:focus {
  border-color: #667eea;
}

.list-content {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.vehicle-card {
  display: flex;
  align-items: flex-start;
  padding: 12px;
  margin-bottom: 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
  border: 2px solid transparent;
}

.vehicle-card:hover {
  background: #f0f4ff;
}

.vehicle-card.selected {
  background: #eef2ff;
  border-color: #667eea;
}

.vehicle-card.has-location .vehicle-icon {
  animation: pulse 2s infinite;
}

.vehicle-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 16px;
  flex-shrink: 0;
}

.vehicle-info {
  flex: 1;
  margin-left: 12px;
  min-width: 0;
}

.vehicle-plate {
  font-weight: 600;
  font-size: 14px;
  color: #1a1a2e;
}

.vehicle-type {
  font-size: 12px;
  color: #888;
  margin-top: 2px;
}

.vehicle-speed {
  font-size: 12px;
  color: #27ae60;
  font-weight: 500;
  margin-top: 2px;
}

.vehicle-no-data {
  font-size: 11px;
  color: #bbb;
  margin-top: 2px;
}

.route-assign {
  margin-top: 6px;
}

.route-select {
  width: 100%;
  padding: 6px 8px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 11px;
  background: #f8f9fd;
  color: #555;
  cursor: pointer;
  outline: none;
  transition: all 0.2s;
}

.route-select:hover {
  border-color: #667eea;
  background: #fff;
}

.route-select:focus {
  border-color: #667eea;
  background: #fff;
}

.delete-btn {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: #ccc;
  font-size: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.2s;
}

.delete-btn:hover {
  background: #fde8e8;
  color: #e74c3c;
}

.route-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  margin-bottom: 4px;
  border-radius: 10px;
  background: #f8f9fd;
  transition: all 0.2s;
}

.route-card:hover {
  background: #f0f4ff;
}

.route-info {
  flex: 1;
  min-width: 0;
}

.route-name {
  font-weight: 600;
  font-size: 14px;
  color: #1a1a2e;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.route-stops-count {
  font-size: 12px;
  color: #888;
  margin-top: 2px;
}

.route-actions {
  display: flex;
  gap: 4px;
}

.edit-route-btn {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: #888;
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.2s;
}

.edit-route-btn:hover {
  background: #e8ecf1;
  color: #667eea;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: #aaa;
  font-size: 14px;
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(102, 126, 234, 0.4); }
  70% { box-shadow: 0 0 0 6px rgba(102, 126, 234, 0); }
  100% { box-shadow: 0 0 0 0 rgba(102, 126, 234, 0); }
}
</style>
