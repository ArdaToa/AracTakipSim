<template>
  <div class="map-container">
    <div ref="mapRef" class="map"></div>
    
    <button
      v-if="!store.routeEditorActive"
      class="create-route-btn"
      @click="store.startRouteEditor()"
    >
      + Rota Oluştur
    </button>
    
    <div v-if="store.routeEditorActive" class="edit-mode-indicator">
      Düzenleme Modu - Haritaya tıklayarak durak ekleyin
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import L from 'leaflet'
import { useVehicleStore } from '../stores/vehicleStore'

const mapRef = ref(null)
let map = null
const markers = {}
const routePolylines = {}
const stopMarkers = {}
const store = useVehicleStore()

let tempStopMarkers = []
let tempPolyline = null

const vehicleColors = {
  BUS: '#e74c3c',
  MINIBUS: '#3498db',
  TAXI: '#f39c12'
}

const routeColors = ['#e74c3c', '#3498db', '#27ae60', '#9b59b6', '#f39c12', '#1abc9c', '#e67e22', '#2ecc71']

function getVehicleIcon(vehicleType, heading = 0) {
  const color = vehicleColors[vehicleType] || '#95a5a6'
  const svgIcon = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40" width="40" height="40">
      <circle cx="20" cy="20" r="18" fill="${color}" stroke="white" stroke-width="2" opacity="0.9"/>
      <polygon points="20,6 28,28 20,23 12,28" fill="white" transform="rotate(${heading}, 20, 20)" opacity="0.9"/>
    </svg>
  `
  return L.divIcon({
    html: svgIcon,
    className: 'vehicle-marker',
    iconSize: [40, 40],
    iconAnchor: [20, 20],
    popupAnchor: [0, -20]
  })
}

function getStopIcon(stopName, sequenceOrder) {
  const svgIcon = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 30 30" width="30" height="30">
      <circle cx="15" cy="15" r="12" fill="#fff" stroke="#333" stroke-width="2"/>
      <text x="15" y="19" text-anchor="middle" font-size="12" font-weight="bold" fill="#333">${sequenceOrder}</text>
    </svg>
  `
  return L.divIcon({
    html: svgIcon,
    className: 'stop-marker',
    iconSize: [30, 30],
    iconAnchor: [15, 15],
    popupAnchor: [0, -15]
  })
}

