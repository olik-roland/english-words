<script setup>
// A pop-up window with the result of an answer. The next task loads when "Next" is pressed.
import { nextTick, onMounted, ref } from 'vue'

defineProps({
  /** Green tick when true, red cross when false. */
  correct: Boolean,
  /** The last task of the game: the button leads to the score instead. */
  last: Boolean
})
const emit = defineEmits(['next'])
const button = ref(null)

// Focus the button so Enter (or Space) goes on to the next task.
onMounted(() => nextTick(() => button.value?.focus()))
</script>

<template>
  <Teleport to="body">
    <div class="popup-backdrop">
      <div :class="['popup', correct ? 'good' : 'bad']" role="dialog" aria-modal="true" aria-labelledby="popup-title">
        <div class="popup-icon">{{ correct ? '✔' : '✘' }}</div>
        <h2 id="popup-title">{{ correct ? 'Correct!' : 'Not quite' }}</h2>
        <p><slot /></p>
        <button ref="button" type="button" class="btn primary" @click="emit('next')">
          {{ last ? '🏁 See your score' : 'Next →' }}
        </button>
      </div>
    </div>
  </Teleport>
</template>
