<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api.js'
import { takeFlash, loadPractice } from '../store.js'
import ConfirmPopup from '../components/ConfirmPopup.vue'

const words = ref(null)
const message = ref(takeFlash())
const error = ref(null)

async function load() {
  words.value = await api.get('/words')
}

/** Runs a change (delete, clear, restore), shows the server's message and reloads the list. */
async function change(send) {
  error.value = null
  try {
    message.value = (await send()).message
    await load()
    loadPractice().catch(() => {})
  } catch (e) {
    error.value = e.message
  }
}

/** Which question the pop-up asks: 'clear', 'restore', 'delete' or null (no pop-up). */
const asking = ref(null)
/** The word the 🗑️ button was pressed on, while the pop-up asks about it. */
const toDelete = ref(null)

function remove(word) {
  toDelete.value = word
  asking.value = 'delete'
}

function cancel() {
  asking.value = null
  toDelete.value = null
}

function confirmed() {
  const action = asking.value
  const word = toDelete.value
  cancel()
  if (action === 'delete') {
    change(() => api.del(`/words/${word.id}`))
  } else if (action === 'clear') {
    change(() => api.del('/words'))
  } else if (action === 'restore') {
    change(() => api.post('/words/restore'))
  }
}

onMounted(() => load().catch(e => (error.value = e.message)))
</script>

<template>
  <main class="container">
    <h1>📖 The words</h1>
    <p class="muted">Read each word, its meaning in English and Hungarian, and the example sentence.
      When you are ready, try the flashcards or a game.</p>

    <div v-if="message" class="feedback good"><strong>✔</strong> {{ message }}</div>
    <div v-if="error" class="feedback bad"><strong>✘</strong> {{ error }}</div>

    <div class="actions">
      <RouterLink class="btn primary" to="/learn/add">➕ Add a word</RouterLink>
      <button v-if="words?.length" type="button" class="btn danger" @click="asking = 'clear'">🗑️ Clear all words</button>
      <button type="button" class="btn" @click="asking = 'restore'">↺ Restore starter words</button>
    </div>

    <ConfirmPopup v-if="asking === 'delete'" @yes="confirmed" @no="cancel">
      Do you really want to delete the word "<strong>{{ toDelete?.term }}</strong>"? This cannot be undone.
    </ConfirmPopup>
    <ConfirmPopup v-if="asking === 'clear'" @yes="confirmed" @no="cancel">
      Do you really want to delete all {{ words?.length }} words? This cannot be undone.
    </ConfirmPopup>
    <ConfirmPopup v-if="asking === 'restore'" @yes="confirmed" @no="cancel">
      Your word list will be replaced with the 10 starter words. Words you added yourself will be deleted.
    </ConfirmPopup>

    <div v-if="words && !words.length" class="card center">
      <p>There are no words yet. Add your first word to start learning.</p>
    </div>

    <TransitionGroup name="list" tag="div" class="word-grid">
      <article v-for="(w, i) in words" :key="w.id" class="card word-card">
        <div class="word-head">
          <span class="word-number">{{ i + 1 }}</span>
          <h2>{{ w.term }}</h2>
          <span class="pos">{{ w.partOfSpeech }}</span>
          <button type="button" class="icon-btn" :title="`Delete ${w.term}`" :aria-label="`Delete ${w.term}`"
                  @click="remove(w)">🗑️</button>
        </div>
        <p class="meaning">{{ w.meaning }}</p>
        <p class="hungarian">hu: {{ w.hungarian }}</p>
        <p class="example">“{{ w.example }}”</p>
      </article>
    </TransitionGroup>

    <div v-if="words?.length" class="actions center">
      <RouterLink class="btn primary" to="/learn/flashcards">Practise with flashcards →</RouterLink>
      <RouterLink class="btn" to="/practice">Choose words for the games</RouterLink>
    </div>
  </main>
</template>
