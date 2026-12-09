<script setup>
// The five games in order: done ones are ticked, the current one is highlighted, later ones are locked.
// Also shows a one-time message, e.g. "Finish Meaning Quiz first".
import { practice } from '../store.js'
import { gameUrl } from '../api.js'

defineProps({
  current: { type: String, default: '' },
  message: { type: String, default: null }
})
</script>

<template>
  <div>
    <nav v-if="practice" class="path-steps" aria-label="Your practice path">
      <template v-for="s in practice.steps" :key="s.game.key">
        <RouterLink v-if="s.status !== 'LOCKED'" :to="gameUrl(s.game)"
                    :class="['path-step', s.status.toLowerCase(), { here: s.game.key === current }]">
          <span class="path-num">{{ s.status === 'DONE' ? '✔' : s.number }}</span>
          <span>{{ s.game.name }}</span>
        </RouterLink>
        <span v-else class="path-step locked">
          <span class="path-num">🔒</span>
          <span>{{ s.game.name }}</span>
        </span>
      </template>
    </nav>
    <div v-if="message" class="feedback info">{{ message }}</div>
  </div>
</template>
