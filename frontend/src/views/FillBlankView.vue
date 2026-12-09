<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { takeFlash, useGame } from '../store.js'
import PathSteps from '../components/PathSteps.vue'
import RoundProgress from '../components/RoundProgress.vue'
import FeedbackBox from '../components/FeedbackBox.vue'
import GameFinished from '../components/GameFinished.vue'

const { game, error, busy, load, post } = useGame('/games/fillblank')
const message = ref(takeFlash())
const typed = ref('')
const input = ref(null)

async function send(skip) {
  await post('/answer', { answer: typed.value, skip })
  typed.value = ''
  await nextTick()
  input.value?.focus()
}

const restart = () => post('/restart').then(() => nextTick(() => input.value?.focus()))

onMounted(async () => {
  await load()
  input.value?.focus()
})
</script>

<template>
  <main class="container narrow">
    <PathSteps current="fillblank" :message="message" />
    <h1>✏️ Fill in the Blank</h1>
    <div v-if="error" class="feedback bad">{{ error }}</div>

    <template v-if="game">
      <FeedbackBox :feedback="game.feedback" />

      <GameFinished v-if="game.finished" :score="game.score" :total="game.total" :best="game.best"
                    @restart="restart" />

      <template v-else>
        <RoundProgress :round="game.roundNumber" :total="game.total" :answered="game.answered" :score="game.score" />

        <section class="card">
          <p class="muted">Which word completes the sentence?</p>
          <p class="sentence">{{ game.question.sentence }}</p>

          <form class="answer-form" @submit.prevent="send(false)">
            <input ref="input" v-model="typed" type="text" placeholder="Type the missing word" autocomplete="off"
                   required maxlength="30" aria-label="Your answer">
            <button type="submit" class="btn primary" :disabled="busy">Check</button>
            <button type="button" class="btn" :disabled="busy" @click="send(true)">Skip</button>
          </form>

          <div class="word-bank">
            <span class="muted">Word bank (click to use):</span>
            <button v-for="w in game.question.wordBank" :key="w" type="button" class="chip chip-btn"
                    @click="typed = w; input?.focus()">{{ w }}</button>
          </div>
        </section>
      </template>
    </template>
  </main>
</template>
