<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api.js'
import { takeFlash } from '../store.js'

const route = useRoute()
const router = useRouter()

const words = ref(null)
const position = ref(Number(route.query.card) || 0)
const revealed = ref(false)
/** Set after adding a word, e.g. 'Added "cheerful" to your words.' */
const message = ref(takeFlash())

const word = computed(() => words.value?.[position.value])

function go(step) {
  const total = words.value.length
  position.value = (((position.value + step) % total) + total) % total
  revealed.value = false
  message.value = null
  // Keep the card number in the address, so a bookmark or F5 shows the same card
  router.replace({ query: { card: position.value } })
}

/** Arrow keys change the card, space shows the meaning. */
function onKey(e) {
  if (!words.value?.length) return
  if (e.key === 'ArrowLeft') go(-1)
  else if (e.key === 'ArrowRight') go(1)
  else if (e.key === ' ') {
    e.preventDefault()
    revealed.value = !revealed.value
  }
}

onMounted(async () => {
  window.addEventListener('keydown', onKey)
  const all = await api.get('/words')
  // ?word=<id> (just added): open that card with its meanings shown
  const added = all.findIndex(w => String(w.id) === route.query.word)
  if (added >= 0) {
    position.value = added
    revealed.value = true
    router.replace({ query: { card: added } })
  } else if (all.length) {
    position.value = ((position.value % all.length) + all.length) % all.length
  }
  words.value = all
})
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<template>
  <main class="container narrow" v-if="words">
    <section v-if="!words.length" class="card finished">
      <h1>📭 No words yet</h1>
      <p>The word list is empty, so there is nothing to practise. Add a word or bring back the starter words.</p>
      <div class="actions">
        <RouterLink class="btn primary" to="/learn/add">➕ Add a word</RouterLink>
        <RouterLink class="btn" to="/learn">Go to the word list</RouterLink>
      </div>
    </section>

    <template v-else>
      <h1>🃏 Flashcards</h1>
      <p class="muted">Card {{ position + 1 }} of {{ words.length }} · tip: use ← → and the space bar</p>

      <div v-if="message" class="feedback good added-message">
        <span><strong>✔</strong> {{ message }}</span>
        <RouterLink class="btn" to="/learn/add">➕ Add another word</RouterLink>
      </div>

      <article class="card flashcard">
        <span class="pos">{{ word.partOfSpeech }}</span>
        <h2 class="flash-word">{{ word.term }}</h2>
        <p class="muted">Think about what this word means, then reveal the answer.</p>
        <button v-if="!revealed" type="button" class="btn primary" @click="revealed = true">Reveal meaning</button>
        <Transition name="fade">
          <div v-if="revealed">
            <p class="meaning">{{ word.meaning }}</p>
            <p class="hungarian">hu: {{ word.hungarian }}</p>
            <p class="example">“{{ word.example }}”</p>
          </div>
        </Transition>
      </article>

      <div class="actions center">
        <button type="button" class="btn" @click="go(-1)">← Previous</button>
        <button type="button" class="btn" @click="go(1)">Next →</button>
      </div>
    </template>
  </main>
</template>
