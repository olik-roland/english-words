<script setup>
// End-of-game summary with "Play again" and the button to the next game.
import NextGame from './NextGame.vue'

defineProps({ score: Number, total: Number, best: Object })
defineEmits(['restart'])
</script>

<template>
  <section class="card finished">
    <h2>🎉 Game over!</h2>
    <p class="big-score">{{ score }} / {{ total }}</p>
    <p v-if="score === total">Perfect score, excellent work!</p>
    <p v-else-if="score * 2 >= total">Good job! Play again to master every word.</p>
    <p v-else>Keep practising. Review the word list, then try again.</p>
    <p v-if="best" class="muted">Your best: {{ best.points }} / {{ best.total }}</p>
    <div class="actions">
      <button type="button" class="btn" @click="$emit('restart')">Play again</button>
      <RouterLink class="btn" to="/learn">Review words</RouterLink>
    </div>
    <NextGame />
  </section>
</template>
