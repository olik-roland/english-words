<script setup>
// The result of the last answer: green when right, red when wrong.
defineProps({ feedback: Object })
</script>

<template>
  <div v-if="feedback" :class="['feedback', feedback.correct ? 'good' : 'bad']" role="status">
    <strong>{{ feedback.correct ? '✔' : '✘' }}</strong>
    {{ feedback.message }}
  </div>
</template>
