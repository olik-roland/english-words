<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { takeFlash, useGame } from '../store.js'
import PathSteps from '../components/PathSteps.vue'
import NextGame from '../components/NextGame.vue'

const { game, error, busy, load, post } = useGame('/games/matching')
const message = ref(takeFlash())
/** word id → id of the word whose Hungarian meaning was chosen */
const choices = reactive({})
/** Set after "Check my answers". */
const result = ref(null)

const allChosen = computed(() => game.value && game.value.words.every(w => choices[w.id]))

async function check() {
  const response = await post('', { choices })
  if (response) {
    result.value = response.game
  }
}

async function playAgain() {
  result.value = null
  Object.keys(choices).forEach(k => delete choices[k])
  await load()
}

onMounted(load)
</script>

<template>
  <main class="container">
    <PathSteps current="matching" :message="message" />
    <div v-if="error" class="feedback bad">{{ error }}</div>

    <!-- Results -->
    <template v-if="result">
      <h1>🧩 Match Up: results</h1>
      <section class="card finished">
        <p class="big-score">{{ result.score }} / {{ result.total }}</p>
        <p v-if="result.score === result.total">Perfect! You matched every word.</p>
        <p v-else>Look at the red rows to see the right Hungarian meanings.</p>
        <p v-if="result.best" class="muted">Your best: {{ result.best.points }} / {{ result.best.total }}</p>
      </section>

      <div class="result-list">
        <div v-for="r in result.rows" :key="r.term" :class="['result-row', r.correct ? 'good' : 'bad']">
          <strong class="match-word">{{ r.correct ? '✔' : '✘' }} {{ r.term }}</strong>
          <div>
            <div v-if="r.correct">{{ r.hungarian }}</div>
            <template v-else>
              <div class="struck">{{ r.chosenHungarian ?? '(no answer)' }}</div>
              <div>Correct: {{ r.hungarian }}</div>
            </template>
            <div class="muted">🇬🇧 {{ r.meaning }}</div>
          </div>
        </div>
      </div>

      <div class="actions center">
        <button type="button" class="btn" @click="playAgain">Play again</button>
        <RouterLink class="btn" to="/learn">Review words</RouterLink>
      </div>
      <NextGame />
    </template>

    <!-- The game -->
    <template v-else-if="game">
      <h1>🧩 Match Up</h1>
      <p class="muted">Choose the Hungarian meaning of every word, then press <strong>Check my answers</strong>.</p>
      <p v-if="game.best" class="muted">Your best: {{ game.best.points }} / {{ game.best.total }}</p>

      <form class="card" @submit.prevent="check">
        <div v-for="w in game.words" :key="w.id" class="match-row">
          <label class="match-word" :for="'m' + w.id">{{ w.term }}</label>
          <select :id="'m' + w.id" v-model="choices[w.id]" required>
            <option :value="undefined" disabled>— válassz jelentést / choose a meaning —</option>
            <option v-for="m in game.meanings" :key="m.id" :value="m.id">{{ m.hungarian }}</option>
          </select>
        </div>
        <div class="actions center">
          <button type="submit" class="btn primary" :disabled="busy || !allChosen">Check my answers</button>
        </div>
      </form>
    </template>
  </main>
</template>
