<script setup>
import { onMounted } from 'vue'
import { practice, loadPractice } from '../store.js'
import { gameUrl } from '../api.js'

onMounted(() => loadPractice().catch(() => {}))
</script>

<template>
  <main class="container" v-if="practice">
    <section class="hero">
      <h1>Learn English words by playing</h1>
      <p>Choose <strong>10 words</strong> from your word list (<strong>{{ practice.wordCount }}</strong> words),
        then play all five games with them, one after another.</p>
      <div class="actions">
        <RouterLink v-if="!practice.active" class="btn primary" to="/practice">🎯 Choose 10 words</RouterLink>
        <RouterLink v-else-if="!practice.finished" class="btn primary" :to="gameUrl(practice.currentGame)">
          ▶ Continue: {{ practice.currentGame.name }}
        </RouterLink>
        <RouterLink v-else class="btn primary" to="/practice/results">🏆 See your results</RouterLink>
        <RouterLink v-if="practice.active" class="btn" to="/practice">🎯 Choose new words</RouterLink>
        <RouterLink class="btn" to="/learn">📖 Study the words</RouterLink>
        <RouterLink class="btn" to="/learn/flashcards">🃏 Flashcards</RouterLink>
      </div>
      <p v-if="practice.active" class="chosen-words">
        <span class="muted">Your words:</span>
        <span v-for="w in practice.words" :key="w.id" class="chip">{{ w.term }}</span>
      </p>
    </section>

    <h2>The five games, in order</h2>
    <div class="game-grid">
      <template v-for="s in practice.steps" :key="s.game.key">
        <RouterLink v-if="s.status !== 'LOCKED'" :to="gameUrl(s.game)"
                    :class="['card', 'game-card', { current: s.status === 'CURRENT' }]">
          <span class="game-icon">{{ s.game.icon }}</span>
          <h3>{{ s.number }}. {{ s.game.name }}</h3>
          <p>{{ s.game.description }}</p>
          <span v-if="s.status === 'DONE'" class="badge">✔ Done: {{ s.score.points }} / {{ s.score.total }}</span>
          <span v-else class="badge play">▶ Play now</span>
        </RouterLink>
        <div v-else class="card game-card locked">
          <span class="game-icon">{{ s.game.icon }}</span>
          <h3>{{ s.number }}. {{ s.game.name }}</h3>
          <p>{{ s.game.description }}</p>
          <span class="badge">
            {{ practice.active ? `🔒 Finish game ${s.number - 1} first` : '🔒 Choose your words first' }}
          </span>
        </div>
      </template>
    </div>

    <p v-if="practice.active" class="muted center">Games finished: {{ practice.gamesDone }} of 5</p>
  </main>
</template>
