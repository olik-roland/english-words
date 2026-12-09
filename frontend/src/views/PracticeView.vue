<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, gameUrl } from '../api.js'
import { loadPractice, setPractice, takeFlash } from '../store.js'

const NEEDED = 10
const router = useRouter()

const words = ref(null)
/** Ids of the ticked words. */
const selected = ref([])
const message = ref(takeFlash())
const problem = ref(null)
const busy = ref(false)

const enough = computed(() => words.value && words.value.length >= NEEDED)
const count = computed(() => selected.value.length)

async function start(send) {
  busy.value = true
  problem.value = null
  try {
    const p = await send()
    setPractice(p)
    router.push(gameUrl(p.currentGame))
  } catch (e) {
    problem.value = e.message
  } finally {
    busy.value = false
  }
}

const choose = () => start(() => api.post('/practice', { ids: selected.value }))
const random = () => start(() => api.post('/practice/random'))

onMounted(async () => {
  const [all, p] = await Promise.all([api.get('/words'), loadPractice()])
  words.value = all
  // Tick the words chosen last time (if they still exist)
  const ids = new Set(all.map(w => w.id))
  selected.value = p.words.map(w => w.id).filter(id => ids.has(id))
})
</script>

<template>
  <main class="container" v-if="words">
    <h1>🎯 Choose your {{ NEEDED }} words</h1>
    <p class="muted">
      Tick the <strong>{{ NEEDED }}</strong> words you want to practise.
      Then you play all five games with them, one after another:
      Meaning Quiz → Word Scramble → Match Up → Hangman → Fill in the Blank.
    </p>

    <div v-if="message" class="feedback info">{{ message }}</div>
    <div v-if="problem" class="feedback bad">{{ problem }}</div>

    <section v-if="!enough" class="card finished">
      <h2>📭 Not enough words yet</h2>
      <p>You need at least {{ NEEDED }} words in your word list to practise. You have {{ words.length }}.</p>
      <div class="actions">
        <RouterLink class="btn primary" to="/learn/add">➕ Add a word</RouterLink>
        <RouterLink class="btn" to="/learn">Go to the word list (restore the starter words there)</RouterLink>
      </div>
    </section>

    <template v-else>
      <div class="center">
        <button type="button" class="btn" :disabled="busy" @click="random">
          🎲 Choose {{ NEEDED }} random words for me
        </button>
      </div>

      <form class="picker" @submit.prevent="choose">
        <div class="pick-grid">
          <label v-for="w in words" :key="w.id" class="pick">
            <input v-model="selected" type="checkbox" :value="w.id"
                   :disabled="count >= NEEDED && !selected.includes(w.id)">
            <span class="pick-card">
              <strong>{{ w.term }}</strong>
              <span class="pos">{{ w.partOfSpeech }}</span>
              <span class="hungarian">hu: {{ w.hungarian }}</span>
            </span>
          </label>
        </div>
        <div class="pick-bar">
          <span class="pick-count">
            Chosen: <strong :class="{ 'count-ok': count === NEEDED }">{{ count }}</strong> / {{ NEEDED }}
            <button v-if="count" type="button" class="link-btn" @click="selected = []">clear</button>
          </span>
          <button type="submit" class="btn primary" :disabled="busy || count !== NEEDED">▶ Start the games</button>
        </div>
      </form>
    </template>
  </main>
</template>
