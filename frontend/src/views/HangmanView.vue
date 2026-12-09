<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { takeFlash, useGame } from '../store.js'
import PathSteps from '../components/PathSteps.vue'
import GameFinished from '../components/GameFinished.vue'
import ResultPopup from '../components/ResultPopup.vue'

const { game, error, load, post } = useGame('/games/hangman')
const message = ref(takeFlash())

const guess = letter => post('/guess', { letter })
const next = () => post('/next')
const restart = () => post('/restart')

/** Letters can also be typed on the real keyboard; Enter goes to the next word. */
function onKey(e) {
  const g = game.value
  if (!g || g.finished || e.ctrlKey || e.metaKey || e.altKey) return
  // Enter on the pop-up's focused "Next" button is handled by the button itself.
  if (g.roundOver && e.key === 'Enter' && e.target.tagName !== 'BUTTON') {
    next()
  } else if (!g.roundOver && /^[a-z]$/i.test(e.key)) {
    const letter = e.key.toUpperCase()
    if (!g.keyboard.find(k => k.letter === letter)?.used) guess(letter)
  }
}

onMounted(() => {
  load()
  window.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<template>
  <main class="container narrow">
    <PathSteps current="hangman" :message="message" />
    <h1>🔤 Hangman</h1>
    <div v-if="error" class="feedback bad">{{ error }}</div>

    <template v-if="game">
      <GameFinished v-if="game.finished" :score="game.wins" :total="game.total" :best="game.best"
                    @restart="restart" />

      <template v-else>
        <div class="round-progress">
          <span>Word {{ game.roundNumber }} of {{ game.total }}</span>
          <progress :value="game.answered" :max="game.total"></progress>
          <span class="score-pill">Solved: {{ game.wins }}</span>
        </div>

        <section class="card">
          <div class="hangman-layout">
            <pre class="gallows">{{ game.drawing }}</pre>
            <div>
              <p class="hint"><strong>Hint:</strong> ({{ game.partOfSpeech }}) {{ game.hint }}</p>
              <p class="lives">Lives left: {{ game.livesLeft }}</p>
              <p class="muted small">Tip: you can type the letters on your keyboard.</p>
            </div>
          </div>

          <div class="tiles">
            <span v-for="(l, i) in game.masked" :key="i" :class="['tile', { empty: l === '_' }]">{{ l }}</span>
          </div>

          <div class="keyboard">
            <button v-for="k in game.keyboard" :key="k.letter" type="button" :disabled="k.used || game.roundOver"
                    :class="['key', { hit: k.used && k.hit, miss: k.used && !k.hit }]" @click="guess(k.letter)">
              {{ k.letter }}
            </button>
          </div>
        </section>

        <ResultPopup v-if="game.roundOver" :correct="game.won" :last="game.roundNumber === game.total" @next="next">
          <template v-if="game.won">Well done! You found "<strong>{{ game.answer }}</strong>".</template>
          <template v-else>Out of lives. The word was "<strong>{{ game.answer }}</strong>".</template>
        </ResultPopup>
      </template>
    </template>
  </main>
</template>
