import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../services/api'
import websocket from '../services/websocket'

export const useVehicleStore = defineStore('vehicle', () => {
  // State
  const vehicles = ref([])
  const vehicleLocations = ref({})
  const selectedVehicleId = ref(null)
  const notifications = ref([])
  const wsConnected = ref(false)
  const routes = ref([])
  
  // Route Editor State
  const routeEditorActive = ref(false)
  const editingRouteId = ref(null)
  const editingRouteName = ref('')
  const tempStops = ref([])

  // Computed
  const activeVehicleCount = computed(() => {
    return Object.keys(vehicleLocations.value).length
  })

  const vehiclesWithLocations = computed(() => {
    return vehicles.value.map(v => ({
      ...v,
      location: vehicleLocations.value[v.id] || null
    }))
  })

  // Seçili aracın rotasını getir
  const selectedVehicleRoute = computed(() => {
    if (!selectedVehicleId.value) return null
    const vehicle = vehicles.value.find(v => v.id === selectedVehicleId.value)
    if (!vehicle || !vehicle.route) return null
    // First try to find full route details from routes list, fallback to vehicle.route
    const fullRoute = routes.value.find(r => r.id === vehicle.route.id)
    if (fullRoute) {
      return fullRoute
    }
    // If not in routes list, use the route data from vehicle (may have less details)
    return vehicle.route
  })

  // Actions
  async function fetchVehicles() {
    try {
      vehicles.value = await api.getAllVehicles()
    } catch (error) {
      console.error('Error fetching vehicles:', error)
    }
  }

  async function fetchLatestLocations() {
    try {
      const locations = await api.getLatestLocations()
      locations.forEach(loc => {
        vehicleLocations.value[loc.vehicleId] = loc
      })
    } catch (error) {
      console.error('Error fetching latest locations:', error)
    }
  }

  async function fetchRoutes() {
    try {
      routes.value = await api.getAllRoutes()
    } catch (error) {
      console.error('Error fetching routes:', error)
    }
  }

  function updateVehicleLocation(data) {
    vehicleLocations.value[data.vehicleId] = {
      ...vehicleLocations.value[data.vehicleId],
      ...data
    }
  }

  function selectVehicle(vehicleId) {
    selectedVehicleId.value = vehicleId === selectedVehicleId.value ? null : vehicleId
  }

  function initWebSocket() {
    websocket.onLocationUpdate((data) => {
      updateVehicleLocation(data)
    })

    websocket.onConnectionChange((connected) => {
      wsConnected.value = connected
    })

    websocket.onVehicleAdded((vehicle) => {
      if (!vehicles.value.find(v => v.id === vehicle.id)) {
        vehicles.value.push(vehicle)
      }
      // If the vehicle has a route, add it to routes list if not already there
      if (vehicle.route && !routes.value.find(r => r.id === vehicle.route.id)) {
        routes.value.push(vehicle.route)
      }
    })

    websocket.onVehicleRemoved((vehicle) => {
      vehicles.value = vehicles.value.filter(v => v.id !== vehicle.id)
      delete vehicleLocations.value[vehicle.id]
      if (selectedVehicleId.value === vehicle.id) {
        selectedVehicleId.value = null
      }
    })

    websocket.onNotification((notification) => {
      notifications.value.unshift(notification)
      // Keep only last 50 notifications
      if (notifications.value.length > 50) {
        notifications.value.pop()
      }
    })

    websocket.connect()
  }

  async function addVehicle(plateNumber, vehicleType) {
    try {
      await api.createVehicle(plateNumber, vehicleType)
    } catch (error) {
      console.error('Error adding vehicle:', error)
      throw error
    }
  }

  async function removeVehicle(vehicleId) {
    try {
      await api.deleteVehicle(vehicleId)
      vehicles.value = vehicles.value.filter(v => v.id !== vehicleId)
      delete vehicleLocations.value[vehicleId]
      if (selectedVehicleId.value === vehicleId) {
        selectedVehicleId.value = null
      }
    } catch (error) {
      console.error('Error removing vehicle:', error)
      throw error
    }
  }

  function cleanup() {
    websocket.disconnect()
  }

  // Route Editor Actions
  function startRouteEditor(routeId = null) {
    routeEditorActive.value = true
    editingRouteId.value = routeId
    selectedVehicleId.value = null
    
    if (routeId) {
      const route = routes.value.find(r => r.id === routeId)
      if (route) {
        editingRouteName.value = route.name
        tempStops.value = route.stops ? [...route.stops] : []
      }
    } else {
      editingRouteName.value = ''
      tempStops.value = []
    }
  }

  function stopRouteEditor() {
    routeEditorActive.value = false
    editingRouteId.value = null
    editingRouteName.value = ''
    tempStops.value = []
  }

  function addTempStop(lat, lng) {
    const sequenceOrder = tempStops.value.length + 1
    tempStops.value.push({
      name: `Durak ${sequenceOrder}`,
      latitude: lat,
      longitude: lng,
      sequenceOrder
    })
  }

  function updateTempStop(index, data) {
    if (index >= 0 && index < tempStops.value.length) {
      tempStops.value[index] = { ...tempStops.value[index], ...data }
    }
  }

  function removeTempStop(index) {
    if (index >= 0 && index < tempStops.value.length) {
      tempStops.value.splice(index, 1)
      tempStops.value.forEach((stop, i) => {
        stop.sequenceOrder = i + 1
      })
    }
  }

  function reorderTempStops(oldIndex, newIndex) {
    const stop = tempStops.value.splice(oldIndex, 1)[0]
    tempStops.value.splice(newIndex, 0, stop)
    tempStops.value.forEach((s, i) => {
      s.sequenceOrder = i + 1
    })
  }

  async function saveRoute() {
    try {
      const stops = tempStops.value.map(s => ({
        name: s.name,
        latitude: s.latitude,
        longitude: s.longitude,
        sequenceOrder: s.sequenceOrder
      }))
      
      if (editingRouteId.value) {
        await api.updateRoute(editingRouteId.value, editingRouteName.value, stops)
      } else {
        const newRoute = await api.createRoute(editingRouteName.value, stops)
        routes.value.push(newRoute)
      }
      
      await fetchRoutes()
      stopRouteEditor()
    } catch (error) {
      console.error('Error saving route:', error)
      throw error
    }
  }

  async function deleteRouteById(routeId) {
    try {
      await api.deleteRoute(routeId)
      routes.value = routes.value.filter(r => r.id !== routeId)
    } catch (error) {
      console.error('Error deleting route:', error)
      throw error
    }
  }

  async function assignRouteToVehicle(vehicleId, routeId) {
    try {
      await api.assignRouteToVehicle(routeId, vehicleId)
      const vehicle = vehicles.value.find(v => v.id === vehicleId)
      if (vehicle) {
        if (routeId) {
          const route = routes.value.find(r => r.id === routeId)
          vehicle.route = route || { id: routeId }
        } else {
          vehicle.route = null
        }
      }
    } catch (error) {
      console.error('Error assigning route:', error)
      throw error
    }
  }

  return {
    vehicles,
    vehicleLocations,
    selectedVehicleId,
    notifications,
    wsConnected,
    routes,
    activeVehicleCount,
    vehiclesWithLocations,
    selectedVehicleRoute,
    fetchVehicles,
    fetchLatestLocations,
    fetchRoutes,
    updateVehicleLocation,
    selectVehicle,
    addVehicle,
    removeVehicle,
    initWebSocket,
    cleanup,
    routeEditorActive,
    editingRouteId,
    editingRouteName,
    tempStops,
    startRouteEditor,
    stopRouteEditor,
    addTempStop,
    updateTempStop,
    removeTempStop,
    reorderTempStops,
    saveRoute,
    deleteRouteById,
    assignRouteToVehicle
  }
})
