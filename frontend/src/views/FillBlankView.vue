<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { takeFlash, useGame } from '../store.js'
import PathSteps from '../components/PathSteps.vue'
import RoundProgress from '../components/RoundProgress.vue'
import ResultPopup from '../components/ResultPopup.vue'
import GameFinished from '../components/GameFinished.vue'

const { game, error, busy, result, next, load, post, answer } = useGame('/games/fillblank')
const message = ref(takeFlash())
const typed = ref('')
const input = ref(null)

const send = skip => answer({ answer: typed.value, skip })

/** Goes on to the next task with an empty answer box. */
async function goNext() {
  next()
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
      <GameFinished v-if="game.finished" :score="game.score" :total="game.total" :best="game.best"
                    @restart="restart" />

      <template v-else>
        <RoundProgress :round="game.roundNumber" :total="game.total" :answered="game.answered" :score="game.score" />

        <section class="card">
          <p class="muted">Which word completes the sentence?</p>
          <p class="sentence">{{ game.question.sentence }}</p>

          <form class="answer-form" @submit.prevent="send(false)">
            <input ref="input" v-model="typed" type="text" placeholder="Type the missing word" autocomplete="off"
                   required maxlength="30" aria-label="Your answer" :disabled="!!result">
            <button type="submit" class="btn primary" :disabled="busy || !!result">Check</button>
            <button type="button" class="btn" :disabled="busy || !!result" @click="send(true)">Skip</button>
          </form>

          <div class="word-bank">
            <span class="muted">Word bank (click to use):</span>
            <button v-for="w in game.question.wordBank" :key="w" type="button" class="chip chip-btn" :disabled="!!result"
                    @click="typed = w; input?.focus()">{{ w }}</button>
          </div>
        </section>

        <ResultPopup v-if="result" :correct="result.game.feedback?.correct" :last="result.game.finished"
                     @next="goNext">{{ result.game.feedback?.message }}</ResultPopup>
      </template>
    </template>
  </main>
</template>
