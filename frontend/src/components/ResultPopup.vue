<script setup>
// A pop-up window with the result of an answer: the word, its English meaning and its Hungarian meaning.
// The next task loads when "Next" is pressed.
import { nextTick, onMounted, ref } from 'vue'

defineProps({
  /** The server's Feedback: { correct, term, meaning, hungarian }. */
  result: Object,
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
      <div :class="['popup', result.correct ? 'good' : 'bad']" role="dialog" aria-modal="true" aria-labelledby="popup-title">
        <div class="popup-icon">{{ result.correct ? '✔' : '✘' }}</div>
        <h2 id="popup-title">{{ result.correct ? 'Correct!' : 'Not quite' }}</h2>
        <div class="popup-word">
          <strong class="popup-term">{{ result.term }}</strong>
          <span>{{ result.meaning }}</span>
          <span class="popup-hungarian">{{ result.hungarian }}</span>
        </div>
        <button ref="button" type="button" class="btn primary" @click="emit('next')">
          {{ last ? '🏁 See your score' : 'Next →' }}
        </button>
      </div>
    </div>
  </Teleport>
</template>
