<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api, gameUrl } from '../api.js'
import { flash, loadPractice, practice, setPractice } from '../store.js'
import PathSteps from '../components/PathSteps.vue'

const router = useRouter()

async function again() {
  const p = await api.post('/practice/again')
  setPractice(p)
  router.push(gameUrl(p.currentGame))
}

onMounted(async () => {
  const p = await loadPractice()
  if (!p.finished) {
    flash('Finish all five games to see your results.')
    router.replace(p.active ? gameUrl(p.currentGame) : '/practice')
  }
})
</script>

<template>
  <main class="container narrow" v-if="practice?.finished">
    <PathSteps />

    <section class="card finished">
      <h1>🏆 You finished all five games!</h1>
      <p class="big-score">{{ practice.total.points }} / {{ practice.total.total }}</p>
      <p v-if="practice.total.percent === 100">Perfect! You know all of these words.</p>
      <p v-else-if="practice.total.percent >= 70">Great work! Play again to make them perfect.</p>
      <p v-else>Good start. Look at the words below, then play the games again.</p>
    </section>

    <section class="card">
      <h2>Your scores</h2>
      <div class="result-list">
        <div v-for="s in practice.steps" :key="s.game.key"
             :class="['result-row', { good: s.score.points === s.score.total }]">
          <strong class="match-word">{{ s.number }}. {{ s.game.icon }} {{ s.game.name }}</strong>
          <div>{{ s.score.points }} / {{ s.score.total }} ({{ s.score.percent }}%)</div>
        </div>
      </div>
    </section>

    <section class="card">
      <h2>Your words</h2>
      <div class="result-list">
        <div v-for="w in practice.words" :key="w.id" class="result-row">
          <strong class="match-word">{{ w.term }}</strong>
          <div>
            <div>{{ w.meaning }}</div>
            <div class="hungarian">hu: {{ w.hungarian }}</div>
          </div>
        </div>
      </div>
    </section>

    <div class="actions center">
      <button type="button" class="btn primary" @click="again">🔁 Play all five again with these words</button>
      <RouterLink class="btn" to="/practice">🎯 Choose new words</RouterLink>
    </div>
  </main>
</template>
