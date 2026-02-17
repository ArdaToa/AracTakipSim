<template>
  <div class="dashboard">
    <div class="stat-card">
      <div class="stat-icon" style="background: #667eea;">
        <span>A</span>
      </div>
      <div class="stat-content">
        <div class="stat-value">{{ store.vehicles.length }}</div>
        <div class="stat-label">Toplam Araç</div>
      </div>
    </div>

    <div class="stat-card">
      <div class="stat-icon" style="background: #27ae60;">
        <span>K</span>
      </div>
      <div class="stat-content">
        <div class="stat-value">{{ store.activeVehicleCount }}</div>
        <div class="stat-label">Konumu Bilinen</div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { useVehicleStore } from '../stores/vehicleStore'

const store = useVehicleStore()
</script>

<style scoped>
.dashboard {
  display: flex;
  gap: 12px;
  padding: 12px 20px;
  background: #f8f9fd;
  border-bottom: 1px solid #e8ecf1;
  overflow-x: auto;
}

.stat-card {
  display: flex;
  align-items: center;
  background: white;
  padding: 10px 16px;
  border-radius: 10px;
  min-width: 160px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  transition: transform 0.2s;
}

.stat-card:hover {
  transform: translateY(-1px);
}

.stat-icon {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 14px;
  flex-shrink: 0;
}

.stat-content {
  margin-left: 12px;
}

.stat-value {
  font-size: 16px;
  font-weight: 700;
  color: #1a1a2e;
}

.stat-label {
  font-size: 11px;
  color: #999;
  margin-top: 1px;
}
</style>
