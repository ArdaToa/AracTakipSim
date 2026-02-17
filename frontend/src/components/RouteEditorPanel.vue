<template>
  <div class="route-editor-panel" v-if="store.routeEditorActive">
    <div class="panel-header">
      <h3>{{ store.editingRouteId ? 'Rota Düzenle' : 'Yeni Rota' }}</h3>
      <button class="close-btn" @click="store.stopRouteEditor">&times;</button>
    </div>

    <div class="panel-body">
      <div class="form-group">
        <label>Rota Adı</label>
        <input
          type="text"
          v-model="store.editingRouteName"
          placeholder="Rota adı girin..."
          class="route-name-input"
        />
      </div>

      <div class="stops-section">
        <div class="stops-header">
          <label>Duraklar</label>
          <span class="stop-count">{{ store.tempStops.length }} durak</span>
        </div>

        <div class="stops-info" v-if="store.tempStops.length === 0">
          Haritaya tıklayarak durak ekleyin
        </div>

        <draggable
          v-else
          :list="store.tempStops"
          item-key="sequenceOrder"
          handle=".drag-handle"
          class="stops-list"
          @end="onDragEnd"
        >
          <template #item="{ element: stop, index }">
            <div class="stop-item">
              <span class="drag-handle">&#9776;</span>
              <span class="stop-number">{{ stop.sequenceOrder }}</span>
              <input
                type="text"
                v-model="stop.name"
                class="stop-name-input"
                placeholder="Durak adı"
              />
              <button class="remove-stop-btn" @click="store.removeTempStop(index)">
                &#10005;
              </button>
            </div>
          </template>
        </draggable>
      </div>
    </div>

    <div class="panel-footer">
      <button class="btn btn-cancel" @click="store.stopRouteEditor">İptal</button>
      <button
        class="btn btn-save"
        @click="handleSave"
        :disabled="!store.editingRouteName || store.tempStops.length < 2"
      >
        Kaydet
      </button>
    </div>
  </div>
</template>

<script setup>
import { useVehicleStore } from '../stores/vehicleStore'
import draggable from 'vuedraggable'

const store = useVehicleStore()

function onDragEnd(event) {
  if (event.oldIndex !== event.newIndex) {
    store.reorderTempStops(event.oldIndex, event.newIndex)
  }
}

async function handleSave() {
  try {
    await store.saveRoute()
  } catch (error) {
    alert('Rota kaydedilemedi: ' + error.message)
  }
}
</script>

<style scoped>
.route-editor-panel {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 320px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  z-index: 1000;
  display: flex;
  flex-direction: column;
  max-height: calc(100vh - 180px);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid #e8ecf1;
  background: #f8f9fd;
  border-radius: 12px 12px 0 0;
}

.panel-header h3 {
  font-size: 15px;
  font-weight: 600;
  color: #1a1a2e;
  margin: 0;
}

.close-btn {
  background: none;
  border: none;
  font-size: 22px;
  color: #666;
  cursor: pointer;
  padding: 0;
  line-height: 1;
}

.close-btn:hover {
  color: #333;
}

.panel-body {
  padding: 16px;
  overflow-y: auto;
  flex: 1;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: #666;
  margin-bottom: 6px;
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.route-name-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 14px;
  transition: border-color 0.2s;
}

.route-name-input:focus {
  outline: none;
  border-color: #667eea;
}

.stops-section {
  margin-top: 8px;
}

.stops-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.stops-header label {
  font-size: 12px;
  font-weight: 600;
  color: #666;
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.stop-count {
  font-size: 11px;
  color: #999;
  background: #f0f2f5;
  padding: 2px 8px;
  border-radius: 10px;
}

.stops-info {
  text-align: center;
  padding: 24px 16px;
  color: #999;
  font-size: 13px;
  background: #f8f9fd;
  border-radius: 8px;
  border: 2px dashed #e0e4e8;
}

.stops-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stop-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background: #f8f9fd;
  border-radius: 8px;
  border: 1px solid #e8ecf1;
}

.drag-handle {
  cursor: grab;
  color: #bbb;
  font-size: 14px;
}

.drag-handle:active {
  cursor: grabbing;
}

.stop-number {
  width: 22px;
  height: 22px;
  background: #667eea;
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 600;
  flex-shrink: 0;
}

.stop-name-input {
  flex: 1;
  border: none;
  background: transparent;
  font-size: 13px;
  color: #333;
}

.stop-name-input:focus {
  outline: none;
}

.remove-stop-btn {
  background: none;
  border: none;
  color: #ccc;
  font-size: 14px;
  cursor: pointer;
  padding: 2px;
}

.remove-stop-btn:hover {
  color: #e74c3c;
}

.panel-footer {
  display: flex;
  gap: 10px;
  padding: 14px 16px;
  border-top: 1px solid #e8ecf1;
  background: #f8f9fd;
  border-radius: 0 0 12px 12px;
}

.btn {
  flex: 1;
  padding: 10px 16px;
  border: none;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-cancel {
  background: #e8ecf1;
  color: #666;
}

.btn-cancel:hover {
  background: #dde0e6;
}

.btn-save {
  background: #667eea;
  color: white;
}

.btn-save:hover:not(:disabled) {
  background: #5a6fd6;
}

.btn-save:disabled {
  background: #ccc;
  cursor: not-allowed;
}
</style>
