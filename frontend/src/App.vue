<script setup>
import { onMounted } from 'vue'
import { loadPractice } from './store.js'

// Load the practice path once, so the header and every screen know which words are chosen.
onMounted(() => loadPractice().catch(() => {}))
</script>

<template>
  <header class="site-header">
    <RouterLink class="brand" to="/">📘 WordWise</RouterLink>
    <nav>
      <RouterLink to="/" exact-active-class="active">Home</RouterLink>
      <RouterLink to="/learn" exact-active-class="active">Word List</RouterLink>
      <RouterLink to="/learn/flashcards" active-class="active">Flashcards</RouterLink>
      <RouterLink to="/learn/add" active-class="active">Add Word</RouterLink>
      <RouterLink to="/practice" active-class="active">Practice</RouterLink>
    </nav>
  </header>

  <RouterView />

  <footer class="site-footer">
    WordWise · 5 games · Built with Spring Boot &amp; Vue
  </footer>
</template>
