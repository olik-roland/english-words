<script setup>
import { onMounted, ref } from 'vue'
import { takeFlash, useGame } from '../store.js'
import PathSteps from '../components/PathSteps.vue'
import RoundProgress from '../components/RoundProgress.vue'
import FeedbackBox from '../components/FeedbackBox.vue'
import GameFinished from '../components/GameFinished.vue'

const { game, error, busy, load, post } = useGame('/games/quiz')
const message = ref(takeFlash())

const answer = id => post('/answer', { answer: String(id) })
const restart = () => post('/restart')

onMounted(load)
</script>

<template>
  <main class="container narrow">
    <PathSteps current="quiz" :message="message" />
    <h1>❓ Meaning Quiz</h1>
    <div v-if="error" class="feedback bad">{{ error }}</div>

    <template v-if="game">
      <FeedbackBox :feedback="game.feedback" />

      <GameFinished v-if="game.finished" :score="game.score" :total="game.total" :best="game.best"
                    @restart="restart" />

      <template v-else>
        <RoundProgress :round="game.roundNumber" :total="game.total" :answered="game.answered" :score="game.score" />

        <section class="card">
          <p class="muted">What does this word mean?</p>
          <h2 class="flash-word">{{ game.question.term }}</h2>
          <span class="pos">{{ game.question.partOfSpeech }}</span>

          <div class="option-list">
            <button v-for="(o, i) in game.question.options" :key="o.id" type="button" class="option"
                    :disabled="busy" @click="answer(o.id)">
              <span class="option-letter">{{ 'ABCD'[i] }}</span>
              <span>{{ o.meaning }}</span>
            </button>
          </div>
        </section>
      </template>
    </template>
  </main>
</template>
