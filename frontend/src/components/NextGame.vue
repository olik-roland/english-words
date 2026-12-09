<script setup>
// After a game: go on to the next game on the path, or to the results when all five are done.
import { practice } from '../store.js'
import { gameUrl } from '../api.js'
</script>

<template>
  <div v-if="practice?.active" class="actions next-game">
    <RouterLink v-if="practice.finished" class="btn primary" to="/practice/results">🏆 See your results</RouterLink>
    <RouterLink v-else class="btn primary" :to="gameUrl(practice.currentGame)">
      Next game: {{ practice.currentGame.icon }} {{ practice.currentGame.name }} →
    </RouterLink>
  </div>
</template>
