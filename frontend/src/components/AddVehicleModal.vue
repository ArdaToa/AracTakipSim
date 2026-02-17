<template>
  <div v-if="visible" class="modal-overlay" @click.self="close">
    <div class="modal">
      <div class="modal-header">
        <h3>Yeni Araç Ekle</h3>
        <button class="close-btn" @click="close">&times;</button>
      </div>

      <div class="modal-body">
        <div class="form-group">
          <label>Plaka</label>
          <input
            v-model="plateNumber"
            type="text"
            placeholder="Örn: 34 XYZ 001"
            class="form-input"
            maxlength="20"
          />
        </div>

        <div class="form-group">
          <label>Araç Tipi</label>
          <div class="type-options">
            <button
              v-for="t in vehicleTypes"
              :key="t.value"
              class="type-btn"
              :class="{ selected: vehicleType === t.value }"
              :style="{ '--type-color': t.color }"
              @click="vehicleType = t.value"
            >
              <span class="type-icon">{{ t.icon }}</span>
              <span class="type-label">{{ t.label }}</span>
            </button>
          </div>
        </div>

        <div v-if="error" class="error-msg">{{ error }}</div>
      </div>

      <div class="modal-footer">
        <button class="btn btn-cancel" @click="close">İptal</button>
        <button class="btn btn-add" @click="submit" :disabled="submitting">
          {{ submitting ? 'Ekleniyor...' : 'Ekle' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useVehicleStore } from '../stores/vehicleStore'

const props = defineProps({ visible: Boolean })
const emit = defineEmits(['close'])

const store = useVehicleStore()

const plateNumber = ref('')
const vehicleType = ref('BUS')
const error = ref('')
const submitting = ref(false)

const vehicleTypes = [
  { value: 'BUS', label: 'Otobüs', icon: 'B', color: '#e74c3c' },
  { value: 'MINIBUS', label: 'Minibüs', icon: 'M', color: '#3498db' },
  { value: 'TAXI', label: 'Taksi', icon: 'T', color: '#f39c12' }
]

function close() {
  plateNumber.value = ''
  vehicleType.value = 'BUS'
  error.value = ''
  emit('close')
}

async function submit() {
  error.value = ''

  if (!plateNumber.value.trim()) {
    error.value = 'Plaka boş bırakılamaz'
    return
  }

  submitting.value = true
  try {
    await store.addVehicle(plateNumber.value.trim(), vehicleType.value)
    close()
  } catch (e) {
    error.value = 'Araç eklenirken hata oluştu. Plaka zaten var olabilir.'
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal {
  background: white;
  border-radius: 14px;
  width: 400px;
  max-width: 90vw;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  overflow: hidden;
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 22px;
  border-bottom: 1px solid #eee;
}

.modal-header h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: #1a1a2e;
}

.close-btn {
  background: none;
  border: none;
  font-size: 22px;
  color: #999;
  cursor: pointer;
  padding: 0 4px;
}

.close-btn:hover {
  color: #333;
}

.modal-body {
  padding: 20px 22px;
}

.form-group {
  margin-bottom: 18px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #555;
  margin-bottom: 8px;
}

.form-input {
  width: 100%;
  padding: 10px 14px;
  border: 2px solid #e0e0e0;
  border-radius: 10px;
  font-size: 14px;
  outline: none;
  box-sizing: border-box;
  transition: border-color 0.2s;
}

.form-input:focus {
  border-color: #667eea;
}

.type-options {
  display: flex;
  gap: 10px;
}

.type-btn {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 14px 10px;
  border: 2px solid #e0e0e0;
  border-radius: 10px;
  background: white;
  cursor: pointer;
  transition: all 0.2s;
}

.type-btn:hover {
  border-color: #ccc;
  background: #f8f8f8;
}

.type-btn.selected {
  border-color: var(--type-color);
  background: color-mix(in srgb, var(--type-color) 8%, white);
}

.type-icon {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 16px;
  color: white;
  background: var(--type-color);
}

.type-label {
  font-size: 12px;
  font-weight: 600;
  color: #555;
}

.error-msg {
  color: #e74c3c;
  font-size: 13px;
  margin-top: 4px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 16px 22px;
  border-top: 1px solid #eee;
}

.btn {
  padding: 9px 22px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  border: none;
  transition: all 0.2s;
}

.btn-cancel {
  background: #f0f0f0;
  color: #666;
}

.btn-cancel:hover {
  background: #e0e0e0;
}

.btn-add {
  background: #667eea;
  color: white;
}

.btn-add:hover {
  background: #5a6fd6;
}

.btn-add:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