function getEditStopIcon(sequenceOrder) {
  const svgIcon = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 36 36" width="36" height="36">
      <circle cx="18" cy="18" r="15" fill="#667eea" stroke="white" stroke-width="3"/>
      <text x="18" y="23" text-anchor="middle" font-size="14" font-weight="bold" fill="white">${sequenceOrder}</text>
    </svg>
  `
  return L.divIcon({
    html: svgIcon,
    className: 'edit-stop-marker',
    iconSize: [36, 36],
    iconAnchor: [18, 18],
    popupAnchor: [0, -18]
  })
}

function initMap() {
  if (!mapRef.value) return

  map = L.map(mapRef.value, {
    zoomControl: true,
    attributionControl: true
  }).setView([41.015137, 28.979530], 12)

  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    maxZoom: 19
  }).addTo(map)

  map.on('click', onMapClick)
}

function onMapClick(e) {
  if (!store.routeEditorActive) return
  
  store.addTempStop(e.latlng.lat, e.latlng.lng)
}

function updateMarker(vehicleData) {
  if (!map || !vehicleData.latitude || !vehicleData.longitude) return
  if (store.routeEditorActive) return

  const id = vehicleData.vehicleId
  const latLng = [vehicleData.latitude, vehicleData.longitude]

  const popupContent = `
    <div style="min-width: 150px; font-family: system-ui, sans-serif;">
      <strong style="font-size: 14px;">${vehicleData.plateNumber || 'Araç #' + id}</strong><br/>
      <span style="color: #666; font-size: 12px;">Tip: ${vehicleData.vehicleType || '-'}</span><br/>
      <span style="color: #666; font-size: 12px;">Hız: ${(vehicleData.speed || 0).toFixed(1)} km/h</span><br/>
      <span style="color: #666; font-size: 12px;">Yön: ${(vehicleData.heading || 0).toFixed(0)}°</span>
    </div>
  `

  if (markers[id]) {
    markers[id].setLatLng(latLng)
    markers[id].setIcon(getVehicleIcon(vehicleData.vehicleType, vehicleData.heading))
    markers[id].getPopup().setContent(popupContent)
  } else {
    const marker = L.marker(latLng, {
      icon: getVehicleIcon(vehicleData.vehicleType, vehicleData.heading)
    }).addTo(map)

    marker.bindPopup(popupContent)

    marker.on('click', () => {
      store.selectVehicle(id)
    })

    markers[id] = marker
  }
}

function drawRoute(route, vehicleId) {
  if (!map || !route || !route.stops || route.stops.length === 0) return

  clearRoute(vehicleId)

  const colorIndex = vehicleId % routeColors.length
  const color = routeColors[colorIndex]

  const stopCoords = route.stops
    .sort((a, b) => a.sequenceOrder - b.sequenceOrder)
    .map(stop => [stop.latitude, stop.longitude])

  if (stopCoords.length >= 2) {
    const polyline = L.polyline(stopCoords, {
      color: color,
      weight: 4,
      opacity: 0.7,
      dashArray: '10, 5',
      lineJoin: 'round'
    }).addTo(map)

    routePolylines[vehicleId] = polyline
  }

  route.stops.forEach((stop, index) => {
    const stopMarker = L.marker([stop.latitude, stop.longitude], {
      icon: getStopIcon(stop.name, stop.sequenceOrder)
    }).addTo(map)

    stopMarker.bindPopup(`
      <div style="min-width: 120px; font-family: system-ui, sans-serif;">
        <strong style="font-size: 13px;">${stop.name}</strong><br/>
        <span style="color: #666; font-size: 11px;">Durak ${stop.sequenceOrder}</span>
      </div>
    `)

    if (!stopMarkers[vehicleId]) {
      stopMarkers[vehicleId] = []
    }
    stopMarkers[vehicleId].push(stopMarker)
  })
}

function clearRoute(vehicleId) {
  if (routePolylines[vehicleId]) {
    map.removeLayer(routePolylines[vehicleId])
    delete routePolylines[vehicleId]
  }

  if (stopMarkers[vehicleId]) {
    stopMarkers[vehicleId].forEach(marker => {
      map.removeLayer(marker)
    })
    delete stopMarkers[vehicleId]
  }
}

function clearAllRoutes() {
  Object.keys(routePolylines).forEach(vehicleId => {
    clearRoute(Number(vehicleId))
  })
}

function clearTempStops() {
  tempStopMarkers.forEach(marker => {
    map.removeLayer(marker)
  })
  tempStopMarkers = []
  
  if (tempPolyline) {
    map.removeLayer(tempPolyline)
    tempPolyline = null
  }
}

function drawTempStops() {
  clearTempStops()
  
  if (!map || store.tempStops.length === 0) return

  const coords = store.tempStops
    .sort((a, b) => a.sequenceOrder - b.sequenceOrder)
    .map(stop => [stop.latitude, stop.longitude])

  if (coords.length >= 2) {
    tempPolyline = L.polyline(coords, {
      color: '#667eea',
      weight: 4,
      opacity: 0.8,
      dashArray: '8, 8',
      lineJoin: 'round'
    }).addTo(map)
  }

  store.tempStops.forEach((stop, index) => {
    const marker = L.marker([stop.latitude, stop.longitude], {
      icon: getEditStopIcon(stop.sequenceOrder),
      draggable: true
    }).addTo(map)

    marker.on('dragend', (e) => {
      const newLatLng = e.target.getLatLng()
      store.updateTempStop(index, {
        latitude: newLatLng.lat,
        longitude: newLatLng.lng
      })
    })

    tempStopMarkers.push(marker)
  })
}

watch(
  () => store.vehicleLocations,
  (locations) => {
    if (store.routeEditorActive) return
    Object.values(locations).forEach(loc => {
      updateMarker(loc)
    })
  },
  { deep: true }
)

watch(
  () => store.vehicles,
  (vehicles) => {
    const vehicleIds = new Set(vehicles.map(v => v.id))
    
    Object.keys(markers).forEach(vehicleId => {
      const id = Number(vehicleId)
      if (!vehicleIds.has(id)) {
        if (markers[id]) {
          map.removeLayer(markers[id])
          delete markers[id]
        }
        clearRoute(id)
        delete store.vehicleLocations[id]
      }
    })
  },
  { deep: true }
)

watch(
  () => store.selectedVehicleId,
  (vehicleId) => {
    clearAllRoutes()

    if (vehicleId && markers[vehicleId]) {
      map.invalidateSize({ animate: false })

      const route = store.selectedVehicleRoute
      if (route) {
        drawRoute(route, vehicleId)
      }

      setTimeout(() => {
        const latLng = markers[vehicleId].getLatLng()
        map.flyTo(latLng, 15, {
          duration: 0.8,
          easeLinearity: 0.25
        })
        setTimeout(() => {
          markers[vehicleId].openPopup()
        }, 900)
      }, 50)
    }
  }
)

watch(
  () => store.routeEditorActive,
  (active) => {
    if (active) {
      Object.keys(markers).forEach(id => {
        map.removeLayer(markers[id])
        delete markers[id]
      })
      clearAllRoutes()
      drawTempStops()
    } else {
      clearTempStops()
      Object.values(store.vehicleLocations).forEach(loc => {
        updateMarker(loc)
      })
    }
  }
)

watch(
  () => store.tempStops,
  () => {
    if (store.routeEditorActive) {
      drawTempStops()
    }
  },
  { deep: true }
)

onMounted(() => {
  initMap()

  window.addEventListener('resize', () => {
    if (map) map.invalidateSize()
  })
})

onUnmounted(() => {
  if (map) {
    map.remove()
  }
})
</script>

<style scoped>
.map-container {
  flex: 1;
  position: relative;
}

.map {
  width: 100%;
  height: 100%;
}

.create-route-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 1000;
  background: #667eea;
  color: white;
  border: none;
  padding: 10px 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.4);
  transition: all 0.2s;
}

.create-route-btn:hover {
  background: #5a6fd6;
  transform: translateY(-1px);
}

.edit-mode-indicator {
  position: absolute;
  bottom: 10px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 1000;
  background: rgba(102, 126, 234, 0.95);
  color: white;
  padding: 10px 20px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.2);
}

:deep(.vehicle-marker) {
  background: none !important;
  border: none !important;
  transition: transform 0.3s ease;
}

:deep(.stop-marker) {
  background: none !important;
  border: none !important;
}

:deep(.edit-stop-marker) {
  background: none !important;
  border: none !important;
}
</style>
