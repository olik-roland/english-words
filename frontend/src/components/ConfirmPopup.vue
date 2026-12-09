<script setup>
// A pop-up window that asks "Are you sure?" with a green Yes and a red No button.
// Escape or a click outside the window counts as No.
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'

defineProps({
  title: { type: String, default: 'Are you sure?' }
})
const emit = defineEmits(['yes', 'no'])
const noButton = ref(null)

function onKey(e) {
  if (e.key === 'Escape') emit('no')
}

// Focus "No", so pressing Enter by accident does not delete anything.
onMounted(() => {
  nextTick(() => noButton.value?.focus())
  window.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<template>
  <Teleport to="body">
    <div class="popup-backdrop" @click.self="emit('no')">
      <div class="popup warn" role="alertdialog" aria-modal="true" aria-labelledby="confirm-title"
           aria-describedby="confirm-text">
        <div class="popup-icon">⚠️</div>
        <h2 id="confirm-title">{{ title }}</h2>
        <p id="confirm-text" class="popup-text"><slot /></p>
        <div class="popup-buttons">
          <button type="button" class="btn yes" @click="emit('yes')">Yes</button>
          <button ref="noButton" type="button" class="btn no" @click="emit('no')">No</button>
        </div>
      </div>
    </div>
  </Teleport>
</template>
