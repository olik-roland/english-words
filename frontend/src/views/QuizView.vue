<script setup>
import { onMounted, ref } from 'vue'
import { takeFlash, useGame } from '../store.js'
import PathSteps from '../components/PathSteps.vue'
import RoundProgress from '../components/RoundProgress.vue'
import ResultPopup from '../components/ResultPopup.vue'
import GameFinished from '../components/GameFinished.vue'

const { game, error, busy, result, next, load, post, answer } = useGame('/games/quiz')
const message = ref(takeFlash())
/** The option the learner clicked, highlighted while the result is shown. */
const picked = ref(null)

function choose(id) {
  picked.value = id
  answer({ answer: String(id) })
}

const restart = () => post('/restart')

onMounted(load)
</script>

<template>
  <main class="container narrow">
    <PathSteps current="quiz" :message="message" />
    <h1>❓ Meaning Quiz</h1>
    <div v-if="error" class="feedback bad">{{ error }}</div>

    <template v-if="game">
      <GameFinished v-if="game.finished" :score="game.score" :total="game.total" :best="game.best"
                    @restart="restart" />

      <template v-else>
        <RoundProgress :round="game.roundNumber" :total="game.total" :answered="game.answered" :score="game.score" />

        <section class="card">
          <p class="muted">What does this word mean?</p>
          <h2 class="flash-word">{{ game.question.term }}</h2>
          <span class="pos">{{ game.question.partOfSpeech }}</span>

          <div class="option-list">
            <button v-for="(o, i) in game.question.options" :key="o.id" type="button"
                    :class="['option', { picked: result && picked === o.id }]"
                    :disabled="busy || !!result" @click="choose(o.id)">
              <span class="option-letter">{{ 'ABCD'[i] }}</span>
              <span>{{ o.meaning }}</span>
            </button>
          </div>
        </section>

        <ResultPopup v-if="result" :correct="result.game.feedback?.correct" :last="result.game.finished"
                     @next="next">{{ result.game.feedback?.message }}</ResultPopup>
      </template>
    </template>
  </main>
</template>
