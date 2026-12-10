<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api.js'
import { flash } from '../store.js'

const router = useRouter()

const partsOfSpeech = ref([])
const aiReady = ref(false)
/** false: only the English word, the AI fills in the rest. true: every field. */
const manual = ref(false)
const problems = ref([])
const note = ref(null)
const busy = ref(false)
const form = reactive({ term: '', partOfSpeech: '', meaning: '', hungarian: '', example: '' })
const termInput = ref(null)

function setForm(values) {
  Object.assign(form, { term: '', partOfSpeech: '', meaning: '', hungarian: '', example: '' }, values ?? {})
}

function showManual(clear) {
  manual.value = true
  problems.value = []
  note.value = aiReady.value ? null : 'The AI is not set up yet, so please fill in every field yourself.'
  if (clear) {
    setForm({})
  }
}

function showQuick() {
  manual.value = false
  problems.value = []
  note.value = null
  nextTick(() => termInput.value?.focus())
}

/** Sends the word; on success shows the new word's flashcard, otherwise shows what the server says needs fixing. */
async function send(url, body) {
  busy.value = true
  problems.value = []
  note.value = null
  try {
    const result = await api.post(url, body)
    flash(result.message)
    // Show the new word's flashcard with its meanings already revealed
    router.push({ path: '/learn/flashcards', query: { word: result.word.id } })
  } catch (e) {
    if (e.status === 422 && e.body) {
      problems.value = e.body.problems
      note.value = e.body.note
      manual.value = e.body.manual
      setForm(e.body.form)
    } else {
      problems.value = [e.message]
    }
  } finally {
    busy.value = false
  }
}

const addWithAi = () => send('/words/ai', { term: form.term })
const addByHand = () => send('/words', { ...form })

onMounted(async () => {
  const options = await api.get('/words/options')
  partsOfSpeech.value = options.partsOfSpeech
  aiReady.value = options.aiReady
  if (!aiReady.value) {
    showManual(false)
  } else {
    showQuick()
  }
})
</script>

<template>
  <main class="container narrow">
    <h1>➕ Add a word</h1>
    <p v-if="!manual" class="muted">Type an English word. The AI fills in the part of speech,
      the English and Hungarian meaning and an example sentence, then the card is added.</p>
    <p v-else class="muted">Your word becomes a new card in the word list and flashcards,
      and you can choose it for the games.</p>

    <div v-if="problems.length" class="feedback bad">
      <strong>✘ Please fix these:</strong>
      <ul>
        <li v-for="p in problems" :key="p">{{ p }}</li>
      </ul>
    </div>
    <p v-if="note" class="hint">{{ note }}</p>

    <!-- Quick mode: only the English word, the AI does the rest -->
    <form v-if="!manual" class="card word-form" @submit.prevent="addWithAi">
      <label for="term">English word</label>
      <input id="term" ref="termInput" v-model="form.term" type="text" required maxlength="40" pattern="[A-Za-z]+"
             title="One word, letters A to Z only" placeholder="e.g. Cheerful" :disabled="busy">

      <div class="actions">
        <button type="submit" class="btn primary" :disabled="busy">
          {{ busy ? '⏳ Asking the AI…' : '✨ Add with AI' }}
        </button>
        <button type="button" class="btn" :disabled="busy" @click="showManual(false)">Fill in myself</button>
        <RouterLink class="btn" to="/learn">Cancel</RouterLink>
      </div>
      <p class="muted small">It takes a few seconds. AI can make mistakes. If a card is wrong, delete it and
        add it again with “Fill in myself”.</p>
    </form>

    <!-- Manual mode: every field, also used to fix what the AI suggested -->
    <form v-else class="card word-form" @submit.prevent="addByHand">
      <label for="term-manual">English word</label>
      <input id="term-manual" v-model="form.term" type="text" required maxlength="40" pattern="[A-Za-z]+"
             title="One word, letters A to Z only" placeholder="e.g. Cheerful">

      <label for="partOfSpeech">Part of speech</label>
      <select id="partOfSpeech" v-model="form.partOfSpeech" required>
        <option value="">Choose…</option>
        <option v-for="pos in partsOfSpeech" :key="pos" :value="pos">{{ pos }}</option>
      </select>

      <label for="meaning">Meaning in English</label>
      <textarea id="meaning" v-model="form.meaning" rows="2" required maxlength="300"
                placeholder="e.g. Happy and positive."></textarea>

      <label for="hungarian">Meaning in Hungarian <span class="muted">(magyar jelentés)</span></label>
      <input id="hungarian" v-model="form.hungarian" type="text" required maxlength="150"
             placeholder="pl. vidám, jókedvű">

      <label for="example">Example sentence <span class="muted">(must contain the word)</span></label>
      <textarea id="example" v-model="form.example" rows="2" required maxlength="300"
                placeholder="e.g. She gave us a cheerful smile."></textarea>

      <div class="actions">
        <button type="submit" class="btn primary" :disabled="busy">Add card</button>
        <button type="button" class="btn" @click="showManual(true)">Clear form</button>
        <button v-if="aiReady" type="button" class="btn" @click="showQuick">✨ Use AI instead</button>
        <RouterLink class="btn" to="/learn">Cancel</RouterLink>
      </div>
    </form>
  </main>
</template>
