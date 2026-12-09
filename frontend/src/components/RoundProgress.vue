<script setup>
// "Question 3 of 10 ▬▬▬▬▭▭▭ Score: 2"
defineProps({
  label: { type: String, default: 'Question' },
  round: Number,
  total: Number,
  answered: Number,
  scoreLabel: { type: String, default: 'Score' },
  score: Number
})
</script>

<template>
  <div class="round-progress">
    <span>{{ label }} {{ round }} of {{ total }}</span>
    <progress :value="answered" :max="total"></progress>
    <span class="score-pill">{{ scoreLabel }}: {{ score }}</span>
  </div>
</template>
