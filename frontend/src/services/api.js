import axios from 'axios'

const API_BASE = '/api/vehicles'
const ROUTES_BASE = '/api/routes'

const api = axios.create({
  baseURL: API_BASE,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

const routesApi = axios.create({
  baseURL: ROUTES_BASE,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export default {
  async getAllVehicles() {
    const response = await api.get('')
    return response.data
  },

  async getLatestLocations() {
    const response = await api.get('/locations/latest')
    return response.data
  },

  async createVehicle(plateNumber, vehicleType) {
    const response = await api.post('', { plateNumber, vehicleType })
    return response.data
  },

  async deleteVehicle(vehicleId) {
    await api.delete(`/${vehicleId}`)
  },

  // Route endpoints
  async getAllRoutes() {
    const response = await routesApi.get('')
    return response.data
  },

  async assignRouteToVehicle(routeId, vehicleId) {
    const response = await routesApi.post(`/${routeId}/assign/${vehicleId}`)
    return response.data
  },

  async createRoute(name, stops) {
    const response = await routesApi.post('', { name, stops })
    return response.data
  },

  async updateRoute(routeId, name, stops) {
    const response = await routesApi.put(`/${routeId}`, { name, stops })
    return response.data
  },

  async deleteRoute(routeId) {
    await routesApi.delete(`/${routeId}`)
  }
}
